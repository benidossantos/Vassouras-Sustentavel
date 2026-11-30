package br.vassouras.sustentavel.comum;

/** Violação de regra de negócio (HTTP 422). */
public class NegocioException extends RuntimeException {
    private final String codigo;

    public NegocioException(String mensagem) {
        this("REGRA_NEGOCIO", mensagem);
    }

    public NegocioException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
