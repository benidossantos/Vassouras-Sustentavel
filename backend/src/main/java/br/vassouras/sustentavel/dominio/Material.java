package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "materiais")
@Getter @Setter
public class Material {
    public enum Categoria { RECICLAVEL_SECO, ORGANICO, PERIGOSO, ELETRONICO, OLEO, VOLUMOSO, OUTRO }
    public enum Unidade { KG, LITRO, UNIDADE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    @Enumerated(EnumType.STRING) private Categoria categoria;
    private String descricao;
    private String orientacoesDescarte;
    @Enumerated(EnumType.STRING) private Unidade unidadeMedida;
    private String palavrasChave;
    private boolean ativo = true;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;
}
