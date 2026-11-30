package br.vassouras.sustentavel.importacao;

import java.util.List;
import java.util.Map;

/**
 * Template de importação. {@code chave} lista os campos que formam o identificador de negócio estável.
 * {@code sql} é o comando de UPSERT parametrizado (INSERT ... ON CONFLICT) com placeholder {@code {CONFLITO}}
 * substituído por DO UPDATE ou DO NOTHING conforme o modo escolhido.
 */
public record Template(String tipo, String titulo, String descricao, List<String> chave, List<Campo> campos,
                       String sqlExiste, String sqlUpsert, String acaoUpdate, Map<String, String> sqlAposGravar) {

    public Campo campo(String nome) {
        return campos.stream().filter(c -> c.nome().equals(nome)).findFirst().orElse(null);
    }
}
