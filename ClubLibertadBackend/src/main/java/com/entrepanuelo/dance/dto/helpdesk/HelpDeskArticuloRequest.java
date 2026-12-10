package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record HelpDeskArticuloRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 10000) String sintomas,
        @NotBlank @Size(max = 10000) String causa,
        @NotBlank @Size(max = 10000) String solucionPasoAPaso,
        @NotBlank String categoria,
        @Positive Long problemaId,
        boolean publicado
) {
}
