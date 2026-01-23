package com.example.kanjientrega1.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.kanjientrega1.adapters.CaracterAdapter;
import com.example.kanjientrega1.database.CaracterDAO;
import com.example.kanjientrega1.models.Caracter;
import com.example.kanjientrega1.R;
import java.util.List;
import com.example.kanjientrega1.services.SyncManager;

public class ListadoActivity extends AppCompatActivity implements CaracterAdapter.OnEliminarClickListener {

    private RecyclerView recyclerViewCaracteres;
    private TextView tvContadorPorAprender, tvContadorFallos, tvContadorAciertos;
    private Button btnVolver;
    private CaracterDAO caracterDAO;
    private CaracterAdapter adapter;
    private List<Caracter> listaCaracteres;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listado);

        inicializarVistas();
        inicializarDAO();
        configurarRecyclerView();
        configurarEventos();
        cargarDatos();
    }

    private void inicializarVistas() {
        recyclerViewCaracteres = findViewById(R.id.recyclerViewCaracteres);
        tvContadorPorAprender = findViewById(R.id.tvContadorPorAprender);
        tvContadorFallos = findViewById(R.id.tvContadorFallos);
        tvContadorAciertos = findViewById(R.id.tvContadorAciertos);
        btnVolver = findViewById(R.id.btnVolver);
    }

    private void inicializarDAO() {
        caracterDAO = new CaracterDAO(this);
        caracterDAO.open();
    }

    private void configurarRecyclerView() {
        recyclerViewCaracteres.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CaracterAdapter(listaCaracteres, this);
        recyclerViewCaracteres.setAdapter(adapter);
    }

    private void configurarEventos() {
        btnVolver.setOnClickListener(v -> finish());
    }

    private void cargarDatos() {
        listaCaracteres = caracterDAO.obtenerTodosCaracteres();
        adapter.actualizarLista(listaCaracteres);
        actualizarContadores();
    }

    private void actualizarContadores() {
        int porAprender = 0;
        int fallos = 0;
        int aciertos = 0;

        for (Caracter caracter : listaCaracteres) {
            switch (caracter.getEstado()) {
                case Caracter.ESTADO_POR_APRENDER:
                    porAprender++;
                    break;
                case Caracter.ESTADO_FALLO:
                    fallos++;
                    break;
                case Caracter.ESTADO_ACIERTO:
                    aciertos++;
                    break;
            }
        }

        tvContadorPorAprender.setText("Por aprender: " + porAprender);
        tvContadorFallos.setText("Fallos: " + fallos);
        tvContadorAciertos.setText("Aciertos: " + aciertos);
    }

    @Override
    public void onEliminarClick(int position, Caracter caracter) {
        // Mostrar diálogo de confirmación
        new android.app.AlertDialog.Builder(this)
                .setTitle("Eliminar carácter")
                .setMessage("¿Estás seguro de que quieres eliminar el carácter \"" + caracter.getUtf() + "\"?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    // 1. Agregar a lista de eliminados
                    SyncManager syncManager = new SyncManager(this);
                    syncManager.agregarAEliminados(caracter.getUtf());

                    // 2. Eliminar de la base de datos
                    boolean eliminado = eliminarCaracterDeBD(caracter.getId());

                    if (eliminado) {
                        // Eliminar de la lista y actualizar UI
                        adapter.eliminarItem(position);
                        actualizarContadores();

                        // Mostrar mensaje de éxito
                        //mostrarMensaje("Carácter \"" + caracter.getUtf() + "\" eliminado correctamente");

                        // Mostrar opción para "deshacer" temporalmente
                        new android.app.AlertDialog.Builder(this)
                                .setTitle("Carácter eliminado")
                                .setMessage("El carácter se agregó a la lista de eliminados. " +
                                        "No se descargará en futuras sincronizaciones.\n\n" +
                                        "¿Quieres deshacer la eliminación?")
                                .setPositiveButton("Deshacer", (d, w) -> {
                                    syncManager.removerDeEliminados(caracter.getUtf());
                                    //mostrarMensaje("Carácter removido de lista de eliminados");
                                })
                                .setNegativeButton("OK", null)
                                .show();
                    } else {
                        //mostrarMensaje("Error al eliminar el carácter");
                        Toast toast = Toast.makeText(this, "Error eliminando caracter", Toast.LENGTH_SHORT);
                        toast.show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }



    private boolean eliminarCaracterDeBD(int caracterId) {
        return caracterDAO.eliminarCaracter(caracterId, this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (caracterDAO != null) {
            caracterDAO.close();
        }
    }


}

