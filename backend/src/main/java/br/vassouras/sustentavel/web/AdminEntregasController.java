package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Entrega;
import br.vassouras.sustentavel.dto.EntregaDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.EntregaService;
import br.vassouras.sustentavel.servico.PontuacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/entregas")
@Tag(name = "Admin - Entregas e validações")
@PreAuthorize(Permissoes.VALIDACAO)
public class AdminEntregasController {
    private final EntregaService entregas;

    public AdminEntregasController(EntregaService entregas) {
        this.entregas = entregas;
    }

    @GetMapping
    public Pagina<EntregaAdminDto> listar(@RequestParam(required = false) Entrega.Status status, @RequestParam(required = false) Boolean suspeita,
                                          @RequestParam(required = false) Long pontoId, @RequestParam(required = false) Long bairroId,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                                          @RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return entregas.listar(status, suspeita, pontoId, bairroId,
                inicio == null ? null : inicio.atStartOfDay(PontuacaoService.FUSO).toInstant(),
                fim == null ? null : fim.plusDays(1).atStartOfDay(PontuacaoService.FUSO).toInstant(), texto, pagina, tamanho);
    }

    @GetMapping("/{id}")
    public EntregaDetalheDto detalhe(@PathVariable Long id) {
        return entregas.detalhe(id);
    }

    @PostMapping("/{id}/validacao")
    @Operation(summary = "Aprovar, recusar ou enviar para revisão. Pontos só são creditados na aprovação, uma única vez.")
    public EntregaDetalheDto validar(@PathVariable Long id, @Valid @RequestBody ValidarRequest req) {
        return entregas.validar(id, UsuarioAutenticado.id(), req);
    }

    @PostMapping("/{id}/pesagens")
    public PesagemDto pesagem(@PathVariable Long id, @Valid @RequestBody PesagemRequest req) {
        return entregas.registrarPesagem(id, UsuarioAutenticado.id(), req);
    }

    @PostMapping("/{id}/estorno")
    @Operation(summary = "Estorna os pontos de uma entrega aprovada com lançamentos compensatórios")
    public EntregaDetalheDto estornar(@PathVariable Long id, @Valid @RequestBody JustificativaRequest req) {
        return entregas.estornar(id, UsuarioAutenticado.id(), req.justificativa());
    }
}
