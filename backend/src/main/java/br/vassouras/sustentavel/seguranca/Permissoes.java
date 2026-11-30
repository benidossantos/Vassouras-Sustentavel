package br.vassouras.sustentavel.seguranca;

/**
 * Expressões SpEL de autorização (RBAC) utilizadas em @PreAuthorize.
 * Centralizar aqui facilita revisar a matriz de permissões.
 */
public final class Permissoes {
    private Permissoes() {}

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String CADASTROS_AMBIENTAIS = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL')";
    public static final String COLETA = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL','OPERADOR_COLETA')";
    public static final String VALIDACAO = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL','FISCAL')";
    public static final String PONTUACAO = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL')";
    public static final String RESGATES = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL','FISCAL')";
    public static final String CONTEUDO = "hasAnyRole('ADMIN','GESTOR_CAMPANHAS')";
    public static final String CAMPANHAS = "hasAnyRole('ADMIN','GESTOR_CAMPANHAS','GESTOR_AMBIENTAL')";
    public static final String SOLICITACOES = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL','FISCAL','OPERADOR_COLETA')";
    public static final String CIDADAOS = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL')";
    public static final String IMPORTACAO = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL')";
    public static final String FUNCIONARIO = "hasAnyRole('ADMIN','GESTOR_AMBIENTAL','OPERADOR_COLETA','FISCAL','GESTOR_CAMPANHAS')";
    public static final String CIDADAO = "hasRole('CIDADAO')";
}
