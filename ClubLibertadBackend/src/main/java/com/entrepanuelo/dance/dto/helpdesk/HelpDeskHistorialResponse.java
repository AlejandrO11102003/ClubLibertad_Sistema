package com.entrepanuelo.dance.dto.helpdesk;

import java.time.LocalDateTime;

public record HelpDeskHistorialResponse(
        Long id,
        Long usuarioId,
        String accion,
        String valorAnterior,
        String valorNuevo,
        String detalle,
        LocalDateTime fecha
) {
}
