package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "entregas")
@Getter @Setter
public class Entrega {
    public enum Status { PENDENTE, EM_REVISAO, APROVADA, RECUSADA, ESTORNADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String chaveIdempotencia;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id") private Usuario usuario;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "ponto_id") private PontoEntrega ponto;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal precisaoMetros;
    private BigDecimal distanciaMetros;
    @Enumerated(EnumType.STRING) private Status status = Status.PENDENTE;
    private boolean suspeita;
    private String motivosSuspeita;
    private String ipOrigem;
    private String userAgent;
    private int pontosCreditados;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    @OneToMany(mappedBy = "entrega", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<EntregaItem> itens = new ArrayList<>();

    public void adicionarItem(EntregaItem item) {
        item.setEntrega(this);
        itens.add(item);
    }

    public boolean aguardandoValidacao() {
        return status == Status.PENDENTE || status == Status.EM_REVISAO;
    }
}
