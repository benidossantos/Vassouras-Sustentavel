package br.vassouras.sustentavel.comum;

import jakarta.persistence.criteria.Path;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.Locale;

/** Utilitários para montar filtros dinâmicos sem concatenação de SQL (proteção contra SQL Injection). */
public final class Especificacoes {
    private Especificacoes() {}

    public static <T> Specification<T> vazia() {
        return (r, q, cb) -> cb.conjunction();
    }

    private static <T> Path<Object> caminho(jakarta.persistence.criteria.Root<T> r, String atributo) {
        Path<Object> p = null;
        for (String parte : atributo.split("\\.")) p = p == null ? r.get(parte) : p.get(parte);
        return p;
    }

    public static <T> Specification<T> igual(String atributo, Object valor) {
        if (valor == null || (valor instanceof String s && s.isBlank())) return vazia();
        return (r, q, cb) -> cb.equal(caminho(r, atributo), valor);
    }

    public static <T> Specification<T> contem(String texto, String... atributos) {
        if (Textos.vazio(texto)) return vazia();
        String padrao = "%" + texto.toLowerCase(Locale.ROOT).replace("%", "\\%").replace("_", "\\_") + "%";
        return (r, q, cb) -> cb.or(java.util.Arrays.stream(atributos)
                .map(a -> cb.like(cb.lower(caminho(r, a).as(String.class)), padrao, '\\'))
                .toArray(jakarta.persistence.criteria.Predicate[]::new));
    }

    public static <T> Specification<T> aPartirDe(String atributo, Instant inicio) {
        if (inicio == null) return vazia();
        return (r, q, cb) -> cb.greaterThanOrEqualTo(caminho(r, atributo).as(Instant.class), inicio);
    }

    public static <T> Specification<T> antesDe(String atributo, Instant fim) {
        if (fim == null) return vazia();
        return (r, q, cb) -> cb.lessThan(caminho(r, atributo).as(Instant.class), fim);
    }
}
