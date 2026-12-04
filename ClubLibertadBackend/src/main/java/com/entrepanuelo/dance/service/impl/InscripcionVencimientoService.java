package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.entity.enums.EstadoInscripcion;
import com.entrepanuelo.dance.repository.InscripcionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class InscripcionVencimientoService {

    private static final ZoneId ZONA_HORARIA_PERU = ZoneId.of("America/Lima");

    private final InscripcionRepository inscripcionRepository;

    @Transactional
    public int vencerPendientes() {
        return inscripcionRepository.vencerPendientes(
                EstadoInscripcion.PENDIENTE,
                EstadoInscripcion.VENCIDA,
                LocalDateTime.now(),
                LocalDate.now(ZONA_HORARIA_PERU));
    }
}
