package com.mykyntus.util;

import java.text.Normalizer;
import java.util.Locale;

public final class TextUtils {

    private TextUtils() {
    }

    /** Lowercase, no accents, single spaces. Used to match headers whatever their formatting. */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** "Cellule sécurisation" -> "cellule_securisation". */
    public static String slug(String value) {
        String s = normalize(value).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "field" : s;
    }

    /**
     * Dossier identifier as written in a file, cleaned: non-breaking / zero-width spaces and spaces removed,
     * a leading apostrophe (text forced in Excel) dropped. Null when empty.
     */
    public static String cleanId(String value) {
        if (value == null) {
            return null;
        }
        String s = value.replaceAll("[\\u00A0\\u2007\\u202F\\u200B\\u200C\\u200D\\uFEFF\\s]+", "");
        if (s.startsWith("'")) {
            s = s.substring(1);
        }
        return s.isEmpty() ? null : s;
    }

    /** Key used to match a dossier identifier whatever its case. */
    public static String idKey(String id) {
        return id.toUpperCase(Locale.ROOT);
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }
}
