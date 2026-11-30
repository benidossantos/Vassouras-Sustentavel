package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.MovimentacaoPontos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface MovimentacaoPontosRepository extends JpaRepository<MovimentacaoPontos, Long> {
    @Query("select coalesce(sum(m.pontos), 0) from MovimentacaoPontos m where m.usuario.id = :usuarioId")
    long saldo(Long usuarioId);

    Page<MovimentacaoPontos> findByUsuarioIdOrderByCriadoEmDescIdDesc(Long usuarioId, Pageable pageable);

    List<MovimentacaoPontos> findByOrigemTipoAndOrigemIdAndTipo(MovimentacaoPontos.Origem origem, Long origemId, MovimentacaoPontos.Tipo tipo);

    boolean existsByReferenciaId(Long referenciaId);

    /** Pontos líquidos obtidos (créditos menos estornos) por material desde uma data - usado para limites. */
    @Query("select coalesce(sum(m.pontos), 0) from MovimentacaoPontos m where m.usuario.id = :usuarioId " +
           "and m.material.id = :materialId and m.origemTipo = br.vassouras.sustentavel.dominio.MovimentacaoPontos.Origem.ENTREGA " +
           "and m.tipo in (br.vassouras.sustentavel.dominio.MovimentacaoPontos.Tipo.CREDITO, br.vassouras.sustentavel.dominio.MovimentacaoPontos.Tipo.ESTORNO) " +
           "and m.criadoEm >= :desde")
    long pontosMaterialDesde(Long usuarioId, Long materialId, Instant desde);

    @Query("select m from MovimentacaoPontos m where m.tipo = br.vassouras.sustentavel.dominio.MovimentacaoPontos.Tipo.CREDITO " +
           "and m.expiraEm is not null and m.expiraEm < :agora " +
           "and not exists (select 1 from MovimentacaoPontos x where x.referencia.id = m.id)")
    List<MovimentacaoPontos> creditosExpiradosPendentes(Instant agora);

    @Query("select coalesce(sum(m.pontos), 0) from MovimentacaoPontos m where m.tipo = :tipo and m.criadoEm >= :inicio and m.criadoEm < :fim")
    long somaPorTipo(MovimentacaoPontos.Tipo tipo, Instant inicio, Instant fim);
}
