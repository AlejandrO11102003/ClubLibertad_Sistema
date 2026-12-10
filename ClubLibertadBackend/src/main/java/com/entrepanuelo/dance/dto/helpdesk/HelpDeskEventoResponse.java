package com.entrepanuelo.dance.dto.helpdesk;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record HelpDeskEventoResponse(
        Long id,
        String tipo,
        String origen,
        String modo,
        String codigo,
        String mensaje,
        BigDecimal metricaValor,
        boolean umbralSuperado,
        LocalDateTime fecha,
        boolean procesado,
        Long ticketId
) {
}
