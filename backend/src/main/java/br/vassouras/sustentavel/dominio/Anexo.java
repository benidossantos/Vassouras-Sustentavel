package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "anexos")
@Getter @Setter
public class Anexo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String entidade;
    private Long entidadeId;
    private String nomeOriginal;
    private String nomeArmazenado;
    private String contentType;
    private long tamanhoBytes;
    private String sha256;
    private boolean publico;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "enviado_por_id") private Usuario enviadoPor;
    @CreationTimestamp private Instant criadoEm;
}
