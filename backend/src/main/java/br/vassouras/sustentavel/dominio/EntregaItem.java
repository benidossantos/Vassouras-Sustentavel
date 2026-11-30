package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "entrega_itens")
@Getter @Setter
public class EntregaItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "entrega_id") private Entrega entrega;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "material_id") private Material material;
    private BigDecimal quantidadeDeclarada;
    private BigDecimal quantidadeValidada;
    private int pontos;
}
