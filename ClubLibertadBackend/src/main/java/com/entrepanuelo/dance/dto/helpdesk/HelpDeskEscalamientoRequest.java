package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record HelpDeskEscalamientoRequest(
        @NotBlank
        @Pattern(regexp = "BUG|FEATURE|TECHNICAL_DEBT")
        String tipo
) {
}
