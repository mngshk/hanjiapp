package com.example.kanjientrega1.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.kanjientrega1.R;
import com.example.kanjientrega1.database.CaracterDAO;

import java.util.ArrayList;
import java.util.List;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.R;

public class MainActivity extends AppCompatActivity {

    private TextView tvRevisionesPendientes;
    private Button btnRevisiones, btnListado, btnAnadir, btnRefrescar;

    private CaracterDAO caracterDAO;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inicializarVistas();
        inicializarDAO();
        configurarEventos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarContadorRevisiones();
    }

    private void inicializarVistas() {
        tvRevisionesPendientes = findViewById(R.id.tvRevisionesPendientes);
        btnRevisiones = findViewById(R.id.btnRevisiones);
        btnListado = findViewById(R.id.btnListado);
        btnAnadir = findViewById(R.id.btnAnadir);
        btnRefrescar = findViewById(R.id.btnRefrescar); // Nueva línea
    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void configurarEventos() {
        btnRevisiones.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RevisionActivity.class);
            startActivity(intent);
        });

        btnListado.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ListadoActivity.class);
            startActivity(intent);
        });

        btnAnadir.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AnadirActivity.class);
            startActivity(intent);
        });

        btnRefrescar.setOnClickListener(v -> {
            actualizarContadorRevisiones();
            mostrarMensaje("Contador actualizado");
        });
    }

    private void actualizarContadorRevisiones() {
        if (caracterDAO != null) {
            int pendientes = caracterDAO.obtenerCantidadDeCaracteresPendientesDeRevision();
            tvRevisionesPendientes.setText("Tienes " + pendientes + " revisiones pendientes");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (caracterDAO != null) {
            caracterDAO.close();
        }
    }

    public List<String> filtrarCaracteresNuevos(List<String> caracteresExtraidos) {
        List<String> caracteresNuevos = new ArrayList<>();
        CaracterDAO dao = new CaracterDAO(this);
        dao.open();

        for (String caracter : caracteresExtraidos) {
            if (!dao.existeCaracter(caracter)) {
                caracteresNuevos.add(caracter);
            }
        }

        dao.close();
        return caracteresNuevos;
    }


    private void mostrarMensaje(String mensaje) {
        android.widget.Toast.makeText(this, mensaje, android.widget.Toast.LENGTH_SHORT).show();
    }
}