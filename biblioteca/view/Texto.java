package br.com.biblioteca.view;

import java.text.NumberFormat;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatação e busca de texto. */
public final class Texto {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MOEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));

    private Texto() {
    }

    /** Minúsculas e sem acentos, para a busca encontrar "Sao Paulo" digitando "são paulo". */
    public static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    public static String data(LocalDate d) {
        return d == null ? "" : DATA.format(d);
    }

    public static String moeda(double v) {
        return MOEDA.format(v);
    }

    public static String dias(long n) {
        return n == 1 ? "1 dia" : n + " dias";
    }
}
