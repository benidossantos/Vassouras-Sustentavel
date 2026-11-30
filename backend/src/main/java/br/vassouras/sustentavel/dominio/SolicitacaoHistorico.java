package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "solicitacao_historico")
@Getter @Setter
public class SolicitacaoHistorico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "solicitacao_id") private Solicitacao solicitacao;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "autor_id") private Usuario autor;
    private String statusAnterior;
    private String statusNovo;
    private String mensagem;
    private boolean visivelCidadao = true;
    @CreationTimestamp private Instant criadoEm;
}
