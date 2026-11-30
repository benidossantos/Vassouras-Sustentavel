package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "recompensas")
@Getter @Setter
public class Recompensa {
    public enum Tipo { SELO, CERTIFICADO, BRINDE, DESCONTO_PARCEIRO, BENEFICIO_MUNICIPAL }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String descricao;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    private int custoPontos;
    private Integer estoque;
    private Integer limitePorUsuario;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "parceiro_id") private Parceiro parceiro;
    private String imagemUrl;
    private boolean requerRegulamentacao;
    private String regulamentacaoRef;
    private boolean ativa = true;
    private boolean dadoDemonstracao;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    /** Benefícios municipais só ficam disponíveis com referência à norma que os regulamenta. */
    public boolean disponivelParaResgate() {
        if (!ativa) return false;
        if (estoque != null && estoque <= 0) return false;
        return !requerRegulamentacao || (regulamentacaoRef != null && !regulamentacaoRef.isBlank());
    }
}
