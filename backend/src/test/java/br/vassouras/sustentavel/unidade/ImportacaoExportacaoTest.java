package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.importacao.Campo;
import br.vassouras.sustentavel.importacao.LeitorPlanilha;
import br.vassouras.sustentavel.importacao.Templates;
import br.vassouras.sustentavel.servico.ArquivoService;
import br.vassouras.sustentavel.servico.ExportacaoService;
import br.vassouras.sustentavel.servico.ImportacaoService;
import br.vassouras.sustentavel.servico.RelatorioService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class ImportacaoExportacaoTest {

    @Test
    void todosOsTemplatesPossuemChaveDeNegocioENaoPedemIdsInternos() {
        assertThat(Templates.TODOS.keySet()).contains("BAIRROS", "MATERIAIS", "PONTOS_ENTREGA", "PONTO_MATERIAIS", "ROTAS", "PROGRAMACOES", "VEICULOS", "EQUIPES", "REGISTROS_COLETA");
        Templates.TODOS.values().forEach(t -> {
            assertThat(t.chave()).isNotEmpty();
            t.chave().forEach(k -> assertThat(t.campo(k)).as(t.tipo() + "." + k).isNotNull());
            assertThat(t.campos()).noneMatch(c -> c.nome().equals("id") || c.nome().endsWith("_id"));
            assertThat(t.sqlUpsert()).contains("on conflict").contains("{CONFLITO}");
        });
        assertThat(Templates.TODOS.get("PONTO_MATERIAIS").chave()).containsExactly("codigo_pev", "codigo_material");
    }

    @Test
    void leituraCsvDetectaSeparadorPontoEVirgula() {
        String csv = "﻿codigo_bairro;nome;zona\nB1;Centro;URBANA\nB2;\"Madruga; Alto\";RURAL\n\n";
        var p = LeitorPlanilha.ler("bairros.csv", csv.getBytes(StandardCharsets.UTF_8));
        assertThat(p.colunas()).containsExactly("codigo_bairro", "nome", "zona");
        assertThat(p.linhas()).hasSize(2);
        assertThat(p.linhas().get(1).get("nome")).isEqualTo("Madruga; Alto");
    }

    @Test
    void leituraCsvComVirgula() {
        var p = LeitorPlanilha.ler("x.csv", "codigo_material,nome\nM1,Papel\n".getBytes(StandardCharsets.UTF_8));
        assertThat(p.linhas().get(0)).containsEntry("nome", "Papel");
    }

    @Test
    void formatoNaoSuportado() {
        assertThatThrownBy(() -> LeitorPlanilha.ler("planilha.pdf", new byte[]{1})).hasMessageContaining("Formato");
    }

    @Test
    void mapeamentoAutomaticoIgnoraAcentosECaixa() {
        var t = ImportacaoService.template("BAIRROS");
        Map<String, String> m = ImportacaoService.mapearAutomatico(t, List.of("Código Bairro", "NOME", "Zona"));
        assertThat(m).containsEntry("codigo_bairro", "Código Bairro").containsEntry("nome", "NOME").containsEntry("zona", "Zona");
    }

    @Test
    void validacaoDeCamposERelacionamentos() {
        var t = ImportacaoService.template("PONTOS_ENTREGA");
        Map<String, Set<String>> refs = Map.of("bairros", Set.of("CENTRO"));
        List<String> erros = new ArrayList<>();
        ImportacaoService.validarCampo(t.campo("codigo_bairro"), "INEXISTENTE", refs, erros);
        ImportacaoService.validarCampo(t.campo("latitude"), "abc", refs, erros);
        ImportacaoService.validarCampo(t.campo("raio_metros"), "9000", refs, erros);
        ImportacaoService.validarCampo(t.campo("status"), "QUEBRADO", refs, erros);
        ImportacaoService.validarCampo(t.campo("nome"), "", refs, erros);
        assertThat(erros).hasSize(5);
        assertThat(erros).anyMatch(e -> e.contains("não encontrado")).anyMatch(e -> e.contains("obrigatório"));
        List<String> ok = new ArrayList<>();
        ImportacaoService.validarCampo(t.campo("codigo_bairro"), "CENTRO", refs, ok);
        ImportacaoService.validarCampo(t.campo("latitude"), "-22,4039", refs, ok);
        assertThat(ok).isEmpty();
    }

    @Test
    void diaDaSemanaPorNumeroOuSigla() {
        assertThat(ImportacaoService.diaSemana("1")).isEqualTo(1);
        assertThat(ImportacaoService.diaSemana("SÁB")).isEqualTo(6);
        assertThat(ImportacaoService.diaSemana("domingo")).isEqualTo(7);
        assertThat(ImportacaoService.diaSemana("8")).isNull();
        assertThat(ImportacaoService.data("15/01/2026").toString()).isEqualTo("2026-01-15");
    }

    @Test
    void parametrosConvertemTipos() {
        var t = ImportacaoService.template("BAIRROS");
        var ps = ImportacaoService.parametros(t, Map.of("codigo_bairro", "B1", "nome", "Centro", "latitude", "-22,5", "ativo", "NAO", "zona", "", "regiao", "", "longitude", ""));
        assertThat(ps.getValue("latitude")).isEqualTo(new java.math.BigDecimal("-22.5"));
        assertThat(ps.getValue("ativo")).isEqualTo(false);
        assertThat(ps.getValue("zona")).isNull();
    }

    @Test
    void csvExportadoNeutralizaFormulas() {
        ExportacaoService ex = new ExportacaoService();
        assertThat(ExportacaoService.seguro("=CMD()")).isEqualTo("'=CMD()");
        assertThat(ExportacaoService.seguro(-5)).isEqualTo("-5");
        String csv = new String(ex.csv(List.of("a", "b"), List.of(List.of("=1+1", 2))), StandardCharsets.UTF_8);
        assertThat(csv).contains("'=1+1").startsWith("﻿");
    }

    @Test
    void geraXlsxEPdf() {
        ExportacaoService ex = new ExportacaoService();
        var r = new RelatorioService.Relatorio("Teste", List.of("Coluna A", "Coluna B"), List.of(List.of("x", 1), List.of("y", 2.5)), "obs");
        byte[] xlsx = ex.xlsx(r);
        byte[] pdf = ex.pdf(r);
        assertThat(xlsx).startsWith(new byte[]{'P', 'K'});
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void uploadValidaAssinaturaRealDoArquivo() {
        assertThat(ArquivoService.detectarTipo(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isEqualTo("image/jpeg");
        assertThat(ArquivoService.detectarTipo(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0, 0, 0, 0})).isEqualTo("image/png");
        assertThat(ArquivoService.detectarTipo("<script>alert(1)</script>".getBytes())).isNull();
    }

    @Test
    void camposDeListaAceitamVariosCodigos() {
        Campo c = ImportacaoService.template("ROTAS").campo("codigos_bairros");
        List<String> erros = new ArrayList<>();
        ImportacaoService.validarCampo(c, "A; B", Map.of("bairros", Set.of("A", "B")), erros);
        assertThat(erros).isEmpty();
        ImportacaoService.validarCampo(c, "A;Z", Map.of("bairros", Set.of("A")), erros);
        assertThat(erros).singleElement().asString().contains("Z");
    }
}
