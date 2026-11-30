package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.CampanhaParticipacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CampanhaParticipacaoRepository extends JpaRepository<CampanhaParticipacao, Long> {
    Optional<CampanhaParticipacao> findByCampanhaIdAndUsuarioId(Long campanhaId, Long usuarioId);
    List<CampanhaParticipacao> findByCampanhaIdOrderByCriadoEm(Long campanhaId);
    List<CampanhaParticipacao> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
    long countByCampanhaIdAndStatusNot(Long campanhaId, CampanhaParticipacao.Status status);
    long countByStatus(CampanhaParticipacao.Status status);
}
