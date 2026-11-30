package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "solicitacoes")
@Getter @Setter
public class Solicitacao {
    public enum Tipo { DESCARTE_IRREGULAR, PROBLEMA_PONTO, SOLICITAR_RECOLHIMENTO, SUGERIR_PONTO, SUGESTAO }
    public enum Status { ABERTA, EM_ANALISE, EM_ANDAMENTO, RESOLVIDA, INDEFERIDA, CANCELADA }
    public enum Prioridade { BAIXA, NORMAL, ALTA, URGENTE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String protocolo;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id") private Usuario usuario;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    private String titulo;
    private String descricao;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bairro_id") private Bairro bairro;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "ponto_id") private PontoEntrega ponto;
    private String endereco;
    private BigDecimal latitude;
    private BigDecimal longitude;
    @Enumerated(EnumType.STRING) private Prioridade prioridade = Prioridade.NORMAL;
    private String classificacao;
    @Enumerated(EnumType.STRING) private Status status = Status.ABERTA;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "responsavel_id") private Usuario responsavel;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;
}
