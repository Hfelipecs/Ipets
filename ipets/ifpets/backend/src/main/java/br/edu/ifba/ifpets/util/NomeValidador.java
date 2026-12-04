package br.edu.ifba.ifpets.util;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Regras para os (poucos) campos de texto livre: nome do animal e nome do adotante.
 * Barra o que não parece nome: números, links, símbolos, "aaaaa", "kjhgf".
 */
public final class NomeValidador {

    private static final Pattern SO_LETRAS = Pattern.compile("^\\p{L}[\\p{L} '\\-]*$");
    private static final Pattern LETRA_REPETIDA = Pattern.compile("(\\p{L})\\1{3,}", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern VOGAL = Pattern.compile("[aeiouyàáâãéêíóôõúü]", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Set<String> PARTICULAS = Set.of("de", "da", "do", "das", "dos", "e");

    private NomeValidador() {}

    /** Remove espaços sobrando e deixa cada palavra com a inicial maiúscula (partículas como "de" ficam minúsculas). */
    public static String formatar(String nome) {
        if (nome == null) return "";
        String[] palavras = nome.trim().replaceAll("\\s+", " ").split(" ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < palavras.length; i++) {
            String p = palavras[i].toLowerCase(Locale.ROOT);
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            boolean particula = i > 0 && PARTICULAS.contains(p);
            sb.append(particula ? p : p.substring(0, 1).toUpperCase(Locale.ROOT) + p.substring(1));
        }
        return sb.toString();
    }

    /** Devolve a mensagem de erro, ou null se o nome do animal for aceitável. */
    public static String validarNomeAnimal(String nome) {
        String n = formatar(nome);
        if (n.length() < 2 || n.length() > 30) return "O nome deve ter de 2 a 30 letras.";
        return verificarPalavra(n);
    }

    /** Devolve a mensagem de erro, ou null se for um nome completo plausível (nome e sobrenome). */
    public static String validarNomePessoa(String nome) {
        String n = formatar(nome);
        if (n.length() < 5 || n.length() > 100) return "Informe seu nome completo.";
        String erro = verificarPalavra(n);
        if (erro != null) return erro;
        String[] palavras = n.split(" ");
        int validas = 0;
        for (String p : palavras) {
            if (PARTICULAS.contains(p.toLowerCase(Locale.ROOT))) continue;
            if (p.replace("'", "").replace("-", "").length() < 2) return "Informe seu nome completo.";
            if (!VOGAL.matcher(p).find()) return "Esse nome não parece válido. Confira a digitação.";
            validas++;
        }
        return validas >= 2 ? null : "Informe nome e sobrenome.";
    }

    private static String verificarPalavra(String n) {
        if (!SO_LETRAS.matcher(n).matches()) return "Use apenas letras, sem números ou símbolos.";
        if (LETRA_REPETIDA.matcher(n).find()) return "Esse nome não parece válido. Confira a digitação.";
        for (String p : n.split(" ")) {
            if (p.length() >= 3 && !VOGAL.matcher(p).find()) return "Esse nome não parece válido. Confira a digitação.";
        }
        if (!VOGAL.matcher(n).find()) return "Esse nome não parece válido. Confira a digitação.";
        return null;
    }
}
