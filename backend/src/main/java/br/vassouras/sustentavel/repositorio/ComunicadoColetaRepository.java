package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.ComunicadoColeta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface ComunicadoColetaRepository extends JpaRepository<ComunicadoColeta, Long> {
    @Query("select c from ComunicadoColeta c where c.ativo = true and c.dataInicio <= :hoje and (c.dataFim is null or c.dataFim >= :hoje) order by c.dataInicio desc")
    List<ComunicadoColeta> vigentes(LocalDate hoje);

    List<ComunicadoColeta> findAllByOrderByCriadoEmDesc();
}
