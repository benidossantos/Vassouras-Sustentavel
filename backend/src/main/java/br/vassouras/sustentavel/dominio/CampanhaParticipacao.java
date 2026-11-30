package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "campanha_participacoes")
@Getter @Setter
public class CampanhaParticipacao {
    public enum Status { INSCRITO, CONFIRMADO, CANCELADO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "campanha_id") private Campanha campanha;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id") private Usuario usuario;
    @Enumerated(EnumType.STRING) private Status status = Status.INSCRITO;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "confirmado_por_id") private Usuario confirmadoPor;
    private Instant confirmadoEm;
    @CreationTimestamp private Instant criadoEm;
}
