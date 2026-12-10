package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.Positive;

public record HelpDeskProblemaLinkRequest(@Positive Long problemaId) {
}
