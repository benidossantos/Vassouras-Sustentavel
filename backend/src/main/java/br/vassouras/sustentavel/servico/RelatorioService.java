package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.AcessoNegadoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.dominio.Perfil;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Relatórios tabulares exportáveis. Os relatórios não incluem CPF; dados pessoais aparecem apenas no
 * relatório de cidadãos, restrito ao administrador geral.
 */
@Service
public class RelatorioService {
    private final NamedParameterJdbcTemplate jdbc;

    public RelatorioService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Relatorio(String titulo, List<String> colunas, List<List<Object>> linhas, String observacao) {}

    public record Definicao(String codigo, String titulo, String descricao, Set<String> perfis) {}

    private static final Set<String> TODOS = Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.OPERADOR_COLETA, Perfil.FISCAL, Perfil.GESTOR_CAMPANHAS);
    private static final Set<String> GESTAO = Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL);

    public static final List<Definicao> DEFINICOES = List.of(
            new Definicao("entregas", "Entregas registradas", "Entregas por período, ponto, bairro e situação (sem dados pessoais).", Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.FISCAL)),
            new Definicao("volume-material", "Volume por material", "Quantidades declaradas, validadas e pesadas por material.", TODOS),
            new Definicao("volume-bairro", "Volume por bairro", "Entregas aprovadas e quantidades validadas por bairro.", TODOS),
            new Definicao("volume-ponto", "Volume por ponto de entrega", "Entregas e quantidades por ponto.", TODOS),
            new Definicao("coleta-rota", "Coleta por rota", "Registros de coleta e pesagem por rota.", TODOS),
            new Definicao("pontuacao", "Pontuação", "Pontos creditados, estornados, expirados e resgatados por mês.", GESTAO),
            new Definicao("recompensas", "Recompensas e resgates", "Resgates por recompensa e situação.", Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.FISCAL)),
            new Definicao("solicitacoes", "Solicitações", "Protocolos por tipo, situação e bairro (sem dados do solicitante).", Set.of(Perfil.ADMIN, Perfil.GESTOR_AMBIENTAL, Perfil.FISCAL, Perfil.OPERADOR_COLETA)),
            new Definicao("pontos-entrega", "Pontos de entrega", "Cadastro de pontos e materiais aceitos.", TODOS),
            new Definicao("materiais", "Materiais", "Cadastro de materiais.", TODOS),
            new Definicao("programacao", "Programação da coleta", "Rotas, dias, horários e materiais.", TODOS),
            new Definicao("cidadaos", "Cidadãos (dados pessoais)", "Nome, e-mail, bairro e saldo. Sem CPF. Restrito ao administrador.", Set.of(Perfil.ADMIN)));

    public List<Definicao> disponiveis() {
        Set<String> meus = UsuarioAutenticado.perfis();
        return DEFINICOES.stream().filter(d -> d.perfis().stream().anyMatch(meus::contains)).toList();
    }

    @Transactional(readOnly = true)
    public Relatorio gerar(String codigo, DashboardService.Filtro f) {
        Definicao def = DEFINICOES.stream().filter(d -> d.codigo().equals(codigo)).findFirst()
                .orElseThrow(() -> new NegocioException("Relatório inexistente: " + codigo));
        if (def.perfis().stream().noneMatch(UsuarioAutenticado.perfis()::contains)) throw new AcessoNegadoException("Sem permissão para este relatório");
        MapSqlParameterSource ps = f.params();
        String filtroE = " e.criado_em >= :inicio and e.criado_em < :fim and (cast(:bairro as bigint) is null or p.bairro_id = :bairro) and (cast(:ponto as bigint) is null or e.ponto_id = :ponto) ";
        String periodo = "Período: " + java.time.LocalDate.ofInstant(f.inicioInstant(), PontuacaoService.FUSO) + " a " + java.time.LocalDate.ofInstant(f.fimInstant(), PontuacaoService.FUSO).minusDays(1);
        return switch (codigo) {
            case "entregas" -> consulta(def.titulo(), List.of("Código", "Data", "Ponto", "Bairro", "Situação", "Suspeita", "Materiais", "Pontos", "ID cidadão"),
                    "select e.codigo, to_char(e.criado_em at time zone 'America/Sao_Paulo', 'DD/MM/YYYY HH24:MI'), p.nome, b.nome, e.status, case when e.suspeita then 'Sim' else 'Não' end, " +
                    "(select string_agg(m.nome || ' ' || i.quantidade_declarada || coalesce(' (val. ' || i.quantidade_validada || ')', ''), '; ') from entrega_itens i join materiais m on m.id = i.material_id where i.entrega_id = e.id), " +
                    "e.pontos_creditados, e.usuario_id from entregas e join pontos_entrega p on p.id = e.ponto_id join bairros b on b.id = p.bairro_id where" + filtroE +
                    " and (cast(:material as bigint) is null or exists (select 1 from entrega_itens i where i.entrega_id = e.id and i.material_id = :material)) order by e.criado_em desc limit 20000", ps, periodo);
            case "volume-material" -> consulta(def.titulo(), List.of("Material", "Unidade", "Declarada", "Validada", "Pesada (kg)"),
                    "select m.nome, m.unidade_medida, " +
                    "coalesce((select sum(i.quantidade_declarada) from entrega_itens i join entregas e on e.id = i.entrega_id join pontos_entrega p on p.id = e.ponto_id where i.material_id = m.id and e.status <> 'RECUSADA' and" + filtroE + "),0), " +
                    "coalesce((select sum(i.quantidade_validada) from entrega_itens i join entregas e on e.id = i.entrega_id join pontos_entrega p on p.id = e.ponto_id where i.material_id = m.id and e.status = 'APROVADA' and" + filtroE + "),0), " +
                    "coalesce((select sum(pe.peso_kg) from pesagens pe where pe.material_id = m.id and pe.criado_em >= :inicio and pe.criado_em < :fim),0) + " +
                    "coalesce((select sum(rc.quantidade) from registros_coleta rc where rc.material_id = m.id and rc.tipo_quantidade = 'PESADA' and rc.data_coleta >= cast(:inicio as date) and rc.data_coleta < cast(:fim as date)),0) " +
                    "from materiais m where (cast(:material as bigint) is null or m.id = :material) order by m.nome", ps,
                    periodo + ". Declarada = informada pelo cidadão; Validada = conferida por funcionário; Pesada = balança/registros oficiais.");
            case "volume-bairro" -> consulta(def.titulo(), List.of("Bairro", "Entregas aprovadas", "Quantidade validada (soma)", "Pesagens históricas (kg)"),
                    "select b.nome, (select count(*) from entregas e join pontos_entrega p on p.id = e.ponto_id where p.bairro_id = b.id and e.status = 'APROVADA' and" + filtroE + "), " +
                    "coalesce((select sum(i.quantidade_validada) from entrega_itens i join entregas e on e.id = i.entrega_id join pontos_entrega p on p.id = e.ponto_id where p.bairro_id = b.id and e.status = 'APROVADA' and" + filtroE +
                    " and (cast(:material as bigint) is null or i.material_id = :material)),0), " +
                    "coalesce((select sum(rc.quantidade) from registros_coleta rc where rc.bairro_id = b.id and rc.tipo_quantidade = 'PESADA' and rc.data_coleta >= cast(:inicio as date) and rc.data_coleta < cast(:fim as date) and (cast(:material as bigint) is null or rc.material_id = :material)),0) " +
                    "from bairros b where (cast(:bairro as bigint) is null or b.id = :bairro) order by b.nome", ps, periodo + ". A soma validada mistura unidades distintas quando nenhum material é filtrado.");
            case "volume-ponto" -> consulta(def.titulo(), List.of("Código", "Ponto", "Bairro", "Situação", "Entregas", "Aprovadas", "Recusadas"),
                    "select p.codigo, p.nome, b.nome, p.status, count(e.id), count(e.id) filter (where e.status = 'APROVADA'), count(e.id) filter (where e.status = 'RECUSADA') " +
                    "from pontos_entrega p join bairros b on b.id = p.bairro_id left join entregas e on e.ponto_id = p.id and e.criado_em >= :inicio and e.criado_em < :fim " +
                    "where (cast(:bairro as bigint) is null or p.bairro_id = :bairro) and (cast(:ponto as bigint) is null or p.id = :ponto) group by p.codigo, p.nome, b.nome, p.status order by p.nome", ps, periodo);
            case "coleta-rota" -> consulta(def.titulo(), List.of("Data", "Rota", "Bairro", "Ponto", "Material", "Quantidade", "Unidade", "Tipo", "Origem"),
                    "select to_char(rc.data_coleta, 'DD/MM/YYYY'), r.nome, b.nome, p.nome, m.nome, rc.quantidade, m.unidade_medida, rc.tipo_quantidade, rc.origem " +
                    "from registros_coleta rc join materiais m on m.id = rc.material_id left join rotas r on r.id = rc.rota_id left join bairros b on b.id = rc.bairro_id left join pontos_entrega p on p.id = rc.ponto_id " +
                    "where rc.data_coleta >= cast(:inicio as date) and rc.data_coleta < cast(:fim as date) and (cast(:bairro as bigint) is null or rc.bairro_id = :bairro) " +
                    "and (cast(:material as bigint) is null or rc.material_id = :material) and (cast(:ponto as bigint) is null or rc.ponto_id = :ponto) order by rc.data_coleta desc, r.nome limit 20000", ps, periodo);
            case "pontuacao" -> consulta(def.titulo(), List.of("Mês", "Créditos", "Débitos (resgates)", "Estornos", "Expirações", "Saldo do mês"),
                    "select to_char(date_trunc('month', m.criado_em at time zone 'America/Sao_Paulo'), 'YYYY-MM'), " +
                    "sum(m.pontos) filter (where m.tipo = 'CREDITO'), sum(m.pontos) filter (where m.tipo = 'DEBITO'), sum(m.pontos) filter (where m.tipo = 'ESTORNO'), " +
                    "sum(m.pontos) filter (where m.tipo = 'EXPIRACAO'), sum(m.pontos) from movimentacoes_pontos m where m.criado_em >= :inicio and m.criado_em < :fim group by 1 order by 1", ps, periodo);
            case "recompensas" -> consulta(def.titulo(), List.of("Recompensa", "Tipo", "Custo", "Solicitados", "Aprovados", "Entregues", "Cancelados", "Pontos resgatados"),
                    "select r.nome, r.tipo, r.custo_pontos, count(g.id) filter (where g.status = 'SOLICITADO'), count(g.id) filter (where g.status = 'APROVADO'), " +
                    "count(g.id) filter (where g.status = 'ENTREGUE'), count(g.id) filter (where g.status = 'CANCELADO'), coalesce(sum(g.custo_pontos) filter (where g.status <> 'CANCELADO'),0) " +
                    "from recompensas r left join resgates g on g.recompensa_id = r.id and g.criado_em >= :inicio and g.criado_em < :fim group by r.nome, r.tipo, r.custo_pontos order by r.nome", ps, periodo);
            case "solicitacoes" -> consulta(def.titulo(), List.of("Protocolo", "Abertura", "Tipo", "Título", "Bairro", "Prioridade", "Situação", "Última atualização"),
                    "select s.protocolo, to_char(s.criado_em at time zone 'America/Sao_Paulo', 'DD/MM/YYYY'), s.tipo, s.titulo, b.nome, s.prioridade, s.status, " +
                    "to_char(s.atualizado_em at time zone 'America/Sao_Paulo', 'DD/MM/YYYY') from solicitacoes s left join bairros b on b.id = s.bairro_id " +
                    "where s.criado_em >= :inicio and s.criado_em < :fim and (cast(:bairro as bigint) is null or s.bairro_id = :bairro) order by s.criado_em desc limit 20000", ps, periodo);
            case "pontos-entrega" -> consulta(def.titulo(), List.of("Código", "Nome", "Tipo", "Endereço", "Bairro", "Latitude", "Longitude", "Raio (m)", "Horário", "Situação", "Materiais aceitos"),
                    "select p.codigo, p.nome, p.tipo, p.endereco, b.nome, p.latitude, p.longitude, p.raio_metros, p.horario_funcionamento, p.status, " +
                    "(select string_agg(m.nome, ', ' order by m.nome) from ponto_materiais pm join materiais m on m.id = pm.material_id where pm.ponto_id = p.id) " +
                    "from pontos_entrega p join bairros b on b.id = p.bairro_id where (cast(:bairro as bigint) is null or p.bairro_id = :bairro) order by p.nome", ps, null);
            case "materiais" -> consulta(def.titulo(), List.of("Código", "Nome", "Categoria", "Unidade", "Ativo", "Orientações"),
                    "select codigo, nome, categoria, unidade_medida, case when ativo then 'Sim' else 'Não' end, orientacoes_descarte from materiais order by nome", ps, null);
            case "programacao" -> consulta(def.titulo(), List.of("Código", "Rota", "Dia", "Início", "Fim", "Situação", "Bairros", "Materiais", "Equipe", "Veículo"),
                    "select pc.codigo, r.nome, pc.dia_semana, pc.hora_inicio, pc.hora_fim, pc.status, " +
                    "(select string_agg(b.nome, ', ' order by b.nome) from rota_bairros rb join bairros b on b.id = rb.bairro_id where rb.rota_id = r.id), " +
                    "(select string_agg(m.nome, ', ' order by m.nome) from programacao_materiais pm join materiais m on m.id = pm.material_id where pm.programacao_id = pc.id), " +
                    "eq.nome, v.placa from programacoes_coleta pc join rotas r on r.id = pc.rota_id left join equipes eq on eq.id = pc.equipe_id left join veiculos v on v.id = pc.veiculo_id order by r.nome, pc.dia_semana", ps, null);
            case "cidadaos" -> consulta(def.titulo(), List.of("ID", "Nome", "E-mail", "Bairro", "Situação", "E-mail confirmado", "Saldo", "Cadastro"),
                    "select u.id, u.nome, u.email, b.nome, u.status, case when u.email_confirmado then 'Sim' else 'Não' end, " +
                    "(select coalesce(sum(m.pontos),0) from movimentacoes_pontos m where m.usuario_id = u.id), to_char(u.criado_em at time zone 'America/Sao_Paulo', 'DD/MM/YYYY') " +
                    "from usuarios u left join bairros b on b.id = u.bairro_id where u.tipo = 'CIDADAO' and (cast(:bairro as bigint) is null or u.bairro_id = :bairro) order by u.nome", ps,
                    "Contém dados pessoais (LGPD): uso restrito à finalidade da política pública. CPF não é exportado.");
            default -> throw new NegocioException("Relatório inexistente: " + codigo);
        };
    }

    private Relatorio consulta(String titulo, List<String> colunas, String sql, MapSqlParameterSource ps, String obs) {
        List<List<Object>> linhas = jdbc.query(sql, ps, (rs, i) -> {
            List<Object> l = new ArrayList<>(colunas.size());
            for (int c = 1; c <= colunas.size(); c++) l.add(rs.getObject(c));
            return l;
        });
        return new Relatorio(titulo, colunas, linhas, obs);
    }
}
