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

    private static final String COLLECTION_USER_CHARACTERS = "user_characters";
    private static final String COLLECTION_CHARACTERS_METADATA = "characters_metadata";

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private CaracterDAO caracterDAO;
    private FirebaseSyncService firebaseSyncService;
    private Context context;

    private boolean isSyncing = false;
    private SyncCallback currentCallback;

    private Set<String> caracteresEliminadosLocal = new HashSet<>();

    private String deviceId;

    public SyncManager(Context context) {
        this.context = context;
        this.db = FirebaseFirestore.getInstance();
        this.mAuth = FirebaseAuth.getInstance();
        this.caracterDAO = new CaracterDAO(context);
        this.firebaseSyncService = new FirebaseSyncService();

        String userId = mAuth.getCurrentUser() != null ?
                mAuth.getCurrentUser().getUid() : "anonymous";
        this.deviceId = Integer.toHexString(userId.hashCode());

        cargarEliminados();
    }

    public void syncCompleta(SyncCallback callback) {
        if (isSyncing) {
            callback.onSyncError("Ya hay una sincronización en curso");
            return;
        }

        if (!NetworkUtils.isNetworkAvailable(context)) {
            callback.onSyncError("No hay conexión a internet");
            return;
        }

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

                callback.onSyncProgress("Obteniendo datos de la nube...");
                List<UserCharacter> userCharactersRemote = obtenerUserCharactersRemotos();

                callback.onSyncProgress("Comparando datos...");
                SyncResult syncResult = compararYResolverConflictos(userCharactersRemote);

                callback.onSyncProgress("Aplicando cambios...");
                aplicarCambios(syncResult);

                long elapsedTime = System.currentTimeMillis() - startTime;
                if (elapsedTime < 1000) {
                    long sleepTime = 1000 - elapsedTime;
                    callback.onSyncProgress("Finalizando...");
                    Thread.sleep(sleepTime);
                }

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


    private List<UserCharacter> obtenerUserCharactersRemotos() {
        List<UserCharacter> result = new ArrayList<>();
        String userId = mAuth.getCurrentUser().getUid();

        try {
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


    private SyncResult compararYResolverConflictos(List<UserCharacter> remotos) {
        SyncResult result = new SyncResult();
        result.setRemotos(remotos);

        List<Caracter> locales = caracterDAO.obtenerTodosCaracteres();
        Map<String, Caracter> mapaLocales = new HashMap<>();
        for (Caracter c : locales) {
            mapaLocales.put(c.getUtf(), c);
        }

        for (UserCharacter remoto : remotos) {
            Caracter local = mapaLocales.get(remoto.getCharacterId());

            if (local == null) {

                if (!estaEliminado(remoto.getCharacterId())) {
                    result.agregarParaDescargar(remoto.getCharacterId());
                }
            } else {
                if (remoto.getUltimaRevision() > local.getUltimaRevision()) {
                    result.agregarParaActualizarLocal(remoto.getCharacterId(), remoto);
                } else if (remoto.getUltimaRevision() < local.getUltimaRevision()) {
                    result.agregarParaSubir(local.getUtf(), local);
                } else {
                    result.agregarParaSubir(local.getUtf(), local);
                }

                mapaLocales.remove(remoto.getCharacterId());
            }
        }

        for (Caracter local : mapaLocales.values()) {
            result.agregarParaSubir(local.getUtf(), local);
        }

        Log.d(TAG, "Resultado comparación: " + result);
        return result;
    }


    private void aplicarCambios(SyncResult syncResult) throws Exception {
        String userId = mAuth.getCurrentUser().getUid();

        for (String characterId : syncResult.getCaracteresParaDescargar()) {
            try {
                DocumentSnapshot metadataDoc = Tasks.await(
                        db.collection(COLLECTION_CHARACTERS_METADATA)
                                .document(characterId)
                                .get()
                );

                Caracter caracter;

                if (!metadataDoc.exists()) {
                    caracter = crearCaracterPlaceholder(characterId);
                    Log.d(TAG, "Creando placeholder para carácter no existente: " + characterId);

                } else if (metadataDoc.contains("placeholder") &&
                        Boolean.TRUE.equals(metadataDoc.getBoolean("placeholder"))) {
                    caracter = crearCaracterPlaceholder(characterId);
                    Log.d(TAG, "Usando placeholder para: " + characterId);

                } else {
                    caracter = descargarCaracterDeFirebase(characterId);
                    if (caracter == null) {
                        caracter = crearCaracterPlaceholder(characterId);
                    }
                }

                UserCharacter uc = encontrarUserCharacter(syncResult.getRemotos(), characterId);
                if (uc != null) {
                    aplicarDatosUsuario(caracter, uc);
                }

                long resultado = caracterDAO.insertarCaracter(caracter);
                if (resultado != -1) {
                    syncResult.incrementarDescargados();
                    Log.d(TAG, "Carácter añadido localmente: " + characterId);
                }

            } catch (Exception e) {
                Log.e(TAG, "Error procesando carácter " + characterId, e);
                try {
                    Caracter placeholder = crearCaracterPlaceholder(characterId);
                    caracterDAO.insertarCaracter(placeholder);
                } catch (Exception e2) {
                    Log.e(TAG, "Error creando placeholder de fallback", e2);
                }
            }
        }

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

        for (Map.Entry<String, UserCharacter> entry : syncResult.getParaActualizarLocal().entrySet()) {
            try {
                String characterId = entry.getKey();
                UserCharacter uc = entry.getValue();

                Caracter local = caracterDAO.obtenerCaracterPorUtf(characterId);
                if (local != null) {
                    aplicarDatosUsuario(local, uc);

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


    private Caracter crearCaracterPlaceholder(String utf) {
        Caracter placeholder = new Caracter();
        placeholder.setUtf(utf);
        placeholder.setSignificado("(No disponible)");
        placeholder.setKunyomi("");
        placeholder.setOnyomi("");
        placeholder.setApiSvg("placeholder");
        placeholder.setLocalSvg("firebase_placeholder");
        placeholder.setEstado(Caracter.ESTADO_POR_APRENDER);
        placeholder.setRachaAciertos(0);
        placeholder.setSiguienteRevision(System.currentTimeMillis());
        placeholder.setUltimaRevision(System.currentTimeMillis());
        placeholder.setFechaCreacion(System.currentTimeMillis());
        return placeholder;
    }

    private void aplicarDatosUsuario(Caracter caracter, UserCharacter uc) {
        caracter.setEstado(uc.getEstado());
        caracter.setRachaAciertos(uc.getRachaAciertos());
        caracter.setSiguienteRevision(uc.getSiguienteRevision());
        caracter.setUltimaRevision(uc.getUltimaRevision());

        /* Para notas de usuario - reutilizar
        if (uc.getCustomNotes() != null && !uc.getCustomNotes().isEmpty()) {

        }*/
    }

    private UserCharacter encontrarUserCharacter(List<UserCharacter> lista, String characterId) {
        for (UserCharacter uc : lista) {
            if (uc.getCharacterId().equals(characterId)) {
                return uc;
            }
        }
        return null;
    }


    public void agregarAEliminados(String characterId) {
        caracteresEliminadosLocal.add(characterId);
        guardarEliminados();
    }


    public void removerDeEliminados(String characterId) {
        caracteresEliminadosLocal.remove(characterId);
        guardarEliminados();
    }


    public boolean estaEliminado(String characterId) {
        return caracteresEliminadosLocal.contains(characterId);
    }


    private void guardarEliminados() {
        android.content.SharedPreferences prefs =
                context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE);
        android.content.SharedPreferences.Editor editor = prefs.edit();


        String eliminadosStr = String.join(",", caracteresEliminadosLocal);
        editor.putString("eliminados", eliminadosStr);
        editor.apply();
    }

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


    public interface SyncCallback {
        void onSyncProgress(String mensaje);
        void onSyncComplete(int descargados, int subidos, int conflictos);
        void onSyncError(String error);
    }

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

    private Caracter descargarCaracterDeFirebase(String characterId) {
        try {
            DocumentSnapshot doc = Tasks.await(
                    db.collection(COLLECTION_CHARACTERS_METADATA)
                            .document(characterId)
                            .get()
            );

            if (doc.exists()) {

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

                if (doc.contains("strokes") && doc.get("strokes") instanceof Map) {
                    Map<String, Object> strokes = (Map<String, Object>) doc.get("strokes");
                    if (strokes.containsKey("images") && strokes.get("images") instanceof List) {
                        List<String> images = (List<String>) strokes.get("images");
                        if (!images.isEmpty()) {
                            caracter.setApiSvg(images.get(images.size() - 1));
                        }
                    }
                }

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