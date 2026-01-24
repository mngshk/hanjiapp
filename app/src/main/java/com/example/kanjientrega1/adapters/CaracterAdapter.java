package com.example.kanjientrega1.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.kanjientrega1.R;
import com.example.kanjientrega1.models.Caracter;
import java.util.List;

public class CaracterAdapter extends RecyclerView.Adapter<CaracterAdapter.CaracterViewHolder> {

    private List<Caracter> caracteres;
    private OnEliminarClickListener eliminarClickListener;

    public interface OnEliminarClickListener {
        void onEliminarClick(int position, Caracter caracter);
    }

    public CaracterAdapter(List<Caracter> caracteres, OnEliminarClickListener listener) {
        this.caracteres = caracteres;
        this.eliminarClickListener = listener;
    }

    @NonNull
    @Override
    public CaracterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_caracter, parent, false);
        return new CaracterViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CaracterViewHolder holder, int position) {
        Caracter caracter = caracteres.get(position);
        holder.bind(caracter);

        holder.btnEliminar.setOnClickListener(v -> {
            if (eliminarClickListener != null) {
                eliminarClickListener.onEliminarClick(position, caracter);
            }
        });
    }

    @Override
    public int getItemCount() {
        return caracteres.size();
    }

    public void actualizarLista(List<Caracter> nuevaLista) {
        this.caracteres = nuevaLista;
        notifyDataSetChanged();
    }

    public void eliminarItem(int position) {
        caracteres.remove(position);
        notifyItemRemoved(position);
    }

    static class CaracterViewHolder extends RecyclerView.ViewHolder {
        private TextView tvCaracter, tvSignificado, tvEstado;
        private Button btnEliminar;

        public CaracterViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCaracter = itemView.findViewById(R.id.tvCaracter);
            tvSignificado = itemView.findViewById(R.id.tvSignificado);
            tvEstado = itemView.findViewById(R.id.tvEstado);
            btnEliminar = itemView.findViewById(R.id.btnEliminar);
        }

        public void bind(Caracter caracter) {
            tvCaracter.setText(caracter.getUtf());
            tvSignificado.setText(caracter.getSignificado() != null ?
                    caracter.getSignificado() : "Sin significado");

            switch (caracter.getEstado()) {
                case Caracter.ESTADO_POR_APRENDER:
                    tvEstado.setText("NUEVO");
                    tvEstado.setBackgroundColor(0xFFFFF3CD);
                    break;
                case Caracter.ESTADO_FALLO:
                    tvEstado.setText("FALLADO");
                    tvEstado.setBackgroundColor(0xFFF8D7DA);
                    break;
                case Caracter.ESTADO_ACIERTO:
                    tvEstado.setText("APRENDIENDO");
                    int colorVerde = calcularColorVerde(caracter.getRachaAciertos());
                    tvEstado.setBackgroundColor(colorVerde);

                    if (caracter.getRachaAciertos() >= 4) {
                        tvEstado.setTextColor(0xFFFFFFFF); // blanco si muy verde
                    } else {
                        tvEstado.setTextColor(0xFF000000); // negro si no muy verde
                    }
                    break;
            }
        }
    }

    private static int calcularColorVerde(int rachaAciertos) {
        switch (rachaAciertos) {
            // son verdes pero cada vez mas oscuros
            case 1: return 0xFFE8F5E8;
            case 2: return 0xFFD1E7DD;
            case 3: return 0xFF81C784;
            case 4: return 0xFF4CAF50;
            case 5: return 0xFF388E3C;
            case 6: return 0xFF2E7D32;
            default: return 0xFF1B5E20;
        }
    }
}