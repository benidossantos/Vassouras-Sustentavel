package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.PontoEntrega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PontoEntregaRepository extends JpaRepository<PontoEntrega, Long>, JpaSpecificationExecutor<PontoEntrega> {
    Optional<PontoEntrega> findByCodigo(String codigo);
    Optional<PontoEntrega> findByQrToken(String qrToken);
    long countByStatus(PontoEntrega.Status status);
    boolean existsByCodigo(String codigo);
}
