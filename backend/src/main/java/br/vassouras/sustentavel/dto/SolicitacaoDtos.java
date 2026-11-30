package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class SolicitacaoDtos {
    private SolicitacaoDtos() {}

    public record SolicitacaoRequest(@NotNull Solicitacao.Tipo tipo, @NotBlank @Size(min = 5, max = 200) String titulo,
                                     @NotBlank @Size(min = 10, max = 5000) String descricao, Long bairroId, Long pontoId,
                                     @Size(max = 255) String endereco, @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
                                     @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {}

    public record AnexoDto(Long id, String nomeOriginal, String contentType, long tamanhoBytes, Instant criadoEm) {
        public static AnexoDto de(Anexo a) {
            return new AnexoDto(a.getId(), a.getNomeOriginal(), a.getContentType(), a.getTamanhoBytes(), a.getCriadoEm());
        }
    }

    public record HistoricoDto(Long id, String autor, String statusAnterior, String statusNovo, String mensagem, boolean visivelCidadao, Instant criadoEm) {
        public static HistoricoDto de(SolicitacaoHistorico h, boolean ocultarAutor) {
            return new HistoricoDto(h.getId(), ocultarAutor && h.getAutor().getTipo() == Usuario.Tipo.FUNCIONARIO ? "Prefeitura de Vassouras" : h.getAutor().getNome(),
                    h.getStatusAnterior(), h.getStatusNovo(), h.getMensagem(), h.isVisivelCidadao(), h.getCriadoEm());
        }
    }

    public record SolicitacaoDto(Long id, String protocolo, String tipo, String titulo, String descricao, Long bairroId, String bairro,
                                 Long pontoId, String ponto, String endereco, BigDecimal latitude, BigDecimal longitude, String prioridade,
                                 String classificacao, String status, Long responsavelId, String responsavel, String solicitante,
                                 Instant criadoEm, Instant atualizadoEm, List<AnexoDto> anexos, List<HistoricoDto> historico) {
        public static SolicitacaoDto de(Solicitacao s, List<AnexoDto> anexos, List<HistoricoDto> historico, boolean visaoAdmin) {
            return new SolicitacaoDto(s.getId(), s.getProtocolo(), s.getTipo().name(), s.getTitulo(), s.getDescricao(),
                    s.getBairro() == null ? null : s.getBairro().getId(), s.getBairro() == null ? null : s.getBairro().getNome(),
                    s.getPonto() == null ? null : s.getPonto().getId(), s.getPonto() == null ? null : s.getPonto().getNome(),
                    s.getEndereco(), s.getLatitude(), s.getLongitude(), s.getPrioridade().name(), s.getClassificacao(), s.getStatus().name(),
                    visaoAdmin && s.getResponsavel() != null ? s.getResponsavel().getId() : null,
                    visaoAdmin && s.getResponsavel() != null ? s.getResponsavel().getNome() : null,
                    visaoAdmin ? s.getUsuario().getNome() : null,
                    s.getCriadoEm(), s.getAtualizadoEm(), anexos, historico);
        }
    }

    public record AtualizarSolicitacaoRequest(Solicitacao.Status status, Solicitacao.Prioridade prioridade, @Size(max = 100) String classificacao,
                                              Long responsavelId, @Size(max = 5000) String mensagem, Boolean visivelCidadao) {}
}
