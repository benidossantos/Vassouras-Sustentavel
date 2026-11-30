package br.vassouras.sustentavel.web;

import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.comum.Requisicao;
import br.vassouras.sustentavel.dto.AuthDtos.AlterarSenhaRequest;
import br.vassouras.sustentavel.dto.AuthDtos.Mensagem;
import br.vassouras.sustentavel.dto.CidadaoDtos.*;
import br.vassouras.sustentavel.dto.ConteudoDtos.ParticipacaoDto;
import br.vassouras.sustentavel.dto.EntregaDtos.*;
import br.vassouras.sustentavel.dto.PontuacaoDtos.*;
import br.vassouras.sustentavel.dto.SolicitacaoDtos.*;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import br.vassouras.sustentavel.servico.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** Área do usuário autenticado (perfil, extrato, entregas, resgates, solicitações, notificações). */
@RestController
@RequestMapping("/api/me")
@Tag(name = "Minha conta")
public class CidadaoController {
    private final UsuarioService usuarios;
    private final AuthService auth;
    private final EntregaService entregas;
    private final RecompensaService recompensas;
    private final ConteudoService conteudo;
    private final SolicitacaoService solicitacoes;
    private final NotificacaoService notificacoes;

    public CidadaoController(UsuarioService usuarios, AuthService auth, EntregaService entregas, RecompensaService recompensas,
                             ConteudoService conteudo, SolicitacaoService solicitacoes, NotificacaoService notificacoes) {
        this.usuarios = usuarios;
        this.auth = auth;
        this.entregas = entregas;
        this.recompensas = recompensas;
        this.conteudo = conteudo;
        this.solicitacoes = solicitacoes;
        this.notificacoes = notificacoes;
    }

    @GetMapping
    public MeusDadosDto meusDados() {
        return usuarios.meusDados(UsuarioAutenticado.id());
    }

    @PutMapping
    public MeusDadosDto atualizar(@Valid @RequestBody AtualizarDadosRequest req) {
        return usuarios.atualizarDados(UsuarioAutenticado.id(), req);
    }

    @PostMapping("/senha")
    public Mensagem alterarSenha(@Valid @RequestBody AlterarSenhaRequest req) {
        auth.alterarSenha(UsuarioAutenticado.id(), req.senhaAtual(), req.novaSenha());
        return new Mensagem("Senha alterada.");
    }

    @GetMapping("/resumo")
    public ResumoCidadao resumo() {
        return usuarios.resumo(UsuarioAutenticado.id());
    }

    // ---------------- Pontos ----------------
    @GetMapping("/extrato")
    public Pagina<MovimentacaoDto> extrato(@RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return recompensas.extrato(UsuarioAutenticado.id(), pagina, tamanho);
    }

    // ---------------- Entregas ----------------
    @PostMapping("/entregas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CIDADAO')")
    public EntregaDto registrarEntrega(@Valid @RequestBody RegistrarEntregaRequest req) {
        return entregas.registrar(UsuarioAutenticado.id(), req, Requisicao.ip(), Requisicao.userAgent());
    }

    @GetMapping("/entregas")
    public Pagina<EntregaDto> minhasEntregas(@RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return entregas.minhas(UsuarioAutenticado.id(), pagina, tamanho);
    }

    // ---------------- Recompensas ----------------
    @PostMapping("/resgates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CIDADAO')")
    public ResgateDto resgatar(@RequestParam Long recompensaId) {
        return recompensas.resgatar(UsuarioAutenticado.id(), recompensaId);
    }

    @GetMapping("/resgates")
    public List<ResgateDto> meusResgates() {
        return recompensas.meusResgates(UsuarioAutenticado.id());
    }

    @PostMapping("/resgates/{id}/cancelar")
    @PreAuthorize("hasRole('CIDADAO')")
    public ResgateDto cancelarResgate(@PathVariable Long id) {
        return recompensas.cancelarResgate(id, "Cancelado pelo cidadão", UsuarioAutenticado.id(), true);
    }

    // ---------------- Campanhas ----------------
    @PostMapping("/campanhas/{id}/inscricao")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CIDADAO')")
    public ParticipacaoDto inscrever(@PathVariable Long id) {
        return conteudo.inscrever(UsuarioAutenticado.id(), id);
    }

    @GetMapping("/campanhas")
    public List<ParticipacaoDto> minhasCampanhas() {
        return conteudo.minhasParticipacoes(UsuarioAutenticado.id());
    }

    @PostMapping("/campanhas/participacoes/{id}/cancelar")
    public ParticipacaoDto cancelarParticipacao(@PathVariable Long id) {
        return conteudo.cancelarParticipacao(id, UsuarioAutenticado.id(), true);
    }

    // ---------------- Solicitações ----------------
    @PostMapping("/solicitacoes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CIDADAO')")
    public SolicitacaoDto criarSolicitacao(@Valid @RequestBody SolicitacaoRequest req) {
        return solicitacoes.criar(UsuarioAutenticado.id(), req);
    }

    @PostMapping(value = "/solicitacoes/{id}/anexos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AnexoDto anexar(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo) {
        return solicitacoes.anexar(UsuarioAutenticado.id(), id, arquivo);
    }

    @GetMapping("/solicitacoes")
    public List<SolicitacaoDto> minhasSolicitacoes() {
        return solicitacoes.minhas(UsuarioAutenticado.id());
    }

    @GetMapping("/solicitacoes/{id}")
    public SolicitacaoDto minhaSolicitacao(@PathVariable Long id) {
        return solicitacoes.minha(UsuarioAutenticado.id(), id);
    }

    // ---------------- Notificações ----------------
    @GetMapping("/notificacoes")
    public Pagina<NotificacaoDto> notificacoes(@RequestParam(defaultValue = "0") int pagina, @RequestParam(defaultValue = "20") int tamanho) {
        return notificacoes.listar(UsuarioAutenticado.id(), pagina, tamanho);
    }

    @PostMapping("/notificacoes/{id}/lida")
    public Mensagem marcarLida(@PathVariable Long id) {
        notificacoes.marcarLida(UsuarioAutenticado.id(), id);
        return new Mensagem("ok");
    }

    @PostMapping("/notificacoes/lidas")
    public Mensagem marcarTodas() {
        notificacoes.marcarTodas(UsuarioAutenticado.id());
        return new Mensagem("ok");
    }
}
