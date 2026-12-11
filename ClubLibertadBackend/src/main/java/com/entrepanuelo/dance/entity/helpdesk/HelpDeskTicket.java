package com.entrepanuelo.dance.entity.helpdesk;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor
public class HelpDeskTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ticket")
    private Long id;

    @Column(name = "codigo", nullable = false, unique = true, length = 16)
    private String codigo;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "categoria", nullable = false, length = 40)
    private String categoria;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descripcion", nullable = false, columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "impacto", nullable = false, length = 10)
    private String impacto;

    @Column(name = "urgencia", nullable = false, length = 10)
    private String urgencia;

    @Column(name = "prioridad", nullable = false, length = 10)
    private String prioridad;

    @Column(name = "solicitante_id", nullable = false)
    private Long solicitanteId;

    @Column(name = "asignado_a_id")
    private Long asignadoAId;

    @Column(name = "concurso_id")
    private Long concursoId;

    @Column(name = "inscripcion_id")
    private Long inscripcionId;

    @Column(name = "problema_id")
    private Long problemaId;

    @Column(name = "evento_origen_id")
    private Long eventoOrigenId;

    @Column(name = "canal", nullable = false, length = 10)
    private String canal;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_primera_respuesta")
    private LocalDateTime fechaPrimeraRespuesta;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @Column(name = "fecha_limite_sla")
    private LocalDateTime fechaLimiteSla;

    @Column(name = "solucion_aplicada", columnDefinition = "TEXT")
    private String solucionAplicada;

    @Column(name = "creado_automaticamente", nullable = false)
    private boolean creadoAutomaticamente;

    @Column(name = "jira_issue_key", unique = true, length = 32)
    private String jiraIssueKey;

    @Column(name = "jira_issue_url", columnDefinition = "TEXT")
    private String jiraIssueUrl;

    @Column(name = "jira_issue_type", length = 30)
    private String jiraIssueType;

    @Column(name = "jira_status_name", length = 100)
    private String jiraStatusName;

    @Column(name = "jira_status_summary", length = 24)
    private String jiraStatusSummary;
}
