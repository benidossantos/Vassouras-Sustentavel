package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.RegistroColeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RegistroColetaRepository extends JpaRepository<RegistroColeta, Long>, JpaSpecificationExecutor<RegistroColeta> {
}
