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
@Table(name = "usuarios")
@Getter @Setter
public class Usuario {
    public enum Tipo { CIDADAO, FUNCIONARIO }
    public enum Status { ATIVO, INATIVO, BLOQUEADO }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    private String nome;
    private String email;
    private String senhaHash;
    private String cpfHash;
    private String cpfCifrado;
    private String cpfFinal;
    private String telefone;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "bairro_id")
    private Bairro bairro;
    private String endereco;
    private boolean emailConfirmado;
    @Enumerated(EnumType.STRING) private Status status = Status.ATIVO;
    private int tentativasLogin;
    private Instant bloqueadoAte;
    private Instant entregasBloqueadasAte;
    private Instant consentimentoEm;
    private Instant ultimoAcessoEm;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "usuario_perfis", joinColumns = @JoinColumn(name = "usuario_id"), inverseJoinColumns = @JoinColumn(name = "perfil_id"))
    private Set<Perfil> perfis = new HashSet<>();

    public boolean temPerfil(String codigo) {
        return perfis.stream().anyMatch(p -> p.getCodigo().equals(codigo));
    }

    /** CPF mascarado para exibição: ***.***.***-NN */
    public String getCpfMascarado() {
        return cpfFinal == null ? null : "***.***.***-" + cpfFinal;
    }
}
