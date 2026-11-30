package br.vassouras.sustentavel.comum;

/** Dados duplicados ou conflito de estado (HTTP 409). */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
