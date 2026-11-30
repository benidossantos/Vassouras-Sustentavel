package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.ItemImportacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemImportacaoRepository extends JpaRepository<ItemImportacao, Long> {
    List<ItemImportacao> findByImportacaoIdOrderByLinha(Long importacaoId);
}
