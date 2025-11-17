package com.example.kanjientrega1.activities;

import android.os.Bundle;
import android.view.View;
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

public class RevisionActivity extends AppCompatActivity {

    // Views
    private TextView tvNoRevisiones, tvSignificado, tvCaracter, tvLecturas, tvSignificadoSolucion;
    private ImageView ivStrokeOrder;
    private Button btnVerSolucion, btnAcierto, btnFallo, btnVolver;
    private LinearLayout containerFlashcard, frenteFlashcard, dorsoFlashcard;

    // Data
    private CaracterDAO caracterDAO;
    private Caracter caracterActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_revision);

        inicializarVistas();
        inicializarDAO();
        configurarEventos();
        cargarSiguienteRevision();
    }

    private void inicializarVistas() {
        tvNoRevisiones = findViewById(R.id.tvNoRevisiones);
        tvSignificado = findViewById(R.id.tvSignificado);
        tvCaracter = findViewById(R.id.tvCaracter);
        tvLecturas = findViewById(R.id.tvLecturas);
        ivStrokeOrder = findViewById(R.id.ivStrokeOrder);
        btnVerSolucion = findViewById(R.id.btnVerSolucion);
        btnAcierto = findViewById(R.id.btnAcierto);
        tvSignificadoSolucion = findViewById(R.id.tvSignificadoSolucion);
        btnFallo = findViewById(R.id.btnFallo);
        btnVolver = findViewById(R.id.btnVolver);
        containerFlashcard = findViewById(R.id.containerFlashcard);
        frenteFlashcard = findViewById(R.id.frenteFlashcard);
        dorsoFlashcard = findViewById(R.id.dorsoFlashcard);
    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void configurarEventos() {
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

    private void mostrarSolucion() {
        if (caracterActual == null) return;

        tvSignificadoSolucion.setText(caracterActual.getSignificado() != null ?
                caracterActual.getSignificado() : "Sin significado");

        frenteFlashcard.setVisibility(View.GONE);
        dorsoFlashcard.setVisibility(View.VISIBLE);

        tvCaracter.setText(caracterActual.getUtf());

        String lecturas = "Onyomi: " +
                (caracterActual.getOnyomi() != null ? caracterActual.getOnyomi() : "No tiene") +
                "\nKunyomi: " +
                (caracterActual.getKunyomi() != null ? caracterActual.getKunyomi() : "No tiene");
        tvLecturas.setText(lecturas);

        cargarSvgLocal();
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
}