package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Pesagem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PesagemRepository extends JpaRepository<Pesagem, Long> {
    List<Pesagem> findByEntregaIdOrderByCriadoEm(Long entregaId);
    boolean existsByEntregaId(Long entregaId);
}
