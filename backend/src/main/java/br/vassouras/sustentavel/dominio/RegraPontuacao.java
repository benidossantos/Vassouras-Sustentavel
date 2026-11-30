package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "regras_pontuacao")
@Getter @Setter
public class RegraPontuacao {
    public enum TipoAtividade { ENTREGA_MATERIAL, CAMPANHA, OUTRA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    @Enumerated(EnumType.STRING) private TipoAtividade tipoAtividade;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "material_id") private Material material;
    private BigDecimal pontosPorUnidade;
    private Integer limitePontosPeriodo;
    private Integer periodoLimiteDias;
    private Integer validadeDias;
    private LocalDate vigenciaInicio;
    private LocalDate vigenciaFim;
    private boolean ativa = true;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    public boolean vigente(LocalDate data) {
        return ativa
                && (vigenciaInicio == null || !data.isBefore(vigenciaInicio))
                && (vigenciaFim == null || !data.isAfter(vigenciaFim));
    }
}
