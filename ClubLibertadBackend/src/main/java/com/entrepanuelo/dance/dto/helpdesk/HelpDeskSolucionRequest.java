package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HelpDeskSolucionRequest(@NotBlank @Size(max = 10000) String solucionAplicada) {
}
