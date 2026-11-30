package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Material;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface MaterialRepository extends JpaRepository<Material, Long>, JpaSpecificationExecutor<Material> {
    Optional<Material> findByCodigo(String codigo);
    List<Material> findAllByAtivoTrueOrderByNome();
    boolean existsByCodigo(String codigo);
}
