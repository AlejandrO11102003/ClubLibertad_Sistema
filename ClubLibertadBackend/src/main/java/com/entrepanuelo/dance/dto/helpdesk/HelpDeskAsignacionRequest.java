package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.Positive;

public record HelpDeskAsignacionRequest(@Positive Long asignadoAId) {
}
