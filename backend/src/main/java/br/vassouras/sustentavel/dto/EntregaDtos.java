package br.vassouras.sustentavel.dto;

import br.vassouras.sustentavel.dominio.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class EntregaDtos {
    private EntregaDtos() {}

    public record ItemRequest(@NotNull Long materialId, @NotNull @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero") @Digits(integer = 6, fraction = 3) BigDecimal quantidade) {}

    public record RegistrarEntregaRequest(
            @NotBlank(message = "QR Code obrigatório") @Size(max = 300) String qrCode,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^[A-Za-z0-9-]+$") String chaveIdempotencia,
            @NotNull(message = "Localização obrigatória") Double latitude,
            @NotNull(message = "Localização obrigatória") Double longitude,
            Double precisaoMetros,
            @NotEmpty(message = "Selecione ao menos um material") @Size(max = 15) List<@Valid ItemRequest> itens) {}

    public record ItemDto(Long id, Long materialId, String material, String unidade, BigDecimal quantidadeDeclarada, BigDecimal quantidadeValidada, int pontos) {
        public static ItemDto de(EntregaItem i) {
            return new ItemDto(i.getId(), i.getMaterial().getId(), i.getMaterial().getNome(), i.getMaterial().getUnidadeMedida().name(),
                    i.getQuantidadeDeclarada(), i.getQuantidadeValidada(), i.getPontos());
        }
    }

    public record EntregaDto(Long id, String codigo, Long pontoId, String ponto, String status, int pontosCreditados,
                             BigDecimal distanciaMetros, Instant criadoEm, Instant atualizadoEm, String justificativa, List<ItemDto> itens) {
        public static EntregaDto de(Entrega e, String justificativa) {
            return new EntregaDto(e.getId(), e.getCodigo(), e.getPonto().getId(), e.getPonto().getNome(), e.getStatus().name(),
                    e.getPontosCreditados(), e.getDistanciaMetros(), e.getCriadoEm(), e.getAtualizadoEm(), justificativa,
                    e.getItens().stream().map(ItemDto::de).toList());
        }
    }

    public record EntregaAdminDto(Long id, String codigo, Long usuarioId, String usuarioNome, Long pontoId, String ponto, String bairro,
                                  String modoValidacao, String status, boolean suspeita, String motivosSuspeita, BigDecimal latitude,
                                  BigDecimal longitude, BigDecimal precisaoMetros, BigDecimal distanciaMetros, int pontosCreditados,
                                  Instant criadoEm, List<ItemDto> itens) {
        public static EntregaAdminDto de(Entrega e) {
            return new EntregaAdminDto(e.getId(), e.getCodigo(), e.getUsuario().getId(), e.getUsuario().getNome(), e.getPonto().getId(),
                    e.getPonto().getNome(), e.getPonto().getBairro().getNome(), e.getPonto().getModoValidacao().name(), e.getStatus().name(),
                    e.isSuspeita(), e.getMotivosSuspeita(), e.getLatitude(), e.getLongitude(), e.getPrecisaoMetros(), e.getDistanciaMetros(),
                    e.getPontosCreditados(), e.getCriadoEm(), e.getItens().stream().map(ItemDto::de).toList());
        }
    }

    public record ValidacaoDto(Long id, String validador, String decisao, String justificativa, Instant criadoEm) {
        public static ValidacaoDto de(ValidacaoEntrega v) {
            return new ValidacaoDto(v.getId(), v.getValidador().getNome(), v.getDecisao(), v.getJustificativa(), v.getCriadoEm());
        }
    }

    public record PesagemDto(Long id, Long materialId, String material, BigDecimal pesoKg, String responsavel, String equipamento, String observacao, Instant criadoEm) {
        public static PesagemDto de(Pesagem p) {
            return new PesagemDto(p.getId(), p.getMaterial().getId(), p.getMaterial().getNome(), p.getPesoKg(), p.getResponsavel().getNome(),
                    p.getEquipamento(), p.getObservacao(), p.getCriadoEm());
        }
    }

    public record EntregaDetalheDto(EntregaAdminDto entrega, List<ValidacaoDto> validacoes, List<PesagemDto> pesagens) {}

    public enum Decisao { APROVAR, RECUSAR, REVISAO }

    public record ItemValidacao(@NotNull Long itemId, @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 3) BigDecimal quantidadeValidada) {}

    public record ValidarRequest(@NotNull Decisao decisao, @Size(max = 1000) String justificativa, List<@Valid ItemValidacao> itens) {}

    public record PesagemRequest(@NotNull Long materialId, @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 3) BigDecimal pesoKg,
                                 @Size(max = 120) String equipamento, @Size(max = 500) String observacao) {}

    public record JustificativaRequest(@NotBlank(message = "Informe a justificativa") @Size(min = 5, max = 1000) String justificativa) {}
}
