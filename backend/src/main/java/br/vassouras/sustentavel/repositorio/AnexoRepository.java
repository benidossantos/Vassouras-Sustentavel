package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Anexo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnexoRepository extends JpaRepository<Anexo, Long> {
    List<Anexo> findByEntidadeAndEntidadeIdOrderByCriadoEm(String entidade, Long entidadeId);
    long countByEntidadeAndEntidadeId(String entidade, Long entidadeId);
    Optional<Anexo> findByNomeArmazenado(String nome);
}
