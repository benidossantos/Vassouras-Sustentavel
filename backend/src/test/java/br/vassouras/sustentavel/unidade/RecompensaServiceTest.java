package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.ConflitoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.servico.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecompensaServiceTest {
    @Mock RegraPontuacaoRepository regras;
    @Mock ParceiroRepository parceiros;
    @Mock RecompensaRepository recompensas;
    @Mock ResgateRepository resgates;
    @Mock MaterialRepository materiais;
    @Mock UsuarioRepository usuarios;
    @Mock MovimentacaoPontosRepository movs;
    @Mock PontuacaoService pontuacao;
    @Mock NotificacaoService notificacoes;
    @Mock AuditoriaService auditoria;
    RecompensaService servico;
    Usuario u = Fixtures.cidadao(1);
    Recompensa brinde = new Recompensa();

    @BeforeEach
    void setUp() {
        servico = new RecompensaService(regras, parceiros, recompensas, resgates, materiais, usuarios, movs, pontuacao, notificacoes, auditoria);
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));
        when(usuarios.getReferenceById(anyLong())).thenReturn(u);
        brinde.setId(3L);
        brinde.setNome("Ecobag");
        brinde.setTipo(Recompensa.Tipo.BRINDE);
        brinde.setCustoPontos(100);
        brinde.setEstoque(2);
        brinde.setAtiva(true);
        when(recompensas.buscarParaAtualizar(3L)).thenReturn(Optional.of(brinde));
        when(resgates.saveAndFlush(any())).thenAnswer(i -> { Resgate r = i.getArgument(0); r.setId(40L); return r; });
    }

    @Test
    void resgateDebitaPontosEReduzEstoque() {
        servico.resgatar(1L, 3L);
        verify(pontuacao).debitar(eq(1L), eq(100), eq(MovimentacaoPontos.Origem.RESGATE), eq(40L), anyString(), eq(u));
        assertThat(brinde.getEstoque()).isEqualTo(1);
    }

    @Test
    void beneficioMunicipalSemRegulamentacaoFicaIndisponivel() {
        brinde.setTipo(Recompensa.Tipo.BENEFICIO_MUNICIPAL);
        brinde.setRequerRegulamentacao(true);
        assertThatThrownBy(() -> servico.resgatar(1L, 3L)).isInstanceOf(NegocioException.class).hasMessageContaining("regulamentação");
        verifyNoInteractions(pontuacao);
    }

    @Test
    void limitePorUsuario() {
        brinde.setLimitePorUsuario(1);
        when(resgates.countByUsuarioIdAndRecompensaIdAndStatusNot(1L, 3L, Resgate.Status.CANCELADO)).thenReturn(1L);
        assertThatThrownBy(() -> servico.resgatar(1L, 3L)).isInstanceOf(NegocioException.class).hasMessageContaining("limite");
    }

    @Test
    void cancelamentoDevolvePontosPorEstorno() {
        Resgate r = new Resgate();
        r.setId(40L);
        r.setCodigo("RSG-1");
        r.setUsuario(u);
        r.setRecompensa(brinde);
        r.setStatus(Resgate.Status.SOLICITADO);
        when(resgates.findById(40L)).thenReturn(Optional.of(r));
        MovimentacaoPontos debito = new MovimentacaoPontos();
        debito.setId(9L);
        when(pontuacao.lancamentosDaOrigem(MovimentacaoPontos.Origem.RESGATE, 40L, MovimentacaoPontos.Tipo.DEBITO)).thenReturn(List.of(debito));
        servico.cancelarResgate(40L, "Sem estoque físico", 2L, false);
        verify(pontuacao).estornar(eq(debito), contains("Sem estoque"), any());
        assertThat(r.getStatus()).isEqualTo(Resgate.Status.CANCELADO);
        assertThat(brinde.getEstoque()).isEqualTo(3);
    }

    @Test
    void transicaoInvalidaDeResgate() {
        Resgate r = new Resgate();
        r.setId(41L);
        r.setStatus(Resgate.Status.SOLICITADO);
        r.setUsuario(u);
        r.setRecompensa(brinde);
        when(resgates.findById(41L)).thenReturn(Optional.of(r));
        assertThatThrownBy(() -> servico.avancarResgate(41L, Resgate.Status.ENTREGUE, 2L)).isInstanceOf(ConflitoException.class);
    }
}
