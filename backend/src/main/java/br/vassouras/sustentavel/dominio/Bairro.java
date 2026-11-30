package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bairros")
@Getter @Setter
public class Bairro {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    private String regiao;
    private String zona = "URBANA";
    private BigDecimal latitude;
    private BigDecimal longitude;
    private boolean ativo = true;
    private boolean dadoDemonstracao;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;
}
