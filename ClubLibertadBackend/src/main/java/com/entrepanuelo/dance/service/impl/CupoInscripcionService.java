package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.entity.ConcursoCategoria;
import com.entrepanuelo.dance.entity.enums.EstadoInscripcion;
import com.entrepanuelo.dance.exception.BusinessException;
import com.entrepanuelo.dance.repository.ConcursoCategoriaRepository;
import com.entrepanuelo.dance.repository.InscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CupoInscripcionService {

    private static final List<EstadoInscripcion> ESTADOS_ACTIVOS =
            List.of(EstadoInscripcion.PENDIENTE, EstadoInscripcion.CONFIRMADA);

    private final ConcursoCategoriaRepository concursoCategoriaRepository;
    private final InscripcionRepository inscripcionRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public ConcursoCategoria bloquearAsignacion(Long concursoId, Long categoriaId) {
        return concursoCategoriaRepository.buscarParaInscripcion(concursoId, categoriaId)
                .orElseThrow(() -> new BusinessException(
                        "La categoría seleccionada no pertenece al concurso"));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void validarCupoDisponible(ConcursoCategoria asignacion) {
        Integer cupo = asignacion.getCupo();
        if (cupo == null) {
            return;
        }

        long inscripcionesActivas = inscripcionRepository.contarActivasPorCategoria(
                asignacion.getConcurso().getId(),
                asignacion.getCategoria().getId(),
                ESTADOS_ACTIVOS);

        if (inscripcionesActivas >= cupo) {
            throw new BusinessException(
                    "Se alcanzó el cupo máximo de parejas para esta categoría");
        }
    }
}
