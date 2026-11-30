package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.RegraPontuacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegraPontuacaoRepository extends JpaRepository<RegraPontuacao, Long> {
    List<RegraPontuacao> findByTipoAtividadeAndMaterialIdAndAtivaTrue(RegraPontuacao.TipoAtividade tipo, Long materialId);
    List<RegraPontuacao> findByTipoAtividadeAndAtivaTrue(RegraPontuacao.TipoAtividade tipo);
    Optional<RegraPontuacao> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
}
