package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.dto.AdminDtos.Dashboard;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.servico.DashboardService;
import br.vassouras.sustentavel.servico.ExportacaoService;
import br.vassouras.sustentavel.servico.RelatorioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin - Indicadores, relatórios e exportação")
@PreAuthorize(Permissoes.FUNCIONARIO)
public class AdminRelatoriosController {
    private final DashboardService dashboard;
    private final RelatorioService relatorios;
    private final ExportacaoService exportacao;
    private final br.vassouras.sustentavel.servico.AuditoriaService auditoria;

    public AdminRelatoriosController(DashboardService dashboard, RelatorioService relatorios, ExportacaoService exportacao,
                                     br.vassouras.sustentavel.servico.AuditoriaService auditoria) {
        this.dashboard = dashboard;
        this.relatorios = relatorios;
        this.exportacao = exportacao;
        this.auditoria = auditoria;
    }

    private static DashboardService.Filtro filtro(LocalDate inicio, LocalDate fim, Long bairroId, Long materialId, Long pontoId) {
        return new DashboardService.Filtro(inicio, fim, bairroId, materialId, pontoId);
    }

    @GetMapping("/dashboard")
    public Dashboard dashboard(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                               @RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long materialId, @RequestParam(required = false) Long pontoId) {
        return dashboard.gerar(filtro(inicio, fim, bairroId, materialId, pontoId));
    }

    @GetMapping("/relatorios")
    public List<RelatorioService.Definicao> relatorios() {
        return relatorios.disponiveis();
    }

    @GetMapping("/relatorios/{codigo}")
    public RelatorioService.Relatorio relatorio(@PathVariable String codigo,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                                @RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long materialId, @RequestParam(required = false) Long pontoId) {
        return relatorios.gerar(codigo, filtro(inicio, fim, bairroId, materialId, pontoId));
    }

    @GetMapping("/relatorios/{codigo}/exportar")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<byte[]> exportar(@PathVariable String codigo, @RequestParam ExportacaoService.Formato formato,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                           @RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long materialId, @RequestParam(required = false) Long pontoId) {
        RelatorioService.Relatorio r = relatorios.gerar(codigo, filtro(inicio, fim, bairroId, materialId, pontoId));
        ExportacaoService.Arquivo a = exportacao.exportar(r, formato, "relatorio-" + codigo);
        auditoria.registrar("EXPORTAR", "relatorios", codigo, formato + " linhas=" + r.linhas().size());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(a.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(a.nome()).build().toString())
                .body(a.conteudo());
    }
}
