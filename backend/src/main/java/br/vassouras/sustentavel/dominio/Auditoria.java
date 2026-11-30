package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

@Entity
@Immutable
@Table(name = "auditoria")
@Getter @Setter
public class Auditoria {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    private String usuarioEmail;
    private String acao;
    private String entidade;
    private String entidadeId;
    private String detalhes;
    private String ipOrigem;
    @CreationTimestamp private Instant criadoEm;
}
