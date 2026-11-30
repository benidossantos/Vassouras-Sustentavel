package br.vassouras.sustentavel.comum;

/** Falha de autenticação (HTTP 401). */
public class AutenticacaoException extends RuntimeException {
    private final String codigo;

    public AutenticacaoException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
