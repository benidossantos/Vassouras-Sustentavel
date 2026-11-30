package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "veiculos")
@Getter @Setter
public class Veiculo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String placa;
    private String modelo;
    private String tipo;
    private BigDecimal capacidadeKg;
    private boolean ativo = true;
    @CreationTimestamp private Instant criadoEm;
}
