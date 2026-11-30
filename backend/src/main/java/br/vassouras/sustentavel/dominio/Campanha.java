package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "campanhas")
@Getter @Setter
public class Campanha {
    public enum Status { RASCUNHO, PUBLICADA, ENCERRADA, CANCELADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String slug;
    private String resumo;
    private String descricao;
    private String imagemUrl;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private int pontosParticipacao;
    private Integer vagas;
    private boolean destaqueHome;
    @Enumerated(EnumType.STRING) private Status status = Status.RASCUNHO;
    private boolean dadoDemonstracao;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id") private Usuario criadoPor;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    public boolean vigente(LocalDate hoje) {
        return status == Status.PUBLICADA && !hoje.isBefore(dataInicio) && !hoje.isAfter(dataFim);
    }
}
