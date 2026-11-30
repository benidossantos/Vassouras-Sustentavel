package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Bairro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface BairroRepository extends JpaRepository<Bairro, Long>, JpaSpecificationExecutor<Bairro> {
    Optional<Bairro> findByCodigo(String codigo);
    List<Bairro> findAllByAtivoTrueOrderByNome();
    boolean existsByCodigo(String codigo);
}
