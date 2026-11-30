package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.dominio.*;
import br.vassouras.sustentavel.dto.AdminDtos.*;
import br.vassouras.sustentavel.repositorio.*;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Indicadores do painel. Quantidades são separadas em declaradas (informadas pelo cidadão), validadas
 * (conferidas por funcionário) e pesadas (balança/registros de pesagem) — nenhuma estimativa é apresentada como oficial.
 */
@Service
public class DashboardService {
    private final NamedParameterJdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final PontoEntregaRepository pontos;

    public DashboardService(NamedParameterJdbcTemplate jdbc, UsuarioRepository usuarios, PontoEntregaRepository pontos) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.pontos = pontos;
    }

    public record Filtro(LocalDate inicio, LocalDate fim, Long bairroId, Long materialId, Long pontoId) {
        public Instant inicioInstant() {
            return (inicio == null ? LocalDate.now(PontuacaoService.FUSO).minusMonths(11).withDayOfMonth(1) : inicio).atStartOfDay(PontuacaoService.FUSO).toInstant();
        }

        public Instant fimInstant() {
            return (fim == null ? LocalDate.now(PontuacaoService.FUSO) : fim).plusDays(1).atStartOfDay(PontuacaoService.FUSO).toInstant();
        }

        MapSqlParameterSource params() {
            return new MapSqlParameterSource()
                    .addValue("inicio", Timestamp.from(inicioInstant()))
                    .addValue("fim", Timestamp.from(fimInstant()))
                    .addValue("bairro", bairroId, java.sql.Types.BIGINT)
                    .addValue("material", materialId, java.sql.Types.BIGINT)
                    .addValue("ponto", pontoId, java.sql.Types.BIGINT);
        }
    }

    private static final String FILTRO_ENTREGA = " e.criado_em >= :inicio and e.criado_em < :fim " +
            "and (cast(:bairro as bigint) is null or p.bairro_id = :bairro) and (cast(:ponto as bigint) is null or e.ponto_id = :ponto) ";

    private long contar(String sql, MapSqlParameterSource ps) {
        Long v = jdbc.queryForObject(sql, ps, Long.class);
        return v == null ? 0 : v;
    }

    private List<Serie> series(String sql, MapSqlParameterSource ps) {
        return jdbc.query(sql, ps, (rs, i) -> new Serie(rs.getString(1), rs.getBigDecimal(2) == null ? BigDecimal.ZERO : rs.getBigDecimal(2)));
    }

    @Transactional(readOnly = true)
    public Dashboard gerar(Filtro f) {
        MapSqlParameterSource ps = f.params();
        String baseEntregas = "select count(distinct e.id) from entregas e join pontos_entrega p on p.id = e.ponto_id " +
                "left join entrega_itens i on i.entrega_id = e.id where" + FILTRO_ENTREGA + " and (cast(:material as bigint) is null or i.material_id = :material)";
        long registradas = contar(baseEntregas, ps);
        long aprovadas = contar(baseEntregas + " and e.status = 'APROVADA'", ps);
        long recusadas = contar(baseEntregas + " and e.status = 'RECUSADA'", ps);
        long pendentes = contar(baseEntregas + " and e.status in ('PENDENTE','EM_REVISAO')", ps);
        long suspeitas = contar(baseEntregas + " and e.suspeita = true", ps);

        long distribuidos = contar("select coalesce(sum(m.pontos),0) from movimentacoes_pontos m where m.tipo = 'CREDITO' and m.criado_em >= :inicio and m.criado_em < :fim", ps)
                + contar("select coalesce(sum(m.pontos),0) from movimentacoes_pontos m where m.tipo = 'ESTORNO' and m.pontos < 0 and m.criado_em >= :inicio and m.criado_em < :fim", ps);
        long resgatados = -contar("select coalesce(sum(m.pontos),0) from movimentacoes_pontos m where m.origem_tipo = 'RESGATE' and m.tipo in ('DEBITO','ESTORNO') and m.criado_em >= :inicio and m.criado_em < :fim", ps);
        long participacoes = contar("select count(*) from campanha_participacoes c where c.status = 'CONFIRMADO' and c.confirmado_em >= :inicio and c.confirmado_em < :fim", ps);
        long solicitacoesPend = contar("select count(*) from solicitacoes where status in ('ABERTA','EM_ANALISE','EM_ANDAMENTO')", ps);
        long bairrosAtendidos = contar("select count(distinct b.id) from bairros b where b.ativo and (exists (select 1 from rota_bairros rb join rotas r on r.id = rb.rota_id where rb.bairro_id = b.id and r.ativo) " +
                "or exists (select 1 from pontos_entrega p where p.bairro_id = b.id and p.status = 'ATIVO'))", ps);

        List<QuantidadeMaterial> porMaterial = jdbc.query(
                "select m.nome, m.unidade_medida, " +
                "  coalesce((select sum(i.quantidade_declarada) from entrega_itens i join entregas e on e.id = i.entrega_id join pontos_entrega p on p.id = e.ponto_id where i.material_id = m.id and e.status <> 'RECUSADA' and" + FILTRO_ENTREGA + "),0) declarada, " +
                "  coalesce((select sum(i.quantidade_validada) from entrega_itens i join entregas e on e.id = i.entrega_id join pontos_entrega p on p.id = e.ponto_id where i.material_id = m.id and e.status = 'APROVADA' and" + FILTRO_ENTREGA + "),0) validada, " +
                "  coalesce((select sum(pe.peso_kg) from pesagens pe left join pontos_entrega p on p.id = pe.ponto_id where pe.material_id = m.id and pe.criado_em >= :inicio and pe.criado_em < :fim " +
                "      and (cast(:bairro as bigint) is null or p.bairro_id = :bairro) and (cast(:ponto as bigint) is null or pe.ponto_id = :ponto)),0) " +
                "  + coalesce((select sum(rc.quantidade) from registros_coleta rc where rc.material_id = m.id and rc.tipo_quantidade = 'PESADA' and rc.data_coleta >= cast(:inicio as date) and rc.data_coleta < cast(:fim as date) " +
                "      and (cast(:bairro as bigint) is null or rc.bairro_id = :bairro) and (cast(:ponto as bigint) is null or rc.ponto_id = :ponto)),0) pesada " +
                "from materiais m where (cast(:material as bigint) is null or m.id = :material) order by m.nome", ps,
                (rs, i) -> new QuantidadeMaterial(rs.getString(1), rs.getString(2), rs.getBigDecimal(3), rs.getBigDecimal(4), rs.getBigDecimal(5)))
                .stream().filter(q -> q.declarada().signum() > 0 || q.validada().signum() > 0 || q.pesada().signum() > 0 || f.materialId() != null).toList();

        List<Serie> porMes = series("select to_char(date_trunc('month', e.criado_em at time zone 'America/Sao_Paulo'), 'YYYY-MM') mes, count(distinct e.id) " +
                "from entregas e join pontos_entrega p on p.id = e.ponto_id left join entrega_itens i on i.entrega_id = e.id where" + FILTRO_ENTREGA +
                " and (cast(:material as bigint) is null or i.material_id = :material) group by 1 order by 1", ps);
        List<Serie> pesadoMes = series("select mes, sum(v) from (" +
                "select to_char(date_trunc('month', pe.criado_em at time zone 'America/Sao_Paulo'), 'YYYY-MM') mes, pe.peso_kg v from pesagens pe where pe.criado_em >= :inicio and pe.criado_em < :fim and (cast(:material as bigint) is null or pe.material_id = :material) " +
                "union all select to_char(rc.data_coleta, 'YYYY-MM'), rc.quantidade from registros_coleta rc where rc.tipo_quantidade = 'PESADA' and rc.data_coleta >= cast(:inicio as date) and rc.data_coleta < cast(:fim as date) " +
                "and (cast(:material as bigint) is null or rc.material_id = :material) and (cast(:bairro as bigint) is null or rc.bairro_id = :bairro)" +
                ") x group by mes order by mes", ps);
        List<Serie> porBairro = series("select b.nome, count(distinct e.id) from entregas e join pontos_entrega p on p.id = e.ponto_id join bairros b on b.id = p.bairro_id " +
                "left join entrega_itens i on i.entrega_id = e.id where" + FILTRO_ENTREGA + " and (cast(:material as bigint) is null or i.material_id = :material) group by b.nome order by 2 desc limit 10", ps);
        List<Serie> porPonto = series("select p.nome, count(distinct e.id) from entregas e join pontos_entrega p on p.id = e.ponto_id " +
                "left join entrega_itens i on i.entrega_id = e.id where" + FILTRO_ENTREGA + " and (cast(:material as bigint) is null or i.material_id = :material) group by p.nome order by 2 desc limit 10", ps);

        Map<String, Object> filtros = new LinkedHashMap<>();
        filtros.put("inicio", LocalDate.ofInstant(f.inicioInstant(), PontuacaoService.FUSO));
        filtros.put("fim", LocalDate.ofInstant(f.fimInstant(), PontuacaoService.FUSO).minusDays(1));
        filtros.put("bairroId", f.bairroId());
        filtros.put("materialId", f.materialId());
        filtros.put("pontoId", f.pontoId());

        return new Dashboard(usuarios.countByTipo(Usuario.Tipo.CIDADAO),
                usuarios.countByTipoAndUltimoAcessoEmAfter(Usuario.Tipo.CIDADAO, Instant.now().minus(30, ChronoUnit.DAYS)),
                registradas, aprovadas, recusadas, pendentes, suspeitas, pontos.countByStatus(PontoEntrega.Status.ATIVO), bairrosAtendidos,
                distribuidos, resgatados, participacoes, solicitacoesPend, porMaterial, porMes, pesadoMes, porBairro, porPonto, filtros);
    }
}
