package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.SolicitacaoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.Year;
import java.util.List;

@Service
public class SolicitacaoService {
    private final SolicitacaoRepository solicitacoes;
    private final SolicitacaoHistoricoRepository historicos;
    private final AnexoRepository anexos;
    private final UsuarioRepository usuarios;
    private final BairroRepository bairros;
    private final PontoEntregaRepository pontos;
    private final ArquivoService arquivos;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;
    private final br.vassouras.sustentavel.seguranca.LimitadorTaxa limitador;

    public SolicitacaoService(SolicitacaoRepository solicitacoes, SolicitacaoHistoricoRepository historicos, AnexoRepository anexos,
                              UsuarioRepository usuarios, BairroRepository bairros, PontoEntregaRepository pontos, ArquivoService arquivos,
                              NotificacaoService notificacoes, AuditoriaService auditoria, br.vassouras.sustentavel.seguranca.LimitadorTaxa limitador) {
        this.solicitacoes = solicitacoes;
        this.historicos = historicos;
        this.anexos = anexos;
        this.usuarios = usuarios;
        this.bairros = bairros;
        this.pontos = pontos;
        this.arquivos = arquivos;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
        this.limitador = limitador;
    }

    private SolicitacaoDto dto(Solicitacao s, boolean admin) {
        List<AnexoDto> as = anexos.findByEntidadeAndEntidadeIdOrderByCriadoEm("SOLICITACAO", s.getId()).stream().map(AnexoDto::de).toList();
        List<HistoricoDto> hs = historicos.findBySolicitacaoIdOrderByCriadoEm(s.getId()).stream()
                .filter(h -> admin || h.isVisivelCidadao()).map(h -> HistoricoDto.de(h, !admin)).toList();
        return SolicitacaoDto.de(s, as, hs, admin);
    }

    private void historico(Solicitacao s, Usuario autor, String anterior, String novo, String mensagem, boolean visivel) {
        SolicitacaoHistorico h = new SolicitacaoHistorico();
        h.setSolicitacao(s);
        h.setAutor(autor);
        h.setStatusAnterior(anterior);
        h.setStatusNovo(novo);
        h.setMensagem(mensagem);
        h.setVisivelCidadao(visivel);
        historicos.save(h);
    }

    @Transactional
    public SolicitacaoDto criar(Long usuarioId, SolicitacaoRequest r) {
        if (!limitador.permitir("solicitacao:" + usuarioId, 10, Duration.ofDays(1))) throw new LimiteExcedidoException("Limite diário de solicitações atingido.");
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        Solicitacao s = new Solicitacao();
        s.setProtocolo(String.format("VS-%d-%06d", Year.now(PontuacaoService.FUSO).getValue(), solicitacoes.proximoProtocolo()));
        s.setUsuario(u);
        s.setTipo(r.tipo());
        s.setTitulo(Textos.limpar(r.titulo(), 200));
        s.setDescricao(Textos.limpar(r.descricao(), 5000));
        s.setBairro(r.bairroId() == null ? null : bairros.findById(r.bairroId()).orElseThrow(() -> new NegocioException("Bairro inválido")));
        s.setPonto(r.pontoId() == null ? null : pontos.findById(r.pontoId()).orElseThrow(() -> new NegocioException("Ponto inválido")));
        if (r.tipo() == Solicitacao.Tipo.PROBLEMA_PONTO && s.getPonto() == null) throw new NegocioException("Informe o ponto de coleta com problema.");
        s.setEndereco(Textos.limpar(r.endereco(), 255));
        s.setLatitude(r.latitude());
        s.setLongitude(r.longitude());
        solicitacoes.save(s);
        historico(s, u, null, Solicitacao.Status.ABERTA.name(), "Solicitação registrada.", true);
        notificacoes.notificar(u, "Solicitação registrada", "Protocolo " + s.getProtocolo() + ": acompanhe o andamento na sua conta.", "/minha-conta/solicitacoes");
        return dto(s, false);
    }

    @Transactional
    public AnexoDto anexar(Long usuarioId, Long solicitacaoId, MultipartFile arquivo) {
        Solicitacao s = solicitacoes.findById(solicitacaoId).filter(x -> x.getUsuario().getId().equals(usuarioId))
                .orElseThrow(() -> new NaoEncontradoException("Solicitação não encontrada"));
        if (s.getStatus() == Solicitacao.Status.RESOLVIDA || s.getStatus() == Solicitacao.Status.INDEFERIDA || s.getStatus() == Solicitacao.Status.CANCELADA) {
            throw new NegocioException("Solicitação finalizada não aceita novos anexos.");
        }
        return AnexoDto.de(arquivos.salvar(arquivo, "SOLICITACAO", s.getId(), s.getUsuario(), false));
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoDto> minhas(Long usuarioId) {
        return solicitacoes.findByUsuarioIdOrderByCriadoEmDesc(usuarioId).stream().map(s -> dto(s, false)).toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoDto minha(Long usuarioId, Long id) {
        return solicitacoes.findById(id).filter(s -> s.getUsuario().getId().equals(usuarioId)).map(s -> dto(s, false))
                .orElseThrow(() -> new NaoEncontradoException("Solicitação não encontrada"));
    }

    /** Verifica se o usuário pode baixar o anexo: dono da solicitação ou funcionário com acesso a solicitações. */
    @Transactional(readOnly = true)
    public Anexo anexoAutorizado(Long anexoId, Long usuarioId, boolean funcionarioAutorizado) {
        Anexo a = arquivos.buscar(anexoId);
        if (a.isPublico() || funcionarioAutorizado) return a;
        if ("SOLICITACAO".equals(a.getEntidade())) {
            boolean dono = solicitacoes.findById(a.getEntidadeId()).map(s -> s.getUsuario().getId().equals(usuarioId)).orElse(false);
            if (dono) return a;
        }
        throw new NaoEncontradoException("Arquivo não encontrado");
    }

    // ---------------- Administração ----------------
    @Transactional(readOnly = true)
    public Pagina<SolicitacaoDto> listar(Solicitacao.Status status, Solicitacao.Tipo tipo, Long bairroId, Long responsavelId, String texto, int pagina, int tamanho) {
        Specification<Solicitacao> spec = Especificacoes.<Solicitacao>igual("status", status).and(Especificacoes.igual("tipo", tipo))
                .and(Especificacoes.igual("bairro.id", bairroId)).and(Especificacoes.igual("responsavel.id", responsavelId))
                .and(Especificacoes.contem(texto, "protocolo", "titulo"));
        return Pagina.de(solicitacoes.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by(Sort.Direction.DESC, "criadoEm"))), s -> dto(s, true));
    }

    @Transactional(readOnly = true)
    public SolicitacaoDto detalheAdmin(Long id) {
        return solicitacoes.findById(id).map(s -> dto(s, true)).orElseThrow(() -> new NaoEncontradoException("Solicitação não encontrada"));
    }

    @Transactional
    public SolicitacaoDto atualizar(Long id, AtualizarSolicitacaoRequest r, Long responsavelId) {
        Solicitacao s = solicitacoes.findById(id).orElseThrow(() -> new NaoEncontradoException("Solicitação não encontrada"));
        Usuario autor = usuarios.findById(responsavelId).orElseThrow();
        String anterior = s.getStatus().name();
        boolean visivel = r.visivelCidadao() == null || r.visivelCidadao();
        if (r.prioridade() != null) s.setPrioridade(r.prioridade());
        if (r.classificacao() != null) s.setClassificacao(Textos.limpar(r.classificacao(), 100));
        if (r.responsavelId() != null) {
            Usuario resp = usuarios.findById(r.responsavelId()).filter(x -> x.getTipo() == Usuario.Tipo.FUNCIONARIO)
                    .orElseThrow(() -> new NegocioException("Responsável deve ser um funcionário."));
            s.setResponsavel(resp);
        }
        if (r.status() != null && r.status() != s.getStatus()) {
            if ((r.status() == Solicitacao.Status.RESOLVIDA || r.status() == Solicitacao.Status.INDEFERIDA) && Textos.vazio(r.mensagem())) {
                throw new NegocioException("Informe a providência ou resposta ao finalizar a solicitação.");
            }
            s.setStatus(r.status());
        }
        String novo = s.getStatus().name();
        if (!anterior.equals(novo) || !Textos.vazio(r.mensagem())) {
            historico(s, autor, anterior, novo, Textos.limpar(r.mensagem(), 5000), visivel);
            if (visivel) notificacoes.notificar(s.getUsuario(), "Atualização da solicitação " + s.getProtocolo(),
                    !Textos.vazio(r.mensagem()) ? r.mensagem() : "Situação alterada para " + novo + ".", "/minha-conta/solicitacoes");
        }
        auditoria.registrar("ATUALIZAR", "solicitacoes", s.getId(), anterior + " -> " + novo + (r.responsavelId() != null ? " responsavel=" + r.responsavelId() : ""));
        return dto(s, true);
    }
}
