package br.vassouras.sustentavel.unidade;

import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.repositorio.EntregaRepository;
import br.vassouras.sustentavel.servico.AntifraudeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AntifraudeServiceTest {
    @Mock EntregaRepository entregas;
    AntifraudeService af;
    Usuario u = Fixtures.cidadao(1);
    Material papel = Fixtures.material(1, "PAPEL", Material.Unidade.KG);
    PontoEntrega ponto = Fixtures.ponto(1, -22.4039, -43.6626, 100, papel);
    Instant agora = Instant.now();

    @BeforeEach
    void setUp() {
        af = new AntifraudeService(entregas, Fixtures.props());
        when(entregas.findFirstByUsuarioIdOrderByCriadoEmDesc(anyLong())).thenReturn(Optional.empty());
    }

    private String codigo(Runnable r) {
        try {
            r.run();
            return null;
        } catch (NegocioException e) {
            return e.getCodigo();
        }
    }

    @Test
    void pontoInativoBloqueiaRegistro() {
        ponto.setStatus(PontoEntrega.Status.INATIVO);
        assertThat(codigo(() -> af.avaliar(u, ponto, -22.4040, -43.6626, 10d, agora))).isEqualTo("PONTO_INATIVO");
    }

    @Test
    void usuarioForaDoRaio() {
        // ~550 m ao sul
        assertThat(codigo(() -> af.avaliar(u, ponto, -22.4089, -43.6626, 10d, agora))).isEqualTo("FORA_DO_RAIO");
    }

    @Test
    void localizacaoAusente() {
        assertThat(codigo(() -> af.avaliar(u, ponto, null, null, 10d, agora))).isEqualTo("LOCALIZACAO_OBRIGATORIA");
    }

    @Test
    void limiteDeRegistrosAtingido() {
        when(entregas.countByUsuarioIdAndCriadoEmAfter(eq(1L), any())).thenReturn(5L);
        assertThat(codigo(() -> af.avaliar(u, ponto, -22.4040, -43.6626, 10d, agora))).isEqualTo("LIMITE_DIARIO");
    }

    @Test
    void entregaRepetidaNoMesmoPonto() {
        when(entregas.existsByUsuarioIdAndPontoIdAndCriadoEmAfterAndStatusNot(eq(1L), eq(1L), any(), eq(Entrega.Status.RECUSADA))).thenReturn(true);
        assertThat(codigo(() -> af.avaliar(u, ponto, -22.4040, -43.6626, 10d, agora))).isEqualTo("ENTREGA_REPETIDA");
    }

    @Test
    void usuarioComEntregasBloqueadas() {
        u.setEntregasBloqueadasAte(agora.plus(2, ChronoUnit.HOURS));
        assertThat(codigo(() -> af.avaliar(u, ponto, -22.4040, -43.6626, 10d, agora))).isEqualTo("ENTREGAS_BLOQUEADAS");
    }

    @Test
    void dentroDoRaioSemSuspeita() {
        var av = af.avaliar(u, ponto, -22.4040, -43.6626, 12d, agora);
        assertThat(av.distanciaMetros()).isLessThan(100);
        assertThat(av.suspeita()).isFalse();
    }

    @Test
    void coordenadasIdenticasEPrecisaoRuimSaoSuspeitas() {
        var av = af.avaliar(u, ponto, -22.4039, -43.6626, 400d, agora);
        assertThat(av.suspeita()).isTrue();
        assertThat(av.motivosSuspeita()).anyMatch(m -> m.contains("idênticas")).anyMatch(m -> m.contains("precisão"));
    }

    @Test
    void deslocamentoImpossivelESuspeito() {
        PontoEntrega outro = Fixtures.ponto(2, -22.9, -43.2, 100, papel);
        Entrega ultima = Fixtures.entrega(9, u, outro, Entrega.Status.PENDENTE, papel, "1");
        ultima.setLatitude(BigDecimal.valueOf(-22.9));
        ultima.setLongitude(BigDecimal.valueOf(-43.2));
        ultima.setCriadoEm(agora.minus(5, ChronoUnit.MINUTES));
        when(entregas.findFirstByUsuarioIdOrderByCriadoEmDesc(1L)).thenReturn(Optional.of(ultima));
        var av = af.avaliar(u, ponto, -22.4040, -43.6626, 10d, agora);
        assertThat(av.motivosSuspeita()).anyMatch(m -> m.contains("Deslocamento"));
    }

    @Test
    void bloqueioAposSuspeitasRepetidas() {
        when(entregas.countByUsuarioIdAndSuspeitaTrueAndCriadoEmAfter(eq(1L), any())).thenReturn(3L);
        assertThat(af.deveBloquear(u, agora)).isTrue();
    }
}
