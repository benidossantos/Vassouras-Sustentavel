package br.vassouras.sustentavel.comum;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;

public final class Textos {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private Textos() {}

    public static String semAcento(String s) {
        if (s == null) return null;
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    public static String slug(String s) {
        String base = semAcento(s).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return base.length() > 150 ? base.substring(0, 150) : base;
    }

    public static String codigoAleatorio(int tamanho) {
        StringBuilder sb = new StringBuilder(tamanho);
        for (int i = 0; i < tamanho; i++) sb.append(ALFABETO[RANDOM.nextInt(ALFABETO.length)]);
        return sb.toString();
    }

    public static boolean vazio(String s) {
        return s == null || s.isBlank();
    }

    /** Remove caracteres de controle e limita o tamanho - usado em textos livres antes de persistir. */
    public static String limpar(String s, int max) {
        if (s == null) return null;
        String limpo = s.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "").trim();
        return limpo.length() > max ? limpo.substring(0, max) : limpo;
    }
}
