package com.entrepanuelo.dance.dto.helpdesk;

public record HelpDeskCategoriaResponse(
        String codigo,
        String tipo,
        String nombre,
        boolean activa
) {
}
