package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "programacoes_coleta")
@Getter @Setter
public class ProgramacaoColeta {
    public enum Status { ATIVA, SUSPENSA, ALTERADA, ENCERRADA }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "rota_id")
    private Rota rota;
    /** 1 = segunda ... 7 = domingo (ISO-8601) */
    private short diaSemana;
    private LocalTime horaInicio;
    private LocalTime horaFim;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "equipe_id")
    private Equipe equipe;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "veiculo_id")
    private Veiculo veiculo;
    @Enumerated(EnumType.STRING) private Status status = Status.ATIVA;
    private String observacao;
    private LocalDate vigenciaInicio;
    private LocalDate vigenciaFim;
    @CreationTimestamp private Instant criadoEm;
    @UpdateTimestamp private Instant atualizadoEm;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "programacao_materiais", joinColumns = @JoinColumn(name = "programacao_id"), inverseJoinColumns = @JoinColumn(name = "material_id"))
    private Set<Material> materiais = new HashSet<>();
}
