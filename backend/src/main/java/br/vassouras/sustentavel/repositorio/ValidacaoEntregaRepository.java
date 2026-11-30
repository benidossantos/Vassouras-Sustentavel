package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.ValidacaoEntrega;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ValidacaoEntregaRepository extends JpaRepository<ValidacaoEntrega, Long> {
    List<ValidacaoEntrega> findByEntregaIdOrderByCriadoEm(Long entregaId);
}
