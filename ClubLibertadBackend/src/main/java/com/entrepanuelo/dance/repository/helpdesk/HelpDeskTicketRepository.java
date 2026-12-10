package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.time.LocalDateTime;
import java.util.Optional;

public interface HelpDeskTicketRepository extends JpaRepository<HelpDeskTicket, Long> {

    Page<HelpDeskTicket> findBySolicitanteIdOrderByFechaCreacionDesc(
            Long solicitanteId, Pageable pageable);

    Optional<HelpDeskTicket> findByCodigo(String codigo);

    boolean existsByCodigo(String codigo);

    @Query("""
            SELECT t FROM HelpDeskTicket t
            WHERE (:estado IS NULL OR t.estado = :estado)
              AND (:tipo IS NULL OR t.tipo = :tipo)
              AND (:categoria IS NULL OR t.categoria = :categoria)
              AND (:prioridad IS NULL OR t.prioridad = :prioridad)
              AND (:texto IS NULL OR
                   LOWER(t.codigo) LIKE LOWER(CONCAT('%', :texto, '%')) OR
                   LOWER(t.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) OR
                   LOWER(t.descripcion) LIKE LOWER(CONCAT('%', :texto, '%')))
            """)
    Page<HelpDeskTicket> buscarAdmin(
            @Param("estado") String estado,
            @Param("tipo") String tipo,
            @Param("categoria") String categoria,
            @Param("prioridad") String prioridad,
            @Param("texto") String texto,
            Pageable pageable);

    long countByEstadoIn(Collection<String> estados);

    long countByPrioridadInAndFechaCierreIsNull(Collection<String> prioridades);

    @Query("""
            SELECT COUNT(t) FROM HelpDeskTicket t
            WHERE t.fechaCierre IS NULL
              AND t.fechaLimiteSla IS NOT NULL
              AND t.fechaLimiteSla < :ahora
            """)
    long countFueraSla(@Param("ahora") LocalDateTime ahora);
}
