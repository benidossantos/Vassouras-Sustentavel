package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Recompensa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface RecompensaRepository extends JpaRepository<Recompensa, Long> {
    List<Recompensa> findAllByAtivaTrueOrderByCustoPontos();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Recompensa r where r.id = :id")
    Optional<Recompensa> buscarParaAtualizar(Long id);
}
