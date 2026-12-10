package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HelpDeskComentarioRequest(
        @NotBlank @Size(max = 5000) String mensaje,
        boolean interno
) {
}
