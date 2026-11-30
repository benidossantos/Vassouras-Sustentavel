package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "funcionarios")
@Getter @Setter
public class Funcionario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    private String matricula;
    private String setor;
    private String cargo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;
    @CreationTimestamp private Instant criadoEm;
}
