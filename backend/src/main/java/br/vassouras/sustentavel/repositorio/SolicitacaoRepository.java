package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Solicitacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long>, JpaSpecificationExecutor<Solicitacao> {
    List<Solicitacao> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);
    Optional<Solicitacao> findByProtocolo(String protocolo);
    long countByStatusIn(List<Solicitacao.Status> status);

    @Query(value = "select nextval('seq_protocolo')", nativeQuery = true)
    long proximoProtocolo();
}
