package com.example.kanjientrega1.activities;

import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.caverock.androidsvg.SVG;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.models.Caracter;
import com.example.kanjientrega1.R;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;

import com.bumptech.glide.Glide;

public class RevisionActivity extends AppCompatActivity {

    // Views
    private TextView tvNoRevisiones, tvSignificado, tvCaracter, tvLecturas, tvSignificadoSolucion;
    private ImageView ivStrokeOrder;
    private Button btnVerSolucion, btnAcierto, btnFallo, btnVolver;
    private LinearLayout containerFlashcard, frenteFlashcard, dorsoFlashcard;

    // Data
    private CaracterDAO caracterDAO;
    private Caracter caracterActual;

    private WebView webViewSvg;
    private TextView tvStrokeCounter, tvPosition;
    private LinearLayout containerControles;
    private Button btnPrevStroke, btnNextStroke;
    private List<String> strokeImages;
    private int currentStrokeIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_revision);

        inicializarVistas();
        inicializarDAO();
        configurarEventos();
        cargarSiguienteRevision();
        configurarWebView();
    }

    private void inicializarVistas() {
        tvNoRevisiones = findViewById(R.id.tvNoRevisiones);
        tvSignificado = findViewById(R.id.tvSignificado);
        tvCaracter = findViewById(R.id.tvCaracter);
        tvLecturas = findViewById(R.id.tvLecturas);
        //ivStrokeOrder = findViewById(R.id.ivStrokeOrder);
        btnVerSolucion = findViewById(R.id.btnVerSolucion);
        btnAcierto = findViewById(R.id.btnAcierto);
        tvSignificadoSolucion = findViewById(R.id.tvSignificadoSolucion);
        btnFallo = findViewById(R.id.btnFallo);
        btnVolver = findViewById(R.id.btnVolver);
        containerFlashcard = findViewById(R.id.containerFlashcard);
        frenteFlashcard = findViewById(R.id.frenteFlashcard);
        dorsoFlashcard = findViewById(R.id.dorsoFlashcard);

        webViewSvg = findViewById(R.id.webViewSvg);
        tvStrokeCounter = findViewById(R.id.tvStrokeCounter);
        tvPosition = findViewById(R.id.tvPosition);
        containerControles = findViewById(R.id.containerControles);
        btnPrevStroke = findViewById(R.id.btnPrevStroke);
        btnNextStroke = findViewById(R.id.btnNextStroke);

    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void configurarEventos() {

        btnPrevStroke.setOnClickListener(v -> mostrarTrazoAnterior());
        btnNextStroke.setOnClickListener(v -> mostrarTrazoSiguiente());

        btnVerSolucion.setOnClickListener(v -> mostrarSolucion());

        btnAcierto.setOnClickListener(v -> procesarResultado(true));

        btnFallo.setOnClickListener(v -> procesarResultado(false));

        btnVolver.setOnClickListener(v -> finish());
    }

    private void cargarSiguienteRevision() {
        caracterActual = caracterDAO.obtenerSiguienteRevision();

        if (caracterActual == null) {
            mostrarNoHayRevisiones();
        } else {
            mostrarFlashcard();
        }
    }

    private void mostrarNoHayRevisiones() {
        tvNoRevisiones.setVisibility(View.VISIBLE);
        containerFlashcard.setVisibility(View.GONE);
        btnVolver.setVisibility(View.VISIBLE);
    }

    private void mostrarFlashcard() {
        tvNoRevisiones.setVisibility(View.GONE);
        containerFlashcard.setVisibility(View.VISIBLE);
        btnVolver.setVisibility(View.VISIBLE);


        frenteFlashcard.setVisibility(View.VISIBLE);
        dorsoFlashcard.setVisibility(View.GONE);

        if (caracterActual != null) {
            tvSignificado.setText(caracterActual.getSignificado() != null ?
                    caracterActual.getSignificado() : "Sin significado");
        }
    }

    private void cargarSvgLocal() {
        if (caracterActual == null || caracterActual.getLocalSvg() == null) {
            return;
        }

        new Thread(() -> {
            try {
                FileInputStream fileInputStream = openFileInput(caracterActual.getLocalSvg());
                SVG svg = SVG.getFromInputStream(fileInputStream);
                fileInputStream.close();

                runOnUiThread(() -> {
                    try {
                        ivStrokeOrder.setImageDrawable(new SVGDrawable(svg, ivStrokeOrder.getWidth(), ivStrokeOrder.getHeight()));
                    } catch (Exception e) {
                        e.printStackTrace();
                        ivStrokeOrder.setVisibility(View.GONE);
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    ivStrokeOrder.setVisibility(View.GONE);
                });
            }
        }).start();
    }

    private static class SVGDrawable extends android.graphics.drawable.Drawable {
        private SVG svg;
        private int width;
        private int height;

        public SVGDrawable(SVG svg, int width, int height) {
            this.svg = svg;
            this.width = width;
            this.height = height;
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            if (svg != null) {
                canvas.scale((float) width / svg.getDocumentWidth(),
                        (float) height / svg.getDocumentHeight());
                svg.renderToCanvas(canvas);
            }
        }

        @Override
        public void setAlpha(int alpha) { }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) { }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    private void procesarResultado(boolean acierto) {
        if (caracterActual == null) return;

        caracterDAO.actualizarDespuesRevision(caracterActual.getId(), acierto);

        cargarSiguienteRevision();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (caracterDAO != null) {
            caracterDAO.close();
        }
    }

    private void configurarWebView() {
        webViewSvg.getSettings().setJavaScriptEnabled(false);
        webViewSvg.getSettings().setBuiltInZoomControls(false);
        webViewSvg.getSettings().setDisplayZoomControls(false);
        webViewSvg.setBackgroundColor(0x00000000); // Transparente
        webViewSvg.setLayerType(WebView.LAYER_TYPE_SOFTWARE, null); // Para SVG
    }

    // NUEVO MÉTODO para cargar SVG en WebView
    private void cargarSvgEnWebView(String svgUrl) {
        if (svgUrl == null || svgUrl.isEmpty()) {
            webViewSvg.setVisibility(View.GONE);
            return;
        }

        webViewSvg.setVisibility(View.VISIBLE);

        if (svgUrl.equals("placeholder")) {
            // Mostrar ícono de la app como placeholder
            webViewSvg.loadData(
                    "<html><body style='margin:0;padding:0;background:#f0f0f0;display:flex;align-items:center;justify-content:center;'>" +
                            "<div style='text-align:center;'><h3>" + caracterActual.getUtf() + "</h3>" +
                            "<p>Datos no disponibles</p>" +
                            "<p style='font-size:12px;color:#666;'>Usa las notas para añadir información</p>" +
                            "</div></body></html>",
                    "text/html",
                    "UTF-8"
            );
        } else {
            // Cargar SVG normal
            String html = String.format(
                    "<html><body style='margin:0;padding:0;'>" +
                            "<div style='width:100%%;height:100%%;display:flex;align-items:center;justify-content:center;'>" +
                            "<img src='%s' style='max-width:100%%;max-height:100%%;' />" +
                            "</div></body></html>",
                    svgUrl
            );

            webViewSvg.loadDataWithBaseURL(
                    null,
                    html,
                    "text/html",
                    "UTF-8",
                    null
            );
        }
    }

    // MÉTODO para configurar navegación de trazos
    private void configurarNavegacionTrazos(List<String> imagenes) {
        strokeImages = imagenes;

        if (imagenes == null || imagenes.isEmpty()) {
            // No hay imágenes, ocultar controles
            containerControles.setVisibility(View.GONE);
            tvStrokeCounter.setVisibility(View.GONE);
            webViewSvg.setVisibility(View.GONE);
            return;
        }

        if (imagenes.size() == 1) {
            // Solo una imagen, mostrar sin controles
            containerControles.setVisibility(View.GONE);
            tvStrokeCounter.setVisibility(View.GONE);
            currentStrokeIndex = 0;
            cargarSvgEnWebView(imagenes.get(0));
            return;
        }

        // Múltiples imágenes: mostrar controles
        containerControles.setVisibility(View.VISIBLE);
        tvStrokeCounter.setVisibility(View.VISIBLE);

        // Empezar con el ÚLTIMO trazo (carácter completo)
        currentStrokeIndex = imagenes.size() - 1;

        // Mostrar imagen inicial
        mostrarImagenActual();
    }

    // MÉTODO para mostrar imagen actual
    private void mostrarImagenActual() {
        if (strokeImages == null || strokeImages.isEmpty()) return;

        // Asegurar índice dentro de rango (navegación cíclica)
        if (currentStrokeIndex < 0) {
            currentStrokeIndex = strokeImages.size() - 1;
        } else if (currentStrokeIndex >= strokeImages.size()) {
            currentStrokeIndex = 0;
        }

        // Cargar imagen
        String imageUrl = strokeImages.get(currentStrokeIndex);
        cargarSvgEnWebView(imageUrl);

        // Actualizar contadores
        tvStrokeCounter.setText("Trazo " + (currentStrokeIndex + 1) + "/" + strokeImages.size());
        tvPosition.setText((currentStrokeIndex + 1) + "/" + strokeImages.size());
    }

    // MÉTODO para trazo anterior (cíclico)
    private void mostrarTrazoAnterior() {
        if (strokeImages == null || strokeImages.isEmpty()) return;

        currentStrokeIndex--;
        if (currentStrokeIndex < 0) {
            currentStrokeIndex = strokeImages.size() - 1; // Ir al último
        }

        mostrarImagenActual();
    }

    // MÉTODO para trazo siguiente (cíclico)
    private void mostrarTrazoSiguiente() {
        if (strokeImages == null || strokeImages.isEmpty()) return;

        currentStrokeIndex++;
        if (currentStrokeIndex >= strokeImages.size()) {
            currentStrokeIndex = 0; // Ir al primero
        }

        mostrarImagenActual();
    }

    private void mostrarSolucion() {
        if (caracterActual == null) return;

        // Ocultar frente, mostrar dorso
        frenteFlashcard.setVisibility(View.GONE);
        dorsoFlashcard.setVisibility(View.VISIBLE);

        // Cargar datos básicos
        tvCaracter.setText(caracterActual.getUtf());

        String lecturas = "Onyomi: " +
                (caracterActual.getOnyomi() != null ? caracterActual.getOnyomi() : "N/A") +
                "\nKunyomi: " +
                (caracterActual.getKunyomi() != null ? caracterActual.getKunyomi() : "N/A");
        tvLecturas.setText(lecturas);

        // Configurar navegación de trazos si hay imágenes
        if (caracterActual.getStrokeImages() != null &&
                !caracterActual.getStrokeImages().isEmpty()) {

            configurarNavegacionTrazos(caracterActual.getStrokeImages());

        } else if (caracterActual.getApiSvg() != null) {
            // Fallback: imagen única vieja (sin controles)
            List<String> imagenUnica = new ArrayList<>();
            imagenUnica.add(caracterActual.getApiSvg());
            configurarNavegacionTrazos(imagenUnica);
        } else {
            // No hay imagen, ocultar todo
            webViewSvg.setVisibility(View.GONE);
            containerControles.setVisibility(View.GONE);
            tvStrokeCounter.setVisibility(View.GONE);
        }
    }


}