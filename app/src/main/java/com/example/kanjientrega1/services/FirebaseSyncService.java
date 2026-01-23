package com.example.kanjientrega1.services;

import android.util.Log;

import com.example.kanjientrega1.models.Caracter;
import com.example.kanjientrega1.models.FirebaseCharacter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;

public class FirebaseSyncService {
    private static final String TAG = "FirebaseSync";
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Colecciones de Firestore
    private static final String COLLECTION_CHARACTERS = "characters_metadata";

    public FirebaseSyncService() {
        this.db = FirebaseFirestore.getInstance();
        this.mAuth = FirebaseAuth.getInstance();
    }

    /**
     * Descarga un carácter de Firebase y lo guarda localmente
     */
    public void downloadCharacterSync(String kanjiUtf, OnDownloadCompleteListener listener) {
        Log.d(TAG, "Intentando descargar: " + kanjiUtf);

        db.collection(COLLECTION_CHARACTERS)
                .document(kanjiUtf)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document.exists()) {
                            Log.d(TAG, "Carácter encontrado en Firebase: " + kanjiUtf);
                            FirebaseCharacter fbCharacter = document.toObject(FirebaseCharacter.class);

                            if (fbCharacter != null) {
                                // Convertir a modelo local y guardar
                                Caracter localCaracter = convertToLocalCaracter(fbCharacter);
                                listener.onDownloadComplete(localCaracter, null);
                            } else {
                                listener.onDownloadComplete(null, "Error al parsear datos");
                            }
                        } else {
                            Log.w(TAG, "Carácter NO encontrado en Firebase: " + kanjiUtf);
                            listener.onDownloadComplete(null, "Carácter no disponible en la base de datos");
                        }
                    } else {
                        Log.e(TAG, "Error Firestore: ", task.getException());
                        listener.onDownloadComplete(null, "Error de conexión: " +
                                (task.getException() != null ? task.getException().getMessage() : "Desconocido"));
                    }
                });
    }

    /**
     * Verifica si un carácter existe en Firebase
     */
    public void checkCharacterExists(String kanjiUtf, OnExistsCheckedListener listener) {
        db.collection(COLLECTION_CHARACTERS)
                .document(kanjiUtf)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listener.onExistsChecked(task.getResult().exists());
                    } else {
                        Log.e(TAG, "Error verificando existencia", task.getException());
                        listener.onExistsChecked(false);
                    }
                });
    }

    /**
     * Convierte FirebaseCharacter a Caracter local
     */
    private Caracter convertToLocalCaracter(FirebaseCharacter fbCharacter) {
        Caracter caracter = new Caracter();

        caracter.setUtf(fbCharacter.getUtf());
        caracter.setSignificado(fbCharacter.getDisplayMeaning());

        if (fbCharacter.getReadings() != null) {
            caracter.setKunyomi(fbCharacter.getReadings().getKunyomi());
            caracter.setOnyomi(fbCharacter.getReadings().getOnyomi());
        }

        // Guardar TODAS las imágenes para el slider
        if (fbCharacter.hasStrokes() && fbCharacter.getStrokeImages() != null) {
            caracter.setStrokeImages(new ArrayList<>(fbCharacter.getStrokeImages()));
            // Para compatibilidad con código viejo, también guardar la última
            caracter.setApiSvg(fbCharacter.getLastStrokeImage());
        }

        // Estado inicial para revisión
        caracter.setEstado(Caracter.ESTADO_POR_APRENDER);
        caracter.setRachaAciertos(0);
        caracter.setSiguienteRevision(System.currentTimeMillis());
        caracter.setFechaCreacion(System.currentTimeMillis());

        caracter.setLocalSvg("firebase_source");

        return caracter;
    }

    // --- Interfaces de callback ---

    public interface OnDownloadCompleteListener {
        void onDownloadComplete(Caracter caracter, String error);
    }

    public interface OnExistsCheckedListener {
        void onExistsChecked(boolean exists);
    }

    // En FirebaseSyncService.java, agregar:
    public Caracter downloadCharacterSync(String kanjiUtf) {
        try {
            DocumentSnapshot document = Tasks.await(
                    db.collection(COLLECTION_CHARACTERS)
                            .document(kanjiUtf)
                            .get()
            );

            if (document.exists()) {
                FirebaseCharacter fbCharacter = document.toObject(FirebaseCharacter.class);
                return convertToLocalCaracter(fbCharacter);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error sincrónico descargando " + kanjiUtf, e);
        }
        return null;
    }
}