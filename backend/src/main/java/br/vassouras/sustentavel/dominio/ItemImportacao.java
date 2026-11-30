package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "itens_importacao")
@Getter @Setter
public class ItemImportacao {
    public enum Acao { NOVO, ATUALIZAR, IGNORAR, INVALIDO, CONFLITO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "importacao_id") private Importacao importacao;
    private int linha;
    private String chaveNegocio;
    /** JSON com os valores normalizados da linha (staging) */
    private String dados;
    @Enumerated(EnumType.STRING) private Acao acao;
    private String erros;
    private String resultado;
}
