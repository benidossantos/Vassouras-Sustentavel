package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Importacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportacaoRepository extends JpaRepository<Importacao, Long> {
    boolean existsByTipoAndHashArquivoAndStatus(String tipo, String hash, Importacao.Status status);
    Page<Importacao> findAllByOrderByCriadoEmDesc(Pageable pageable);
}
