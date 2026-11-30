package br.vassouras.sustentavel.importacao;

import java.util.List;

/** Definição de uma coluna de template de importação. */
public record Campo(String nome, String descricao, boolean obrigatorio, Tipo tipo, String exemplo, int tamanhoMaximo,
                    List<String> valores, String tabelaReferencia, boolean lista) {

    public enum Tipo { TEXTO, INTEIRO, DECIMAL, DATA, HORA, BOOLEANO, ENUM, REFERENCIA, DIA_SEMANA }

    public static Campo texto(String nome, String descricao, boolean obrigatorio, int max, String exemplo) {
        return new Campo(nome, descricao, obrigatorio, Tipo.TEXTO, exemplo, max, List.of(), null, false);
    }

    public static Campo tipo(String nome, Tipo tipo, String descricao, boolean obrigatorio, String exemplo) {
        return new Campo(nome, descricao, obrigatorio, tipo, exemplo, 0, List.of(), null, false);
    }

    public static Campo enumerado(String nome, String descricao, boolean obrigatorio, String exemplo, String... valores) {
        return new Campo(nome, descricao + " Valores: " + String.join(", ", valores), obrigatorio, Tipo.ENUM, exemplo, 0, List.of(valores), null, false);
    }

    public static Campo referencia(String nome, String tabela, String descricao, boolean obrigatorio, String exemplo) {
        return new Campo(nome, descricao, obrigatorio, Tipo.REFERENCIA, exemplo, 40, List.of(), tabela, false);
    }

    public static Campo listaReferencias(String nome, String tabela, String descricao, String exemplo) {
        return new Campo(nome, descricao + " Separe vários códigos com ponto e vírgula (;).", false, Tipo.REFERENCIA, exemplo, 2000, List.of(), tabela, true);
    }
}
