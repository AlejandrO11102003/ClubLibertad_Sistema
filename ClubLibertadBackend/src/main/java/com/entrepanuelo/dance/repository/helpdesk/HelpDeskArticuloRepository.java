package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskArticulo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HelpDeskArticuloRepository extends JpaRepository<HelpDeskArticulo, Long> {

    long countByPublicadoTrue();

    @Query("""
            SELECT a FROM HelpDeskArticulo a
            WHERE (:publicado IS NULL OR a.publicado = :publicado)
              AND (:categoria IS NULL OR a.categoria = :categoria)
              AND (:texto IS NULL OR
                   LOWER(a.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) OR
                   LOWER(a.sintomas) LIKE LOWER(CONCAT('%', :texto, '%')) OR
                   LOWER(a.solucionPasoAPaso) LIKE LOWER(CONCAT('%', :texto, '%')))
            ORDER BY a.updatedAt DESC
            """)
    List<HelpDeskArticulo> buscar(
            @Param("publicado") Boolean publicado,
            @Param("categoria") String categoria,
            @Param("texto") String texto);
}
