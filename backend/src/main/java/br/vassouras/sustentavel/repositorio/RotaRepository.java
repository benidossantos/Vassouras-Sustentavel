package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Rota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface RotaRepository extends JpaRepository<Rota, Long>, JpaSpecificationExecutor<Rota> {
    Optional<Rota> findByCodigo(String codigo);
}
