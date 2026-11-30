package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.PontoEntrega;
import br.vassouras.sustentavel.dto.AdminDtos.AuditoriaDto;
import br.vassouras.sustentavel.dto.CatalogoDtos.*;
import br.vassouras.sustentavel.dto.EntregaDtos.EntregaAdminDto;
import br.vassouras.sustentavel.repositorio.AuditoriaRepository;
import br.vassouras.sustentavel.repositorio.EntregaRepository;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.servico.CatalogoService;
import br.vassouras.sustentavel.servico.QrCodeService;
import br.vassouras.sustentavel.comum.Especificacoes;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin - Cadastros ambientais", description = "Bairros, materiais e pontos de entrega")
public class AdminCadastrosController {
    private final CatalogoService catalogo;
    private final QrCodeService qr;
    private final EntregaRepository entregas;
    private final AuditoriaRepository auditoria;

    public AdminCadastrosController(CatalogoService catalogo, QrCodeService qr, EntregaRepository entregas, AuditoriaRepository auditoria) {
        this.catalogo = catalogo;
        this.qr = qr;
        this.entregas = entregas;
        this.auditoria = auditoria;
    }

    // ---------------- Bairros ----------------
    @GetMapping("/bairros")
    @PreAuthorize(Permissoes.FUNCIONARIO)
    public Pagina<BairroDto> bairros(@RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return catalogo.listarBairros(texto, pagina, tamanho);
    }

    @PostMapping("/bairros")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public BairroDto criarBairro(@Valid @RequestBody BairroRequest r) {
        return catalogo.salvarBairro(null, r);
    }

    @PutMapping("/bairros/{id}")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public BairroDto editarBairro(@PathVariable Long id, @Valid @RequestBody BairroRequest r) {
        return catalogo.salvarBairro(id, r);
    }

    // ---------------- Materiais ----------------
    @GetMapping("/materiais")
    @PreAuthorize(Permissoes.FUNCIONARIO)
    public Pagina<MaterialDto> materiais(@RequestParam(required = false) String texto, @RequestParam(required = false) String categoria,
                                         @RequestParam(required = false) Boolean ativo, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return catalogo.listarMateriais(texto, categoria, ativo, pagina, tamanho);
    }

    @PostMapping("/materiais")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public MaterialDto criarMaterial(@Valid @RequestBody MaterialRequest r) {
        return catalogo.salvarMaterial(null, r);
    }

    @PutMapping("/materiais/{id}")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public MaterialDto editarMaterial(@PathVariable Long id, @Valid @RequestBody MaterialRequest r) {
        return catalogo.salvarMaterial(id, r);
    }

    @PatchMapping("/materiais/{id}/status")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public void statusMaterial(@PathVariable Long id, @RequestParam boolean ativo) {
        catalogo.alterarStatusMaterial(id, ativo);
    }

    // ---------------- Pontos ----------------
    @GetMapping("/pontos")
    @PreAuthorize(Permissoes.FUNCIONARIO)
    public Pagina<PontoAdminDto> pontos(@RequestParam(required = false) String texto, @RequestParam(required = false) Long bairroId,
                                        @RequestParam(required = false) PontoEntrega.Status status, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return catalogo.listarPontos(texto, bairroId, status, pagina, tamanho);
    }

    @GetMapping("/pontos/{id}")
    @PreAuthorize(Permissoes.FUNCIONARIO)
    public PontoAdminDto ponto(@PathVariable Long id) {
        return catalogo.pontoAdmin(id);
    }

    @PostMapping("/pontos")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public PontoAdminDto criarPonto(@Valid @RequestBody PontoRequest r) {
        return catalogo.salvarPonto(null, r);
    }

    @PutMapping("/pontos/{id}")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public PontoAdminDto editarPonto(@PathVariable Long id, @Valid @RequestBody PontoRequest r) {
        return catalogo.salvarPonto(id, r);
    }

    @PatchMapping("/pontos/{id}/status")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public void statusPonto(@PathVariable Long id, @RequestParam PontoEntrega.Status status) {
        catalogo.alterarStatusPonto(id, status);
    }

    @GetMapping(value = "/pontos/{id}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public ResponseEntity<byte[]> qrcode(@PathVariable Long id, @RequestParam(defaultValue = "600") int tamanho) {
        PontoEntrega p = catalogo.entidadePonto(id);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=qrcode-" + p.getCodigo() + ".png")
                .body(qr.png(p, Math.max(200, Math.min(tamanho, 2000))));
    }

    @GetMapping("/pontos/{id}/qrcode/conteudo")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public Map<String, String> qrConteudo(@PathVariable Long id) {
        return Map.of("conteudo", qr.conteudo(catalogo.entidadePonto(id)));
    }

    @PostMapping("/pontos/{id}/qrcode/regenerar")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public void regenerarQr(@PathVariable Long id) {
        catalogo.regenerarQr(id);
    }

    @GetMapping("/pontos/{id}/entregas")
    @PreAuthorize(Permissoes.VALIDACAO)
    public Pagina<EntregaAdminDto> entregasDoPonto(@PathVariable Long id, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return Pagina.de(entregas.findByPontoIdOrderByCriadoEmDesc(id, PageRequest.of(pagina, Math.min(tamanho, 100))), EntregaAdminDto::de);
    }

    @GetMapping("/pontos/{id}/historico")
    @PreAuthorize(Permissoes.CADASTROS_AMBIENTAIS)
    public Pagina<AuditoriaDto> historicoPonto(@PathVariable Long id, @RequestParam(defaultValue = "0") int pagina) {
        var spec = Especificacoes.<br.vassouras.sustentavel.dominio.Auditoria>igual("entidade", "pontos_entrega").and(Especificacoes.igual("entidadeId", String.valueOf(id)));
        return Pagina.de(auditoria.findAll(spec, PageRequest.of(pagina, 20, Sort.by(Sort.Direction.DESC, "criadoEm"))), AuditoriaDto::de);
    }
}
