package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "parceiros")
@Getter @Setter
public class Parceiro {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String cnpj;
    private String contato;
    private String telefone;
    private String email;
    private String endereco;
    private boolean ativo = true;
    private boolean dadoDemonstracao;
    @CreationTimestamp private Instant criadoEm;
}
