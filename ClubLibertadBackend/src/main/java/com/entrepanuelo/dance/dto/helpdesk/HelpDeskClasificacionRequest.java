package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;

public record HelpDeskClasificacionRequest(
        @NotBlank String impacto,
        @NotBlank String urgencia
) {
}
