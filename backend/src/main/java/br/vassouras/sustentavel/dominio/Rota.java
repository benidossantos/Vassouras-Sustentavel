package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "rotas")
@Getter @Setter
public class Rota {
    public enum TipoColeta { SELETIVA, ORGANICA, ESPECIAL, VOLUMOSOS }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    private String descricao;
    @Enumerated(EnumType.STRING) private TipoColeta tipoColeta = TipoColeta.SELETIVA;
    private boolean ativo = true;
    private boolean dadoDemonstracao;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "rota_bairros", joinColumns = @JoinColumn(name = "rota_id"), inverseJoinColumns = @JoinColumn(name = "bairro_id"))
    private Set<Bairro> bairros = new HashSet<>();
}
