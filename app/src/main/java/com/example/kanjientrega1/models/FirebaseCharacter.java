package com.example.kanjientrega1.models;

import java.util.List;

public class FirebaseCharacter {
    private String utf;
    private Meaning meaning;
    private Readings readings;
    private Strokes strokes;
    private Metadata metadata;

    // Constructor vacío necesario para Firebase
    public FirebaseCharacter() {}

    // --- Inner Classes ---

    public static class Meaning {
        private String english;
        private String spanish;

        public Meaning() {}

        public String getEnglish() { return english; }
        public void setEnglish(String english) { this.english = english; }

        public String getSpanish() { return spanish; }
        public void setSpanish(String spanish) { this.spanish = spanish; }
    }

    public static class Readings {
        private String kunyomi;
        private String onyomi;
        private String kunyomi_romaji;
        private String onyomi_romaji;

        public Readings() {}

        public String getKunyomi() { return kunyomi; }
        public void setKunyomi(String kunyomi) { this.kunyomi = kunyomi; }

        public String getOnyomi() { return onyomi; }
        public void setOnyomi(String onyomi) { this.onyomi = onyomi; }

        public String getKunyomi_romaji() { return kunyomi_romaji; }
        public void setKunyomi_romaji(String kunyomi_romaji) { this.kunyomi_romaji = kunyomi_romaji; }

        public String getOnyomi_romaji() { return onyomi_romaji; }
        public void setOnyomi_romaji(String onyomi_romaji) { this.onyomi_romaji = onyomi_romaji; }
    }

    public static class Strokes {
        private int count;
        private List<String> images;
        private List<Long> timestamps;

        public Strokes() {}

        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }

        public List<String> getImages() { return images; }
        public void setImages(List<String> images) { this.images = images; }

        public List<Long> getTimestamps() { return timestamps; }
        public void setTimestamps(List<Long> timestamps) { this.timestamps = timestamps; }
    }

    public static class Metadata {
        private String source;
        private com.google.firebase.Timestamp uploadedAt;
        private String version;

        public Metadata() {}

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public com.google.firebase.Timestamp getUploadedAt() { return uploadedAt; }
        public void setUploadedAt(com.google.firebase.Timestamp uploadedAt) { this.uploadedAt = uploadedAt; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
    }

    // --- Getters y Setters ---

    public String getUtf() { return utf; }
    public void setUtf(String utf) { this.utf = utf; }

    public Meaning getMeaning() { return meaning; }
    public void setMeaning(Meaning meaning) { this.meaning = meaning; }

    public Readings getReadings() { return readings; }
    public void setReadings(Readings readings) { this.readings = readings; }

    public Strokes getStrokes() { return strokes; }
    public void setStrokes(Strokes strokes) { this.strokes = strokes; }

    public Metadata getMetadata() { return metadata; }
    public void setMetadata(Metadata metadata) { this.metadata = metadata; }

    // --- Helper Methods ---

    public String getDisplayMeaning() {
        if (meaning != null && meaning.getSpanish() != null && !meaning.getSpanish().isEmpty()) {
            return meaning.getSpanish();
        }
        if (meaning != null && meaning.getEnglish() != null) {
            return meaning.getEnglish();
        }
        return "Sin significado";
    }

    public boolean hasStrokes() {
        return strokes != null && strokes.getImages() != null && !strokes.getImages().isEmpty();
    }

    public List<String> getStrokeImages() {
        return strokes != null ? strokes.getImages() : null;
    }

    // En FirebaseCharacter.java, agrega:
    public String getLastStrokeImage() {
        if (hasStrokes() && getStrokeImages() != null && !getStrokeImages().isEmpty()) {
            return getStrokeImages().get(getStrokeImages().size() - 1);
        }
        return null;
    }

    public String getFirstStrokeImage() {
        if (hasStrokes() && getStrokeImages() != null && !getStrokeImages().isEmpty()) {
            return getStrokeImages().get(0);
        }
        return null;
    }

    public String getStrokeImageAt(int index) {
        if (hasStrokes() && getStrokeImages() != null &&
                index >= 0 && index < getStrokeImages().size()) {
            return getStrokeImages().get(index);
        }
        return null;
    }
}