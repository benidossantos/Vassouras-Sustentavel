package br.vassouras.sustentavel.comum;

/** Excesso de requisições (HTTP 429). */
public class LimiteExcedidoException extends RuntimeException {
    public LimiteExcedidoException(String mensagem) {
        super(mensagem);
    }
}
