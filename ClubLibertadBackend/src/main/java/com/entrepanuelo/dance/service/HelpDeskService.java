package com.entrepanuelo.dance.service;

import com.entrepanuelo.dance.dto.helpdesk.*;
import com.entrepanuelo.dance.entity.Usuario;

import java.util.List;

public interface HelpDeskService {

    Usuario usuarioAutenticado(String dni);

    List<HelpDeskCategoriaResponse> listarCategorias(boolean incluirInactivas);

    HelpDeskCategoriaResponse actualizarCategoria(
            String codigo, HelpDeskCategoriaUpdateRequest request);

    List<HelpDeskTicketResponse> listarMisTickets(String dni);

    HelpDeskTicketDetalleResponse obtenerMiTicket(Long id, String dni);

    HelpDeskTicketDetalleResponse crearMiTicket(HelpDeskTicketCrearRequest request, String dni);

    HelpDeskTicketDetalleResponse comentarMiTicket(
            Long id, HelpDeskComentarioRequest request, String dni);

    HelpDeskTicketDetalleResponse reabrirMiTicket(Long id, String dni);

    List<HelpDeskTicketResponse> listarTicketsAdmin(
            String estado, String tipo, String categoria, String prioridad, String texto,
            int pagina, int tamanio);

    HelpDeskTicketDetalleResponse obtenerTicketAdmin(Long id);

    HelpDeskTicketDetalleResponse cambiarEstado(
            Long id, HelpDeskEstadoRequest request, Usuario actor);

    HelpDeskTicketDetalleResponse asignarTicket(
            Long id, HelpDeskAsignacionRequest request, Usuario actor);

    HelpDeskTicketDetalleResponse cambiarClasificacion(
            Long id, HelpDeskClasificacionRequest request, Usuario actor);

    HelpDeskTicketDetalleResponse resolverTicket(
            Long id, HelpDeskSolucionRequest request, Usuario actor);

    HelpDeskTicketDetalleResponse escalarAJira(
            Long id, HelpDeskEscalamientoRequest request, Usuario actor);

    boolean actualizarEstadoJira(String issueKey, String statusName);

    HelpDeskTicketDetalleResponse vincularProblema(
            Long id, HelpDeskProblemaLinkRequest request, Usuario actor);

    HelpDeskTicketDetalleResponse comentarTicketAdmin(
            Long id, HelpDeskComentarioRequest request, Usuario actor);

    HelpDeskDashboardResponse obtenerDashboard();

    List<HelpDeskAgenteResponse> listarAgentes();

    List<HelpDeskEventoResponse> listarEventos();

    HelpDeskEventoResponse registrarEvento(HelpDeskEventoCrearRequest request, Usuario actor);

    HelpDeskEventoResponse cambiarEventoProcesado(Long id, boolean procesado);

    List<HelpDeskProblemaResponse> listarProblemas();

    HelpDeskProblemaResponse crearProblema(HelpDeskProblemaRequest request, Usuario actor);

    HelpDeskProblemaResponse actualizarProblema(
            Long id, HelpDeskProblemaRequest request, Usuario actor);

    List<HelpDeskArticuloResponse> listarArticulos(
            Boolean publicado, String categoria, String texto);

    HelpDeskArticuloResponse obtenerArticuloPublicado(Long id);

    HelpDeskArticuloResponse crearArticulo(HelpDeskArticuloRequest request, Usuario actor);

    HelpDeskArticuloResponse actualizarArticulo(
            Long id, HelpDeskArticuloRequest request, Usuario actor);
}
