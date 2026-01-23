package com.example.kanjientrega1.activities;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.R;
import com.example.kanjientrega1.services.FirebaseSyncService;
import com.google.firebase.auth.FirebaseAuth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class AnadirActivity extends AppCompatActivity {

    private EditText etTextoEntrada;
    private Button btnExtraerCaracteres, btnVolver;
    private ProgressBar progressBar;
    private TextView tvResultado;
    private CaracterDAO caracterDAO;
    private FirebaseSyncService firebaseSyncService;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_anadir);

        mAuth = FirebaseAuth.getInstance();
        inicializarVistas();
        inicializarDAO();
        inicializarServicios();
        configurarEventos();
    }

    private void inicializarVistas() {
        etTextoEntrada = findViewById(R.id.etTextoEntrada);
        btnExtraerCaracteres = findViewById(R.id.btnExtraerCaracteres);
        btnVolver = findViewById(R.id.btnVolver);
        progressBar = findViewById(R.id.progressBar);
        tvResultado = findViewById(R.id.tvResultado);
    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void inicializarServicios() {
        firebaseSyncService = new FirebaseSyncService();
    }

    private void configurarEventos() {
        btnExtraerCaracteres.setOnClickListener(v -> extraerYProcesarCaracteres());
        btnVolver.setOnClickListener(v -> finish());
    }

    private void extraerYProcesarCaracteres() {
        String texto = etTextoEntrada.getText().toString().trim();

        if (texto.isEmpty()) {
            mostrarResultado("Por favor, introduce algún texto.");
            return;
        }

        // Extraer caracteres chinos/kanji del texto
        List<String> caracteresExtraidos = extraerCaracteresChinos(texto);

        if (caracteresExtraidos.isEmpty()) {
            mostrarResultado("No se encontraron caracteres chinos/kanji en el texto.");
            return;
        }

        // Filtrar caracteres que ya existen en la BD
        List<String> caracteresNuevos = filtrarCaracteresNuevos(caracteresExtraidos);

        if (caracteresNuevos.isEmpty()) {
            mostrarResultado("Todos los caracteres ya están en tu lista de estudio.\n" +
                    "Caracteres encontrados: " + caracteresExtraidos.size());
            return;
        }

        // Verificar qué caracteres existen en Firebase
        verificarCaracteresEnFirebase(caracteresNuevos);
    }

    private List<String> extraerCaracteresChinos(String texto) {
        Set<String> caracteresUnicos = new HashSet<>();

        for (char c : texto.toCharArray()) {
            if (esCaracterChino(c)) {
                caracteresUnicos.add(String.valueOf(c));
            }
        }

        return new ArrayList<>(caracteresUnicos);
    }

    private boolean esCaracterChino(char c) {
        // Rangos Unicode para caracteres CJK
        return (c >= '\u4E00' && c <= '\u9FFF') ||    // CJK Unified Ideographs
                (c >= '\u3400' && c <= '\u4DBF') ||    // CJK Extension A
                (c >= '\uF900' && c <= '\uFAFF');      // CJK Compatibility Ideographs
    }

    private List<String> filtrarCaracteresNuevos(List<String> caracteresExtraidos) {
        List<String> caracteresNuevos = new ArrayList<>();

        for (String caracter : caracteresExtraidos) {
            if (!caracterDAO.existeCaracter(caracter)) {
                caracteresNuevos.add(caracter);
            }
        }

        return caracteresNuevos;
    }

    private void verificarCaracteresEnFirebase(List<String> caracteresNuevos) {
        mostrarResultado("Verificando " + caracteresNuevos.size() +
                " caracteres en la base de datos...");

        List<String> caracteresDisponibles = new ArrayList<>();
        List<String> caracteresNoDisponibles = new ArrayList<>();

        AtomicInteger totalVerificados = new AtomicInteger(0);

        for (String kanji : caracteresNuevos) {
            firebaseSyncService.checkCharacterExists(kanji, exists -> {
                totalVerificados.incrementAndGet(); // ++ thread-safe

                if (exists) {
                    caracteresDisponibles.add(kanji);
                } else {
                    caracteresNoDisponibles.add(kanji);
                }

                // Cuando todos están verificados
                if (totalVerificados.get() == caracteresNuevos.size()) {
                    runOnUiThread(() -> {
                        if (caracteresDisponibles.isEmpty()) {
                            mostrarResultado("Ninguno de los caracteres está disponible " +
                                    "en nuestra base de datos.\n" +
                                    "Caracteres no encontrados: " +
                                    String.join(" ", caracteresNoDisponibles));
                        } else {
                            String mensaje = "Resultados:\n" +
                                    "✓ Disponibles: " + caracteresDisponibles.size() +
                                    " (" + String.join(" ", caracteresDisponibles) + ")\n";

                            if (!caracteresNoDisponibles.isEmpty()) {
                                mensaje += "✗ No disponibles: " + caracteresNoDisponibles.size() +
                                        " (" + String.join(" ", caracteresNoDisponibles) + ")";
                            }

                            mostrarResultado(mensaje);

                            // Descargar caracteres disponibles
                            if (!caracteresDisponibles.isEmpty()) {
                                new DescargarCaracteresTask().execute(
                                        caracteresDisponibles.toArray(new String[0])
                                );
                            }
                        }
                    });
                }
            });
        }
    }

    private void mostrarResultado(String mensaje) {
        tvResultado.setText(mensaje);
        tvResultado.setVisibility(View.VISIBLE);
    }

    private class DescargarCaracteresTask extends AsyncTask<String, String, String> {
        private int exitosos = 0;
        private int fallidos = 0;
        private List<String> caracteresFallidos = new ArrayList<>();

        @Override
        protected void onPreExecute() {
            progressBar.setVisibility(View.VISIBLE);
            btnExtraerCaracteres.setEnabled(false);
            mostrarResultado("Descargando datos...");
        }

        @Override
        protected String doInBackground(String... kanjis) {
            for (String kanji : kanjis) {
                publishProgress("Procesando: " + kanji);

                firebaseSyncService.downloadCharacterSync(kanji, (caracter, error) -> {
                    if (caracter != null) {
                        // Guardar en base de datos local
                        long resultado = caracterDAO.insertarCaracter(caracter);
                        if (resultado != -1) {
                            exitosos++;
                            publishProgress("✓ " + kanji + " añadido");
                        } else {
                            fallidos++;
                            caracteresFallidos.add(kanji + " (error BD)");
                            publishProgress("✗ " + kanji + " error BD");
                        }
                    } else {
                        fallidos++;
                        caracteresFallidos.add(kanji + " (" + error + ")");
                        publishProgress("✗ " + kanji + " error: " + error);
                    }
                });

                // Pequeña pausa entre descargas
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

            return null;
        }

        @Override
        protected void onProgressUpdate(String... values) {
            if (values.length > 0) {
                tvResultado.setText(values[0]);
            }
        }

        @Override
        protected void onPostExecute(String s) {
            progressBar.setVisibility(View.GONE);
            btnExtraerCaracteres.setEnabled(true);

            StringBuilder resultado = new StringBuilder();
            resultado.append("Descarga completada:\n");
            resultado.append("✓ ").append(exitosos).append(" caracteres añadidos\n");

            if (fallidos > 0) {
                resultado.append("✗ ").append(fallidos).append(" caracteres fallidos:\n");
                for (String fallo : caracteresFallidos) {
                    resultado.append("  - ").append(fallo).append("\n");
                }
            }

            if (exitosos > 0) {
                resultado.append("\n¡Caracteres añadidos exitosamente!");
                resultado.append("Ve a la pantalla principal para sincronizar los cambios.");
                // Limpiar el campo de texto después de éxito
                etTextoEntrada.setText("");
            }

            mostrarResultado(resultado.toString());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (caracterDAO != null) {
            caracterDAO.close();
        }
    }
}