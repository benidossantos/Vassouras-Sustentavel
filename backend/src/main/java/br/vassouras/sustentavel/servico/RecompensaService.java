package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.PontuacaoDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Regras de pontuação, parceiros, recompensas e resgates. */
@Service
public class RecompensaService {
    private final RegraPontuacaoRepository regras;
    private final ParceiroRepository parceiros;
    private final RecompensaRepository recompensas;
    private final ResgateRepository resgates;
    private final MaterialRepository materiais;
    private final UsuarioRepository usuarios;
    private final MovimentacaoPontosRepository movimentacoes;
    private final PontuacaoService pontuacao;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;

    public RecompensaService(RegraPontuacaoRepository regras, ParceiroRepository parceiros, RecompensaRepository recompensas,
                             ResgateRepository resgates, MaterialRepository materiais, UsuarioRepository usuarios,
                             MovimentacaoPontosRepository movimentacoes, PontuacaoService pontuacao,
                             NotificacaoService notificacoes, AuditoriaService auditoria) {
        this.regras = regras;
        this.parceiros = parceiros;
        this.recompensas = recompensas;
        this.resgates = resgates;
        this.materiais = materiais;
        this.usuarios = usuarios;
        this.movimentacoes = movimentacoes;
        this.pontuacao = pontuacao;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
    }

    // ---------------- Regras ----------------
    @Transactional(readOnly = true)
    public List<RegraDto> regras() {
        return regras.findAll(Sort.by("tipoAtividade", "nome")).stream().map(RegraDto::de).toList();
    }

    @Transactional(readOnly = true)
    public List<RegraDto> regrasPublicas() {
        LocalDate hoje = LocalDate.now(PontuacaoService.FUSO);
        return regras.findAll(Sort.by("nome")).stream().filter(r -> r.vigente(hoje)).map(RegraDto::de).toList();
    }

    @Transactional
    public RegraDto salvarRegra(Long id, RegraRequest r) {
        RegraPontuacao regra = id == null ? new RegraPontuacao() : regras.findById(id).orElseThrow(() -> new NaoEncontradoException("Regra não encontrada"));
        regras.findByCodigo(r.codigo()).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflitoException("Código de regra já utilizado"); });
        if (r.tipoAtividade() == RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL && r.materialId() == null) throw new NegocioException("Regras de entrega exigem um material.");
        if ((r.limitePontosPeriodo() == null) != (r.periodoLimiteDias() == null)) throw new NegocioException("Informe o limite e o período juntos.");
        if (r.vigenciaInicio() != null && r.vigenciaFim() != null && r.vigenciaFim().isBefore(r.vigenciaInicio())) throw new NegocioException("Vigência final anterior à inicial.");
        String antes = id == null ? null : regra.getPontosPorUnidade() + "/" + regra.getLimitePontosPeriodo();
        regra.setCodigo(r.codigo().trim());
        regra.setNome(r.nome().trim());
        regra.setTipoAtividade(r.tipoAtividade());
        regra.setMaterial(r.materialId() == null ? null : materiais.findById(r.materialId()).orElseThrow(() -> new NegocioException("Material inválido")));
        regra.setPontosPorUnidade(r.pontosPorUnidade());
        regra.setLimitePontosPeriodo(r.limitePontosPeriodo());
        regra.setPeriodoLimiteDias(r.periodoLimiteDias());
        regra.setValidadeDias(r.validadeDias());
        regra.setVigenciaInicio(r.vigenciaInicio());
        regra.setVigenciaFim(r.vigenciaFim());
        regra.setAtiva(r.ativa() == null || r.ativa());
        regras.save(regra);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "regras_pontuacao", regra.getId(),
                (antes == null ? "" : "antes(pts/limite)=" + antes + " ") + "depois=" + regra.getPontosPorUnidade() + "/" + regra.getLimitePontosPeriodo());
        return RegraDto.de(regra);
    }

    /** Crédito por "outras atividades" definidas pela Prefeitura (regra do tipo OUTRA). */
    @Transactional
    public MovimentacaoDto creditarAtividade(CreditoAtividadeRequest r, Long responsavelId) {
        RegraPontuacao regra = regras.findById(r.regraId()).orElseThrow(() -> new NaoEncontradoException("Regra não encontrada"));
        if (regra.getTipoAtividade() != RegraPontuacao.TipoAtividade.OUTRA) throw new NegocioException("Use uma regra do tipo 'Outra atividade'.");
        if (!regra.vigente(LocalDate.now(PontuacaoService.FUSO))) throw new NegocioException("Regra fora de vigência.");
        Usuario u = usuarios.findById(r.usuarioId()).filter(x -> x.getTipo() == Usuario.Tipo.CIDADAO).orElseThrow(() -> new NegocioException("Cidadão inválido"));
        int pontos = r.quantidade().multiply(regra.getPontosPorUnidade()).setScale(0, RoundingMode.DOWN).intValueExact();
        if (pontos <= 0) throw new NegocioException("A atividade não gera pontos.");
        MovimentacaoPontos m = pontuacao.creditar(u.getId(), pontos, MovimentacaoPontos.Origem.ATIVIDADE, null, regra, null,
                Textos.limpar(r.descricao(), 300), usuarios.getReferenceById(responsavelId));
        notificacoes.notificar(u, "Pontos creditados", "Você recebeu " + pontos + " pontos: " + r.descricao(), "/minha-conta/extrato");
        auditoria.registrar("CREDITAR_ATIVIDADE", "movimentacoes_pontos", m.getId(), "usuario=" + u.getId() + " pontos=" + pontos);
        return MovimentacaoDto.de(m);
    }

    /** Estorno manual de um lançamento de crédito, com justificativa. */
    @Transactional
    public MovimentacaoDto estornarLancamento(AjusteRequest r, Long responsavelId) {
        MovimentacaoPontos original = movimentacoes.findById(r.movimentacaoId()).orElseThrow(() -> new NaoEncontradoException("Lançamento não encontrado"));
        if (original.getTipo() != MovimentacaoPontos.Tipo.CREDITO) throw new NegocioException("Somente créditos podem ser estornados manualmente.");
        if (original.getOrigemTipo() == MovimentacaoPontos.Origem.ENTREGA) throw new NegocioException("Para entregas, utilize o estorno da própria entrega.");
        MovimentacaoPontos e = pontuacao.estornar(original, r.motivo(), usuarios.getReferenceById(responsavelId));
        auditoria.registrar("ESTORNAR_LANCAMENTO", "movimentacoes_pontos", original.getId(), r.motivo());
        return MovimentacaoDto.de(e);
    }

    @Transactional(readOnly = true)
    public Pagina<MovimentacaoDto> extrato(Long usuarioId, int pagina, int tamanho) {
        return Pagina.de(movimentacoes.findByUsuarioIdOrderByCriadoEmDescIdDesc(usuarioId, PageRequest.of(pagina, Math.min(tamanho, 100))), MovimentacaoDto::de);
    }

    // ---------------- Parceiros ----------------
    @Transactional(readOnly = true)
    public List<ParceiroDto> parceiros() {
        return parceiros.findAll(Sort.by("nome")).stream().map(ParceiroDto::de).toList();
    }

    @Transactional
    public ParceiroDto salvarParceiro(Long id, ParceiroRequest r) {
        Parceiro p = id == null ? new Parceiro() : parceiros.findById(id).orElseThrow(() -> new NaoEncontradoException("Parceiro não encontrado"));
        p.setNome(r.nome().trim());
        p.setCnpj(Textos.vazio(r.cnpj()) ? null : r.cnpj().replaceAll("\\D", ""));
        p.setContato(r.contato());
        p.setTelefone(r.telefone());
        p.setEmail(r.email());
        p.setEndereco(r.endereco());
        p.setAtivo(r.ativo() == null || r.ativo());
        parceiros.save(p);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "parceiros", p.getId(), p.getNome());
        return ParceiroDto.de(p);
    }

    // ---------------- Recompensas ----------------
    @Transactional(readOnly = true)
    public List<RecompensaDto> recompensas(boolean somenteAtivas) {
        List<Recompensa> rs = somenteAtivas ? recompensas.findAllByAtivaTrueOrderByCustoPontos() : recompensas.findAll(Sort.by("custoPontos"));
        return rs.stream().map(RecompensaDto::de).toList();
    }

    @Transactional
    public RecompensaDto salvarRecompensa(Long id, RecompensaRequest r) {
        Recompensa rec = id == null ? new Recompensa() : recompensas.findById(id).orElseThrow(() -> new NaoEncontradoException("Recompensa não encontrada"));
        rec.setNome(r.nome().trim());
        rec.setDescricao(r.descricao());
        rec.setTipo(r.tipo());
        rec.setCustoPontos(r.custoPontos());
        rec.setEstoque(r.estoque());
        rec.setLimitePorUsuario(r.limitePorUsuario());
        rec.setParceiro(r.parceiroId() == null ? null : parceiros.findById(r.parceiroId()).orElseThrow(() -> new NegocioException("Parceiro inválido")));
        rec.setImagemUrl(r.imagemUrl());
        // Benefícios municipais (ex.: incentivos fiscais) dependem de regulamentação: nunca ficam disponíveis sem a norma de referência.
        rec.setRequerRegulamentacao(r.tipo() == Recompensa.Tipo.BENEFICIO_MUNICIPAL);
        rec.setRegulamentacaoRef(Textos.vazio(r.regulamentacaoRef()) ? null : r.regulamentacaoRef().trim());
        rec.setAtiva(r.ativa() == null || r.ativa());
        recompensas.save(rec);
        auditoria.registrar(id == null ? "CRIAR" : "EDITAR", "recompensas", rec.getId(), rec.getNome());
        return RecompensaDto.de(rec);
    }

    // ---------------- Resgates ----------------
    @Transactional
    public ResgateDto resgatar(Long usuarioId, Long recompensaId) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow();
        if (u.getTipo() != Usuario.Tipo.CIDADAO || !u.isEmailConfirmado()) throw new NegocioException("Conta não habilitada para resgates.");
        Recompensa rec = recompensas.buscarParaAtualizar(recompensaId).orElseThrow(() -> new NaoEncontradoException("Recompensa não encontrada"));
        if (!rec.disponivelParaResgate()) {
            throw new NegocioException("RECOMPENSA_INDISPONIVEL", rec.isRequerRegulamentacao() && rec.getRegulamentacaoRef() == null
                    ? "Este benefício depende de regulamentação municipal e ainda não está disponível."
                    : "Recompensa indisponível no momento.");
        }
        if (rec.getLimitePorUsuario() != null
                && resgates.countByUsuarioIdAndRecompensaIdAndStatusNot(usuarioId, recompensaId, Resgate.Status.CANCELADO) >= rec.getLimitePorUsuario()) {
            throw new NegocioException("LIMITE_RESGATE", "Você já atingiu o limite de resgates desta recompensa.");
        }
        Resgate r = new Resgate();
        r.setCodigo("RSG-" + Textos.codigoAleatorio(8));
        r.setUsuario(u);
        r.setRecompensa(rec);
        r.setCustoPontos(rec.getCustoPontos());
        resgates.saveAndFlush(r);
        pontuacao.debitar(usuarioId, rec.getCustoPontos(), MovimentacaoPontos.Origem.RESGATE, r.getId(), "Resgate " + r.getCodigo() + " - " + rec.getNome(), u);
        if (rec.getEstoque() != null) rec.setEstoque(rec.getEstoque() - 1);
        notificacoes.notificar(u, "Resgate solicitado", "Seu pedido de resgate " + r.getCodigo() + " (" + rec.getNome() + ") foi registrado e aguarda aprovação.", "/minha-conta/recompensas");
        return ResgateDto.de(r);
    }

    @Transactional(readOnly = true)
    public List<ResgateDto> meusResgates(Long usuarioId) {
        return resgates.findByUsuarioIdOrderByCriadoEmDesc(usuarioId).stream().map(ResgateDto::de).toList();
    }

    @Transactional(readOnly = true)
    public Pagina<ResgateDto> listarResgates(Resgate.Status status, String texto, int pagina, int tamanho) {
        Specification<Resgate> spec = Especificacoes.<Resgate>igual("status", status).and(Especificacoes.contem(texto, "codigo", "usuario.nome", "recompensa.nome"));
        return Pagina.de(resgates.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by(Sort.Direction.DESC, "criadoEm"))), ResgateDto::de);
    }

    @Transactional
    public ResgateDto avancarResgate(Long id, Resgate.Status novo, Long responsavelId) {
        Resgate r = resgates.findById(id).orElseThrow(() -> new NaoEncontradoException("Resgate não encontrado"));
        boolean valido = (r.getStatus() == Resgate.Status.SOLICITADO && novo == Resgate.Status.APROVADO)
                || (r.getStatus() == Resgate.Status.APROVADO && novo == Resgate.Status.ENTREGUE);
        if (!valido) throw new ConflitoException("Transição de situação inválida: " + r.getStatus() + " → " + novo);
        r.setStatus(novo);
        r.setAnalisadoPor(usuarios.getReferenceById(responsavelId));
        r.setAnalisadoEm(Instant.now());
        notificacoes.notificar(r.getUsuario(), "Resgate " + (novo == Resgate.Status.APROVADO ? "aprovado" : "entregue"),
                "Seu resgate " + r.getCodigo() + " (" + r.getRecompensa().getNome() + ") foi " + (novo == Resgate.Status.APROVADO ? "aprovado." : "entregue."), "/minha-conta/recompensas");
        auditoria.registrar(novo.name(), "resgates", id, r.getCodigo());
        return ResgateDto.de(r);
    }

    /** Cancelamento com justificativa: gera estorno do débito (devolve os pontos) e devolve o estoque. */
    @Transactional
    public ResgateDto cancelarResgate(Long id, String justificativa, Long responsavelId, boolean peloCidadao) {
        Resgate r = resgates.findById(id).orElseThrow(() -> new NaoEncontradoException("Resgate não encontrado"));
        if (peloCidadao && !r.getUsuario().getId().equals(responsavelId)) throw new NaoEncontradoException("Resgate não encontrado");
        if (peloCidadao && r.getStatus() != Resgate.Status.SOLICITADO) throw new NegocioException("Só é possível cancelar resgates ainda não aprovados.");
        if (r.getStatus() == Resgate.Status.CANCELADO || r.getStatus() == Resgate.Status.ENTREGUE) throw new ConflitoException("Este resgate não pode mais ser cancelado.");
        Usuario responsavel = usuarios.getReferenceById(responsavelId);
        for (MovimentacaoPontos d : pontuacao.lancamentosDaOrigem(MovimentacaoPontos.Origem.RESGATE, r.getId(), MovimentacaoPontos.Tipo.DEBITO)) {
            pontuacao.estornar(d, "cancelamento do resgate " + r.getCodigo() + " - " + justificativa, responsavel);
        }
        Recompensa rec = recompensas.buscarParaAtualizar(r.getRecompensa().getId()).orElseThrow();
        if (rec.getEstoque() != null) rec.setEstoque(rec.getEstoque() + 1);
        r.setStatus(Resgate.Status.CANCELADO);
        r.setJustificativa(Textos.limpar(justificativa, 1000));
        r.setAnalisadoPor(responsavel);
        r.setAnalisadoEm(Instant.now());
        if (!peloCidadao) {
            notificacoes.notificar(r.getUsuario(), "Resgate cancelado", "O resgate " + r.getCodigo() + " foi cancelado e os pontos foram devolvidos. Motivo: " + justificativa, "/minha-conta/recompensas");
            auditoria.registrar("CANCELAR", "resgates", id, justificativa);
        }
        return ResgateDto.de(r);
    }
}
