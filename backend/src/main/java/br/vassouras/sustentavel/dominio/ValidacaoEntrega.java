package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "validacoes_entrega")
@Getter @Setter
public class ValidacaoEntrega {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "entrega_id") private Entrega entrega;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "validador_id") private Usuario validador;
    private String decisao;
    private String justificativa;
    @CreationTimestamp private Instant criadoEm;
}
