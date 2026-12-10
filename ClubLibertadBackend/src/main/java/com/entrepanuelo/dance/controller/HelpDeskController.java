package com.entrepanuelo.dance.controller;

import com.entrepanuelo.dance.dto.ApiResponse;
import com.entrepanuelo.dance.dto.helpdesk.*;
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
@RequestMapping("/api/helpdesk")
@RequiredArgsConstructor
@Tag(name = "Help Desk", description = "Autoservicio de soporte para bailarines")
public class HelpDeskController {

    private final HelpDeskService helpDeskService;

    @GetMapping("/categorias")
    @Operation(summary = "Listar categorías activas para crear tickets")
    public ResponseEntity<ApiResponse<List<HelpDeskCategoriaResponse>>> categorias() {
        return ResponseEntity.ok(ApiResponse.ok(
                "Categorías obtenidas correctamente", helpDeskService.listarCategorias(false)));
    }

    @GetMapping("/conocimiento")
    @Operation(summary = "Buscar artículos publicados de ayuda")
    public ResponseEntity<ApiResponse<List<HelpDeskArticuloResponse>>> conocimiento(
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String texto) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Artículos obtenidos correctamente",
                helpDeskService.listarArticulos(true, categoria, texto)));
    }

    @GetMapping("/conocimiento/{id}")
    @Operation(summary = "Consultar un artículo publicado")
    public ResponseEntity<ApiResponse<HelpDeskArticuloResponse>> articulo(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Artículo obtenido correctamente", helpDeskService.obtenerArticuloPublicado(id)));
    }

    @GetMapping("/tickets")
    @Operation(summary = "Listar los tickets del usuario autenticado")
    public ResponseEntity<ApiResponse<List<HelpDeskTicketResponse>>> misTickets(
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Tickets obtenidos correctamente",
                helpDeskService.listarMisTickets(authentication.getName())));
    }

    @PostMapping("/tickets")
    @Operation(summary = "Crear un ticket de soporte")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> crearTicket(
            @Valid @RequestBody HelpDeskTicketCrearRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                "Ticket creado correctamente",
                helpDeskService.crearMiTicket(request, authentication.getName())));
    }

    @GetMapping("/tickets/{id}")
    @Operation(summary = "Consultar el detalle de un ticket propio")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> ticket(
            @PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Ticket obtenido correctamente",
                helpDeskService.obtenerMiTicket(id, authentication.getName())));
    }

    @PostMapping("/tickets/{id}/comentarios")
    @Operation(summary = "Añadir una respuesta pública al ticket propio")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> comentar(
            @PathVariable Long id,
            @Valid @RequestBody HelpDeskComentarioRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Respuesta añadida correctamente",
                helpDeskService.comentarMiTicket(id, request, authentication.getName())));
    }

    @PostMapping("/tickets/{id}/reabrir")
    @Operation(summary = "Reabrir un ticket propio")
    public ResponseEntity<ApiResponse<HelpDeskTicketDetalleResponse>> reabrir(
            @PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Ticket reabierto correctamente",
                helpDeskService.reabrirMiTicket(id, authentication.getName())));
    }
}
