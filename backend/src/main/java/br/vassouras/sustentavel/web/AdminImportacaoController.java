package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.config.JacksonConfig;
import br.vassouras.sustentavel.dominio.Importacao;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.ImportacaoService;
import com.fasterxml.jackson.core.type.TypeReference;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/importacoes")
@Tag(name = "Admin - Importação de planilhas")
@PreAuthorize(Permissoes.IMPORTACAO)
public class AdminImportacaoController {
    private final ImportacaoService servico;

    public AdminImportacaoController(ImportacaoService servico) {
        this.servico = servico;
    }

    @GetMapping("/templates")
    public List<TemplateDto> templates() {
        return servico.templates();
    }

    @GetMapping("/templates/{tipo}")
    public ResponseEntity<byte[]> baixarTemplate(@PathVariable String tipo, @RequestParam(defaultValue = "xlsx") String formato) {
        boolean csv = formato.equalsIgnoreCase("csv");
        byte[] dados = csv ? servico.templateCsv(tipo) : servico.templateXlsx(tipo);
        String nome = "template-" + tipo.toLowerCase(Locale.ROOT).replace('_', '-') + (csv ? ".csv" : ".xlsx");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(csv ? "text/csv; charset=UTF-8" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nome).build().toString())
                .body(dados);
    }

    @PostMapping(value = "/analise", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Etapa 1: envia o arquivo, mapeia colunas, valida e grava em staging (pré-visualização)")
    public AnaliseImportacao analisar(@RequestParam String tipo, @RequestParam(defaultValue = "UPSERT") Importacao.Modo modo,
                                      @RequestParam("arquivo") MultipartFile arquivo, @RequestParam(required = false) String mapeamento) throws IOException {
        Map<String, String> map = null;
        if (mapeamento != null && !mapeamento.isBlank()) {
            try {
                map = JacksonConfig.simples().readValue(mapeamento, new TypeReference<Map<String, String>>() {});
            } catch (Exception e) {
                throw new NegocioException("Mapeamento de colunas inválido.");
            }
        }
        return servico.analisar(tipo, modo, arquivo.getOriginalFilename(), arquivo.getBytes(), map, UsuarioAutenticado.id());
    }

    @PostMapping("/{id}/confirmar")
    @Operation(summary = "Etapa 2: grava os registros novos/atualizados (transação única, UPSERT)")
    public ImportacaoDto confirmar(@PathVariable Long id) {
        return servico.confirmar(id);
    }

    @PostMapping("/{id}/cancelar")
    public ImportacaoDto cancelar(@PathVariable Long id) {
        return servico.cancelar(id);
    }

    @GetMapping
    public Pagina<ImportacaoDto> historico(@RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return servico.historico(pagina, tamanho);
    }

    @GetMapping("/{id}")
    public AnaliseImportacao detalhe(@PathVariable Long id) {
        return servico.detalhe(id);
    }

    @GetMapping("/{id}/erros")
    public ResponseEntity<byte[]> erros(@PathVariable Long id) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("erros-importacao-" + id + ".csv").build().toString())
                .body(servico.relatorioErros(id));
    }
}
