package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class PontuacaoDtos {
    private PontuacaoDtos() {}

    public record MovimentacaoDto(Long id, String tipo, int pontos, String origemTipo, Long origemId, String material, String descricao,
                                  Long referenciaId, Instant expiraEm, Instant criadoEm) {
        public static MovimentacaoDto de(MovimentacaoPontos m) {
            return new MovimentacaoDto(m.getId(), m.getTipo().name(), m.getPontos(), m.getOrigemTipo().name(), m.getOrigemId(),
                    m.getMaterial() == null ? null : m.getMaterial().getNome(), m.getDescricao(),
                    m.getReferencia() == null ? null : m.getReferencia().getId(), m.getExpiraEm(), m.getCriadoEm());
        }
    }

    public record RegraDto(Long id, String codigo, String nome, String tipoAtividade, Long materialId, String material, BigDecimal pontosPorUnidade,
                           String unidade, Integer limitePontosPeriodo, Integer periodoLimiteDias, Integer validadeDias,
                           LocalDate vigenciaInicio, LocalDate vigenciaFim, boolean ativa) {
        public static RegraDto de(RegraPontuacao r) {
            return new RegraDto(r.getId(), r.getCodigo(), r.getNome(), r.getTipoAtividade().name(),
                    r.getMaterial() == null ? null : r.getMaterial().getId(), r.getMaterial() == null ? null : r.getMaterial().getNome(),
                    r.getPontosPorUnidade(), r.getMaterial() == null ? null : r.getMaterial().getUnidadeMedida().name(),
                    r.getLimitePontosPeriodo(), r.getPeriodoLimiteDias(), r.getValidadeDias(), r.getVigenciaInicio(), r.getVigenciaFim(), r.isAtiva());
        }
    }

    public record RegraRequest(@NotBlank @Size(max = 40) String codigo, @NotBlank @Size(max = 150) String nome,
                               @NotNull RegraPontuacao.TipoAtividade tipoAtividade, Long materialId,
                               @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal pontosPorUnidade,
                               @Positive Integer limitePontosPeriodo, @Positive Integer periodoLimiteDias, @Positive Integer validadeDias,
                               LocalDate vigenciaInicio, LocalDate vigenciaFim, Boolean ativa) {}

    public record ParceiroDto(Long id, String nome, String cnpj, String contato, String telefone, String email, String endereco, boolean ativo, boolean dadoDemonstracao) {
        public static ParceiroDto de(Parceiro p) {
            return p == null ? null : new ParceiroDto(p.getId(), p.getNome(), p.getCnpj(), p.getContato(), p.getTelefone(), p.getEmail(),
                    p.getEndereco(), p.isAtivo(), p.isDadoDemonstracao());
        }
    }

    public record ParceiroRequest(@NotBlank @Size(max = 150) String nome, @Pattern(regexp = "^$|^\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}$", message = "CNPJ inválido") String cnpj,
                                  @Size(max = 150) String contato, @Size(max = 20) String telefone, @Email @Size(max = 180) String email,
                                  @Size(max = 255) String endereco, Boolean ativo) {}

    public record RecompensaDto(Long id, String nome, String descricao, String tipo, int custoPontos, Integer estoque, Integer limitePorUsuario,
                                ParceiroDto parceiro, String imagemUrl, boolean requerRegulamentacao, String regulamentacaoRef,
                                boolean ativa, boolean disponivel, boolean dadoDemonstracao) {
        public static RecompensaDto de(Recompensa r) {
            return new RecompensaDto(r.getId(), r.getNome(), r.getDescricao(), r.getTipo().name(), r.getCustoPontos(), r.getEstoque(),
                    r.getLimitePorUsuario(), ParceiroDto.de(r.getParceiro()), r.getImagemUrl(), r.isRequerRegulamentacao(),
                    r.getRegulamentacaoRef(), r.isAtiva(), r.disponivelParaResgate(), r.isDadoDemonstracao());
        }
    }

    public record RecompensaRequest(@NotBlank @Size(max = 150) String nome, @Size(max = 1000) String descricao, @NotNull Recompensa.Tipo tipo,
                                    @NotNull @Positive Integer custoPontos, @PositiveOrZero Integer estoque, @Positive Integer limitePorUsuario,
                                    Long parceiroId, @Size(max = 500) String imagemUrl, @Size(max = 255) String regulamentacaoRef, Boolean ativa) {}

    public record ResgateDto(Long id, String codigo, Long usuarioId, String usuarioNome, Long recompensaId, String recompensa, int custoPontos,
                             String status, String justificativa, Instant analisadoEm, Instant criadoEm) {
        public static ResgateDto de(Resgate r) {
            return new ResgateDto(r.getId(), r.getCodigo(), r.getUsuario().getId(), r.getUsuario().getNome(), r.getRecompensa().getId(),
                    r.getRecompensa().getNome(), r.getCustoPontos(), r.getStatus().name(), r.getJustificativa(), r.getAnalisadoEm(), r.getCriadoEm());
        }
    }

    public record CreditoAtividadeRequest(@NotNull Long usuarioId, @NotNull Long regraId, @NotNull @Positive @Digits(integer = 6, fraction = 3) BigDecimal quantidade,
                                          @NotBlank @Size(max = 300) String descricao) {}

    public record AjusteRequest(@NotNull Long movimentacaoId, @NotBlank @Size(min = 5, max = 300) String motivo) {}
}
