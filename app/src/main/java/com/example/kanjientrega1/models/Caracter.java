package com.example.kanjientrega1.models;

import java.util.List;

public class Caracter {
    private int id;
    private String utf;
    private String significado;
    private String kunyomi;
    private String onyomi;
    private String apiSvg;
    private String localSvg;
    private int estado;
    private long siguienteRevision;
    private int rachaAciertos;
    private long fechaCreacion;
    private long ultimaRevision;

    private List<String> strokeImages;


    public static final int ESTADO_POR_APRENDER = 0;
    public static final int ESTADO_FALLO = 1;
    public static final int ESTADO_ACIERTO = 2;


    public Caracter() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUtf() { return utf; }
    public void setUtf(String utf) { this.utf = utf; }

    public String getSignificado() { return significado; }
    public void setSignificado(String significado) { this.significado = significado; }

    public String getKunyomi() { return kunyomi; }
    public void setKunyomi(String kunyomi) { this.kunyomi = kunyomi; }

    public String getOnyomi() { return onyomi; }
    public void setOnyomi(String onyomi) { this.onyomi = onyomi; }

    public String getApiSvg() { return apiSvg; }
    public void setApiSvg(String apiSvg) { this.apiSvg = apiSvg; }

    public String getLocalSvg() { return localSvg; }
    public void setLocalSvg(String localSvg) { this.localSvg = localSvg; }

    public int getEstado() { return estado; }
    public void setEstado(int estado) { this.estado = estado; }

    public long getSiguienteRevision() { return siguienteRevision; }
    public void setSiguienteRevision(long siguienteRevision) { this.siguienteRevision = siguienteRevision; }

    public int getRachaAciertos() { return rachaAciertos; }
    public void setRachaAciertos(int rachaAciertos) { this.rachaAciertos = rachaAciertos; }

    public long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(long fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public long getUltimaRevision() { return ultimaRevision; }
    public void setUltimaRevision(long ultimaRevision) { this.ultimaRevision = ultimaRevision; }

    public List<String> getStrokeImages() {
        return strokeImages;
    }

    public void setStrokeImages(List<String> strokeImages) {
        this.strokeImages = strokeImages;
    }

    public boolean hasMultipleStrokes() {
        return strokeImages != null && strokeImages.size() > 1;
    }

    public String getLastStrokeImage() {
        if (strokeImages != null && !strokeImages.isEmpty()) {
            return strokeImages.get(strokeImages.size() - 1);
        }
        return null;
    }
}