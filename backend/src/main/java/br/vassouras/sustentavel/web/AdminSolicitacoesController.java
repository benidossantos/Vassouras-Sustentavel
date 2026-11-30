package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Solicitacao;
import br.vassouras.sustentavel.dto.SolicitacaoDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.SolicitacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/solicitacoes")
@Tag(name = "Admin - Solicitações")
@PreAuthorize(Permissoes.SOLICITACOES)
public class AdminSolicitacoesController {
    private final SolicitacaoService servico;

    public AdminSolicitacoesController(SolicitacaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public Pagina<SolicitacaoDto> listar(@RequestParam(required = false) Solicitacao.Status status, @RequestParam(required = false) Solicitacao.Tipo tipo,
                                         @RequestParam(required = false) Long bairroId, @RequestParam(required = false) Long responsavelId,
                                         @RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return servico.listar(status, tipo, bairroId, responsavelId, texto, pagina, tamanho);
    }

    @GetMapping("/{id}")
    public SolicitacaoDto detalhe(@PathVariable Long id) {
        return servico.detalheAdmin(id);
    }

    @PatchMapping("/{id}")
    public SolicitacaoDto atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarSolicitacaoRequest r) {
        return servico.atualizar(id, r, UsuarioAutenticado.id());
    }
}
