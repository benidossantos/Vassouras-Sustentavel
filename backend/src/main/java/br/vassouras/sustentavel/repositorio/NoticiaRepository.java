package br.vassouras.sustentavel.repositorio;

import br.vassouras.sustentavel.dominio.Noticia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface NoticiaRepository extends JpaRepository<Noticia, Long>, JpaSpecificationExecutor<Noticia> {
    Optional<Noticia> findBySlugAndStatus(String slug, Noticia.Status status);
    boolean existsBySlug(String slug);
    Page<Noticia> findByStatusOrderByPublicadoEmDesc(Noticia.Status status, Pageable pageable);
}
