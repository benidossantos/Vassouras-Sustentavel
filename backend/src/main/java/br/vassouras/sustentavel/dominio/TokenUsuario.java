package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "tokens_usuario")
@Getter @Setter
public class TokenUsuario {
    public enum Tipo { CONFIRMACAO_EMAIL, RECUPERACAO_SENHA, REFRESH }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    private String tokenHash;
    private Instant expiraEm;
    private Instant usadoEm;
    @CreationTimestamp private Instant criadoEm;

    public boolean valido() {
        return usadoEm == null && expiraEm.isAfter(Instant.now());
    }
}
