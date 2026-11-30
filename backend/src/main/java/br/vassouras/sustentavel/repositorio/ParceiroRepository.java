package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Parceiro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParceiroRepository extends JpaRepository<Parceiro, Long> {
}
