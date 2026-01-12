package com.example.kanjientrega1.models.firebase;

import java.util.HashMap;
import java.util.Map;

public class UserProfile {
    private String uid;
    private String email;
    private String displayName;
    private String photoUrl;

    // Preferencias
    private String language;
    private String theme;
    private boolean notificationsEnabled;
    private String notificationTime;

    // Estadísticas
    private int totalCharacters;
    private int totalReviews;
    private float accuracyRate;
    private int currentStreak;
    private int longestStreak;
    private long totalStudyTime; // minutos

    // Timestamps
    private long createdAt;
    private long updatedAt;
    private long lastLogin;
    private long lastSync;

    // Constructor vacío necesario para Firestore
    public UserProfile() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.language = "es";
        this.theme = "light";
        this.notificationsEnabled = true;
        this.notificationTime = "20:00";
    }

    // Constructor con datos básicos
    public UserProfile(String uid, String email, String displayName) {
        this();
        this.uid = uid;
        this.email = email;
        this.displayName = displayName;
        this.lastLogin = System.currentTimeMillis();
    }

    // Convertir a Map para Firestore
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("uid", uid);
        map.put("email", email);
        map.put("displayName", displayName);
        map.put("photoUrl", photoUrl);
        map.put("language", language);
        map.put("theme", theme);
        map.put("notificationsEnabled", notificationsEnabled);
        map.put("notificationTime", notificationTime);
        map.put("totalCharacters", totalCharacters);
        map.put("totalReviews", totalReviews);
        map.put("accuracyRate", accuracyRate);
        map.put("currentStreak", currentStreak);
        map.put("longestStreak", longestStreak);
        map.put("totalStudyTime", totalStudyTime);
        map.put("createdAt", createdAt);
        map.put("updatedAt", updatedAt);
        map.put("lastLogin", lastLogin);
        map.put("lastSync", lastSync);
        return map;
    }

    // Getters y Setters
    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getTheme() { return theme; }
    public void setTheme(String theme) { this.theme = theme; }

    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }

    public String getNotificationTime() { return notificationTime; }
    public void setNotificationTime(String notificationTime) { this.notificationTime = notificationTime; }

    public int getTotalCharacters() { return totalCharacters; }
    public void setTotalCharacters(int totalCharacters) { this.totalCharacters = totalCharacters; }

    public int getTotalReviews() { return totalReviews; }
    public void setTotalReviews(int totalReviews) { this.totalReviews = totalReviews; }

    public float getAccuracyRate() { return accuracyRate; }
    public void setAccuracyRate(float accuracyRate) { this.accuracyRate = accuracyRate; }

    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getLongestStreak() { return longestStreak; }
    public void setLongestStreak(int longestStreak) { this.longestStreak = longestStreak; }

    public long getTotalStudyTime() { return totalStudyTime; }
    public void setTotalStudyTime(long totalStudyTime) { this.totalStudyTime = totalStudyTime; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public long getLastLogin() { return lastLogin; }
    public void setLastLogin(long lastLogin) { this.lastLogin = lastLogin; }

    public long getLastSync() { return lastSync; }
    public void setLastSync(long lastSync) { this.lastSync = lastSync; }
}