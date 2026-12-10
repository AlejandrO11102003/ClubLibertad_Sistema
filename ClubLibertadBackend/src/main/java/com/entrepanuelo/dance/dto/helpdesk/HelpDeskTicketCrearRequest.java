package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record HelpDeskTicketCrearRequest(
        @NotBlank String tipo,
        @NotBlank String categoria,
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 10000) String descripcion,
        @NotBlank String impacto,
        @NotBlank String urgencia,
        @Positive Long concursoId,
        @Positive Long inscripcionId
) {
}
