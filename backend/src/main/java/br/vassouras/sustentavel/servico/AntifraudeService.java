package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.Geo;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.Entrega;
import br.vassouras.sustentavel.dominio.PontoEntrega;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.repositorio.EntregaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Regras antifraude do registro de entregas.
 * O QR Code apenas identifica o ponto; a localização enviada pelo navegador é tratada como indício,
 * nunca como prova. Por isso toda entrega depende de validação humana ou pesagem para gerar pontos.
 */
@Service
public class AntifraudeService {
    private final EntregaRepository entregas;
    private final AppProperties.Antifraude cfg;

    public AntifraudeService(EntregaRepository entregas, AppProperties props) {
        this.entregas = entregas;
        this.cfg = props.getAntifraude();
    }

    public record Avaliacao(double distanciaMetros, List<String> motivosSuspeita) {
        public boolean suspeita() {
            return !motivosSuspeita.isEmpty();
        }
    }

    public Avaliacao avaliar(Usuario usuario, PontoEntrega ponto, Double lat, Double lon, Double precisao, Instant agora) {
        if (!ponto.habilitadoParaRegistro()) {
            throw new NegocioException("PONTO_INATIVO", "Este ponto de entrega não está ativo para registro de entregas.");
        }
        if (usuario.getEntregasBloqueadasAte() != null && usuario.getEntregasBloqueadasAte().isAfter(agora)) {
            throw new NegocioException("ENTREGAS_BLOQUEADAS", "Registros de entrega temporariamente bloqueados para revisão. Procure a Prefeitura se precisar de ajuda.");
        }
        if (!Geo.coordenadaValida(lat, lon)) {
            throw new NegocioException("LOCALIZACAO_OBRIGATORIA", "É necessário autorizar a localização para registrar a entrega.");
        }
        double distancia = Geo.distanciaMetros(lat, lon, ponto.getLatitude().doubleValue(), ponto.getLongitude().doubleValue());
        if (distancia > ponto.getRaioMetros()) {
            throw new NegocioException("FORA_DO_RAIO", String.format("Você está a %.0f m do ponto. Aproxime-se (raio permitido: %d m).", distancia, ponto.getRaioMetros()));
        }
        long ultimas24h = entregas.countByUsuarioIdAndCriadoEmAfter(usuario.getId(), agora.minus(24, ChronoUnit.HOURS));
        if (ultimas24h >= cfg.getMaxEntregasPorDia()) {
            throw new NegocioException("LIMITE_DIARIO", "Limite de " + cfg.getMaxEntregasPorDia() + " registros de entrega em 24 horas atingido.");
        }
        Instant janelaPonto = agora.minus(cfg.getIntervaloMinimoMesmoPontoMinutos(), ChronoUnit.MINUTES);
        if (entregas.existsByUsuarioIdAndPontoIdAndCriadoEmAfterAndStatusNot(usuario.getId(), ponto.getId(), janelaPonto, Entrega.Status.RECUSADA)) {
            throw new NegocioException("ENTREGA_REPETIDA", "Você já registrou uma entrega neste ponto recentemente. Aguarde " + cfg.getIntervaloMinimoMesmoPontoMinutos() + " minutos.");
        }

        List<String> motivos = new ArrayList<>();
        if (precisao == null) {
            motivos.add("Precisão da localização não informada");
        } else if (precisao <= 0) {
            motivos.add("Precisão da localização inválida (possível simulação)");
        } else if (precisao > cfg.getPrecisaoMaximaMetros()) {
            motivos.add(String.format("Baixa precisão do GPS (%.0f m)", precisao));
        }
        if (escala6(lat).equals(escala6(ponto.getLatitude().doubleValue())) && escala6(lon).equals(escala6(ponto.getLongitude().doubleValue()))) {
            motivos.add("Coordenadas idênticas às cadastradas do ponto (possível simulação)");
        }
        entregas.findFirstByUsuarioIdOrderByCriadoEmDesc(usuario.getId()).ifPresent(ultima -> {
            if (ultima.getLatitude() == null || ultima.getPonto().getId().equals(ponto.getId())) return;
            double km = Geo.distanciaMetros(lat, lon, ultima.getLatitude().doubleValue(), ultima.getLongitude().doubleValue()) / 1000d;
            double horas = Math.max(Duration.between(ultima.getCriadoEm(), agora).toSeconds(), 1) / 3600d;
            if (km / horas > cfg.getVelocidadeMaximaKmh()) {
                motivos.add(String.format("Deslocamento incompatível desde a última entrega (%.1f km em %.0f min)", km, horas * 60));
            }
        });
        return new Avaliacao(distancia, motivos);
    }

    /** Verifica se o usuário acumulou suspeitas suficientes para bloqueio temporário. */
    public boolean deveBloquear(Usuario usuario, Instant agora) {
        long suspeitas = entregas.countByUsuarioIdAndSuspeitaTrueAndCriadoEmAfter(usuario.getId(), agora.minus(cfg.getJanelaSuspeitasDias(), ChronoUnit.DAYS));
        return suspeitas >= cfg.getSuspeitasParaBloqueio();
    }

    public Instant fimBloqueio(Instant agora) {
        return agora.plus(cfg.getHorasBloqueio(), ChronoUnit.HOURS);
    }

    public double quantidadeMaximaPorItem() {
        return cfg.getQuantidadeMaximaPorItem();
    }

    private static BigDecimal escala6(double v) {
        return BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP);
    }
}
