package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "resgates")
@Getter @Setter
public class Resgate {
    public enum Status { SOLICITADO, APROVADO, ENTREGUE, CANCELADO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id") private Usuario usuario;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "recompensa_id") private Recompensa recompensa;
    private int custoPontos;
    @Enumerated(EnumType.STRING) private Status status = Status.SOLICITADO;
    private String justificativa;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "analisado_por_id") private Usuario analisadoPor;
    private Instant analisadoEm;
    @CreationTimestamp private Instant criadoEm;
}
