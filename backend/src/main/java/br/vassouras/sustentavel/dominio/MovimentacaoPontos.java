package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * Lançamento do livro de pontos. Imutável: correções são feitas com novos lançamentos
 * (ESTORNO) que referenciam o lançamento original. O banco também impede UPDATE/DELETE via trigger.
 */
@Entity
@Immutable
@Table(name = "movimentacoes_pontos")
@Getter @Setter
public class MovimentacaoPontos {
    public enum Tipo { CREDITO, DEBITO, ESTORNO, EXPIRACAO }
    public enum Origem { ENTREGA, CAMPANHA, RESGATE, ATIVIDADE, AJUSTE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "usuario_id") private Usuario usuario;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    private int pontos;
    @Enumerated(EnumType.STRING) private Origem origemTipo;
    private Long origemId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "regra_id") private RegraPontuacao regra;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "material_id") private Material material;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "movimentacao_referencia_id") private MovimentacaoPontos referencia;
    private String descricao;
    private Instant expiraEm;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "criado_por_id") private Usuario criadoPor;
    @CreationTimestamp private Instant criadoEm;
}
