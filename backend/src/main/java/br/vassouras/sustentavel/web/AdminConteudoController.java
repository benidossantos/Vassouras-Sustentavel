package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dto.ConteudoDtos.*;
import br.vassouras.sustentavel.seguranca.Permissoes;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.ConteudoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/conteudo")
@Tag(name = "Admin - Notícias e campanhas")
public class AdminConteudoController {
    private final ConteudoService conteudo;

    public AdminConteudoController(ConteudoService conteudo) {
        this.conteudo = conteudo;
    }

    @GetMapping("/noticias") @PreAuthorize(Permissoes.CONTEUDO)
    public Pagina<NoticiaDto> noticias(@RequestParam(required = false) String texto, @RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return conteudo.noticiasAdmin(texto, pagina, tamanho);
    }

    @PostMapping("/noticias") @PreAuthorize(Permissoes.CONTEUDO)
    public NoticiaDto criarNoticia(@Valid @RequestBody NoticiaRequest r) { return conteudo.salvarNoticia(null, r, UsuarioAutenticado.id()); }

    @PutMapping("/noticias/{id}") @PreAuthorize(Permissoes.CONTEUDO)
    public NoticiaDto editarNoticia(@PathVariable Long id, @Valid @RequestBody NoticiaRequest r) { return conteudo.salvarNoticia(id, r, UsuarioAutenticado.id()); }

    @GetMapping("/campanhas") @PreAuthorize(Permissoes.CAMPANHAS)
    public List<CampanhaDto> campanhas() { return conteudo.campanhasAdmin(); }

    @PostMapping("/campanhas") @PreAuthorize(Permissoes.CONTEUDO)
    public CampanhaDto criarCampanha(@Valid @RequestBody CampanhaRequest r) { return conteudo.salvarCampanha(null, r, UsuarioAutenticado.id()); }

    @PutMapping("/campanhas/{id}") @PreAuthorize(Permissoes.CONTEUDO)
    public CampanhaDto editarCampanha(@PathVariable Long id, @Valid @RequestBody CampanhaRequest r) { return conteudo.salvarCampanha(id, r, UsuarioAutenticado.id()); }

    @GetMapping("/campanhas/{id}/participacoes") @PreAuthorize(Permissoes.CAMPANHAS)
    public List<ParticipacaoDto> participacoes(@PathVariable Long id) { return conteudo.participacoes(id); }

    @PostMapping("/participacoes/{id}/confirmar") @PreAuthorize(Permissoes.CAMPANHAS)
    public ParticipacaoDto confirmar(@PathVariable Long id) { return conteudo.confirmarParticipacao(id, UsuarioAutenticado.id()); }

    @PostMapping("/participacoes/{id}/cancelar") @PreAuthorize(Permissoes.CAMPANHAS)
    public ParticipacaoDto cancelar(@PathVariable Long id) { return conteudo.cancelarParticipacao(id, UsuarioAutenticado.id(), false); }
}
