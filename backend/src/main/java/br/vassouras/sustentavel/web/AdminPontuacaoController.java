package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Resgate;
import br.vassouras.sustentavel.dto.EntregaDtos.JustificativaRequest;
import br.vassouras.sustentavel.dto.PontuacaoDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.RecompensaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pontuacao")
@Tag(name = "Admin - Pontos e recompensas")
public class AdminPontuacaoController {
    private final RecompensaService servico;

    public AdminPontuacaoController(RecompensaService servico) {
        this.servico = servico;
    }

    @GetMapping("/regras") @PreAuthorize(Permissoes.FUNCIONARIO)
    public List<RegraDto> regras() { return servico.regras(); }

    @PostMapping("/regras") @PreAuthorize(Permissoes.PONTUACAO)
    public RegraDto criarRegra(@Valid @RequestBody RegraRequest r) { return servico.salvarRegra(null, r); }

    @PutMapping("/regras/{id}") @PreAuthorize(Permissoes.PONTUACAO)
    public RegraDto editarRegra(@PathVariable Long id, @Valid @RequestBody RegraRequest r) { return servico.salvarRegra(id, r); }

    @PostMapping("/atividades") @PreAuthorize(Permissoes.PONTUACAO)
    public MovimentacaoDto creditarAtividade(@Valid @RequestBody CreditoAtividadeRequest r) { return servico.creditarAtividade(r, UsuarioAutenticado.id()); }

    @PostMapping("/estornos") @PreAuthorize(Permissoes.PONTUACAO)
    public MovimentacaoDto estornar(@Valid @RequestBody AjusteRequest r) { return servico.estornarLancamento(r, UsuarioAutenticado.id()); }

    @GetMapping("/extrato/{usuarioId}") @PreAuthorize(Permissoes.RESGATES)
    public Pagina<MovimentacaoDto> extrato(@PathVariable Long usuarioId, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "50") int tamanho) {
        return servico.extrato(usuarioId, pagina, tamanho);
    }

    @GetMapping("/parceiros") @PreAuthorize(Permissoes.FUNCIONARIO)
    public List<ParceiroDto> parceiros() { return servico.parceiros(); }

    @PostMapping("/parceiros") @PreAuthorize(Permissoes.PONTUACAO)
    public ParceiroDto criarParceiro(@Valid @RequestBody ParceiroRequest r) { return servico.salvarParceiro(null, r); }

    @PutMapping("/parceiros/{id}") @PreAuthorize(Permissoes.PONTUACAO)
    public ParceiroDto editarParceiro(@PathVariable Long id, @Valid @RequestBody ParceiroRequest r) { return servico.salvarParceiro(id, r); }

    @GetMapping("/recompensas") @PreAuthorize(Permissoes.FUNCIONARIO)
    public List<RecompensaDto> recompensas() { return servico.recompensas(false); }

    @PostMapping("/recompensas") @PreAuthorize(Permissoes.PONTUACAO)
    public RecompensaDto criarRecompensa(@Valid @RequestBody RecompensaRequest r) { return servico.salvarRecompensa(null, r); }

    @PutMapping("/recompensas/{id}") @PreAuthorize(Permissoes.PONTUACAO)
    public RecompensaDto editarRecompensa(@PathVariable Long id, @Valid @RequestBody RecompensaRequest r) { return servico.salvarRecompensa(id, r); }

    @GetMapping("/resgates") @PreAuthorize(Permissoes.RESGATES)
    public Pagina<ResgateDto> resgates(@RequestParam(required = false) Resgate.Status status, @RequestParam(required = false) String texto,
                                       @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return servico.listarResgates(status, texto, pagina, tamanho);
    }

    @PostMapping("/resgates/{id}/aprovar") @PreAuthorize(Permissoes.RESGATES)
    public ResgateDto aprovar(@PathVariable Long id) { return servico.avancarResgate(id, Resgate.Status.APROVADO, UsuarioAutenticado.id()); }

    @PostMapping("/resgates/{id}/entregar") @PreAuthorize(Permissoes.RESGATES)
    public ResgateDto entregar(@PathVariable Long id) { return servico.avancarResgate(id, Resgate.Status.ENTREGUE, UsuarioAutenticado.id()); }

    @PostMapping("/resgates/{id}/cancelar") @PreAuthorize(Permissoes.RESGATES)
    public ResgateDto cancelar(@PathVariable Long id, @Valid @RequestBody JustificativaRequest r) {
        return servico.cancelarResgate(id, r.justificativa(), UsuarioAutenticado.id(), false);
    }
}
