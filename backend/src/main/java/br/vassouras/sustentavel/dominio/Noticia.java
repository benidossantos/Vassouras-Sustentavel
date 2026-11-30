package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "noticias")
@Getter @Setter
public class Noticia {
    public enum Categoria { NOTICIA, EDUCACAO, INICIATIVA, COMUNICADO }
    public enum Status { RASCUNHO, PUBLICADA, ARQUIVADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String slug;
    private String resumo;
    private String conteudo;
    private String imagemUrl;
    @Enumerated(EnumType.STRING) private Categoria categoria = Categoria.NOTICIA;
    private boolean destaqueHome;
    @Enumerated(EnumType.STRING) private Status status = Status.RASCUNHO;
    private Instant publicadoEm;
    private boolean dadoDemonstracao;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "autor_id") private Usuario autor;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;
}
