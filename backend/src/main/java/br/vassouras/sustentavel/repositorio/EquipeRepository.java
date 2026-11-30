package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Equipe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface EquipeRepository extends JpaRepository<Equipe, Long>, JpaSpecificationExecutor<Equipe> {
    Optional<Equipe> findByCodigo(String codigo);
}
