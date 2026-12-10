package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HelpDeskCategoriaUpdateRequest(
        @NotBlank @Size(max = 100) String nombre,
        boolean activa
) {
}
