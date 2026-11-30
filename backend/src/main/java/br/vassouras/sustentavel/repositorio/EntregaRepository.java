package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Entrega;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;

public interface EntregaRepository extends JpaRepository<Entrega, Long>, JpaSpecificationExecutor<Entrega> {
    Optional<Entrega> findByUsuarioIdAndChaveIdempotencia(Long usuarioId, String chave);
    long countByUsuarioIdAndCriadoEmAfter(Long usuarioId, Instant desde);
    boolean existsByUsuarioIdAndPontoIdAndCriadoEmAfterAndStatusNot(Long usuarioId, Long pontoId, Instant desde, Entrega.Status status);
    Optional<Entrega> findFirstByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
    long countByUsuarioIdAndSuspeitaTrueAndCriadoEmAfter(Long usuarioId, Instant desde);
    Page<Entrega> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId, Pageable pageable);
    long countByStatus(Entrega.Status status);
    Page<Entrega> findByPontoIdOrderByCriadoEmDesc(Long pontoId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Entrega e where e.id = :id")
    Optional<Entrega> buscarParaAtualizar(Long id);
}
