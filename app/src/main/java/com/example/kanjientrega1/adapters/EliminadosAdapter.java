package com.example.kanjientrega1.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.kanjientrega1.R;

import java.util.ArrayList;
import java.util.List;

public class EliminadosAdapter extends RecyclerView.Adapter<EliminadosAdapter.EliminadoViewHolder> {

    /*private List<String> caracteresEliminados;
    private OnRestaurarClickListener restaurarClickListener;*/

    private List<String> caracteresEliminados;
    private OnRestaurarClickListener restaurarClickListener;

    public interface OnRestaurarClickListener {
        void onRestaurarClick(int position, String caracter);
    }

    /*public EliminadosAdapter(List<String> caracteresEliminados, OnRestaurarClickListener listener) {
        this.caracteresEliminados = caracteresEliminados;
        this.restaurarClickListener = listener;
    }*/

    public EliminadosAdapter(List<String> caracteresEliminados, OnRestaurarClickListener listener) {
        this.caracteresEliminados = new ArrayList<>(caracteresEliminados); // Copia defensiva
        this.restaurarClickListener = listener;
    }

    @NonNull
    @Override
    public EliminadoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_eliminado, parent, false);
        return new EliminadoViewHolder(view);
    }

    /*
    @Override
    public void onBindViewHolder(@NonNull EliminadoViewHolder holder, int position) {
        String caracter = caracteresEliminados.get(position);
        holder.bind(caracter);

        holder.btnRestaurar.setOnClickListener(v -> {
            if (restaurarClickListener != null) {
                restaurarClickListener.onRestaurarClick(position, caracter);
            }
        });
    }*/



    @Override
    public void onBindViewHolder(@NonNull EliminadoViewHolder holder, int position) {
        String caracter = caracteresEliminados.get(position);
        holder.bind(caracter);

        holder.btnRestaurar.setOnClickListener(v -> {
            if (restaurarClickListener != null) {
                // Usar getAdapterPosition() para obtener la posición actual
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION) {
                    restaurarClickListener.onRestaurarClick(currentPosition, caracter);
                }
            }
        });
    }



    @Override
    public int getItemCount() {
        return caracteresEliminados != null ? caracteresEliminados.size() : 0;
    }

    public void actualizarLista(List<String> nuevaLista) {
        this.caracteresEliminados = nuevaLista;
        notifyDataSetChanged();
    }

    public void eliminarItem(int position) {
        caracteresEliminados.remove(position);
        notifyItemRemoved(position);
    }

    static class EliminadoViewHolder extends RecyclerView.ViewHolder {
        private TextView tvCaracterEliminado, tvInfo;
        private Button btnRestaurar;

        public EliminadoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCaracterEliminado = itemView.findViewById(R.id.tvCaracterEliminado);
            tvInfo = itemView.findViewById(R.id.tvInfo);
            btnRestaurar = itemView.findViewById(R.id.btnRestaurar);
        }

        public void bind(String caracter) {
            tvCaracterEliminado.setText(caracter);
            // Podrías agregar más información aquí si la guardas
            tvInfo.setText("Eliminado de la lista de estudio");
        }
    }
}