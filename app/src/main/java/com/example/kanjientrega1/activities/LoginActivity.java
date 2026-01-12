package com.example.kanjientrega1.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.kanjientrega1.R;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.example.kanjientrega1.R;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button btnLogin, btnRegister, btnOffline;
    private TextView tvStatus;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Inicializar Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        inicializarVistas();
        configurarEventos();

        // Verificar si ya hay usuario logueado
        verificarUsuarioActual();
    }

    private void inicializarVistas() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        btnOffline = findViewById(R.id.btnOffline);
        tvStatus = findViewById(R.id.tvStatus);
    }

    private void configurarEventos() {
        btnLogin.setOnClickListener(v -> loginUsuario());
        btnRegister.setOnClickListener(v -> registrarUsuario());
        btnOffline.setOnClickListener(v -> continuarSinCuenta());
    }

    private void verificarUsuarioActual() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && currentUser.isEmailVerified()) {
            // Usuario ya logueado y verificado
            irAMainActivity();
        } else if (currentUser != null) {
            // Usuario logueado pero email no verificado
            mostrarMensaje("Por favor, verifica tu email antes de continuar");
            mAuth.signOut(); // Forzar logout para verificación
        }
    }

    private void loginUsuario() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (!validarFormulario(email, password)) {
            return;
        }

        tvStatus.setText("Iniciando sesión...");
        btnLogin.setEnabled(false);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnLogin.setEnabled(true);

                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null && user.isEmailVerified()) {
                            Toast.makeText(LoginActivity.this, "¡Bienvenido!", Toast.LENGTH_SHORT).show();
                            irAMainActivity();
                        } else {
                            tvStatus.setText("Por favor, verifica tu email primero");
                            mAuth.signOut();
                        }
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Error desconocido";
                        tvStatus.setText("Error: " + error);
                    }
                });
    }

    private void registrarUsuario() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (!validarFormulario(email, password)) {
            return;
        }

        if (password.length() < 6) {
            tvStatus.setText("La contraseña debe tener al menos 6 caracteres");
            return;
        }

        tvStatus.setText("Creando cuenta...");
        btnRegister.setEnabled(false);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    btnRegister.setEnabled(true);

                    if (task.isSuccessful()) {
                        // Enviar email de verificación
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            user.sendEmailVerification()
                                    .addOnCompleteListener(verificationTask -> {
                                        if (verificationTask.isSuccessful()) {
                                            tvStatus.setText("¡Cuenta creada! Verifica tu email para activarla.");
                                            etEmail.setText("");
                                            etPassword.setText("");
                                        } else {
                                            tvStatus.setText("Error enviando email de verificación");
                                        }
                                    });
                        }
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Error desconocido";
                        tvStatus.setText("Error: " + error);
                    }
                });
    }

    private void continuarSinCuenta() {
        // Modo offline - usar solo SQLite local
        Toast.makeText(this, "Modo offline activado", Toast.LENGTH_SHORT).show();
        irAMainActivity();
    }

    private boolean validarFormulario(String email, String password) {
        if (TextUtils.isEmpty(email)) {
            tvStatus.setText("Por favor, introduce tu email");
            return false;
        }

        if (TextUtils.isEmpty(password)) {
            tvStatus.setText("Por favor, introduce tu contraseña");
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tvStatus.setText("Email inválido");
            return false;
        }

        return true;
    }

    private void irAMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish(); // Evitar volver al login con back button
    }

    private void mostrarMensaje(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show();
    }
}