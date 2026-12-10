package com.entrepanuelo.dance.dto.helpdesk;

public record HelpDeskDashboardResponse(
        long ticketsAbiertos,
        long ticketsCriticosOAltos,
        long ticketsFueraSla,
        long eventosPendientes,
        long problemasAbiertos,
        long articulosPublicados
) {
}
