package com.example.kanjientrega1.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.R;
import com.example.kanjientrega1.services.SyncManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.text.SimpleDateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import android.content.SharedPreferences;
import android.os.Handler;

public class MainActivity extends AppCompatActivity {

    private TextView tvRevisionesPendientes;
    private Button btnRefrescar, btnRevisiones, btnListado, btnAnadir, btnLogout;
    private CaracterDAO caracterDAO;
    private FirebaseAuth mAuth;

    private Button btnSync;
    private ProgressBar progressBarSync;
    private TextView tvSyncStatus;
    private SyncManager syncManager;

    private Button btnEliminados;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        inicializarVistas();
        inicializarDAO();
        syncManager = new SyncManager(this);
        configurarEventos();
        actualizarUIUsuario();
    }

    @Override
    protected void onResume() {
        super.onResume();
        actualizarContadorRevisiones();
        actualizarUIUsuario();
        verificarCambioUsuario();
    }

    private void inicializarVistas() {
        tvRevisionesPendientes = findViewById(R.id.tvRevisionesPendientes);
        btnRefrescar = findViewById(R.id.btnRefrescar);
        btnRevisiones = findViewById(R.id.btnRevisiones);
        btnListado = findViewById(R.id.btnListado);
        btnAnadir = findViewById(R.id.btnAnadir);
        btnLogout = findViewById(R.id.btnLogout);
        btnSync = findViewById(R.id.btnSync);
        progressBarSync = findViewById(R.id.progressBarSync);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        btnEliminados = findViewById(R.id.btnEliminados);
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
        btnSync.setOnClickListener(v -> iniciarSincronizacion());

        btnEliminados.setOnClickListener(v -> {
            syncManager.cargarEliminados();
            Intent intent = new Intent(MainActivity.this, EliminadosActivity.class);
            startActivity(intent);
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
            String email = currentUser.getEmail();
            boolean emailVerificado = currentUser.isEmailVerified();

            btnLogout.setVisibility(Button.VISIBLE);

            if (emailVerificado) {
            } else {
                Toast.makeText(this, "Por favor, verifica tu email: " + email,
                        Toast.LENGTH_LONG).show();
            }
            btnEliminados.setVisibility(View.VISIBLE);
        } else {
            btnLogout.setVisibility(Button.GONE);
            btnEliminados.setVisibility(View.GONE);
        }
    }

    private void logoutUsuario() {
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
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

    private void iniciarSincronizacion() {
        syncManager = new SyncManager(this);

        List<String> ls = syncManager.getCaracteresEliminados();
        for(String s : ls){
            Log.d("MA is1", "caractere elim:"+s);
        }

        setBotonesHabilitados(false);
        progressBarSync.setVisibility(View.VISIBLE);
        btnSync.setText("Sincronizando...");

        syncManager.syncCompleta(new SyncManager.SyncCallback() {
            @Override
            public void onSyncProgress(String mensaje) {
                runOnUiThread(() -> {
                    tvSyncStatus.setText(mensaje);
                    Toast.makeText(MainActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onSyncComplete(int descargados, int subidos, int conflictos) {
                runOnUiThread(() -> {

                    setBotonesHabilitados(true);
                    progressBarSync.setVisibility(View.GONE);
                    btnSync.setText("☁️ Sincronizar");


                    String mensaje = String.format(
                            "Sync completada:\n" +
                                    "✓ %d descargados\n" +
                                    "↑ %d subidos\n" +
                                    "↔ %d conflictos resueltos",
                            descargados, subidos, conflictos
                    );

                    tvSyncStatus.setText("Última sync: " +
                            new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));

                    Toast.makeText(MainActivity.this, mensaje, Toast.LENGTH_LONG).show();

                    actualizarContadorRevisiones();
                });
            }

            @Override
            public void onSyncError(String error) {
                runOnUiThread(() -> {
                    setBotonesHabilitados(true);
                    progressBarSync.setVisibility(View.GONE);
                    btnSync.setText("☁️ Sincronizar");

                    tvSyncStatus.setText("Error: " + error);
                    Toast.makeText(MainActivity.this, "Error sync: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setBotonesHabilitados(boolean habilitado) {
        btnRefrescar.setEnabled(habilitado);
        btnRevisiones.setEnabled(habilitado);
        btnListado.setEnabled(habilitado);
        btnAnadir.setEnabled(habilitado);
        btnSync.setEnabled(habilitado);
        btnLogout.setEnabled(habilitado);
    }

    private void verificarCambioUsuario() {
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String ultimoUsuario = prefs.getString("ultimo_usuario", null);
        FirebaseUser usuarioActual = FirebaseAuth.getInstance().getCurrentUser();

        if (usuarioActual != null) {
            String usuarioActualId = usuarioActual.getUid();

            if (ultimoUsuario != null && !ultimoUsuario.equals(usuarioActualId)) {
                Toast.makeText(this, "Cambiando de usuario...", Toast.LENGTH_SHORT).show();

                limpiarDatosUsuarioAnterior();

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("ultimo_usuario", usuarioActualId);
                editor.apply();

                new Handler().postDelayed(() -> iniciarSincronizacion(), 1000);
            } else if (ultimoUsuario == null) {
                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("ultimo_usuario", usuarioActualId);
                editor.apply();
            }
        }
    }

    private void limpiarDatosUsuarioAnterior() {
        CaracterDAO dao = new CaracterDAO(this);
        dao.open();

        dao.limpiarTodosCaracteres();

        dao.close();

        if (syncManager != null) {
            syncManager.limpiarEliminados();
        }

        Toast.makeText(this, "Datos locales limpiados", Toast.LENGTH_SHORT).show();
    }
}