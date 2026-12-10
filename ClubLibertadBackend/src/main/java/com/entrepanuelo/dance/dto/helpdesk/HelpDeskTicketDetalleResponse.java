package com.entrepanuelo.dance.dto.helpdesk;

import java.util.List;

public record HelpDeskTicketDetalleResponse(
        HelpDeskTicketResponse ticket,
        List<HelpDeskComentarioResponse> comentarios,
        List<HelpDeskHistorialResponse> historial
) {
}
