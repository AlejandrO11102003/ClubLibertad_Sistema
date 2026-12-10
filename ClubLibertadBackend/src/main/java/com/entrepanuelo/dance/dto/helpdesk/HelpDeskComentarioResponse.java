package com.entrepanuelo.dance.dto.helpdesk;

import java.time.LocalDateTime;

public record HelpDeskComentarioResponse(
        Long id,
        Long autorId,
        String autorNombre,
        String mensaje,
        boolean interno,
        LocalDateTime fecha
) {
}
