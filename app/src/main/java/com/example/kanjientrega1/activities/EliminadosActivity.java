package com.example.kanjientrega1.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.kanjientrega1.adapters.EliminadosAdapter;
import com.example.kanjientrega1.R;
import com.example.kanjientrega1.services.SyncManager;
import com.google.firebase.auth.FirebaseAuth;
import java.util.ArrayList;
import java.util.List;

public class EliminadosActivity extends AppCompatActivity
        implements EliminadosAdapter.OnRestaurarClickListener {

    private RecyclerView recyclerViewEliminados;
    private TextView tvListaVacia;
    private Button btnRestaurarTodo, btnLimpiarTodo, btnVolver;
    private EliminadosAdapter adapter;
    private SyncManager syncManager;
    private List<String> caracteresEliminados;

    /*@Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_eliminados);

        inicializarVistas();
        inicializarSyncManager();
        cargarListaEliminados();
        configurarEventos();
        configurarRecyclerView();
        actualizarUI();
    }*/

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_eliminados);

        inicializarVistas();
        inicializarSyncManager();
        cargarListaEliminados(); // Este debe ir ANTES de configurar el RecyclerView
        configurarEventos();
        configurarRecyclerView(); // Este DESPUÉS de cargar la lista
        actualizarUI();
    }

    private void inicializarVistas() {
        recyclerViewEliminados = findViewById(R.id.recyclerViewEliminados);
        tvListaVacia = findViewById(R.id.tvListaVacia);
        btnRestaurarTodo = findViewById(R.id.btnRestaurarTodo);
        btnLimpiarTodo = findViewById(R.id.btnLimpiarTodo);
        btnVolver = findViewById(R.id.btnVolver);
    }

    private void inicializarSyncManager() {
        syncManager = new SyncManager(this);
    }

   /* private void cargarListaEliminados() {
        // Por ahora, cargamos una lista vacía
        // En realidad, SyncManager debería tener un método para obtener la lista
        syncManager.cargarEliminados();
        caracteresEliminados = syncManager.getCaracteresEliminados();

        // Simulamos algunos caracteres eliminados para prueba
        // En producción, esto vendría de SyncManager
    }*/

    private void cargarListaEliminados() {
        if (syncManager != null) {
            caracteresEliminados = syncManager.getCaracteresEliminados();
        } else {
            caracteresEliminados = new ArrayList<>();
        }
    }

    private void configurarEventos() {
        btnRestaurarTodo.setOnClickListener(v -> restaurarTodo());
        btnLimpiarTodo.setOnClickListener(v -> limpiarTodo());
        btnVolver.setOnClickListener(v -> finish());
    }

    private void configurarRecyclerView() {
        recyclerViewEliminados.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EliminadosAdapter(caracteresEliminados, this);
        recyclerViewEliminados.setAdapter(adapter);
    }

    private void actualizarUI() {
        if (caracteresEliminados.isEmpty()) {
            tvListaVacia.setVisibility(View.VISIBLE);
            recyclerViewEliminados.setVisibility(View.GONE);
            btnRestaurarTodo.setEnabled(false);
            btnLimpiarTodo.setEnabled(false);
        } else {
            tvListaVacia.setVisibility(View.GONE);
            recyclerViewEliminados.setVisibility(View.VISIBLE);
            btnRestaurarTodo.setEnabled(true);
            btnLimpiarTodo.setEnabled(true);
        }
    }

    /*
    @Override
    public void onRestaurarClick(int position, String caracter) {
        // Restaurar carácter individual


        // Remover de la lista local
        caracteresEliminados.remove(position);
        adapter.eliminarItem(position);

        if (syncManager != null) {
            syncManager.removerDeEliminados(caracter);
            syncManager.cargarEliminados();
            cargarListaEliminados();
        }

        // Actualizar UI
        actualizarUI();

        // Mostrar mensaje
        android.widget.Toast.makeText(this,
                "Carácter " + caracter + " restaurado",
                android.widget.Toast.LENGTH_SHORT).show();
    }*/


    @Override
    public void onRestaurarClick(int position, String caracter) {
        Log.d("EliminadosActivity", "Restaurando carácter: " + caracter + " en posición: " + position);

        try{
        // IMPORTANTE: Guardar el carácter antes de modificar la lista
        String caracterAEliminar = caracter;

        // Remover de la lista local
        caracteresEliminados.remove(position);
        adapter.eliminarItem(position);

        syncManager = new SyncManager(this);

        // Remover de SharedPreferences
        if (syncManager != null) {
            syncManager.removerDeEliminados(caracterAEliminar);
            syncManager.cargarEliminados();
        }else{
            syncManager = new SyncManager(this);
            syncManager.removerDeEliminados(caracterAEliminar);
            syncManager.cargarEliminados();
        }

        // Actualizar UI
        actualizarUI();

        // Mostrar mensaje
        android.widget.Toast.makeText(this,
                "Carácter " + caracterAEliminar + " restaurado",
                android.widget.Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e("EliminadosActivity", "Error al restaurar: " + e.getMessage(), e);
            e.printStackTrace();
        }
    }

    /*
    private void restaurarTodo() {
        if (syncManager != null && !caracteresEliminados.isEmpty()) {
            // Restaurar todos los caracteres
            for (String caracter : new ArrayList<>(caracteresEliminados)) {
                syncManager.removerDeEliminados(caracter);
            }

            // Limpiar lista
            caracteresEliminados.clear();
            adapter.actualizarLista(caracteresEliminados);

            // Actualizar UI
            actualizarUI();

            // Mostrar mensaje
            android.widget.Toast.makeText(this,
                    "Todos los caracteres restaurados",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

     */



    private void restaurarTodo() {
        if (syncManager != null && !caracteresEliminados.isEmpty()) {
            // Crear copia de la lista actual
            List<String> copiaCaracteres = new ArrayList<>(caracteresEliminados);

            // Restaurar todos los caracteres
            for (String caracter : copiaCaracteres) {
                syncManager.removerDeEliminados(caracter);
            }

            // Limpiar lista
            caracteresEliminados.clear();
            adapter.actualizarLista(caracteresEliminados);

            // Actualizar UI
            actualizarUI();

            // Mostrar mensaje
            android.widget.Toast.makeText(this,
                    "Todos los caracteres restaurados",
                    android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void limpiarTodo() {
        if (!caracteresEliminados.isEmpty()) {
            // Mostrar diálogo de confirmación
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Limpiar lista")
                    .setMessage("¿Estás seguro de que quieres eliminar permanentemente " +
                            caracteresEliminados.size() + " caracteres de la lista?")
                    .setPositiveButton("Sí, limpiar", (dialog, which) -> {
                        // Limpiar lista (en SyncManager también si es persistente)
                        caracteresEliminados.clear();
                        adapter.actualizarLista(caracteresEliminados);
                        actualizarUI();

                        android.widget.Toast.makeText(this,
                                "Lista limpiada",
                                android.widget.Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show();
        }
    }
}