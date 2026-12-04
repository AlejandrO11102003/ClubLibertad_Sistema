package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.entity.Usuario;
import com.entrepanuelo.dance.entity.enums.EstadoInscripcion;
import com.entrepanuelo.dance.entity.enums.GeneroBailarin;
import com.entrepanuelo.dance.exception.BusinessException;
import com.entrepanuelo.dance.repository.InscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class InscripcionValidator {

    private static final List<EstadoInscripcion> ESTADOS_ACTIVOS =
            List.of(EstadoInscripcion.PENDIENTE, EstadoInscripcion.CONFIRMADA);

    private final InscripcionRepository inscripcionRepository;

    public void validarParejaMixta(Usuario solicitante, Usuario pareja) {
        GeneroBailarin generoSolicitante = solicitante.getPerfil() != null
                ? solicitante.getPerfil().getGenero() : null;
        GeneroBailarin generoPareja = pareja.getPerfil() != null
                ? pareja.getPerfil().getGenero() : null;

        if (generoSolicitante == null) {
            throw new BusinessException(
                    "Completa tu género como Hombre o Mujer en tu perfil antes de inscribirte");
        }

        if (generoPareja == null) {
            throw new BusinessException(
                    "Tu pareja debe completar su género como Hombre o Mujer en su perfil");
        }

        if (generoSolicitante == generoPareja) {
            throw new BusinessException(
                    "La inscripción requiere una pareja formada por un hombre y una mujer");
        }
    }

    public void validarSinInscripcionActiva(Long concursoId, Long categoriaId,
                                             Long usuarioId, String mensaje) {
        long activas = inscripcionRepository.contarActivas(
                concursoId, categoriaId, usuarioId, ESTADOS_ACTIVOS);

        if (activas > 0) {
            throw new BusinessException(mensaje);
        }
    }
}
