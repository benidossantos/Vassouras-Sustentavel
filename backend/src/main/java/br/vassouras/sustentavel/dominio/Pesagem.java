package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pesagens")
@Getter @Setter
public class Pesagem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "entrega_id") private Entrega entrega;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "ponto_id") private PontoEntrega ponto;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "material_id") private Material material;
    private BigDecimal pesoKg;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "responsavel_id") private Usuario responsavel;
    private String equipamento;
    private String observacao;
    @CreationTimestamp private Instant criadoEm;
}
