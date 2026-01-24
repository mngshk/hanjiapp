package com.example.kanjientrega1.models;

import com.google.firebase.Timestamp;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class UserCharacter {
    private String userId;
    private String characterId;
    private int estado;
    private int rachaAciertos;
    private long siguienteRevision;
    private long ultimaRevision;
    private String deviceId;
    private String customNotes;
    private Date createdAt;
    private Date updatedAt;

    public UserCharacter() {}

    public UserCharacter(String userId, String characterId, Caracter caracterLocal, String deviceId) {
        this.userId = userId;
        this.characterId = characterId;
        this.estado = caracterLocal.getEstado();
        this.rachaAciertos = caracterLocal.getRachaAciertos();
        this.siguienteRevision = caracterLocal.getSiguienteRevision();
        this.ultimaRevision = caracterLocal.getUltimaRevision();
        this.deviceId = deviceId;
        this.customNotes = ""; // Custom notes!!
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", userId);
        map.put("characterId", characterId);
        map.put("estado", estado);
        map.put("rachaAciertos", rachaAciertos);
        map.put("siguienteRevision", siguienteRevision);
        map.put("ultimaRevision", ultimaRevision);
        map.put("deviceId", deviceId);
        map.put("customNotes", customNotes != null ? customNotes : "");
        map.put("createdAt", createdAt != null ? new Timestamp(createdAt) : new Timestamp(new Date()));
        map.put("updatedAt", updatedAt != null ? new Timestamp(updatedAt) : new Timestamp(new Date()));
        return map;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getCharacterId() { return characterId; }
    public void setCharacterId(String characterId) { this.characterId = characterId; }

    public int getEstado() { return estado; }
    public void setEstado(int estado) { this.estado = estado; }

    public int getRachaAciertos() { return rachaAciertos; }
    public void setRachaAciertos(int rachaAciertos) { this.rachaAciertos = rachaAciertos; }

    public long getSiguienteRevision() { return siguienteRevision; }
    public void setSiguienteRevision(long siguienteRevision) { this.siguienteRevision = siguienteRevision; }

    public long getUltimaRevision() { return ultimaRevision; }
    public void setUltimaRevision(long ultimaRevision) { this.ultimaRevision = ultimaRevision; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getCustomNotes() { return customNotes; }
    public void setCustomNotes(String customNotes) {
        this.customNotes = customNotes != null && customNotes.length() > 255 ?
                customNotes.substring(0, 255) : customNotes;
    }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }

    public Date getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Date updatedAt) { this.updatedAt = updatedAt; }

    public String getFirestoreId() {
        return userId + "_" + characterId;
    }

    public boolean isPlaceholder() {
        return ultimaRevision == 0 && siguienteRevision == 0;
    }
}