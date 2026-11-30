package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class CatalogoDtos {
    private CatalogoDtos() {}

    // ---------------- Bairros ----------------
    public record BairroDto(Long id, String codigo, String nome, String regiao, String zona, BigDecimal latitude, BigDecimal longitude, boolean ativo) {
        public static BairroDto de(Bairro b) {
            return b == null ? null : new BairroDto(b.getId(), b.getCodigo(), b.getNome(), b.getRegiao(), b.getZona(), b.getLatitude(), b.getLongitude(), b.isAtivo());
        }
    }

    public record BairroRequest(
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use apenas letras, números, _ ou -") String codigo,
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 80) String regiao,
            @Pattern(regexp = "URBANA|RURAL") String zona,
            @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
            Boolean ativo) {}

    // ---------------- Materiais ----------------
    public record MaterialDto(Long id, String codigo, String nome, String categoria, String descricao, String orientacoesDescarte,
                              String unidadeMedida, String palavrasChave, boolean ativo) {
        public static MaterialDto de(Material m) {
            return new MaterialDto(m.getId(), m.getCodigo(), m.getNome(), m.getCategoria().name(), m.getDescricao(), m.getOrientacoesDescarte(),
                    m.getUnidadeMedida().name(), m.getPalavrasChave(), m.isAtivo());
        }
    }

    public record MaterialResumo(Long id, String codigo, String nome, String categoria, String unidadeMedida) {
        public static MaterialResumo de(Material m) {
            return new MaterialResumo(m.getId(), m.getCodigo(), m.getNome(), m.getCategoria().name(), m.getUnidadeMedida().name());
        }

        public static List<MaterialResumo> lista(Set<Material> ms) {
            return ms.stream().filter(Material::isAtivo).sorted(Comparator.comparing(Material::getNome)).map(MaterialResumo::de).toList();
        }
    }

    public record MaterialRequest(
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use apenas letras, números, _ ou -") String codigo,
            @NotBlank @Size(max = 120) String nome,
            @NotNull Material.Categoria categoria,
            @Size(max = 1000) String descricao,
            @Size(max = 5000) String orientacoesDescarte,
            @NotNull Material.Unidade unidadeMedida,
            @Size(max = 500) String palavrasChave,
            Boolean ativo) {}

    // ---------------- Pontos de entrega ----------------
    public record PontoPublicoDto(Long id, String codigo, String nome, String tipo, String descricao, String endereco, BairroDto bairro,
                                  BigDecimal latitude, BigDecimal longitude, String horarioFuncionamento, String telefone, String status,
                                  boolean aceitaRegistro, boolean dadoDemonstracao, List<MaterialResumo> materiais) {
        public static PontoPublicoDto de(PontoEntrega p) {
            return new PontoPublicoDto(p.getId(), p.getCodigo(), p.getNome(), p.getTipo().name(), p.getDescricao(), p.getEndereco(),
                    BairroDto.de(p.getBairro()), p.getLatitude(), p.getLongitude(), p.getHorarioFuncionamento(), p.getTelefone(),
                    p.getStatus().name(), p.habilitadoParaRegistro(), p.isDadoDemonstracao(), MaterialResumo.lista(p.getMateriais()));
        }
    }

    public record PontoAdminDto(Long id, String codigo, String nome, String tipo, String descricao, String endereco, BairroDto bairro,
                                BigDecimal latitude, BigDecimal longitude, int raioMetros, String horarioFuncionamento, String telefone,
                                String responsavel, String modoValidacao, boolean aceitaRegistro, String status, boolean dadoDemonstracao,
                                List<MaterialResumo> materiais, Instant criadoEm, Instant atualizadoEm) {
        public static PontoAdminDto de(PontoEntrega p) {
            return new PontoAdminDto(p.getId(), p.getCodigo(), p.getNome(), p.getTipo().name(), p.getDescricao(), p.getEndereco(),
                    BairroDto.de(p.getBairro()), p.getLatitude(), p.getLongitude(), p.getRaioMetros(), p.getHorarioFuncionamento(),
                    p.getTelefone(), p.getResponsavel(), p.getModoValidacao().name(), p.isAceitaRegistro(), p.getStatus().name(),
                    p.isDadoDemonstracao(), MaterialResumo.lista(p.getMateriais()), p.getCriadoEm(), p.getAtualizadoEm());
        }
    }

    public record PontoRequest(
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Use apenas letras, números, _ ou -") String codigo,
            @NotBlank @Size(max = 150) String nome,
            @NotNull PontoEntrega.Tipo tipo,
            @Size(max = 1000) String descricao,
            @NotBlank @Size(max = 255) String endereco,
            @NotNull Long bairroId,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
            @NotNull @Min(10) @Max(5000) Integer raioMetros,
            @Size(max = 255) String horarioFuncionamento,
            @Size(max = 20) String telefone,
            @Size(max = 150) String responsavel,
            @NotNull PontoEntrega.ModoValidacao modoValidacao,
            Boolean aceitaRegistro,
            @NotNull PontoEntrega.Status status,
            @NotNull List<Long> materialIds) {}

    // ---------------- Coleta ----------------
    public record VeiculoDto(Long id, String codigo, String placa, String modelo, String tipo, BigDecimal capacidadeKg, boolean ativo) {
        public static VeiculoDto de(Veiculo v) {
            return v == null ? null : new VeiculoDto(v.getId(), v.getCodigo(), v.getPlaca(), v.getModelo(), v.getTipo(), v.getCapacidadeKg(), v.isAtivo());
        }
    }

    public record VeiculoRequest(@NotBlank @Size(max = 40) String codigo, @NotBlank @Pattern(regexp = "^[A-Za-z]{3}-?\\d[A-Za-z0-9]\\d{2}$", message = "Placa inválida") String placa,
                                 @Size(max = 120) String modelo, @Size(max = 60) String tipo, @PositiveOrZero BigDecimal capacidadeKg, Boolean ativo) {}

    public record EquipeDto(Long id, String codigo, String nome, String responsavel, String telefone, Integer quantidadeMembros, boolean ativo) {
        public static EquipeDto de(Equipe e) {
            return e == null ? null : new EquipeDto(e.getId(), e.getCodigo(), e.getNome(), e.getResponsavel(), e.getTelefone(), e.getQuantidadeMembros(), e.isAtivo());
        }
    }

    public record EquipeRequest(@NotBlank @Size(max = 40) String codigo, @NotBlank @Size(max = 120) String nome, @Size(max = 150) String responsavel,
                                @Size(max = 20) String telefone, @PositiveOrZero Integer quantidadeMembros, Boolean ativo) {}

    public record RotaDto(Long id, String codigo, String nome, String descricao, String tipoColeta, boolean ativo, List<BairroDto> bairros) {
        public static RotaDto de(Rota r) {
            return r == null ? null : new RotaDto(r.getId(), r.getCodigo(), r.getNome(), r.getDescricao(), r.getTipoColeta().name(), r.isAtivo(),
                    r.getBairros().stream().sorted(Comparator.comparing(Bairro::getNome)).map(BairroDto::de).toList());
        }
    }

    public record RotaRequest(@NotBlank @Size(max = 40) String codigo, @NotBlank @Size(max = 150) String nome, @Size(max = 1000) String descricao,
                              @NotNull Rota.TipoColeta tipoColeta, Boolean ativo, @NotNull List<Long> bairroIds) {}

    public record ProgramacaoDto(Long id, String codigo, RotaDto rota, int diaSemana, LocalTime horaInicio, LocalTime horaFim,
                                 EquipeDto equipe, VeiculoDto veiculo, String status, String observacao, LocalDate vigenciaInicio,
                                 LocalDate vigenciaFim, List<MaterialResumo> materiais) {
        public static ProgramacaoDto de(ProgramacaoColeta p) {
            return new ProgramacaoDto(p.getId(), p.getCodigo(), RotaDto.de(p.getRota()), p.getDiaSemana(), p.getHoraInicio(), p.getHoraFim(),
                    EquipeDto.de(p.getEquipe()), VeiculoDto.de(p.getVeiculo()), p.getStatus().name(), p.getObservacao(),
                    p.getVigenciaInicio(), p.getVigenciaFim(), MaterialResumo.lista(p.getMateriais()));
        }
    }

    /** Versão pública da programação: sem equipe/veículo. */
    public record ProgramacaoPublicaDto(Long id, String rota, String tipoColeta, int diaSemana, LocalTime horaInicio, LocalTime horaFim,
                                        String status, String observacao, List<BairroDto> bairros, List<MaterialResumo> materiais) {
        public static ProgramacaoPublicaDto de(ProgramacaoColeta p) {
            return new ProgramacaoPublicaDto(p.getId(), p.getRota().getNome(), p.getRota().getTipoColeta().name(), p.getDiaSemana(),
                    p.getHoraInicio(), p.getHoraFim(), p.getStatus().name(), p.getObservacao(),
                    p.getRota().getBairros().stream().sorted(Comparator.comparing(Bairro::getNome)).map(BairroDto::de).toList(),
                    MaterialResumo.lista(p.getMateriais()));
        }
    }

    public record ProgramacaoRequest(@NotBlank @Size(max = 40) String codigo, @NotNull Long rotaId, @NotNull @Min(1) @Max(7) Integer diaSemana,
                                     LocalTime horaInicio, LocalTime horaFim, Long equipeId, Long veiculoId, @NotNull ProgramacaoColeta.Status status,
                                     @Size(max = 500) String observacao, LocalDate vigenciaInicio, LocalDate vigenciaFim, @NotNull List<Long> materialIds) {}

    public record ComunicadoDto(Long id, String titulo, String mensagem, Long rotaId, String rota, Long bairroId, String bairro,
                                LocalDate dataInicio, LocalDate dataFim, boolean ativo, Instant criadoEm) {
        public static ComunicadoDto de(ComunicadoColeta c) {
            return new ComunicadoDto(c.getId(), c.getTitulo(), c.getMensagem(),
                    c.getRota() == null ? null : c.getRota().getId(), c.getRota() == null ? null : c.getRota().getNome(),
                    c.getBairro() == null ? null : c.getBairro().getId(), c.getBairro() == null ? null : c.getBairro().getNome(),
                    c.getDataInicio(), c.getDataFim(), c.isAtivo(), c.getCriadoEm());
        }
    }

    public record ComunicadoRequest(@NotBlank @Size(max = 200) String titulo, @NotBlank @Size(max = 5000) String mensagem, Long rotaId, Long bairroId,
                                    @NotNull LocalDate dataInicio, LocalDate dataFim, Boolean ativo) {}

    public record RegistroColetaDto(Long id, String codigo, LocalDate dataColeta, String rota, String bairro, String ponto, String material,
                                    BigDecimal quantidade, String unidade, String tipoQuantidade, String origem, String observacao) {
        public static RegistroColetaDto de(RegistroColeta r) {
            return new RegistroColetaDto(r.getId(), r.getCodigo(), r.getDataColeta(),
                    r.getRota() == null ? null : r.getRota().getNome(), r.getBairro() == null ? null : r.getBairro().getNome(),
                    r.getPonto() == null ? null : r.getPonto().getNome(), r.getMaterial().getNome(), r.getQuantidade(),
                    r.getMaterial().getUnidadeMedida().name(), r.getTipoQuantidade(), r.getOrigem(), r.getObservacao());
        }
    }

    public record RegistroColetaRequest(@NotNull LocalDate dataColeta, Long rotaId, Long bairroId, Long pontoId, @NotNull Long materialId,
                                        @NotNull @PositiveOrZero BigDecimal quantidade, @NotNull @Pattern(regexp = "DECLARADA|VALIDADA|PESADA") String tipoQuantidade,
                                        @Size(max = 500) String observacao) {}

    /** Resultado da busca "Onde descartar?". */
    public record ResultadoBusca(List<MaterialDto> materiais, List<PontoPublicoDto> pontos) {}
}
