package br.vassouras.sustentavel.comum;

/** Validação e normalização de CPF. */
public final class Cpf {
    private Cpf() {}

    public static String normalizar(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    public static boolean valido(String cpf) {
        String n = normalizar(cpf);
        if (n == null || n.length() != 11 || n.chars().distinct().count() == 1) return false;
        int d1 = digito(n, 9, 10);
        int d2 = digito(n, 10, 11);
        return d1 == n.charAt(9) - '0' && d2 == n.charAt(10) - '0';
    }

    private static int digito(String n, int len, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < len; i++) soma += (n.charAt(i) - '0') * (pesoInicial - i);
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
