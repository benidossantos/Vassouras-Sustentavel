package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.TokenUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface TokenUsuarioRepository extends JpaRepository<TokenUsuario, Long> {
    Optional<TokenUsuario> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update TokenUsuario t set t.usadoEm = :agora where t.usuario.id = :usuarioId and t.tipo = :tipo and t.usadoEm is null")
    int invalidarTodos(Long usuarioId, TokenUsuario.Tipo tipo, Instant agora);
}
