package com.example.kanjientrega1.utils;

public class ValidationUtils {
    public static boolean esCaracterChinoValido(String texto) {
        if (texto == null || texto.isEmpty()) return false;

        for (char c : texto.toCharArray()) {

            if (!(c >= '\u4E00' && c <= '\u9FFF') &&
                    !(c >= '\u3400' && c <= '\u4DBF')) {
                return false;
            }
        }
        return true;
    }
}