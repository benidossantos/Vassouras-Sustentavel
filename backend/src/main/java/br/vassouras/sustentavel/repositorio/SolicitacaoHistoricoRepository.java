package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.SolicitacaoHistorico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SolicitacaoHistoricoRepository extends JpaRepository<SolicitacaoHistorico, Long> {
    List<SolicitacaoHistorico> findBySolicitacaoIdOrderByCriadoEm(Long solicitacaoId);
}
