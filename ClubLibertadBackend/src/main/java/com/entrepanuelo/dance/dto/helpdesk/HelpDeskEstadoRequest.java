package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;

public record HelpDeskEstadoRequest(@NotBlank String estado) {
}
