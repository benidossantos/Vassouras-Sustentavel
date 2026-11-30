package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Perfil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PerfilRepository extends JpaRepository<Perfil, Long> {
    Optional<Perfil> findByCodigo(String codigo);
}
