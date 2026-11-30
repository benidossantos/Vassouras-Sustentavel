package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "importacoes")
@Getter @Setter
public class Importacao {
    public enum Modo { UPSERT, SOMENTE_NOVOS }
    public enum Status { ANALISADA, IMPORTADA, CANCELADA, FALHOU }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String lote;
    private String tipo;
    private String nomeArquivo;
    private String hashArquivo;
    @Enumerated(EnumType.STRING) private Modo modo;
    @Enumerated(EnumType.STRING) private Status status;
    private String mapeamento;
    private int totalLinhas;
    private int inseridos;
    private int atualizados;
    private int ignorados;
    private int rejeitados;
    private int conflitos;
    private String mensagem;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "responsavel_id") private Usuario responsavel;
    @CreationTimestamp private Instant criadoEm;
    private Instant concluidoEm;
}
