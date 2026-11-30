package br.vassouras.sustentavel.comum;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class TratadorErros {
    private static final Logger log = LoggerFactory.getLogger(TratadorErros.class);

    public record Erro(Instant timestamp, int status, String codigo, String mensagem, Map<String, String> campos) {}

    private ResponseEntity<Erro> resposta(HttpStatus status, String codigo, String mensagem, Map<String, String> campos) {
        return ResponseEntity.status(status).body(new Erro(Instant.now(), status.value(), codigo, mensagem, campos));
    }

    @ExceptionHandler(NegocioException.class)
    ResponseEntity<Erro> negocio(NegocioException e) {
        return resposta(HttpStatus.UNPROCESSABLE_ENTITY, e.getCodigo(), e.getMessage(), null);
    }

    @ExceptionHandler(AutenticacaoException.class)
    ResponseEntity<Erro> autenticacao(AutenticacaoException e) {
        return resposta(HttpStatus.UNAUTHORIZED, e.getCodigo(), e.getMessage(), null);
    }

    @ExceptionHandler(LimiteExcedidoException.class)
    ResponseEntity<Erro> limite(LimiteExcedidoException e) {
        return resposta(HttpStatus.TOO_MANY_REQUESTS, "LIMITE_EXCEDIDO", e.getMessage(), null);
    }

    @ExceptionHandler(NaoEncontradoException.class)
    ResponseEntity<Erro> naoEncontrado(NaoEncontradoException e) {
        return resposta(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", e.getMessage(), null);
    }

    @ExceptionHandler(ConflitoException.class)
    ResponseEntity<Erro> conflito(ConflitoException e) {
        return resposta(HttpStatus.CONFLICT, "CONFLITO", e.getMessage(), null);
    }

    @ExceptionHandler({AcessoNegadoException.class, AccessDeniedException.class, AuthorizationDeniedException.class})
    ResponseEntity<Erro> acessoNegado(RuntimeException e) {
        return resposta(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", "Você não tem permissão para executar esta operação.", null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Erro> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return resposta(HttpStatus.BAD_REQUEST, "VALIDACAO", "Existem campos inválidos.", campos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<Erro> violacao(ConstraintViolationException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> campos.put(v.getPropertyPath().toString(), v.getMessage()));
        return resposta(HttpStatus.BAD_REQUEST, "VALIDACAO", "Existem campos inválidos.", campos);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
    ResponseEntity<Erro> requisicaoInvalida(Exception e) {
        return resposta(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA", "Requisição inválida: verifique os dados enviados.", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Erro> uploadGrande(MaxUploadSizeExceededException e) {
        return resposta(HttpStatus.PAYLOAD_TOO_LARGE, "ARQUIVO_GRANDE", "Arquivo excede o tamanho máximo permitido.", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Erro> integridade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade: {}", e.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT, "INTEGRIDADE", "Operação viola uma regra de integridade dos dados (registro duplicado ou relacionado).", null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Erro> geral(Exception e) {
        log.error("Erro inesperado", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Ocorreu um erro inesperado. Tente novamente mais tarde.", null);
    }
}
