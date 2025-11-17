package com.example.kanjientrega1.activities;

import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.models.Caracter;
import com.example.kanjientrega1.R;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AnadirActivity extends AppCompatActivity {

    private EditText etTextoEntrada;
    private Button btnExtraerCaracteres, btnVolver;
    private ProgressBar progressBar;
    private TextView tvResultado;
    private CaracterDAO caracterDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_anadir);

        inicializarVistas();
        inicializarDAO();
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

    private void configurarEventos() {
        btnExtraerCaracteres.setOnClickListener(v -> extraerYProcesarCaracteres());
        btnVolver.setOnClickListener(v -> finish());
    }

    private void extraerYProcesarCaracteres() {
        String texto = etTextoEntrada.getText().toString().trim();

        if (texto.isEmpty()) {
            mostrarResultado("Introduce el texto para extraer sus caracteres");
            return;
        }

        List<String> caracteresExtraidos = extraerCaracteresChinos(texto);

        if (caracteresExtraidos.isEmpty()) {
            mostrarResultado("No se encontraron caracteres chinos");
            return;
        }

        List<String> caracteresNuevos = filtrarCaracteresNuevos(caracteresExtraidos);

        if (caracteresNuevos.isEmpty()) {
            mostrarResultado("Todos los caracteres ya están extraídos en la lista interna\n" +
                    "Caracteres encontrados: " + caracteresExtraidos.size());
            return;
        }

        // Descargar datos de la API para caracteres nuevos
        mostrarResultado("Encontrados " + caracteresExtraidos.size() + " caracteres.\n" +
                "Nuevos: " + caracteresNuevos.size() + "\nDescargando datos...");

        new DescargarDatosCaracteresTask().execute(caracteresNuevos);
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
        return (c >= '\u4E00' && c <= '\u9FFF') ||
                (c >= '\u3400' && c <= '\u4DBF') ||
                (c >= '\uF900' && c <= '\uFAFF');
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

    private void mostrarResultado(String mensaje) {
        tvResultado.setText(mensaje);
        tvResultado.setVisibility(View.VISIBLE);
    }

    private class DescargarDatosCaracteresTask extends AsyncTask<List<String>, Void, String> {

        @Override
        protected void onPreExecute() {
            progressBar.setVisibility(View.VISIBLE);
            btnExtraerCaracteres.setEnabled(false);
        }

        @Override
        protected String doInBackground(List<String>... params) {
            List<String> caracteresNuevos = params[0];
            int exitosos = 0;
            int fallidos = 0;

            for (String caracter : caracteresNuevos) {
                if (descargarYGuardarCaracter(caracter)) {
                    exitosos++;
                } else {
                    fallidos++;
                }

                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }

            return "Descarga completada:\n" +
                    "✓ " + exitosos + " caracteres añadidos\n" +
                    "✗ " + fallidos + " caracteres fallidos";
        }

        @Override
        protected void onPostExecute(String resultado) {
            progressBar.setVisibility(View.GONE);
            btnExtraerCaracteres.setEnabled(true);
            mostrarResultado(resultado);

            etTextoEntrada.setText("");
        }
    }

    private boolean descargarYGuardarCaracter(String caracterUtf) {
        String svgLocalPath = null;
        try {
            URL url = new URL("https://kanjialive-api.p.rapidapi.com/api/public/kanji/" +
                    java.net.URLEncoder.encode(caracterUtf, "UTF-8"));

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("x-rapidapi-key", "a38c64eccamsh66c275b751429d4p13c4f8jsn66f052ee31a4");
            connection.setRequestProperty("x-rapidapi-host", "kanjialive-api.p.rapidapi.com");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonObject = new JSONObject(response.toString());
                String svgUrl = obtenerUrlSvgDesdeJson(jsonObject);

                if (svgUrl != null) {
                    svgLocalPath = descargarYGuardarSvg(svgUrl, caracterUtf);
                }

                return parsearYGuardarCaracter(response.toString(), caracterUtf, svgLocalPath);

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    private String obtenerUrlSvgDesdeJson(JSONObject jsonObject) {
        try {
            if (jsonObject.has("kanji")) {
                JSONObject kanjiObject = jsonObject.getJSONObject("kanji");
                if (kanjiObject.has("strokes")) {
                    JSONObject strokesObject = kanjiObject.getJSONObject("strokes");
                    if (strokesObject.has("images")) {
                        JSONArray imagesObject = strokesObject.getJSONArray("images");


                        String svgUrl = imagesObject.getString(imagesObject.length()-1);

                        return svgUrl;
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private String descargarYGuardarSvg(String svgUrl, String caracterUtf) {
        try {
            URL url = new URL(svgUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));

                StringBuilder svgContent = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    svgContent.append(line).append("\n");
                }
                reader.close();

                String fileName = "kanji_" + caracterUtf + ".svg";
                java.io.FileOutputStream outputStream = openFileOutput(fileName, MODE_PRIVATE);
                outputStream.write(svgContent.toString().getBytes());
                outputStream.close();

                return fileName;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private boolean parsearYGuardarCaracter(String jsonResponse, String caracterUtf, String svgLocalPath) {
        try {
            JSONObject jsonObject = new JSONObject(jsonResponse);

            Caracter caracter = new Caracter();
            caracter.setUtf(caracterUtf);

            if (jsonObject.has("meaning")) {
                caracter.setSignificado(jsonObject.getString("meaning"));
            }

            if (jsonObject.has("kunyomi")) {
                caracter.setKunyomi(jsonObject.getString("kunyomi"));
            }

            if (jsonObject.has("onyomi")) {
                caracter.setOnyomi(jsonObject.getString("onyomi"));
            }

            if (jsonObject.has("kanji")) {
                JSONObject kanjiObject = jsonObject.getJSONObject("kanji");
                if (kanjiObject.has("strokes")) {
                    JSONObject strokesObject = kanjiObject.getJSONObject("strokes");
                    if (strokesObject.has("images")) {
                        JSONArray imagesObject = strokesObject.getJSONArray("images");
                        String svgUrl = imagesObject.getString(imagesObject.length()-1);
                        caracter.setApiSvg(svgUrl);
                    }
                }
            }

            caracter.setLocalSvg(svgLocalPath);

            caracter.setEstado(Caracter.ESTADO_POR_APRENDER);
            caracter.setRachaAciertos(0);
            caracter.setSiguienteRevision(System.currentTimeMillis());

            long resultado = caracterDAO.insertarCaracter(caracter);
            return resultado != -1;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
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