package com.example.kanjientrega1.models.firebase;

public class UserCharacterData {
    private String id; // Formato: "user123_日"
    private String userId;
    private String characterId; // El carácter UTF
    private int estado; // 0=por aprender, 1=fallo, 2=acierto
    private long siguienteRevision;
    private int rachaAciertos;
    private String significadoPersonalizado;
    private long lastUpdated;

    // Constructor vacío para Firebase
    public UserCharacterData() {}

    // Constructor completo
    public UserCharacterData(String userId, String characterId) {
        this.id = userId + "_" + characterId;
        this.userId = userId;
        this.characterId = characterId;
        this.estado = 0; // Por aprender por defecto
        this.siguienteRevision = System.currentTimeMillis();
        this.rachaAciertos = 0;
        this.significadoPersonalizado = null;
        this.lastUpdated = System.currentTimeMillis();
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getCharacterId() { return characterId; }
    public void setCharacterId(String characterId) { this.characterId = characterId; }

    public int getEstado() { return estado; }
    public void setEstado(int estado) { this.estado = estado; }

    public long getSiguienteRevision() { return siguienteRevision; }
    public void setSiguienteRevision(long siguienteRevision) {
        this.siguienteRevision = siguienteRevision;
    }

    public int getRachaAciertos() { return rachaAciertos; }
    public void setRachaAciertos(int rachaAciertos) {
        this.rachaAciertos = rachaAciertos;
    }

    public String getSignificadoPersonalizado() { return significadoPersonalizado; }
    public void setSignificadoPersonalizado(String significadoPersonalizado) {
        this.significadoPersonalizado = significadoPersonalizado;
    }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    // Método helper para actualizar timestamp
    public void updateTimestamp() {
        this.lastUpdated = System.currentTimeMillis();
    }
}