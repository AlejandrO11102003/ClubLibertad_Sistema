package com.entrepanuelo.dance.controller;

import com.entrepanuelo.dance.dto.ApiResponse;
import com.entrepanuelo.dance.dto.helpdesk.*;
import com.entrepanuelo.dance.entity.Usuario;
import com.entrepanuelo.dance.service.HelpDeskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/helpdesk")
@RequiredArgsConstructor
@Tag(name = "Administración Help Desk", description = "Operación y conocimiento de soporte")
public class AdminHelpDeskController {

    private final HelpDeskService helpDeskService;

    @GetMapping("/dashboard")
    @Operation(summary = "Obtener indicadores del Help Desk")
    public ResponseEntity<ApiResponse<HelpDeskDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Indicadores obtenidos correctamente", helpDeskService.obtenerDashboard()));
    }

    @GetMapping("/categorias")
    @Operation(summary = "Listar todas las categorías")
    public ResponseEntity<ApiResponse<List<HelpDeskCategoriaResponse>>> categorias() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Categorías obtenidas correctamente", helpDeskService.listarCategorias(true)));
    }

    @PatchMapping("/categorias/{codigo}")
    @Operation(summary = "Actualizar nombre o disponibilidad de una categoría")
    public ResponseEntity<ApiResponse<HelpDeskCategoriaResponse>> actualizarCategoria(
            @PathVariable String codigo,
            @Valid @RequestBody HelpDeskCategoriaUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Categoría actualizada correctamente",
                helpDeskService.actualizarCategoria(codigo, request)));
    }

    @GetMapping("/agentes")
    @Operation(summary = "Listar agentes administrativos activos")
    public ResponseEntity<ApiResponse<List<HelpDeskAgenteResponse>>> agentes() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Agentes obtenidos correctamente", helpDeskService.listarAgentes()));
    }

    @GetMapping("/tickets")
    @Operation(summary = "Buscar y filtrar tickets")
    public ResponseEntity<ApiResponse<List<HelpDeskTicketResponse>>> tickets(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String prioridad,
            @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "50") int tamanio) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Tickets obtenidos correctamente",
                helpDeskService.listarTicketsAdmin(
                        estado, tipo, categoria, prioridad, texto, pagina, tamanio)));
    }

    @GetMapping("/tickets/{id}")
    @Operation(summary = "Consultar detalle, conversación e historial del ticket")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> ticket(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Ticket obtenido correctamente", helpDeskService.obtenerTicketAdmin(id)));
    }

    @PatchMapping("/tickets/{id}/estado")
    @Operation(summary = "Cambiar estado siguiendo las transiciones permitidas")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskEstadoRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Estado actualizado correctamente",
                helpDeskService.cambiarEstado(id, request, actor)));
    }

    @PatchMapping("/tickets/{id}/asignacion")
    @Operation(summary = "Asignar o desasignar el ticket a un agente")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> asignar(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskAsignacionRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Asignación actualizada correctamente",
                helpDeskService.asignarTicket(id, request, actor)));
    }

    @PatchMapping("/tickets/{id}/clasificacion")
    @Operation(summary = "Actualizar impacto y urgencia y recalcular la prioridad y el SLA")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> clasificar(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskClasificacionRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Clasificación actualizada correctamente",
                helpDeskService.cambiarClasificacion(id, request, actor)));
    }

    @PatchMapping("/tickets/{id}/solucion")
    @Operation(summary = "Registrar la solución y resolver el ticket")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> resolver(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskSolucionRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Ticket resuelto correctamente",
                helpDeskService.resolverTicket(id, request, actor)));
    }

    @PostMapping("/tickets/{id}/escalar-jira")
    @Operation(summary = "Crear un issue en Jira para un cambio aprobado por soporte")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> escalarAJira(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskEscalamientoRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Ticket escalado a desarrollo en Jira",
                helpDeskService.escalarAJira(id, request, actor)));
    }

    @PatchMapping("/tickets/{id}/problema")
    @Operation(summary = "Vincular o desvincular un problema conocido")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> vincularProblema(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskProblemaLinkRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Problema vinculado correctamente",
                helpDeskService.vincularProblema(id, request, actor)));
    }

    @PostMapping("/tickets/{id}/comentarios")
    @Operation(summary = "Añadir respuesta o nota interna")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> comentar(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskComentarioRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Comentario añadido correctamente",
                helpDeskService.comentarTicketAdmin(id, request, actor)));
    }

    @GetMapping("/eventos")
    @Operation(summary = "Listar eventos de sistema")
    public ResponseEntity<ApiResponse<List<HelpDeskEventoResponse>>> eventos() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Eventos obtenidos correctamente", helpDeskService.listarEventos()));
    }

    @PostMapping("/eventos")
    @Operation(summary = "Registrar evento y generar ticket en modo activo")
    public ResponseEntity<ApiResponse<HelpDeskEventoResponse>> registrarEvento(
            @Valid @RequestBody HelpDeskEventoCrearRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Evento registrado correctamente",
                helpDeskService.registrarEvento(request, actor)));
    }

    @PatchMapping("/eventos/{id}/procesado")
    @Operation(summary = "Actualizar estado de procesamiento de un evento")
    public ResponseEntity<ApiResponse<HelpDeskEventoResponse>> procesarEvento(
            @PathVariable Long id, @RequestParam boolean procesado) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Evento actualizado correctamente",
                helpDeskService.cambiarEventoProcesado(id, procesado)));
    }

    @GetMapping("/problemas")
    @Operation(summary = "Listar problemas conocidos y en análisis")
    public ResponseEntity<ApiResponse<List<HelpDeskProblemaResponse>>> problemas() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Problemas obtenidos correctamente", helpDeskService.listarProblemas()));
    }

    @PostMapping("/problemas")
    @Operation(summary = "Crear un registro de problema")
    public ResponseEntity<ApiResponse<HelpDeskProblemaResponse>> crearProblema(
            @Valid @RequestBody HelpDeskProblemaRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Problema creado correctamente",
                helpDeskService.crearProblema(request, actor)));
    }

    @PutMapping("/problemas/{id}")
    @Operation(summary = "Actualizar un problema")
    public ResponseEntity<ApiResponse<HelpDeskProblemaResponse>> actualizarProblema(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskProblemaRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Problema actualizado correctamente",
                helpDeskService.actualizarProblema(id, request, actor)));
    }

    @GetMapping("/conocimiento")
    @Operation(summary = "Listar artículos publicados y borradores")
    public ResponseEntity<ApiResponse<List<HelpDeskArticuloResponse>>> conocimiento(
            @RequestParam(required = false) Boolean publicado,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String texto) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Artículos obtenidos correctamente",
                helpDeskService.listarArticulos(publicado, categoria, texto)));
    }

    @PostMapping("/conocimiento")
    @Operation(summary = "Crear un artículo de conocimiento")
    public ResponseEntity<ApiResponse<HelpDeskArticuloResponse>> crearArticulo(
            @Valid @RequestBody HelpDeskArticuloRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Artículo creado correctamente",
                helpDeskService.crearArticulo(request, actor)));
    }

    @PutMapping("/conocimiento/{id}")
    @Operation(summary = "Actualizar o publicar un artículo")
    public ResponseEntity<ApiResponse<HelpDeskArticuloResponse>> actualizarArticulo(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskArticuloRequest request,
            Authentication authentication) {
        Usuario actor = helpDeskService.usuarioAutenticado(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok(
                "Artículo actualizado correctamente",
                helpDeskService.actualizarArticulo(id, request, actor)));
    }
}
