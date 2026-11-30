package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Campanha;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface CampanhaRepository extends JpaRepository<Campanha, Long>, JpaSpecificationExecutor<Campanha> {
    Optional<Campanha> findBySlug(String slug);
    boolean existsBySlug(String slug);
    List<Campanha> findAllByStatusOrderByDataInicioDesc(Campanha.Status status);
}
