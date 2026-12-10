package com.entrepanuelo.dance.dto.helpdesk;

import java.time.LocalDateTime;

public record HelpDeskProblemaResponse(
        Long id,
        String codigo,
        String titulo,
        String descripcion,
        String estado,
        String tipo,
        String causaRaiz,
        String workaround,
        String solucionDefinitiva,
        LocalDateTime fechaApertura,
        LocalDateTime fechaCierre,
        Long responsableId,
        String responsableNombre
) {
}
