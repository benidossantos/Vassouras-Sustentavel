package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Resgate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface ResgateRepository extends JpaRepository<Resgate, Long>, JpaSpecificationExecutor<Resgate> {
    List<Resgate> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
    long countByUsuarioIdAndRecompensaIdAndStatusNot(Long usuarioId, Long recompensaId, Resgate.Status status);
    long countByStatus(Resgate.Status status);
}
