package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.*;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.CatalogoDtos.PontoPublicoDto;
import br.vassouras.sustentavel.dto.EntregaDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EntregaService {
    private static final Pattern QR_URL = Pattern.compile("[?&]pev=([A-Za-z0-9_-]{16,64})");
    private static final Pattern QR_TOKEN = Pattern.compile("^[A-Za-z0-9_-]{16,64}$");

    private final EntregaRepository entregas;
    private final PontoEntregaRepository pontos;
    private final UsuarioRepository usuarios;
    private final ValidacaoEntregaRepository validacoes;
    private final PesagemRepository pesagens;
    private final MaterialRepository materiais;
    private final AntifraudeService antifraude;
    private final PontuacaoService pontuacao;
    private final NotificacaoService notificacoes;
    private final AuditoriaService auditoria;

    public EntregaService(EntregaRepository entregas, PontoEntregaRepository pontos, UsuarioRepository usuarios,
                          ValidacaoEntregaRepository validacoes, PesagemRepository pesagens, MaterialRepository materiais,
                          AntifraudeService antifraude, PontuacaoService pontuacao, NotificacaoService notificacoes, AuditoriaService auditoria) {
        this.entregas = entregas;
        this.pontos = pontos;
        this.usuarios = usuarios;
        this.validacoes = validacoes;
        this.pesagens = pesagens;
        this.materiais = materiais;
        this.antifraude = antifraude;
        this.pontuacao = pontuacao;
        this.notificacoes = notificacoes;
        this.auditoria = auditoria;
    }

    /** Extrai o identificador do ponto a partir do conteúdo lido do QR Code (URL ou token puro). */
    public static String extrairToken(String conteudoQr) {
        if (conteudoQr == null) throw new NegocioException("QR_INVALIDO", "QR Code inválido.");
        String c = conteudoQr.trim();
        Matcher m = QR_URL.matcher(c);
        if (m.find()) return m.group(1);
        if (QR_TOKEN.matcher(c).matches()) return c;
        throw new NegocioException("QR_INVALIDO", "QR Code inválido: este código não pertence a um ponto de entrega da plataforma.");
    }

    @Transactional(readOnly = true)
    public PontoPublicoDto identificarPonto(String conteudoQr) {
        PontoEntrega p = pontos.findByQrToken(extrairToken(conteudoQr))
                .orElseThrow(() -> new NegocioException("QR_INVALIDO", "QR Code não reconhecido. Verifique se é o código oficial do ponto."));
        if (!p.habilitadoParaRegistro()) throw new NegocioException("PONTO_INATIVO", "O ponto \"" + p.getNome() + "\" não está ativo para registro de entregas.");
        return PontoPublicoDto.de(p);
    }

    @Transactional
    public EntregaDto registrar(Long usuarioId, RegistrarEntregaRequest req, String ip, String userAgent) {
        Optional<Entrega> existente = entregas.findByUsuarioIdAndChaveIdempotencia(usuarioId, req.chaveIdempotencia());
        if (existente.isPresent()) return EntregaDto.de(existente.get(), null); // reenvio da mesma requisição: não duplica

        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        if (u.getTipo() != Usuario.Tipo.CIDADAO) throw new NegocioException("Somente cidadãos registram entregas.");
        if (u.getStatus() != Usuario.Status.ATIVO) throw new NegocioException("CONTA_INATIVA", "Conta inativa.");
        if (!u.isEmailConfirmado()) throw new NegocioException("EMAIL_NAO_CONFIRMADO", "Confirme seu e-mail para registrar entregas.");

        PontoEntrega ponto = pontos.findByQrToken(extrairToken(req.qrCode()))
                .orElseThrow(() -> new NegocioException("QR_INVALIDO", "QR Code não reconhecido."));

        Set<Long> vistos = new HashSet<>();
        for (ItemRequest i : req.itens()) {
            if (!vistos.add(i.materialId())) throw new NegocioException("MATERIAL_DUPLICADO", "Cada material deve ser informado uma única vez.");
            if (!ponto.aceitaMaterial(i.materialId())) {
                String nome = materiais.findById(i.materialId()).map(Material::getNome).orElse("informado");
                throw new NegocioException("MATERIAL_NAO_ACEITO", "O material " + nome + " não é aceito neste ponto.");
            }
        }

        Instant agora = Instant.now();
        AntifraudeService.Avaliacao av = antifraude.avaliar(u, ponto, req.latitude(), req.longitude(), req.precisaoMetros(), agora);
        List<String> motivos = new ArrayList<>(av.motivosSuspeita());
        for (ItemRequest i : req.itens()) {
            if (i.quantidade().doubleValue() > antifraude.quantidadeMaximaPorItem()) {
                motivos.add("Quantidade declarada acima do usual (" + i.quantidade().stripTrailingZeros().toPlainString() + ")");
            }
        }

        Entrega e = new Entrega();
        e.setCodigo("ENT-" + LocalDate.now(PontuacaoService.FUSO).format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + Textos.codigoAleatorio(6));
        e.setChaveIdempotencia(req.chaveIdempotencia());
        e.setUsuario(u);
        e.setPonto(ponto);
        e.setLatitude(BigDecimal.valueOf(req.latitude()).setScale(7, RoundingMode.HALF_UP));
        e.setLongitude(BigDecimal.valueOf(req.longitude()).setScale(7, RoundingMode.HALF_UP));
        if (req.precisaoMetros() != null) e.setPrecisaoMetros(BigDecimal.valueOf(req.precisaoMetros()).setScale(2, RoundingMode.HALF_UP));
        e.setDistanciaMetros(BigDecimal.valueOf(av.distanciaMetros()).setScale(2, RoundingMode.HALF_UP));
        e.setIpOrigem(ip);
        e.setUserAgent(userAgent);
        e.setSuspeita(!motivos.isEmpty());
        e.setMotivosSuspeita(motivos.isEmpty() ? null : String.join("; ", motivos));
        e.setStatus(motivos.isEmpty() ? Entrega.Status.PENDENTE : Entrega.Status.EM_REVISAO);
        for (ItemRequest i : req.itens()) {
            EntregaItem item = new EntregaItem();
            item.setMaterial(materiais.getReferenceById(i.materialId()));
            item.setQuantidadeDeclarada(i.quantidade());
            e.adicionarItem(item);
        }
        entregas.saveAndFlush(e);

        if (e.isSuspeita() && antifraude.deveBloquear(u, agora)) {
            u.setEntregasBloqueadasAte(antifraude.fimBloqueio(agora));
        }
        notificacoes.notificar(u, "Entrega registrada", "Sua entrega " + e.getCodigo() + " em " + ponto.getNome()
                + " foi registrada e aguarda validação. Os pontos serão creditados somente após a aprovação.", "/minha-conta/entregas");
        return EntregaDto.de(e, null);
    }

    @Transactional(readOnly = true)
    public Pagina<EntregaDto> minhas(Long usuarioId, int pagina, int tamanho) {
        var page = entregas.findByUsuarioIdOrderByCriadoEmDesc(usuarioId, PageRequest.of(pagina, Math.min(tamanho, 50)));
        return Pagina.de(page, e -> EntregaDto.de(e, ultimaJustificativa(e)));
    }

    private String ultimaJustificativa(Entrega e) {
        if (e.getStatus() != Entrega.Status.RECUSADA && e.getStatus() != Entrega.Status.ESTORNADA) return null;
        List<ValidacaoEntrega> v = validacoes.findByEntregaIdOrderByCriadoEm(e.getId());
        return v.isEmpty() ? null : v.get(v.size() - 1).getJustificativa();
    }

    // ------------------------- Administração -------------------------

    @Transactional(readOnly = true)
    public Pagina<EntregaAdminDto> listar(Entrega.Status status, Boolean suspeita, Long pontoId, Long bairroId, Instant inicio, Instant fim, String texto, int pagina, int tamanho) {
        Specification<Entrega> spec = Especificacoes.<Entrega>igual("status", status)
                .and(Especificacoes.igual("suspeita", suspeita))
                .and(Especificacoes.igual("ponto.id", pontoId))
                .and(Especificacoes.igual("ponto.bairro.id", bairroId))
                .and(Especificacoes.aPartirDe("criadoEm", inicio))
                .and(Especificacoes.antesDe("criadoEm", fim))
                .and(Especificacoes.contem(texto, "codigo", "usuario.nome"));
        return Pagina.de(entregas.findAll(spec, PageRequest.of(pagina, Math.min(tamanho, 100), Sort.by(Sort.Direction.DESC, "criadoEm"))), EntregaAdminDto::de);
    }

    @Transactional(readOnly = true)
    public EntregaDetalheDto detalhe(Long id) {
        Entrega e = entregas.findById(id).orElseThrow(() -> new NaoEncontradoException("Entrega não encontrada"));
        return new EntregaDetalheDto(EntregaAdminDto.de(e),
                validacoes.findByEntregaIdOrderByCriadoEm(id).stream().map(ValidacaoDto::de).toList(),
                pesagens.findByEntregaIdOrderByCriadoEm(id).stream().map(PesagemDto::de).toList());
    }

    private void registrarValidacao(Entrega e, Usuario validador, String decisao, String justificativa) {
        ValidacaoEntrega v = new ValidacaoEntrega();
        v.setEntrega(e);
        v.setValidador(validador);
        v.setDecisao(decisao);
        v.setJustificativa(Textos.limpar(justificativa, 1000));
        validacoes.save(v);
    }

    @Transactional
    public EntregaDetalheDto validar(Long entregaId, Long validadorId, ValidarRequest req) {
        Entrega e = entregas.buscarParaAtualizar(entregaId).orElseThrow(() -> new NaoEncontradoException("Entrega não encontrada"));
        if (!e.aguardandoValidacao()) throw new ConflitoException("Esta entrega já foi validada (situação: " + e.getStatus() + ").");
        Usuario validador = usuarios.findById(validadorId).orElseThrow();
        if (e.getUsuario().getId().equals(validadorId)) throw new NegocioException("Não é permitido validar a própria entrega.");

        switch (req.decisao()) {
            case RECUSAR -> {
                if (Textos.vazio(req.justificativa())) throw new NegocioException("JUSTIFICATIVA", "Informe a justificativa da recusa.");
                e.setStatus(Entrega.Status.RECUSADA);
                registrarValidacao(e, validador, "RECUSADA", req.justificativa());
                notificacoes.notificar(e.getUsuario(), "Entrega recusada", "A entrega " + e.getCodigo() + " foi recusada. Motivo: " + req.justificativa(), "/minha-conta/entregas");
                auditoria.registrar("RECUSAR_ENTREGA", "entregas", e.getId(), req.justificativa());
            }
            case REVISAO -> {
                e.setStatus(Entrega.Status.EM_REVISAO);
                registrarValidacao(e, validador, "EM_REVISAO", req.justificativa());
                auditoria.registrar("ENVIAR_REVISAO", "entregas", e.getId(), req.justificativa());
            }
            case APROVAR -> aprovar(e, validador, req);
        }
        return detalhe(entregaId);
    }

    private void aprovar(Entrega e, Usuario validador, ValidarRequest req) {
        if (e.getPonto().getModoValidacao() == PontoEntrega.ModoValidacao.PESAGEM && !pesagens.existsByEntregaId(e.getId())) {
            throw new NegocioException("PESAGEM_OBRIGATORIA", "Este ponto exige pesagem antes da aprovação.");
        }
        if (e.isSuspeita() && Textos.vazio(req.justificativa())) {
            throw new NegocioException("JUSTIFICATIVA", "Entregas marcadas como suspeitas exigem justificativa para aprovação.");
        }
        Map<Long, BigDecimal> validadas = new HashMap<>();
        if (req.itens() != null) req.itens().forEach(i -> validadas.put(i.itemId(), i.quantidadeValidada()));
        for (EntregaItem item : e.getItens()) {
            if (!validadas.containsKey(item.getId())) {
                throw new NegocioException("QUANTIDADE_VALIDADA", "Informe a quantidade validada de " + item.getMaterial().getNome() + ".");
            }
        }
        Instant agora = Instant.now();
        int total = 0;
        for (EntregaItem item : e.getItens()) {
            BigDecimal qtd = validadas.get(item.getId());
            item.setQuantidadeValidada(qtd);
            PontuacaoService.CalculoPontos calc = pontuacao.calcularEntrega(e.getUsuario().getId(), item.getMaterial(), qtd, agora);
            item.setPontos(calc.pontos());
            if (calc.pontos() > 0) {
                pontuacao.creditar(e.getUsuario().getId(), calc.pontos(), MovimentacaoPontos.Origem.ENTREGA, e.getId(), calc.regra(),
                        item.getMaterial(), "Entrega " + e.getCodigo() + " - " + item.getMaterial().getNome()
                                + (calc.limitado() ? " (limite do período aplicado)" : ""), validador);
            }
            total += calc.pontos();
        }
        e.setPontosCreditados(total);
        e.setStatus(Entrega.Status.APROVADA);
        registrarValidacao(e, validador, "APROVADA", req.justificativa());
        notificacoes.notificar(e.getUsuario(), "Entrega aprovada", "A entrega " + e.getCodigo() + " foi aprovada" +
                (total > 0 ? " e você recebeu " + total + " pontos." : "."), "/minha-conta/extrato");
        auditoria.registrar("APROVAR_ENTREGA", "entregas", e.getId(), "pontos=" + total);
    }

    @Transactional
    public PesagemDto registrarPesagem(Long entregaId, Long responsavelId, PesagemRequest req) {
        Entrega e = entregas.findById(entregaId).orElseThrow(() -> new NaoEncontradoException("Entrega não encontrada"));
        if (!e.aguardandoValidacao()) throw new ConflitoException("A entrega já foi finalizada.");
        boolean temMaterial = e.getItens().stream().anyMatch(i -> i.getMaterial().getId().equals(req.materialId()));
        if (!temMaterial) throw new NegocioException("O material da pesagem não faz parte desta entrega.");
        Pesagem p = new Pesagem();
        p.setEntrega(e);
        p.setPonto(e.getPonto());
        p.setMaterial(materiais.getReferenceById(req.materialId()));
        p.setPesoKg(req.pesoKg());
        p.setResponsavel(usuarios.getReferenceById(responsavelId));
        p.setEquipamento(req.equipamento());
        p.setObservacao(req.observacao());
        pesagens.saveAndFlush(p);
        auditoria.registrar("REGISTRAR_PESAGEM", "entregas", e.getId(), "material=" + req.materialId() + " peso=" + req.pesoKg());
        return PesagemDto.de(pesagens.findById(p.getId()).orElseThrow());
    }

    @Transactional
    public EntregaDetalheDto estornar(Long entregaId, Long responsavelId, String justificativa) {
        Entrega e = entregas.buscarParaAtualizar(entregaId).orElseThrow(() -> new NaoEncontradoException("Entrega não encontrada"));
        if (e.getStatus() != Entrega.Status.APROVADA) throw new ConflitoException("Somente entregas aprovadas podem ser estornadas.");
        Usuario responsavel = usuarios.findById(responsavelId).orElseThrow();
        int estornado = 0;
        for (MovimentacaoPontos m : pontuacao.lancamentosDaOrigem(MovimentacaoPontos.Origem.ENTREGA, e.getId(), MovimentacaoPontos.Tipo.CREDITO)) {
            pontuacao.estornar(m, "entrega " + e.getCodigo() + " - " + justificativa, responsavel);
            estornado += m.getPontos();
        }
        e.setStatus(Entrega.Status.ESTORNADA);
        registrarValidacao(e, responsavel, "ESTORNADA", justificativa);
        notificacoes.notificar(e.getUsuario(), "Pontos estornados", "Os pontos da entrega " + e.getCodigo() + " (" + estornado
                + ") foram estornados. Motivo: " + justificativa, "/minha-conta/extrato");
        auditoria.registrar("ESTORNAR_ENTREGA", "entregas", e.getId(), "pontos=" + estornado + " motivo=" + justificativa);
        return detalhe(entregaId);
    }
}
