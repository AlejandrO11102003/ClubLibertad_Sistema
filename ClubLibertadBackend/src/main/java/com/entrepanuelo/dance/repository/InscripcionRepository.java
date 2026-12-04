package com.entrepanuelo.dance.repository;

import com.entrepanuelo.dance.entity.Inscripcion;
import com.entrepanuelo.dance.entity.enums.EstadoInscripcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    @Query("""
            select i from Inscripcion i
            join fetch i.solicitante s
            join fetch i.pareja p
            where (s.id = :usuarioId or p.id = :usuarioId)
              and i.estado in :estados
            """)
    List<Inscripcion> listarActivasPorUsuario(
            @Param("usuarioId") Long usuarioId,
            @Param("estados") Collection<EstadoInscripcion> estados
    );

    @Query("""
            select i from Inscripcion i
            join fetch i.categoria
            join fetch i.solicitante s
            join fetch i.pareja p
            where i.concurso.id = :concursoId
              and i.estado = :estado
            order by i.categoria.nombre asc, i.id asc
            """)
    List<Inscripcion> listarPorConcursoYEstado(
            @Param("concursoId") Long concursoId,
            @Param("estado") EstadoInscripcion estado
    );

    @Query("""
            select i from Inscripcion i
            where i.solicitante.id = :usuarioId or i.pareja.id = :usuarioId
            order by i.fechaSolicitud desc
            """)
    List<Inscripcion> listarPorUsuario(@Param("usuarioId") Long usuarioId);

    List<Inscripcion> findByPareja_IdAndEstadoOrderByFechaSolicitudDesc(
            Long parejaId,
            EstadoInscripcion estado
    );

    long countByEstado(EstadoInscripcion estado);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Inscripcion i
            set i.estado = :estadoVencida
            where i.estado = :estadoPendiente
              and (
                    i.fechaVencimiento < :ahora
                 or i.concurso.fechaInicio <= :fechaActual
              )
            """)
    int vencerPendientes(
            @Param("estadoPendiente") EstadoInscripcion estadoPendiente,
            @Param("estadoVencida") EstadoInscripcion estadoVencida,
            @Param("ahora") LocalDateTime ahora,
            @Param("fechaActual") LocalDate fechaActual
    );

    List<Inscripcion> findTop5ByOrderByFechaSolicitudDesc();

    long countBySolicitante_IdOrPareja_Id(Long solicitanteId, Long parejaId);

    @Query("""
            select count(i) from Inscripcion i
            where i.concurso.id = :concursoId
              and i.categoria.id = :categoriaId
              and (i.solicitante.id = :usuarioId or i.pareja.id = :usuarioId)
              and i.estado in :estados
            """)
    long contarActivas(
            @Param("concursoId") Long concursoId,
            @Param("categoriaId") Long categoriaId,
            @Param("usuarioId") Long usuarioId,
            @Param("estados") Collection<EstadoInscripcion> estados
    );

    @Query("""
            select count(i) from Inscripcion i
            where i.concurso.id = :concursoId
              and i.categoria.id = :categoriaId
              and i.estado in :estados
            """)
    long contarActivasPorCategoria(
            @Param("concursoId") Long concursoId,
            @Param("categoriaId") Long categoriaId,
            @Param("estados") Collection<EstadoInscripcion> estados
    );

    @Query("""
            select i from Inscripcion i
            where i.concurso.id = :concursoId
              and i.categoria.id = :categoriaId
              and i.estado = :estado
              and (
                    (i.solicitante.dni = :dni1 and i.pareja.dni = :dni2)
                 or (i.solicitante.dni = :dni2 and i.pareja.dni = :dni1)
              )
            """)
    Optional<Inscripcion> buscarConfirmadaPorPareja(
            @Param("concursoId") Long concursoId,
            @Param("categoriaId") Long categoriaId,
            @Param("dni1") String dni1,
            @Param("dni2") String dni2,
            @Param("estado") EstadoInscripcion estado
    );

    @Query("""
            select i from Inscripcion i
            where (:concursoId is null or i.concurso.id = :concursoId)
              and (:categoriaId is null or i.categoria.id = :categoriaId)
              and (:estado is null or i.estado = :estado)
            order by i.fechaSolicitud desc
            """)
    List<Inscripcion> listarAdmin(
            @Param("concursoId") Long concursoId,
            @Param("categoriaId") Long categoriaId,
            @Param("estado") EstadoInscripcion estado
    );
}
