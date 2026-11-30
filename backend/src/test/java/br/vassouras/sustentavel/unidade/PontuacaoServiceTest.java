package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.ConflitoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.servico.PontuacaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PontuacaoServiceTest {
    @Mock MovimentacaoPontosRepository movs;
    @Mock RegraPontuacaoRepository regras;
    @Mock UsuarioRepository usuarios;
    PontuacaoService servico;
    Usuario u = Fixtures.cidadao(1);
    Material papel = Fixtures.material(10, "PAPEL", Material.Unidade.KG);

    @BeforeEach
    void setUp() {
        servico = new PontuacaoService(movs, regras, usuarios);
        when(usuarios.buscarParaAtualizar(1L)).thenReturn(Optional.of(u));
        when(movs.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void calculaPontosPelaQuantidadeValidada() {
        when(regras.findByTipoAtividadeAndMaterialIdAndAtivaTrue(RegraPontuacao.TipoAtividade.ENTREGA_MATERIAL, 10L)).thenReturn(List.of(Fixtures.regra(papel, "5", null, null)));
        var c = servico.calcularEntrega(1L, papel, new BigDecimal("4.9"), Instant.now());
        assertThat(c.pontos()).isEqualTo(24); // arredonda para baixo
        assertThat(c.limitado()).isFalse();
    }

    @Test
    void aplicaLimiteDoPeriodo() {
        when(regras.findByTipoAtividadeAndMaterialIdAndAtivaTrue(any(), eq(10L))).thenReturn(List.of(Fixtures.regra(papel, "10", 100, 30)));
        when(movs.pontosMaterialDesde(eq(1L), eq(10L), any())).thenReturn(80L);
        var c = servico.calcularEntrega(1L, papel, new BigDecimal("5"), Instant.now());
        assertThat(c.pontosBrutos()).isEqualTo(50);
        assertThat(c.pontos()).isEqualTo(20);
        assertThat(c.limitado()).isTrue();
    }

    @Test
    void semRegraVigenteNaoPontua() {
        RegraPontuacao r = Fixtures.regra(papel, "5", null, null);
        r.setVigenciaFim(LocalDate.now().minusDays(1));
        when(regras.findByTipoAtividadeAndMaterialIdAndAtivaTrue(any(), eq(10L))).thenReturn(List.of(r));
        assertThat(servico.calcularEntrega(1L, papel, BigDecimal.TEN, Instant.now()).pontos()).isZero();
    }

    @Test
    void debitoComSaldoInsuficienteENegado() {
        when(movs.saldo(1L)).thenReturn(50L);
        assertThatThrownBy(() -> servico.debitar(1L, 100, MovimentacaoPontos.Origem.RESGATE, 1L, "x", u))
                .isInstanceOfSatisfying(NegocioException.class, e -> assertThat(e.getCodigo()).isEqualTo("SALDO_INSUFICIENTE"));
        verify(movs, never()).saveAndFlush(any());
    }

    @Test
    void estornoInverteSinalEReferenciaOriginal() {
        MovimentacaoPontos original = new MovimentacaoPontos();
        original.setId(5L);
        original.setUsuario(u);
        original.setTipo(MovimentacaoPontos.Tipo.CREDITO);
        original.setPontos(30);
        original.setOrigemTipo(MovimentacaoPontos.Origem.ENTREGA);
        original.setOrigemId(7L);
        MovimentacaoPontos e = servico.estornar(original, "teste", u);
        assertThat(e.getTipo()).isEqualTo(MovimentacaoPontos.Tipo.ESTORNO);
        assertThat(e.getPontos()).isEqualTo(-30);
        assertThat(e.getReferencia()).isSameAs(original);
        assertThat(original.getPontos()).isEqualTo(30); // original intacto
    }

    @Test
    void estornoDuplicadoENegado() {
        MovimentacaoPontos original = new MovimentacaoPontos();
        original.setId(6L);
        original.setUsuario(u);
        original.setTipo(MovimentacaoPontos.Tipo.CREDITO);
        original.setPontos(30);
        when(movs.existsByReferenciaId(6L)).thenReturn(true);
        assertThatThrownBy(() -> servico.estornar(original, "x", u)).isInstanceOf(ConflitoException.class);
    }

    @Test
    void creditoComValidadeDefineExpiracao() {
        RegraPontuacao r = Fixtures.regra(papel, "5", null, null);
        r.setValidadeDias(365);
        MovimentacaoPontos m = servico.creditar(1L, 10, MovimentacaoPontos.Origem.ENTREGA, 1L, r, papel, "x", u);
        assertThat(m.getExpiraEm()).isAfter(Instant.now().plusSeconds(364L * 86400));
        assertThatThrownBy(() -> servico.creditar(1L, 0, MovimentacaoPontos.Origem.ENTREGA, 1L, r, papel, "x", u)).isInstanceOf(NegocioException.class);
    }
}
