package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long>, JpaSpecificationExecutor<Funcionario> {
    Optional<Funcionario> findByUsuarioId(Long usuarioId);
    boolean existsByMatricula(String matricula);
}
