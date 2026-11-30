package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "comunicados_coleta")
@Getter @Setter
public class ComunicadoColeta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String mensagem;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "rota_id")
    private Rota rota;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bairro_id")
    private Bairro bairro;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private boolean ativo = true;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id")
    private Usuario criadoPor;
    @CreationTimestamp private Instant criadoEm;
}
