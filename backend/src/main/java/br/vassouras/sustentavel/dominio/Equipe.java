package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "equipes")
@Getter @Setter
public class Equipe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    private String responsavel;
    private String telefone;
    private Integer quantidadeMembros;
    private boolean ativo = true;
    @CreationTimestamp private Instant criadoEm;
}
