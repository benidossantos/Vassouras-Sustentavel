package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.ConteudoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Notícias, campanhas e participações. */
@Service
public class ConteudoService {
    private final NoticiaRepository noticias;
    private final CampanhaRepository campanhas;
    private final CampanhaParticipacaoRepository participacoes;
    private final UsuarioRepository usuarios;
    private final PontuacaoService pontuacao;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;

    public ConteudoService(NoticiaRepository noticias, CampanhaRepository campanhas, CampanhaParticipacaoRepository participacoes,
                           UsuarioRepository usuarios, PontuacaoService pontuacao, NotificacaoService notificacoes, AuditoriaService auditoria) {
        this.noticias = noticias;
        this.campanhas = campanhas;
        this.participacoes = participacoes;
        this.usuarios = usuarios;
        this.pontuacao = pontuacao;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
    }

    // ---------------- Notícias ----------------
    @Transactional(readOnly = true)
    public Pagina<NoticiaDto> noticiasPublicadas(String categoria, int pagina, int tamanho) {
        var spec = Especificacoes.<Noticia>igual("status", Noticia.Status.PUBLICADA)
                .and(Textos.vazio(categoria) ? Especificacoes.vazia() : Especificacoes.igual("categoria", Noticia.Categoria.valueOf(categoria)));
        return Pagina.de(noticias.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 50), Sort.by(Sort.Direction.DESC, "publicadoEm"))), NoticiaDto::de);
    }

    @Transactional(readOnly = true)
    public NoticiaDto noticiaPublica(String slug) {
        return noticias.findBySlugAndStatus(slug, Noticia.Status.PUBLICADA).map(NoticiaDto::de).orElseThrow(() -> new NaoEncontradoException("Notícia não encontrada"));
    }

    @Transactional(readOnly = true)
    public Pagina<NoticiaDto> noticiasAdmin(String texto, int pagina, int tamanho) {
        return Pagina.de(noticias.findAll(Especificacoes.contem(texto, "titulo", "resumo"), PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by(Sort.Direction.DESC, "criadoEm"))), NoticiaDto::de);
    }

    private String slugUnico(String titulo, java.util.function.Predicate<String> existe) {
        String base = Textos.slug(titulo);
        String s = base;
        int i = 2;
        while (existe.test(s)) s = base + "-" + i++;
        return s;
    }

    @Transactional
    public NoticiaDto salvarNoticia(Long id, NoticiaRequest r, Long autorId) {
        Noticia n = id == null ? new Noticia() : noticias.findById(id).orElseThrow(() -> new NaoEncontradoException("Notícia não encontrada"));
        if (id == null) {
            n.setSlug(slugUnico(r.titulo(), noticias::existsBySlug));
            n.setAutor(usuarios.getReferenceById(autorId));
        }
        n.setTitulo(Textos.limpar(r.titulo(), 200));
        n.setResumo(Textos.limpar(r.resumo(), 500));
        n.setConteudo(Textos.limpar(r.conteudo(), 20000));
        n.setImagemUrl(Textos.vazio(r.imagemUrl()) ? null : r.imagemUrl());
        n.setCategoria(r.categoria());
        n.setDestaqueHome(Boolean.TRUE.equals(r.destaqueHome()));
        if (r.status() == Noticia.Status.PUBLICADA && n.getPublicadoEm() == null) n.setPublicadoEm(Instant.now());
        n.setStatus(r.status());
        noticias.save(n);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "noticias", n.getId(), n.getTitulo() + " [" + n.getStatus() + "]");
        return NoticiaDto.de(n);
    }

    // ---------------- Campanhas ----------------
    private CampanhaDto dto(Campanha c) {
        return CampanhaDto.de(c, participacoes.countByCampanhaIdAndStatusNot(c.getId(), CampanhaParticipacao.Status.CANCELADO));
    }

    @Transactional(readOnly = true)
    public List<CampanhaDto> campanhasPublicas() {
        return campanhas.findAllByStatusOrderByDataInicioDesc(Campanha.Status.PUBLICADA).stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public CampanhaDto campanhaPublica(String slug) {
        return campanhas.findBySlug(slug).filter(c -> c.getStatus() == Campanha.Status.PUBLICADA || c.getStatus() == Campanha.Status.ENCERRADA)
                .map(this::dto).orElseThrow(() -> new NaoEncontradoException("Campanha não encontrada"));
    }

    @Transactional(readOnly = true)
    public List<CampanhaDto> campanhasAdmin() {
        return campanhas.findAll(Sort.by(Sort.Direction.DESC, "dataInicio")).stream().map(this::dto).toList();
    }

    @Transactional
    public CampanhaDto salvarCampanha(Long id, CampanhaRequest r, Long autorId) {
        if (r.dataFim().isBefore(r.dataInicio())) throw new NegocioException("A data final deve ser igual ou posterior à inicial.");
        Campanha c = id == null ? new Campanha() : campanhas.findById(id).orElseThrow(() -> new NaoEncontradoException("Campanha não encontrada"));
        if (id == null) {
            c.setSlug(slugUnico(r.titulo(), campanhas::existsBySlug));
            c.setCriadoPor(usuarios.getReferenceById(autorId));
        }
        c.setTitulo(Textos.limpar(r.titulo(), 200));
        c.setResumo(Textos.limpar(r.resumo(), 500));
        c.setDescricao(Textos.limpar(r.descricao(), 20000));
        c.setImagemUrl(Textos.vazio(r.imagemUrl()) ? null : r.imagemUrl());
        c.setDataInicio(r.dataInicio());
        c.setDataFim(r.dataFim());
        c.setPontosParticipacao(r.pontosParticipacao());
        c.setVagas(r.vagas());
        c.setDestaqueHome(Boolean.TRUE.equals(r.destaqueHome()));
        c.setStatus(r.status());
        campanhas.save(c);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "campanhas", c.getId(), c.getTitulo() + " [" + c.getStatus() + "] pontos=" + c.getPontosParticipacao());
        return dto(c);
    }

    @Transactional
    public ParticipacaoDto inscrever(Long usuarioId, Long campanhaId) {
        Campanha c = campanhas.findById(campanhaId).orElseThrow(() -> new NaoEncontradoException("Campanha não encontrada"));
        if (!c.vigente(LocalDate.now(PontuacaoService.FUSO))) throw new NegocioException("CAMPANHA_ENCERRADA", "Esta campanha não está aberta para inscrições.");
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        if (u.getTipo() != Usuario.Tipo.CIDADAO) throw new NegocioException("Somente cidadãos podem participar de campanhas.");
        var existente = participacoes.findByCampanhaIdAndUsuarioId(campanhaId, usuarioId);
        if (existente.isPresent()) {
            CampanhaParticipacao p = existente.get();
            if (p.getStatus() != CampanhaParticipacao.Status.CANCELADO) throw new ConflitoException("Você já está inscrito nesta campanha.");
            p.setStatus(CampanhaParticipacao.Status.INSCRITO);
            return ParticipacaoDto.de(p);
        }
        if (c.getVagas() != null && participacoes.countByCampanhaIdAndStatusNot(campanhaId, CampanhaParticipacao.Status.CANCELADO) >= c.getVagas()) {
            throw new NegocioException("SEM_VAGAS", "As vagas desta campanha estão esgotadas.");
        }
        CampanhaParticipacao p = new CampanhaParticipacao();
        p.setCampanha(c);
        p.setUsuario(u);
        participacoes.save(p);
        return ParticipacaoDto.de(p);
    }

    @Transactional(readOnly = true)
    public List<ParticipacaoDto> minhasParticipacoes(Long usuarioId) {
        return participacoes.findByUsuarioIdOrderByCriadoEmDesc(usuarioId).stream().map(ParticipacaoDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ParticipacaoDto> participacoes(Long campanhaId) {
        return participacoes.findByCampanhaIdOrderByCriadoEm(campanhaId).stream().map(ParticipacaoDto::de).toList();
    }

    /** Confirma a participação (presença) e credita os pontos da campanha uma única vez. */
    @Transactional
    public ParticipacaoDto confirmarParticipacao(Long participacaoId, Long responsavelId) {
        CampanhaParticipacao p = participacoes.findById(participacaoId).orElseThrow(() -> new NaoEncontradoException("Participação não encontrada"));
        if (p.getStatus() != CampanhaParticipacao.Status.INSCRITO) throw new ConflitoException("Participação já confirmada ou cancelada.");
        Usuario responsavel = usuarios.getReferenceById(responsavelId);
        p.setStatus(CampanhaParticipacao.Status.CONFIRMADO);
        p.setConfirmadoPor(responsavel);
        p.setConfirmadoEm(Instant.now());
        int pontos = p.getCampanha().getPontosParticipacao();
        if (pontos > 0) {
            pontuacao.creditar(p.getUsuario().getId(), pontos, MovimentacaoPontos.Origem.CAMPANHA, p.getId(), null, null,
                    "Participação na campanha " + p.getCampanha().getTitulo(), responsavel);
        }
        notificacoes.notificar(p.getUsuario(), "Participação confirmada", "Sua participação na campanha \"" + p.getCampanha().getTitulo()
                + "\" foi confirmada" + (pontos > 0 ? " e você recebeu " + pontos + " pontos." : "."), "/minha-conta/extrato");
        auditoria.registrar("CONFIRMAR_PARTICIPACAO", "campanha_participacoes", p.getId(), "pontos=" + pontos);
        return ParticipacaoDto.de(p);
    }

    @Transactional
    public ParticipacaoDto cancelarParticipacao(Long participacaoId, Long usuarioId, boolean peloCidadao) {
        CampanhaParticipacao p = participacoes.findById(participacaoId).orElseThrow(() -> new NaoEncontradoException("Participação não encontrada"));
        if (peloCidadao && !p.getUsuario().getId().equals(usuarioId)) throw new NaoEncontradoException("Participação não encontrada");
        if (p.getStatus() != CampanhaParticipacao.Status.INSCRITO) throw new ConflitoException("Somente inscrições não confirmadas podem ser canceladas.");
        p.setStatus(CampanhaParticipacao.Status.CANCELADO);
        return ParticipacaoDto.de(p);
    }
}
