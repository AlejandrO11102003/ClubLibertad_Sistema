package com.entrepanuelo.dance.dto.helpdesk;

import java.time.LocalDateTime;

public record HelpDeskArticuloResponse(
        Long id,
        String titulo,
        String sintomas,
        String causa,
        String solucionPasoAPaso,
        String categoria,
        Long problemaId,
        boolean publicado,
        int vecesUtilizado,
        Long autorId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
