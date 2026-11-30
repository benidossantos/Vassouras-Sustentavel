package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.ConflitoException;
import br.vassouras.sustentavel.comum.NaoEncontradoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.MovimentacaoPontosRepository;
import br.vassouras.sustentavel.repositorio.RegraPontuacaoRepository;
import br.vassouras.sustentavel.repositorio.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Livro de pontos. O saldo é sempre a soma dos lançamentos; nenhum lançamento é alterado ou excluído.
 * Operações que afetam saldo bloqueiam a linha do usuário para evitar condições de corrida.
 */
@Service
public class PontuacaoService {
    private static final Logger log = LoggerFactory.getLogger(PontuacaoService.class);
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final MovimentacaoPontosRepository movimentacoes;
    private final RegraPontuacaoRepository regras;
    private final UsuarioRepository usuarios;

    public PontuacaoService(MovimentacaoPontosRepository movimentacoes, RegraPontuacaoRepository regras, UsuarioRepository usuarios) {
        this.movimentacoes = movimentacoes;
        this.regras = regras;
        this.usuarios = usuarios;
    }

    public record CalculoPontos(RegraPontuacao regra, int pontos, int pontosBrutos, boolean limitado) {}

    @Transactional(readOnly = true)
    public long saldo(Long usuarioId) {
        return movimentacoes.saldo(usuarioId);
    }

    /** Regra vigente para entrega de um material (a mais recente, se houver mais de uma). */
    public Optional<RegraPontuacao> regraVigente(Long materialId, LocalDate data) {
        return regras.findByTipoAtividadeAndMaterialIdAndAtivaTrue(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL, materialId).stream()
                .filter(r -> r.vigente(data))
                .max(Comparator.comparing(RegraPontuacao::getId));
    }

    /** Calcula pontos de um item de entrega com base na quantidade validada e nos limites do período. */
    public CalculoPontos calcularEntrega(Long usuarioId, Material material, BigDecimal quantidadeValidada, Instant agora) {
        Optional<RegraPontuacao> regra = regraVigente(material.getId(), LocalDate.ofInstant(agora, FUSO));
        if (regra.isEmpty() || quantidadeValidada == null || quantidadeValidada.signum() <= 0) {
            return new CalculoPontos(regra.orElse(null), 0, 0, false);
        }
        RegraPontuacao r = regra.get();
        int brutos = quantidadeValidada.multiply(r.getPontosPorUnidade()).setScale(0, RoundingMode.DOWN).intValueExact();
        return aplicarLimite(usuarioId, material.getId(), r, brutos, agora);
    }

    CalculoPontos aplicarLimite(Long usuarioId, Long materialId, RegraPontuacao r, int brutos, Instant agora) {
        if (r.getLimitePontosPeriodo() == null) return new CalculoPontos(r, brutos, brutos, false);
        int dias = r.getPeriodoLimiteDias() == null ? 30 : r.getPeriodoLimiteDias();
        long usados = movimentacoes.pontosMaterialDesde(usuarioId, materialId, agora.minus(dias, ChronoUnit.DAYS));
        int disponivel = (int) Math.max(0, r.getLimitePontosPeriodo() - usados);
        int pontos = Math.min(brutos, disponivel);
        return new CalculoPontos(r, pontos, brutos, pontos < brutos);
    }

    private Usuario bloquearUsuario(Long usuarioId) {
        return usuarios.buscarParaAtualizar(usuarioId).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MovimentacaoPontos creditar(Long usuarioId, int pontos, MovimentacaoPontos.Origem origem, Long origemId,
                                       RegraPontuacao regra, Material material, String descricao, Usuario criadoPor) {
        if (pontos <= 0) throw new NegocioException("Crédito deve ser positivo");
        Usuario u = bloquearUsuario(usuarioId);
        MovimentacaoPontos m = new MovimentacaoPontos();
        m.setUsuario(u);
        m.setTipo(MovimentacaoPontos.Tipo.CREDITO);
        m.setPontos(pontos);
        m.setOrigemTipo(origem);
        m.setOrigemId(origemId);
        m.setRegra(regra);
        m.setMaterial(material);
        m.setDescricao(descricao);
        if (regra != null && regra.getValidadeDias() != null) m.setExpiraEm(Instant.now().plus(regra.getValidadeDias(), ChronoUnit.DAYS));
        m.setCriadoPor(criadoPor);
        return movimentacoes.saveAndFlush(m);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MovimentacaoPontos debitar(Long usuarioId, int pontos, MovimentacaoPontos.Origem origem, Long origemId, String descricao, Usuario criadoPor) {
        if (pontos <= 0) throw new NegocioException("Débito deve ser positivo");
        Usuario u = bloquearUsuario(usuarioId);
        long saldo = movimentacoes.saldo(usuarioId);
        if (saldo < pontos) throw new NegocioException("SALDO_INSUFICIENTE", "Saldo insuficiente: você possui " + saldo + " pontos.");
        MovimentacaoPontos m = new MovimentacaoPontos();
        m.setUsuario(u);
        m.setTipo(MovimentacaoPontos.Tipo.DEBITO);
        m.setPontos(-pontos);
        m.setOrigemTipo(origem);
        m.setOrigemId(origemId);
        m.setDescricao(descricao);
        m.setCriadoPor(criadoPor);
        return movimentacoes.saveAndFlush(m);
    }

    /** Gera lançamento compensatório (sinal invertido) referenciando o original, que permanece intacto. */
    @Transactional(propagation = Propagation.MANDATORY)
    public MovimentacaoPontos estornar(MovimentacaoPontos original, String motivo, Usuario criadoPor) {
        if (original.getTipo() == MovimentacaoPontos.Tipo.ESTORNO || original.getTipo() == MovimentacaoPontos.Tipo.EXPIRACAO) {
            throw new NegocioException("Não é possível estornar um lançamento de estorno ou expiração.");
        }
        if (movimentacoes.existsByReferenciaId(original.getId())) throw new ConflitoException("Este lançamento já foi estornado ou expirou.");
        Usuario u = bloquearUsuario(original.getUsuario().getId());
        MovimentacaoPontos m = new MovimentacaoPontos();
        m.setUsuario(u);
        m.setTipo(MovimentacaoPontos.Tipo.ESTORNO);
        m.setPontos(-original.getPontos());
        m.setOrigemTipo(original.getOrigemTipo());
        m.setOrigemId(original.getOrigemId());
        m.setMaterial(original.getMaterial());
        m.setRegra(original.getRegra());
        m.setReferencia(original);
        m.setDescricao("Estorno: " + motivo);
        m.setCriadoPor(criadoPor);
        return movimentacoes.saveAndFlush(m);
    }

    public List<MovimentacaoPontos> lancamentosDaOrigem(MovimentacaoPontos.Origem origem, Long origemId, MovimentacaoPontos.Tipo tipo) {
        return movimentacoes.findByOrigemTipoAndOrigemIdAndTipo(origem, origemId, tipo);
    }

    /** Expira créditos vencidos, debitando no máximo o saldo disponível. Executa diariamente às 02:00. */
    @Scheduled(cron = "0 0 2 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public int expirarCreditos() {
        int total = 0;
        for (MovimentacaoPontos c : movimentacoes.creditosExpiradosPendentes(Instant.now())) {
            Usuario u = bloquearUsuario(c.getUsuario().getId());
            long saldo = movimentacoes.saldo(u.getId());
            int valor = (int) Math.min(c.getPontos(), Math.max(0, saldo));
            if (valor <= 0) continue;
            MovimentacaoPontos m = new MovimentacaoPontos();
            m.setUsuario(u);
            m.setTipo(MovimentacaoPontos.Tipo.EXPIRACAO);
            m.setPontos(-valor);
            m.setOrigemTipo(c.getOrigemTipo());
            m.setOrigemId(c.getOrigemId());
            m.setReferencia(c);
            m.setDescricao("Expiração de pontos do lançamento #" + c.getId());
            movimentacoes.save(m);
            total++;
        }
        if (total > 0) log.info("{} lançamentos de expiração gerados", total);
        return total;
    }
}
