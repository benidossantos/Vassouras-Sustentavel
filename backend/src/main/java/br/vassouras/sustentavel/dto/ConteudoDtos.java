package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public final class ConteudoDtos {
    private ConteudoDtos() {}

    public record NoticiaDto(Long id, String titulo, String slug, String resumo, String conteudo, String imagemUrl, String categoria,
                             boolean destaqueHome, String status, Instant publicadoEm, boolean dadoDemonstracao, Instant atualizadoEm) {
        public static NoticiaDto de(Noticia n) {
            return new NoticiaDto(n.getId(), n.getTitulo(), n.getSlug(), n.getResumo(), n.getConteudo(), n.getImagemUrl(), n.getCategoria().name(),
                    n.isDestaqueHome(), n.getStatus().name(), n.getPublicadoEm(), n.isDadoDemonstracao(), n.getAtualizadoEm());
        }
    }

    public record NoticiaRequest(@NotBlank @Size(max = 200) String titulo, @Size(max = 500) String resumo, @NotBlank @Size(max = 20000) String conteudo,
                                 @Size(max = 500) @Pattern(regexp = "^$|^(/|https://).*", message = "Use um caminho local (/...) ou URL https") String imagemUrl,
                                 @NotNull Noticia.Categoria categoria, Boolean destaqueHome, @NotNull Noticia.Status status) {}

    public record CampanhaDto(Long id, String titulo, String slug, String resumo, String descricao, String imagemUrl, LocalDate dataInicio,
                              LocalDate dataFim, int pontosParticipacao, Integer vagas, long inscritos, boolean destaqueHome, String status,
                              boolean vigente, boolean dadoDemonstracao) {
        public static CampanhaDto de(Campanha c, long inscritos) {
            return new CampanhaDto(c.getId(), c.getTitulo(), c.getSlug(), c.getResumo(), c.getDescricao(), c.getImagemUrl(), c.getDataInicio(),
                    c.getDataFim(), c.getPontosParticipacao(), c.getVagas(), inscritos, c.isDestaqueHome(), c.getStatus().name(),
                    c.vigente(LocalDate.now(br.vassouras.sustentavel.servico.PontuacaoService.FUSO)), c.isDadoDemonstracao());
        }
    }

    public record CampanhaRequest(@NotBlank @Size(max = 200) String titulo, @Size(max = 500) String resumo, @Size(max = 20000) String descricao,
                                  @Size(max = 500) @Pattern(regexp = "^$|^(/|https://).*", message = "Use um caminho local (/...) ou URL https") String imagemUrl,
                                  @NotNull LocalDate dataInicio, @NotNull LocalDate dataFim, @NotNull @PositiveOrZero Integer pontosParticipacao,
                                  @Positive Integer vagas, Boolean destaqueHome, @NotNull Campanha.Status status) {}

    public record ParticipacaoDto(Long id, Long campanhaId, String campanha, Long usuarioId, String usuarioNome, String status, Instant confirmadoEm, Instant criadoEm) {
        public static ParticipacaoDto de(CampanhaParticipacao p) {
            return new ParticipacaoDto(p.getId(), p.getCampanha().getId(), p.getCampanha().getTitulo(), p.getUsuario().getId(),
                    p.getUsuario().getNome(), p.getStatus().name(), p.getConfirmadoEm(), p.getCriadoEm());
        }
    }
}
