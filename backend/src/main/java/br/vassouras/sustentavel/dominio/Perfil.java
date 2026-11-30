package br.vassouras.sustentavel.dominio;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "perfis")
@Getter @Setter
public class Perfil {
    public static final String ADMIN = "ADMIN";
    public static final String GESTOR_AMBIENTAL = "GESTOR_AMBIENTAL";
    public static final String OPERADOR_COLETA = "OPERADOR_COLETA";
    public static final String FISCAL = "FISCAL";
    public static final String GESTOR_CAMPANHAS = "GESTOR_CAMPANHAS";
    public static final String CIDADAO = "CIDADAO";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String codigo;
    private String nome;
    private String descricao;
}
