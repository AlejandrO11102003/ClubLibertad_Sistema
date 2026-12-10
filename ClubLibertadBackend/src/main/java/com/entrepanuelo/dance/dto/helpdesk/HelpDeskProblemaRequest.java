package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record HelpDeskProblemaRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotBlank @Size(max = 10000) String descripcion,
        @NotBlank String estado,
        @NotBlank String tipo,
        @Size(max = 10000) String causaRaiz,
        @Size(max = 10000) String workaround,
        @Size(max = 10000) String solucionDefinitiva,
        @Positive Long responsableId
) {
}
