package br.vassouras.sustentavel.integracao;

import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.dominio.PontoEntrega;
import br.vassouras.sustentavel.dominio.Usuario;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.UncategorizedSQLException;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FluxoEntregaIT extends IntegracaoBase {

    private Map<String, Object> entrega(PontoEntrega p, String chave, double lat, double lon, Long materialId, String qtd) {
        return Map.of("qrCode", "http://localhost:5173/registrar-entrega?pev=" + p.getQrToken(), "chaveIdempotencia", chave,
                "latitude", lat, "longitude", lon, "precisaoMetros", 12.0, "itens", List.of(Map.of("materialId", materialId, "quantidade", qtd)));
    }

    @Test
    void fluxoCompletoComAntifraudeValidacaoEEstorno() throws Exception {
        criarRegra("PAPEL", "5", 1000);
        PontoEntrega p = criarPonto(-22.40362, -43.66268, 100, PontoEntrega.ModoValidacao.FUNCIONARIO, "PAPEL");
        Long papel = materiais.findByCodigo("PAPEL").orElseThrow().getId();
        Long vidro = materiais.findByCodigo("VIDRO").orElseThrow().getId();
        Usuario cidadao = criarCidadao();
        String tc = token(cidadao);
        String fiscal = token(criarFuncionario(Perfil.FISCAL));

        // QR Code inválido
        postJson("/api/me/entregas", tc, Map.of("qrCode", "https://outro-site.com/x", "chaveIdempotencia", "chave-" + unico(), "latitude", -22.4037, "longitude", -43.6627,
                "itens", List.of(Map.of("materialId", papel, "quantidade", 1)))).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.codigo").value("QR_INVALIDO"));
        // Usuário fora do raio (~500 m)
        postJson("/api/me/entregas", tc, entrega(p, "chave-" + unico(), -22.4081, -43.66268, papel, "2")).andExpect(jsonPath("$.codigo").value("FORA_DO_RAIO"));
        // Material não aceito no ponto
        postJson("/api/me/entregas", tc, entrega(p, "chave-" + unico(), -22.4037, -43.6627, vidro, "2")).andExpect(jsonPath("$.codigo").value("MATERIAL_NAO_ACEITO"));

        // Registro válido: fica pendente e NÃO gera pontos
        String chave = "chave-" + unico();
        JsonNode e = corpo(postJson("/api/me/entregas", tc, entrega(p, chave, -22.4037, -43.6627, papel, "10")).andExpect(status().isCreated()));
        long id = e.get("id").asLong();
        assertThat(e.get("status").asText()).isEqualTo("PENDENTE");
        assertThat(saldo(cidadao)).isZero();

        // Reenvio com a mesma chave não duplica a entrega
        JsonNode reenvio = corpo(postJson("/api/me/entregas", tc, entrega(p, chave, -22.4037, -43.6627, papel, "10")));
        assertThat(reenvio.get("id").asLong()).isEqualTo(id);
        // Nova entrega no mesmo ponto logo em seguida é bloqueada
        postJson("/api/me/entregas", tc, entrega(p, "chave-" + unico(), -22.4037, -43.6627, papel, "1")).andExpect(jsonPath("$.codigo").value("ENTREGA_REPETIDA"));

        // Cidadão não pode validar a própria entrega
        postJson("/api/admin/entregas/" + id + "/validacao", tc, Map.of("decisao", "APROVAR")).andExpect(status().isForbidden());

        // Aprovação com quantidade validada diferente da declarada: pontos sobre a validada (4 kg * 5 = 20)
        long itemId = e.get("itens").get(0).get("id").asLong();
        postJson("/api/admin/entregas/" + id + "/validacao", fiscal, Map.of("decisao", "APROVAR", "itens", List.of(Map.of("itemId", itemId, "quantidadeValidada", 4))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.entrega.status").value("APROVADA")).andExpect(jsonPath("$.entrega.pontosCreditados").value(20));
        assertThat(saldo(cidadao)).isEqualTo(20);

        // A mesma entrega não gera pontos novamente
        postJson("/api/admin/entregas/" + id + "/validacao", fiscal, Map.of("decisao", "APROVAR", "itens", List.of(Map.of("itemId", itemId, "quantidadeValidada", 4))))
                .andExpect(status().isConflict());
        assertThat(saldo(cidadao)).isEqualTo(20);

        // Livro de pontos é imutável no banco
        assertThatThrownBy(() -> jdbc.update("update movimentacoes_pontos set pontos = 9999 where usuario_id = ?", cidadao.getId()))
                .isInstanceOf(UncategorizedSQLException.class);
        // Restrição única impede segundo crédito da mesma entrega mesmo por SQL direto
        assertThatThrownBy(() -> jdbc.update("insert into movimentacoes_pontos (usuario_id, tipo, pontos, origem_tipo, origem_id, material_id, descricao) values (?, 'CREDITO', 20, 'ENTREGA', ?, ?, 'dup')",
                cidadao.getId(), id, papel)).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);

        // Estorno: lançamento compensatório, histórico preservado
        postJson("/api/admin/entregas/" + id + "/estorno", fiscal, Map.of("justificativa", "Material contaminado identificado")).andExpect(status().isOk())
                .andExpect(jsonPath("$.entrega.status").value("ESTORNADA"));
        assertThat(saldo(cidadao)).isZero();
        List<String> tipos = jdbc.queryForList("select tipo from movimentacoes_pontos where usuario_id = ? order by id", String.class, cidadao.getId());
        assertThat(tipos).containsExactly("CREDITO", "ESTORNO");
        postJson("/api/admin/entregas/" + id + "/estorno", fiscal, Map.of("justificativa", "Repetindo o estorno")).andExpect(status().isConflict());

        // Extrato do cidadão mostra os dois lançamentos
        get("/api/me/extrato", tc).andExpect(jsonPath("$.totalElementos").value(2));
    }

    @Test
    void pesagemObrigatoriaELimiteDiario() throws Exception {
        criarRegra("METAL", "10", null);
        PontoEntrega p = criarPonto(-22.41, -43.67, 100, PontoEntrega.ModoValidacao.PESAGEM, "METAL");
        Long metal = materiais.findByCodigo("METAL").orElseThrow().getId();
        Usuario c = criarCidadao();
        String tc = token(c);
        String fiscal = token(criarFuncionario(Perfil.FISCAL));
        JsonNode e = corpo(postJson("/api/me/entregas", tc, entrega(p, "k-" + unico(), -22.4101, -43.6701, metal, "3")).andExpect(status().isCreated()));
        long id = e.get("id").asLong();
        long item = e.get("itens").get(0).get("id").asLong();
        postJson("/api/admin/entregas/" + id + "/validacao", fiscal, Map.of("decisao", "APROVAR", "itens", List.of(Map.of("itemId", item, "quantidadeValidada", 3))))
                .andExpect(jsonPath("$.codigo").value("PESAGEM_OBRIGATORIA"));
        postJson("/api/admin/entregas/" + id + "/pesagens", fiscal, Map.of("materialId", metal, "pesoKg", 2.5)).andExpect(status().isOk());
        postJson("/api/admin/entregas/" + id + "/validacao", fiscal, Map.of("decisao", "APROVAR", "itens", List.of(Map.of("itemId", item, "quantidadeValidada", 2.5))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.entrega.pontosCreditados").value(25));

        // Limite de registros por dia (configuração padrão: 5)
        jdbc.update("update entregas set criado_em = now() - interval '2 hours' where usuario_id = ?", c.getId());
        for (int i = 0; i < 4; i++) {
            PontoEntrega outro = criarPonto(-22.41, -43.67, 100, PontoEntrega.ModoValidacao.FUNCIONARIO, "METAL");
            postJson("/api/me/entregas", tc, entrega(outro, "k-" + unico(), -22.4101, -43.6701, metal, "1")).andExpect(status().isCreated());
        }
        PontoEntrega sexto = criarPonto(-22.41, -43.67, 100, PontoEntrega.ModoValidacao.FUNCIONARIO, "METAL");
        postJson("/api/me/entregas", tc, entrega(sexto, "k-" + unico(), -22.4101, -43.6701, metal, "1")).andExpect(jsonPath("$.codigo").value("LIMITE_DIARIO"));
    }

    @Test
    void pontoInativoNaoAceitaRegistro() throws Exception {
        PontoEntrega p = criarPonto(-22.42, -43.68, 100, PontoEntrega.ModoValidacao.FUNCIONARIO, "PAPEL");
        p.setStatus(PontoEntrega.Status.INATIVO);
        pontos.save(p);
        Long papel = materiais.findByCodigo("PAPEL").orElseThrow().getId();
        get("/api/publico/pontos/qr?codigo=" + p.getQrToken(), null).andExpect(jsonPath("$.codigo").value("PONTO_INATIVO"));
        postJson("/api/me/entregas", token(criarCidadao()), entrega(p, "k-" + unico(), -22.4201, -43.6801, papel, "1")).andExpect(jsonPath("$.codigo").value("PONTO_INATIVO"));
    }

    @Test
    void resgateDebitaECancelamentoDevolve() throws Exception {
        Usuario c = criarCidadao();
        String tc = token(c);
        String fiscal = token(criarFuncionario(Perfil.FISCAL));
        jdbc.update("insert into movimentacoes_pontos (usuario_id, tipo, pontos, origem_tipo, descricao) values (?, 'CREDITO', 150, 'AJUSTE', 'carga de teste')", c.getId());
        Long rec = jdbc.queryForObject("insert into recompensas (nome, tipo, custo_pontos, estoque) values ('Brinde teste', 'BRINDE', 100, 5) returning id", Long.class);
        JsonNode r = corpo(postJson("/api/me/resgates?recompensaId=" + rec, tc, "").andExpect(status().isCreated()));
        assertThat(saldo(c)).isEqualTo(50);
        postJson("/api/me/resgates?recompensaId=" + rec, tc, "").andExpect(jsonPath("$.codigo").value("SALDO_INSUFICIENTE"));
        postJson("/api/admin/pontuacao/resgates/" + r.get("id").asLong() + "/cancelar", fiscal, Map.of("justificativa", "Item esgotado no almoxarifado")).andExpect(status().isOk());
        assertThat(saldo(c)).isEqualTo(150);
        Integer estoque = jdbc.queryForObject("select estoque from recompensas where id = ?", Integer.class, rec);
        assertThat(estoque).isEqualTo(5);
    }
}
