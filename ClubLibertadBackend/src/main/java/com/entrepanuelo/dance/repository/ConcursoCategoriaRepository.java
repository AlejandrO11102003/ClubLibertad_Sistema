package com.entrepanuelo.dance.repository;

import com.entrepanuelo.dance.entity.ConcursoCategoria;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ConcursoCategoriaRepository extends JpaRepository<ConcursoCategoria, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select cc from ConcursoCategoria cc
            where cc.concurso.id = :concursoId
              and cc.categoria.id = :categoriaId
            """)
    Optional<ConcursoCategoria> buscarParaInscripcion(
            @Param("concursoId") Long concursoId,
            @Param("categoriaId") Long categoriaId
    );
}
