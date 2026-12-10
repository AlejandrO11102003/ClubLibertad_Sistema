package com.entrepanuelo.dance.dto.helpdesk;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record HelpDeskEventoCrearRequest(
        @NotBlank String tipo,
        @NotBlank String origen,
        @NotBlank String modo,
        @NotBlank @Size(max = 80) String codigo,
        @NotBlank @Size(max = 1000) String mensaje,
        BigDecimal metricaValor,
        boolean umbralSuperado
) {
}
