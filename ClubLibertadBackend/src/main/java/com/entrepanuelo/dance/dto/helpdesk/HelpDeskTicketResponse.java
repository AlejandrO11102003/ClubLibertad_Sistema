package com.entrepanuelo.dance.dto.helpdesk;

import java.time.LocalDateTime;

public record HelpDeskTicketResponse(
        Long id,
        String codigo,
        String tipo,
        String categoria,
        String categoriaNombre,
        String titulo,
        String descripcion,
        String estado,
        String impacto,
        String urgencia,
        String prioridad,
        Long solicitanteId,
        String solicitanteNombre,
        Long asignadoAId,
        String asignadoANombre,
        Long concursoId,
        Long inscripcionId,
        Long problemaId,
        Long eventoOrigenId,
        String canal,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaPrimeraRespuesta,
        LocalDateTime fechaResolucion,
        LocalDateTime fechaCierre,
        LocalDateTime fechaLimiteSla,
        String solucionAplicada,
        boolean creadoAutomaticamente,
        boolean escaladoDesarrollo,
        String estadoDesarrollo,
        String jiraIssueKey,
        String jiraIssueUrl,
        String jiraIssueType,
        String jiraStatusName
) {
}
