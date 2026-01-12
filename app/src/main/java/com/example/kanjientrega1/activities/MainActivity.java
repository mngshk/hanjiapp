package com.example.kanjientrega1.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private TextView tvRevisionesPendientes;
    private Button btnRefrescar, btnRevisiones, btnListado, btnAnadir, btnLogout;
    private CaracterDAO caracterDAO;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        inicializarVistas();
        inicializarDAO();
        configurarEventos();
        actualizarUIUsuario();
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarContadorRevisiones();
        actualizarUIUsuario();
    }

    private void inicializarVistas() {
        tvRevisionesPendientes = findViewById(R.id.tvRevisionesPendientes);
        btnRefrescar = findViewById(R.id.btnRefrescar);
        btnRevisiones = findViewById(R.id.btnRevisiones);
        btnListado = findViewById(R.id.btnListado);
        btnAnadir = findViewById(R.id.btnAnadir);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void configurarEventos() {
        btnRefrescar.setOnClickListener(v -> {
            actualizarContadorRevisiones();
            mostrarMensaje("Contador actualizado");
        });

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

        btnLogout.setOnClickListener(v -> {
            logoutUsuario();
        });
    }

    private void actualizarContadorRevisiones() {
        if (caracterDAO != null) {
            int pendientes = caracterDAO.obtenerCantidadDeCaracteresPendientesDeRevision();
            tvRevisionesPendientes.setText("Tienes " + pendientes + " revisiones pendientes");
        }
    }

    private void actualizarUIUsuario() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            // Usuario logueado
            String email = currentUser.getEmail();
            boolean emailVerificado = currentUser.isEmailVerified();

            // Mostrar botón logout
            btnLogout.setVisibility(Button.VISIBLE);

            // Opcional: mostrar info del usuario
            if (emailVerificado) {
                // Toast.makeText(this, "Bienvenido, " + email, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Por favor, verifica tu email: " + email,
                        Toast.LENGTH_LONG).show();
            }
        } else {
            // Usuario no logueado (modo offline)
            btnLogout.setVisibility(Button.GONE);
        }
    }

    private void logoutUsuario() {
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();

        // Volver al login
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        startActivity(intent);
        finish(); // Evitar volver a Main con back button
    }

    private void mostrarMensaje(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (caracterDAO != null) {
            caracterDAO.close();
        }
    }
}