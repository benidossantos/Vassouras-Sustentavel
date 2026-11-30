package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.ConflitoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.EntregaDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import br.vassouras.sustentavel.servico.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EntregaServiceTest {
    @Mock EntregaRepository entregas;
    @Mock PontoEntregaRepository pontos;
    @Mock UsuarioRepository usuarios;
    @Mock ValidacaoEntregaRepository validacoes;
    @Mock PesagemRepository pesagens;
    @Mock MaterialRepository materiais;
    @Mock AntifraudeService antifraude;
    @Mock PontuacaoService pontuacao;
    @Mock NotificacaoService notificacoes;
    @Mock AuditoriaService auditoria;
    EntregaService servico;

    Usuario cidadao = Fixtures.cidadao(1);
    Usuario fiscal = Fixtures.funcionario(2);
    Material papel = Fixtures.material(10, "PAPEL", Material.Unidade.KG);
    Material vidro = Fixtures.material(11, "VIDRO", Material.Unidade.KG);
    PontoEntrega ponto = Fixtures.ponto(1, -22.4039, -43.6626, 100, papel);

    @BeforeEach
    void setUp() {
        servico = new EntregaService(entregas, pontos, usuarios, validacoes, pesagens, materiais, antifraude, pontuacao, notificacoes, auditoria);
        when(usuarios.findById(1L)).thenReturn(Optional.of(cidadao));
        when(usuarios.findById(2L)).thenReturn(Optional.of(fiscal));
        when(pontos.findByQrToken(ponto.getQrToken())).thenReturn(Optional.of(ponto));
        when(materiais.getReferenceById(10L)).thenReturn(papel);
        when(materiais.findById(11L)).thenReturn(Optional.of(vidro));
        when(antifraude.avaliar(any(), any(), any(), any(), any(), any())).thenReturn(new AntifraudeService.Avaliacao(12, List.of()));
        when(antifraude.quantidadeMaximaPorItem()).thenReturn(500d);
        when(entregas.saveAndFlush(any())).thenAnswer(i -> { Entrega e = i.getArgument(0); e.setId(99L); return e; });
        when(validacoes.findByEntregaIdOrderByCriadoEm(anyLong())).thenReturn(List.of());
        when(pesagens.findByEntregaIdOrderByCriadoEm(anyLong())).thenReturn(List.of());
    }

    private RegistrarEntregaRequest req(String qr, String chave, long materialId, String qtd) {
        return new RegistrarEntregaRequest(qr, chave, -22.4040, -43.6626, 10d, List.of(new ItemRequest(materialId, new BigDecimal(qtd))));
    }

    @Test
    void extraiTokenDeUrlOuTextoPuro() {
        assertThat(EntregaService.extrairToken("http://x/registrar-entrega?pev=ABCDEFGHIJKLMNOPQRST")).isEqualTo("ABCDEFGHIJKLMNOPQRST");
        assertThat(EntregaService.extrairToken("ABCDEFGHIJKLMNOPQRST")).isEqualTo("ABCDEFGHIJKLMNOPQRST");
        assertThatThrownBy(() -> EntregaService.extrairToken("https://site-qualquer.com")).isInstanceOf(NegocioException.class);
    }

    @Test
    void qrCodeInvalidoNaoRegistra() {
        assertThatThrownBy(() -> servico.registrar(1L, req("TOKENINEXISTENTE12345", "chave-0001", 10, "1"), null, null))
                .isInstanceOfSatisfying(NegocioException.class, e -> assertThat(e.getCodigo()).isEqualTo("QR_INVALIDO"));
        verify(entregas, never()).saveAndFlush(any());
    }

    @Test
    void materialNaoAceitoPeloPonto() {
        assertThatThrownBy(() -> servico.registrar(1L, req(ponto.getQrToken(), "chave-0002", 11, "1"), null, null))
                .isInstanceOfSatisfying(NegocioException.class, e -> assertThat(e.getCodigo()).isEqualTo("MATERIAL_NAO_ACEITO"));
    }

    @Test
    void registroNuncaCreditaPontos() {
        EntregaDto dto = servico.registrar(1L, req(ponto.getQrToken(), "chave-0003", 10, "3"), "127.0.0.1", "teste");
        assertThat(dto.status()).isEqualTo("PENDENTE");
        assertThat(dto.pontosCreditados()).isZero();
        verifyNoInteractions(pontuacao);
    }

    @Test
    void mesmaChaveDeIdempotenciaNaoDuplica() {
        Entrega existente = Fixtures.entrega(50, cidadao, ponto, Entrega.Status.PENDENTE, papel, "3");
        when(entregas.findByUsuarioIdAndChaveIdempotencia(1L, "chave-0004")).thenReturn(Optional.of(existente));
        EntregaDto dto = servico.registrar(1L, req(ponto.getQrToken(), "chave-0004", 10, "3"), null, null);
        assertThat(dto.id()).isEqualTo(50L);
        verify(entregas, never()).saveAndFlush(any());
    }

    @Test
    void entregaSuspeitaVaiParaRevisao() {
        when(antifraude.avaliar(any(), any(), any(), any(), any(), any())).thenReturn(new AntifraudeService.Avaliacao(5, List.of("Baixa precisão")));
        EntregaDto dto = servico.registrar(1L, req(ponto.getQrToken(), "chave-0005", 10, "1"), null, null);
        assertThat(dto.status()).isEqualTo("EM_REVISAO");
    }

    @Test
    void aprovacaoCreditaComBaseNaQuantidadeValidada() {
        Entrega e = Fixtures.entrega(7, cidadao, ponto, Entrega.Status.PENDENTE, papel, "10");
        when(entregas.buscarParaAtualizar(7L)).thenReturn(Optional.of(e));
        when(entregas.findById(7L)).thenReturn(Optional.of(e));
        RegraPontuacao regra = Fixtures.regra(papel, "5", null, null);
        when(pontuacao.calcularEntrega(eq(1L), eq(papel), eq(new BigDecimal("4")), any())).thenReturn(new PontuacaoService.CalculoPontos(regra, 20, 20, false));
        servico.validar(7L, 2L, new ValidarRequest(Decisao.APROVAR, null, List.of(new ItemValidacao(700L, new BigDecimal("4")))));
        assertThat(e.getStatus()).isEqualTo(Entrega.Status.APROVADA);
        assertThat(e.getItens().get(0).getQuantidadeValidada()).isEqualByComparingTo("4");
        assertThat(e.getPontosCreditados()).isEqualTo(20);
        verify(pontuacao).creditar(eq(1L), eq(20), eq(MovimentacaoPontos.Origem.ENTREGA), eq(7L), eq(regra), eq(papel), anyString(), eq(fiscal));
    }

    @Test
    void entregaJaValidadaNaoGeraPontosNovamente() {
        Entrega e = Fixtures.entrega(8, cidadao, ponto, Entrega.Status.APROVADA, papel, "10");
        when(entregas.buscarParaAtualizar(8L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> servico.validar(8L, 2L, new ValidarRequest(Decisao.APROVAR, null, List.of(new ItemValidacao(800L, BigDecimal.ONE)))))
                .isInstanceOf(ConflitoException.class);
        verify(pontuacao, never()).creditar(anyLong(), anyInt(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void pontoComPesagemObrigatoriaExigePesagem() {
        ponto.setModoValidacao(PontoEntrega.ModoValidacao.PESAGEM);
        Entrega e = Fixtures.entrega(9, cidadao, ponto, Entrega.Status.PENDENTE, papel, "10");
        when(entregas.buscarParaAtualizar(9L)).thenReturn(Optional.of(e));
        when(pesagens.existsByEntregaId(9L)).thenReturn(false);
        assertThatThrownBy(() -> servico.validar(9L, 2L, new ValidarRequest(Decisao.APROVAR, null, List.of(new ItemValidacao(900L, BigDecimal.ONE)))))
                .isInstanceOfSatisfying(NegocioException.class, ex -> assertThat(ex.getCodigo()).isEqualTo("PESAGEM_OBRIGATORIA"));
    }

    @Test
    void recusaExigeJustificativa() {
        Entrega e = Fixtures.entrega(10, cidadao, ponto, Entrega.Status.PENDENTE, papel, "1");
        when(entregas.buscarParaAtualizar(10L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> servico.validar(10L, 2L, new ValidarRequest(Decisao.RECUSAR, " ", null))).isInstanceOf(NegocioException.class);
    }

    @Test
    void aprovarSuspeitaExigeJustificativa() {
        Entrega e = Fixtures.entrega(11, cidadao, ponto, Entrega.Status.EM_REVISAO, papel, "1");
        e.setSuspeita(true);
        when(entregas.buscarParaAtualizar(11L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> servico.validar(11L, 2L, new ValidarRequest(Decisao.APROVAR, null, List.of(new ItemValidacao(1100L, BigDecimal.ONE)))))
                .isInstanceOf(NegocioException.class).hasMessageContaining("justificativa");
    }

    @Test
    void estornoGeraLancamentosCompensatorios() {
        Entrega e = Fixtures.entrega(12, cidadao, ponto, Entrega.Status.APROVADA, papel, "1");
        when(entregas.buscarParaAtualizar(12L)).thenReturn(Optional.of(e));
        when(entregas.findById(12L)).thenReturn(Optional.of(e));
        MovimentacaoPontos credito = new MovimentacaoPontos();
        credito.setId(1L);
        credito.setPontos(20);
        when(pontuacao.lancamentosDaOrigem(MovimentacaoPontos.Origem.ENTREGA, 12L, MovimentacaoPontos.Tipo.CREDITO)).thenReturn(List.of(credito));
        servico.estornar(12L, 2L, "Material contaminado");
        verify(pontuacao).estornar(eq(credito), contains("Material contaminado"), eq(fiscal));
        assertThat(e.getStatus()).isEqualTo(Entrega.Status.ESTORNADA);
        ArgumentCaptor<ValidacaoEntrega> cap = ArgumentCaptor.forClass(ValidacaoEntrega.class);
        verify(validacoes).save(cap.capture());
        assertThat(cap.getValue().getDecisao()).isEqualTo("ESTORNADA");
    }

    @Test
    void estornoDeEntregaNaoAprovadaENegado() {
        Entrega e = Fixtures.entrega(13, cidadao, ponto, Entrega.Status.PENDENTE, papel, "1");
        when(entregas.buscarParaAtualizar(13L)).thenReturn(Optional.of(e));
        assertThatThrownBy(() -> servico.estornar(13L, 2L, "motivo qualquer")).isInstanceOf(ConflitoException.class);
    }
}
