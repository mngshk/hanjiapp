package com.example.kanjientrega1.services;

import android.content.Context;
import android.util.Log;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.models.Caracter;
import com.example.kanjientrega1.models.UserCharacter;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import com.example.kanjientrega1.utils.NetworkUtils;

public class SyncManager {
    private static final String TAG = "SyncManager";

    // Colecciones Firestore
    private static final String COLLECTION_USER_CHARACTERS = "user_characters";
    private static final String COLLECTION_CHARACTERS_METADATA = "characters_metadata";

    // Servicios y DAOs
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private CaracterDAO caracterDAO;
    private FirebaseSyncService firebaseSyncService;
    private Context context;

    // Estado de sync
    private boolean isSyncing = false;
    private SyncCallback currentCallback;

    // Lista local de caracteres eliminados
    private Set<String> caracteresEliminadosLocal = new HashSet<>();

    // Device ID único
    private String deviceId;

    public SyncManager(Context context) {
        this.context = context;
        this.db = FirebaseFirestore.getInstance();
        this.mAuth = FirebaseAuth.getInstance();
        this.caracterDAO = new CaracterDAO(context);
        this.firebaseSyncService = new FirebaseSyncService();

        // Generar deviceId simple
        String userId = mAuth.getCurrentUser() != null ?
                mAuth.getCurrentUser().getUid() : "anonymous";
        this.deviceId = Integer.toHexString(userId.hashCode());

        // Cargar lista de eliminados desde SharedPreferences
        cargarEliminados();
    }

    /**
     * Sincronización completa según tu diseño
     */
    public void syncCompleta(SyncCallback callback) {
        if (isSyncing) {
            callback.onSyncError("Ya hay una sincronización en curso");
            return;
        }

        // Verificar conexión a internet
        if (!NetworkUtils.isNetworkAvailable(context)) {
            callback.onSyncError("No hay conexión a internet");
            return;
        }

        // Verificar usuario autenticado
        if (mAuth.getCurrentUser() == null) {
            callback.onSyncError("Usuario no autenticado");
            return;
        }

        isSyncing = true;
        currentCallback = callback;

        new Thread(() -> {
            long startTime = System.currentTimeMillis();

            try {
                caracterDAO.open();

                // PASO 1: Obtener todos los user_characters del usuario desde Firebase
                callback.onSyncProgress("Obteniendo datos de la nube...");
                List<UserCharacter> userCharactersRemote = obtenerUserCharactersRemotos();

                // PASO 2: Comparar con local y resolver conflictos
                callback.onSyncProgress("Comparando datos...");
                SyncResult syncResult = compararYResolverConflictos(userCharactersRemote);

                // PASO 3: Aplicar cambios
                callback.onSyncProgress("Aplicando cambios...");
                aplicarCambios(syncResult);

                // PASO 4: Calcular tiempo restante para cumplir 1 segundo mínimo
                long elapsedTime = System.currentTimeMillis() - startTime;
                if (elapsedTime < 1000) {
                    long sleepTime = 1000 - elapsedTime;
                    callback.onSyncProgress("Finalizando...");
                    Thread.sleep(sleepTime);
                }

                // Éxito
                runOnUiThread(() -> {
                    isSyncing = false;
                    callback.onSyncComplete(
                            syncResult.getCaracteresDescargados(),
                            syncResult.getCaracteresSubidos(),
                            syncResult.getConflictosResueltos()
                    );
                });

            } catch (Exception e) {
                Log.e(TAG, "Error en sincronización", e);
                runOnUiThread(() -> {
                    isSyncing = false;
                    callback.onSyncError("Error: " + e.getMessage());
                });
            } finally {
                caracterDAO.close();
            }
        }).start();
    }

    /**
     * PASO 1: Obtener todos los user_characters del usuario desde Firebase
     */
    private List<UserCharacter> obtenerUserCharactersRemotos() {
        List<UserCharacter> result = new ArrayList<>();
        String userId = mAuth.getCurrentUser().getUid();

        try {
            // Usar Tasks.await() para llamada síncrona en background thread
            QuerySnapshot querySnapshot = Tasks.await(
                    db.collection(COLLECTION_USER_CHARACTERS)
                            .whereEqualTo("userId", userId)
                            .get()
            );

            for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                UserCharacter uc = doc.toObject(UserCharacter.class);
                if (uc != null) {
                    result.add(uc);
                }
            }

            Log.d(TAG, "Obtenidos " + result.size() + " user_characters de Firebase");

        } catch (ExecutionException | InterruptedException e) {
            Log.e(TAG, "Error obteniendo user_characters", e);
        }

        return result;
    }

    /**
     * PASO 2: Comparar remoto vs local y resolver conflictos
     */
    private SyncResult compararYResolverConflictos(List<UserCharacter> remotos) {
        SyncResult result = new SyncResult();
        result.setRemotos(remotos);

        // Obtener todos los caracteres locales
        List<Caracter> locales = caracterDAO.obtenerTodosCaracteres();
        Map<String, Caracter> mapaLocales = new HashMap<>();
        for (Caracter c : locales) {
            mapaLocales.put(c.getUtf(), c);
        }

        // 1. Para cada remoto: verificar si existe localmente
        for (UserCharacter remoto : remotos) {
            Caracter local = mapaLocales.get(remoto.getCharacterId());

            if (local == null) {
                // Carácter existe en Firebase pero no localmente
                // Verificar si no está en lista de eliminados
                if (!estaEliminado(remoto.getCharacterId())) {
                    result.agregarParaDescargar(remoto.getCharacterId());
                }
            } else {
                // Existe tanto en Firebase como local
                // Resolver conflicto por timestamp (Android gana en empate)
                if (remoto.getUltimaRevision() > local.getUltimaRevision()) {
                    // Remoto es más nuevo → actualizar local
                    result.agregarParaActualizarLocal(remoto.getCharacterId(), remoto);
                } else if (remoto.getUltimaRevision() < local.getUltimaRevision()) {
                    // Local es más nuevo → subir a Firebase
                    result.agregarParaSubir(local.getUtf(), local);
                } else {
                    // Mismo timestamp → Android gana (subir local)
                    result.agregarParaSubir(local.getUtf(), local);
                }

                // Remover del mapa para saber cuáles quedaron solo locales
                mapaLocales.remove(remoto.getCharacterId());
            }
        }

        // 2. Caracteres locales que no están en Firebase → subir
        for (Caracter local : mapaLocales.values()) {
            result.agregarParaSubir(local.getUtf(), local);
        }

        Log.d(TAG, "Resultado comparación: " + result);
        return result;
    }

    /**
     * PASO 3: Aplicar cambios según SyncResult
     */
    private void aplicarCambios(SyncResult syncResult) throws Exception {
        String userId = mAuth.getCurrentUser().getUid();

        // 1. Descargar caracteres que faltan localmente
        for (String characterId : syncResult.getCaracteresParaDescargar()) {
            try {
                // Verificar si existe en characters_metadata
                DocumentSnapshot metadataDoc = Tasks.await(
                        db.collection(COLLECTION_CHARACTERS_METADATA)
                                .document(characterId)
                                .get()
                );

                Caracter caracter;

                if (!metadataDoc.exists()) {
                    // No existe ningún documento → crear placeholder
                    caracter = crearCaracterPlaceholder(characterId);
                    Log.d(TAG, "Creando placeholder para carácter no existente: " + characterId);

                } else if (metadataDoc.contains("placeholder") &&
                        Boolean.TRUE.equals(metadataDoc.getBoolean("placeholder"))) {
                    // Existe pero es placeholder → crear placeholder local
                    caracter = crearCaracterPlaceholder(characterId);
                    Log.d(TAG, "Usando placeholder para: " + characterId);

                } else {
                    // Existe con datos reales → descargar
                    caracter = descargarCaracterDeFirebase(characterId);
                    if (caracter == null) {
                        // Fallback a placeholder si hay error
                        caracter = crearCaracterPlaceholder(characterId);
                    }
                }

                // Buscar datos del usuario para este carácter
                UserCharacter uc = encontrarUserCharacter(syncResult.getRemotos(), characterId);
                if (uc != null) {
                    aplicarDatosUsuario(caracter, uc);
                }

                // Guardar en base de datos local
                long resultado = caracterDAO.insertarCaracter(caracter);
                if (resultado != -1) {
                    syncResult.incrementarDescargados();
                    Log.d(TAG, "Carácter añadido localmente: " + characterId);
                }

            } catch (Exception e) {
                Log.e(TAG, "Error procesando carácter " + characterId, e);
                // En caso de error, crear placeholder como fallback
                try {
                    Caracter placeholder = crearCaracterPlaceholder(characterId);
                    caracterDAO.insertarCaracter(placeholder);
                } catch (Exception e2) {
                    Log.e(TAG, "Error creando placeholder de fallback", e2);
                }
            }
        }

        // 2. Subir caracteres locales nuevos a Firebase
        for (Map.Entry<String, Caracter> entry : syncResult.getCaracteresParaSubir().entrySet()) {
            try {
                String characterId = entry.getKey();
                Caracter caracter = entry.getValue();

                UserCharacter userCharacter = new UserCharacter(
                        userId,
                        characterId,
                        caracter,
                        deviceId
                );

                // Subir a Firebase
                Tasks.await(
                        db.collection(COLLECTION_USER_CHARACTERS)
                                .document(userCharacter.getFirestoreId())
                                .set(userCharacter.toMap())
                );

                syncResult.incrementarSubidos();

            } catch (Exception e) {
                Log.e(TAG, "Error subiendo carácter " + entry.getKey(), e);
            }
        }

        // 3. Actualizar locales con datos más recientes de Firebase
        for (Map.Entry<String, UserCharacter> entry : syncResult.getParaActualizarLocal().entrySet()) {
            try {
                String characterId = entry.getKey();
                UserCharacter uc = entry.getValue();

                Caracter local = caracterDAO.obtenerCaracterPorUtf(characterId);
                if (local != null) {
                    aplicarDatosUsuario(local, uc);

                    // Actualizar usando nuevo método
                    caracterDAO.actualizarCaracterCompleto(
                            local.getId(),
                            uc.getEstado() == Caracter.ESTADO_ACIERTO,
                            uc.getRachaAciertos(),
                            uc.getSiguienteRevision()
                    );

                    syncResult.incrementarConflictosResueltos();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error actualizando local con datos Firebase", e);
            }
        }
    }

    /**
     * Crear carácter placeholder para kanjis no en los 278
     */
    private Caracter crearCaracterPlaceholder(String utf) {
        Caracter placeholder = new Caracter();
        placeholder.setUtf(utf);
        placeholder.setSignificado("(No disponible)");
        placeholder.setKunyomi("");
        placeholder.setOnyomi("");
        placeholder.setApiSvg("placeholder"); // Marcador para ícono de app
        placeholder.setLocalSvg("firebase_placeholder");
        placeholder.setEstado(Caracter.ESTADO_POR_APRENDER);
        placeholder.setRachaAciertos(0);
        placeholder.setSiguienteRevision(System.currentTimeMillis());
        placeholder.setUltimaRevision(System.currentTimeMillis());
        placeholder.setFechaCreacion(System.currentTimeMillis());
        return placeholder;
    }

    /**
     * Aplicar datos de UserCharacter a Caracter local
     */
    private void aplicarDatosUsuario(Caracter caracter, UserCharacter uc) {
        caracter.setEstado(uc.getEstado());
        caracter.setRachaAciertos(uc.getRachaAciertos());
        caracter.setSiguienteRevision(uc.getSiguienteRevision());
        caracter.setUltimaRevision(uc.getUltimaRevision());

        // Guardar customNotes en un campo temporal (podemos usar setLocalSvg o crear nuevo campo)
        if (uc.getCustomNotes() != null && !uc.getCustomNotes().isEmpty()) {
            // Por ahora, ignoramos hasta implementar UI para notas
            // Podríamos guardar en: caracter.setLocalSvg("notes:" + uc.getCustomNotes());
        }
    }

    /**
     * Encontrar UserCharacter en lista por characterId
     */
    private UserCharacter encontrarUserCharacter(List<UserCharacter> lista, String characterId) {
        for (UserCharacter uc : lista) {
            if (uc.getCharacterId().equals(characterId)) {
                return uc;
            }
        }
        return null;
    }

    /**
     * Agregar carácter a lista de eliminados
     */
    public void agregarAEliminados(String characterId) {
        caracteresEliminadosLocal.add(characterId);
        guardarEliminados();
    }

    /**
     * Remover carácter de lista de eliminados
     */
    public void removerDeEliminados(String characterId) {
        caracteresEliminadosLocal.remove(characterId);
        guardarEliminados();
    }

    /**
     * Verificar si carácter está en lista de eliminados
     */
    public boolean estaEliminado(String characterId) {
        return caracteresEliminadosLocal.contains(characterId);
    }

    /**
     * Guardar lista de eliminados en SharedPreferences
     */
    private void guardarEliminados() {
        android.content.SharedPreferences prefs =
                context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();

        // Convertir Set a String separado por comas
        String eliminadosStr = String.join(",", caracteresEliminadosLocal);
        editor.putString("eliminados", eliminadosStr);
        editor.apply();
    }

    /**
     * Cargar lista de eliminados desde SharedPreferences
     */
    public void cargarEliminados() {
        android.content.SharedPreferences prefs =
                context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE);
        String eliminadosStr = prefs.getString("eliminados", "");

        if (!eliminadosStr.isEmpty()) {
            String[] eliminadosArray = eliminadosStr.split(",");
            for (String utf : eliminadosArray) {
                if (!utf.trim().isEmpty()) {
                    caracteresEliminadosLocal.add(utf.trim());
                }
            }
        }
    }

    /**
     * Limpiar lista de eliminados (para cambio de usuario)
     */
    public void limpiarEliminados() {
        caracteresEliminadosLocal.clear();
        guardarEliminados();
    }

    private void runOnUiThread(Runnable action) {
        android.os.Handler handler = new android.os.Handler(context.getMainLooper());
        handler.post(action);
    }

    public List<String> getCaracteresEliminados() {
        return new ArrayList<>(caracteresEliminadosLocal);
    }

    // --- Interfaces y clases auxiliares ---

    public interface SyncCallback {
        void onSyncProgress(String mensaje);
        void onSyncComplete(int descargados, int subidos, int conflictos);
        void onSyncError(String error);
    }

    // ... (mantener la clase SyncResult igual que antes)
    private class SyncResult {
        private List<String> caracteresParaDescargar = new ArrayList<>();
        private Map<String, Caracter> caracteresParaSubir = new HashMap<>();
        private Map<String, UserCharacter> paraActualizarLocal = new HashMap<>();
        private List<UserCharacter> remotos;

        private int caracteresDescargados = 0;
        private int caracteresSubidos = 0;
        private int conflictosResueltos = 0;

        public void agregarParaDescargar(String characterId) {
            caracteresParaDescargar.add(characterId);
        }

        public void agregarParaSubir(String characterId, Caracter caracter) {
            caracteresParaSubir.put(characterId, caracter);
        }

        public void agregarParaActualizarLocal(String characterId, UserCharacter uc) {
            paraActualizarLocal.put(characterId, uc);
        }

        public List<String> getCaracteresParaDescargar() { return caracteresParaDescargar; }
        public Map<String, Caracter> getCaracteresParaSubir() { return caracteresParaSubir; }
        public Map<String, UserCharacter> getParaActualizarLocal() { return paraActualizarLocal; }
        public List<UserCharacter> getRemotos() { return remotos; }
        public void setRemotos(List<UserCharacter> remotos) { this.remotos = remotos; }

        public int getCaracteresDescargados() { return caracteresDescargados; }
        public int getCaracteresSubidos() { return caracteresSubidos; }
        public int getConflictosResueltos() { return conflictosResueltos; }

        public void incrementarDescargados() { caracteresDescargados++; }
        public void incrementarSubidos() { caracteresSubidos++; }
        public void incrementarConflictosResueltos() { conflictosResueltos++; }

        @Override
        public String toString() {
            return "SyncResult{" +
                    "descargar=" + caracteresParaDescargar.size() +
                    ", subir=" + caracteresParaSubir.size() +
                    ", actualizar=" + paraActualizarLocal.size() +
                    '}';
        }
    }

    // MÉTODO auxiliar para descargar carácter de Firebase
    private Caracter descargarCaracterDeFirebase(String characterId) {
        try {
            DocumentSnapshot doc = Tasks.await(
                    db.collection(COLLECTION_CHARACTERS_METADATA)
                            .document(characterId)
                            .get()
            );

            if (doc.exists()) {
                // Convertir a FirebaseCharacter (necesitas este modelo)
                // Por simplicidad, crear uno básico
                Caracter caracter = new Caracter();
                caracter.setUtf(characterId);

                if (doc.contains("meaning") && doc.get("meaning") instanceof Map) {
                    Map<String, Object> meaning = (Map<String, Object>) doc.get("meaning");
                    if (meaning.containsKey("english")) {
                        caracter.setSignificado(meaning.get("english").toString());
                    }
                }

                if (doc.contains("readings") && doc.get("readings") instanceof Map) {
                    Map<String, Object> readings = (Map<String, Object>) doc.get("readings");
                    if (readings.containsKey("kunyomi")) {
                        caracter.setKunyomi(readings.get("kunyomi").toString());
                    }
                    if (readings.containsKey("onyomi")) {
                        caracter.setOnyomi(readings.get("onyomi").toString());
                    }
                }

                // Manejar imágenes
                if (doc.contains("strokes") && doc.get("strokes") instanceof Map) {
                    Map<String, Object> strokes = (Map<String, Object>) doc.get("strokes");
                    if (strokes.containsKey("images") && strokes.get("images") instanceof List) {
                        List<String> images = (List<String>) strokes.get("images");
                        if (!images.isEmpty()) {
                            // Usar última imagen (carácter completo)
                            caracter.setApiSvg(images.get(images.size() - 1));
                        }
                    }
                }

                // Datos básicos
                caracter.setEstado(Caracter.ESTADO_POR_APRENDER);
                caracter.setRachaAciertos(0);
                caracter.setSiguienteRevision(System.currentTimeMillis());
                caracter.setUltimaRevision(System.currentTimeMillis());
                caracter.setFechaCreacion(System.currentTimeMillis());
                caracter.setLocalSvg("firebase_source");

                return caracter;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error descargando carácter " + characterId, e);
        }
        return null;
    }
}