package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.time.Instant;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByCpfHash(String cpfHash);
    long countByTipo(Usuario.Tipo tipo);
    long countByTipoAndUltimoAcessoEmAfter(Usuario.Tipo tipo, Instant desde);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAtualizar(Long id);

    long countByTipoAndCriadoEmBetween(Usuario.Tipo tipo, Instant inicio, Instant fim);
}
