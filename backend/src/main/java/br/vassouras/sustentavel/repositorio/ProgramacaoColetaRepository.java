package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.ProgramacaoColeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProgramacaoColetaRepository extends JpaRepository<ProgramacaoColeta, Long>, JpaSpecificationExecutor<ProgramacaoColeta> {
    Optional<ProgramacaoColeta> findByCodigo(String codigo);

    @Query("select distinct p from ProgramacaoColeta p join p.rota r left join r.bairros b " +
           "where r.ativo = true and p.status <> br.vassouras.sustentavel.dominio.ProgramacaoColeta.Status.ENCERRADA " +
           "and (:bairroId is null or b.id = :bairroId) order by p.diaSemana, p.horaInicio")
    List<ProgramacaoColeta> publicas(Long bairroId);
}
