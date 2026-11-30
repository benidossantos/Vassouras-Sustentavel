package br.vassouras.sustentavel.integracao;

import br.vassouras.sustentavel.dominio.Perfil;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ImportacaoExportacaoIT extends IntegracaoBase {

    private JsonNode analisar(String token, String tipo, String modo, String nome, String conteudo) throws Exception {
        var r = mvc.perform(multipart("/api/admin/importacoes/analise").file(new MockMultipartFile("arquivo", nome, "text/csv", conteudo.getBytes(StandardCharsets.UTF_8)))
                .param("tipo", tipo).param("modo", modo).header("Authorization", token));
        return corpo(r.andExpect(status().isOk()));
    }

    @Test
    void importacaoComStagingDuplicidadesUpsertEProtecaoContraReprocessamento() throws Exception {
        String gestor = token(criarFuncionario(Perfil.GESTOR_AMBIENTAL));
        String a = "IMP" + unico().toUpperCase();
        String csv = "codigo_bairro;nome;zona;latitude;longitude\n"
                + "EXEMPLO-CENTRO;Centro;URBANA;-22.4;-43.6\n"
                + a + "-1;Bairro Um;URBANA;-22.40;-43.66\n"
                + a + "-2;Bairro Dois;RURAL;;\n"
                + a + "-3;Bairro Três;LUNAR;;\n"
                + a + "-4;Duplicado;URBANA;;\n"
                + a + "-4;Duplicado de novo;URBANA;;\n";
        JsonNode an = analisar(gestor, "BAIRROS", "UPSERT", "bairros.csv", csv);
        JsonNode imp = an.get("importacao");
        assertThat(imp.get("totalLinhas").asInt()).isEqualTo(6);
        assertThat(imp.get("inseridos").asInt()).isEqualTo(2);
        assertThat(imp.get("rejeitados").asInt()).isEqualTo(1);
        assertThat(imp.get("conflitos").asInt()).isEqualTo(2);
        assertThat(imp.get("ignorados").asInt()).isEqualTo(1); // linha EXEMPLO
        // Nada é gravado antes da confirmação (staging)
        assertThat(bairros.existsByCodigo(a + "-1")).isFalse();
        long id = imp.get("id").asLong();
        postJson("/api/admin/importacoes/" + id + "/confirmar", gestor, "").andExpect(status().isOk()).andExpect(jsonPath("$.inseridos").value(2)).andExpect(jsonPath("$.status").value("IMPORTADA"));
        assertThat(bairros.existsByCodigo(a + "-1")).isTrue();
        assertThat(bairros.existsByCodigo(a + "-4")).isFalse();
        postJson("/api/admin/importacoes/" + id + "/confirmar", gestor, "").andExpect(status().isConflict());

        // Mesmo arquivo de novo: bloqueado pelo hash
        mvc.perform(multipart("/api/admin/importacoes/analise").file(new MockMultipartFile("arquivo", "bairros.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .param("tipo", "BAIRROS").param("modo", "UPSERT").header("Authorization", gestor)).andExpect(status().isConflict());

        // Atualização (UPSERT) x somente novos; registros ausentes não são excluídos
        String csv2 = "codigo_bairro;nome\n" + a + "-1;Bairro Um Renomeado\n";
        JsonNode so = analisar(gestor, "BAIRROS", "SOMENTE_NOVOS", "b2.csv", csv2);
        assertThat(so.get("importacao").get("ignorados").asInt()).isEqualTo(1);
        postJson("/api/admin/importacoes/" + so.get("importacao").get("id").asLong() + "/cancelar", gestor, "").andExpect(status().isOk());
        JsonNode up = analisar(gestor, "BAIRROS", "UPSERT", "b2.csv", csv2);
        assertThat(up.get("importacao").get("atualizados").asInt()).isEqualTo(1);
        postJson("/api/admin/importacoes/" + up.get("importacao").get("id").asLong() + "/confirmar", gestor, "").andExpect(jsonPath("$.atualizados").value(1));
        assertThat(bairros.findByCodigo(a + "-1").orElseThrow().getNome()).isEqualTo("Bairro Um Renomeado");
        assertThat(bairros.existsByCodigo(a + "-2")).isTrue();

        // Relacionamentos pelo código de negócio: pontos e materiais aceitos
        String pevs = "codigo_pev;nome;endereco;codigo_bairro;latitude;longitude\n" + a + "-PEV;PEV Importado;Rua A;" + a + "-1;-22.40;-43.66\n" + a + "-PEV2;PEV Órfão;Rua B;NAO-EXISTE;-22.4;-43.6\n";
        JsonNode ap = analisar(gestor, "PONTOS_ENTREGA", "UPSERT", "pevs.csv", pevs);
        assertThat(ap.get("importacao").get("rejeitados").asInt()).isEqualTo(1);
        postJson("/api/admin/importacoes/" + ap.get("importacao").get("id").asLong() + "/confirmar", gestor, "").andExpect(status().isOk());
        String pm = "codigo_pev;codigo_material\n" + a + "-PEV;PAPEL\n" + a + "-PEV;VIDRO\n" + a + "-PEV;INEXISTENTE\n";
        JsonNode apm = analisar(gestor, "PONTO_MATERIAIS", "UPSERT", "pm.csv", pm);
        postJson("/api/admin/importacoes/" + apm.get("importacao").get("id").asLong() + "/confirmar", gestor, "").andExpect(jsonPath("$.inseridos").value(2));
        Integer vinculos = jdbc.queryForObject("select count(*) from ponto_materiais pm join pontos_entrega p on p.id = pm.ponto_id where p.codigo = ?", Integer.class, a + "-PEV");
        assertThat(vinculos).isEqualTo(2);

        // Relatório de erros e histórico
        get("/api/admin/importacoes/" + apm.get("importacao").get("id").asLong() + "/erros", gestor).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("INEXISTENTE")));
        get("/api/admin/importacoes", gestor).andExpect(jsonPath("$.totalElementos").value(org.hamcrest.Matchers.greaterThanOrEqualTo(4)));
    }

    @Test
    void templatesDisponiveisEmCsvEXlsx() throws Exception {
        String gestor = token(criarFuncionario(Perfil.GESTOR_AMBIENTAL));
        get("/api/admin/importacoes/templates", gestor).andExpect(jsonPath("$.length()").value(9));
        get("/api/admin/importacoes/templates/PONTO_MATERIAIS?formato=csv", gestor).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("codigo_pev;codigo_material")));
        byte[] xlsx = get("/api/admin/importacoes/templates/PONTOS_ENTREGA?formato=xlsx", gestor).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsx).startsWith(new byte[]{'P', 'K'});
    }

    @Test
    void exportacaoRespeitaPermissoesENaoExpoeCpf() throws Exception {
        String admin = token(criarFuncionario(Perfil.ADMIN));
        String operador = token(criarFuncionario(Perfil.OPERADOR_COLETA));
        criarCidadao();
        for (String f : new String[]{"CSV", "XLSX", "PDF"}) {
            get("/api/admin/relatorios/volume-material/exportar?formato=" + f, operador).andExpect(status().isOk());
        }
        String csv = get("/api/admin/relatorios/cidadaos/exportar?formato=CSV", admin).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).doesNotContainIgnoringCase("cpf_cifrado").contains("E-mail");
        get("/api/admin/relatorios/cidadaos/exportar?formato=CSV", operador).andExpect(status().isForbidden());
        get("/api/admin/dashboard", operador).andExpect(status().isOk()).andExpect(jsonPath("$.cidadaosCadastrados").isNumber());
    }
}
