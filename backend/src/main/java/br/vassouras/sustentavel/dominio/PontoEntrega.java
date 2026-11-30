package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "pontos_entrega")
@Getter @Setter
public class PontoEntrega {
    public enum Tipo { PEV, ECOPONTO, COOPERATIVA, PARCEIRO, PREDIO_PUBLICO }
    public enum ModoValidacao { FUNCIONARIO, PESAGEM }
    public enum Status { ATIVO, INATIVO, MANUTENCAO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    @Enumerated(EnumType.STRING) private Tipo tipo = Tipo.PEV;
    private String descricao;
    private String endereco;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "bairro_id")
    private Bairro bairro;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private int raioMetros = 100;
    private String horarioFuncionamento;
    private String telefone;
    private String responsavel;
    @Enumerated(EnumType.STRING) private ModoValidacao modoValidacao = ModoValidacao.FUNCIONARIO;
    private boolean aceitaRegistro = true;
    private String qrToken;
    @Enumerated(EnumType.STRING) private Status status = Status.ATIVO;
    private boolean dadoDemonstracao;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "ponto_materiais", joinColumns = @JoinColumn(name = "ponto_id"), inverseJoinColumns = @JoinColumn(name = "material_id"))
    private Set<Material> materiais = new HashSet<>();

    public boolean aceitaMaterial(Long materialId) {
        return materiais.stream().anyMatch(m -> m.getId().equals(materialId) && m.isAtivo());
    }

    public boolean habilitadoParaRegistro() {
        return status == Status.ATIVO && aceitaRegistro;
    }
}
