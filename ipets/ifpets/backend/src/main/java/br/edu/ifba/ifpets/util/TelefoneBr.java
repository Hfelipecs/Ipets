package br.edu.ifba.ifpets.util;

import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Valida e normaliza telefones brasileiros (celular com 9 ou fixo, com DDD). */
public final class TelefoneBr {

    private static final Set<String> DDDS = Set.of(
            "11", "12", "13", "14", "15", "16", "17", "18", "19", "21", "22", "24", "27", "28",
            "31", "32", "33", "34", "35", "37", "38", "41", "42", "43", "44", "45", "46", "47", "48", "49",
            "51", "53", "54", "55", "61", "62", "63", "64", "65", "66", "67", "68", "69",
            "71", "73", "74", "75", "77", "79", "81", "82", "83", "84", "85", "86", "87", "88", "89",
            "91", "92", "93", "94", "95", "96", "97", "98", "99");

    private static final Pattern REPETIDOS = Pattern.compile("(\\d)\\1{6,}");
    private static final String SEQUENCIAS = "0123456789012345678909876543210";

    private TelefoneBr() {}

    /**
     * Aceita "(77) 98123-4567", "77981234567", "+55 77 98123-4567" etc.
     * Devolve só os dígitos com DDD (10 ou 11 dígitos) ou vazio se não for um telefone plausível.
     */
    public static Optional<String> normalizar(String entrada) {
        if (entrada == null) return Optional.empty();
        String d = entrada.replaceAll("\\D", "");
        if ((d.length() == 12 || d.length() == 13) && d.startsWith("55")) d = d.substring(2);
        if (d.length() != 10 && d.length() != 11) return Optional.empty();
        if (!DDDS.contains(d.substring(0, 2))) return Optional.empty();

        String numero = d.substring(2);
        if (d.length() == 11 && numero.charAt(0) != '9') return Optional.empty();   // celular começa com 9
        if (d.length() == 10 && (numero.charAt(0) < '2' || numero.charAt(0) > '5')) return Optional.empty(); // fixo: 2 a 5
        if (REPETIDOS.matcher(numero).find()) return Optional.empty();              // 99999-9999
        if (SEQUENCIAS.contains(numero.substring(numero.length() - 8))) return Optional.empty(); // ...12345678
        return Optional.of(d);
    }
}
