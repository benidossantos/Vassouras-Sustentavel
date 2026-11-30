package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "registros_coleta")
@Getter @Setter
public class RegistroColeta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private LocalDate dataColeta;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "rota_id") private Rota rota;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bairro_id") private Bairro bairro;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "ponto_id") private PontoEntrega ponto;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "material_id") private Material material;
    private BigDecimal quantidade;
    private String tipoQuantidade = "PESADA";
    private String origem = "IMPORTACAO";
    private String observacao;
    @CreationTimestamp private Instant criadoEm;
}
