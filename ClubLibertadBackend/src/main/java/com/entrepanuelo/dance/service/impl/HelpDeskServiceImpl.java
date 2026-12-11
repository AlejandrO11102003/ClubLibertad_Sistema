package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.dto.helpdesk.*;
import com.entrepanuelo.dance.entity.Perfil;
import com.entrepanuelo.dance.entity.Usuario;
import com.entrepanuelo.dance.entity.enums.Rol;
import com.entrepanuelo.dance.entity.helpdesk.*;
import com.entrepanuelo.dance.exception.BusinessException;
import com.entrepanuelo.dance.exception.ResourceNotFoundException;
import com.entrepanuelo.dance.repository.UsuarioRepository;
import com.entrepanuelo.dance.repository.helpdesk.*;
import com.entrepanuelo.dance.service.HelpDeskService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class HelpDeskServiceImpl implements HelpDeskService {

    private static final Set<String> TIPOS_TICKET = Set.of("INCIDENTE", "PETICION");
    private static final Set<String> IMPACTOS = Set.of("BAJO", "MEDIO", "ALTO");
    private static final Set<String> URGENCIAS = Set.of("BAJA", "MEDIA", "ALTA");
    private static final Set<String> ESTADOS_TICKET = Set.of(
            "NUEVO", "ASIGNADO", "EN_PROCESO", "PENDIENTE_USUARIO",
            "RESUELTO", "CERRADO", "REABIERTO");
    private static final Set<String> TIPOS_EVENTO = Set.of("INFORMATIVO", "ADVERTENCIA", "EXCEPCION");
    private static final Set<String> ORIGENES_EVENTO = Set.of(
            "OCR", "IMPORTACION_EXCEL", "VENCIMIENTOS_JOB", "AUTH", "HEALTH", "INSCRIPCIONES");
    private static final Set<String> MODOS_EVENTO = Set.of("ACTIVO", "PASIVO");
    private static final Set<String> ESTADOS_PROBLEMA = Set.of(
            "ABIERTO", "EN_ANALISIS", "ERROR_CONOCIDO", "RESUELTO", "CERRADO");
    private static final Set<String> TIPOS_PROBLEMA = Set.of("REACTIVO", "PROACTIVO");
    private static final List<String> ESTADOS_ABIERTOS = List.of(
            "NUEVO", "ASIGNADO", "EN_PROCESO", "PENDIENTE_USUARIO", "REABIERTO");
    private static final Map<String, String> CATEGORIA_POR_ORIGEN = Map.of(
            "OCR", "OCR_DNI",
            "IMPORTACION_EXCEL", "RESULTADOS",
            "VENCIMIENTOS_JOB", "INSCRIPCION",
            "AUTH", "LOGIN",
            "HEALTH", "DISPONIBILIDAD",
            "INSCRIPCIONES", "INSCRIPCION");

    private final HelpDeskTicketCategoriaRepository categoriaRepository;
    private final HelpDeskTicketRepository ticketRepository;
    private final HelpDeskTicketComentarioRepository comentarioRepository;
    private final HelpDeskTicketHistorialRepository historialRepository;
    private final HelpDeskEventoRepository eventoRepository;
    private final HelpDeskProblemaRepository problemaRepository;
    private final HelpDeskArticuloRepository articuloRepository;
    private final UsuarioRepository usuarioRepository;
    private final JdbcTemplate jdbcTemplate;
    private final JiraIntegrationService jiraIntegrationService;

    @Override
    @Transactional(readOnly = true)
    public Usuario usuarioAutenticado(String dni) {
        return usuarioRepository.findByDni(dni)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskCategoriaResponse> listarCategorias(boolean incluirInactivas) {
        List<HelpDeskTicketCategoria> categorias = incluirInactivas
                ? categoriaRepository.findAllByOrderByTipoAscNombreAsc()
                : categoriaRepository.findByActivaTrueOrderByTipoAscNombreAsc();
        return categorias.stream().map(this::respuestaCategoria).toList();
    }

    @Override
    @Transactional
    public HelpDeskCategoriaResponse actualizarCategoria(
            String codigo, HelpDeskCategoriaUpdateRequest request) {
        HelpDeskTicketCategoria categoria = categoriaRepository.findById(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
        categoria.setNombre(request.nombre().trim());
        categoria.setActiva(request.activa());
        return respuestaCategoria(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskTicketResponse> listarMisTickets(String dni) {
        Usuario usuario = usuarioAutenticado(dni);
        return ticketRepository.findBySolicitanteIdOrderByFechaCreacionDesc(
                        usuario.getId(), PageRequest.of(0, 100))
                .getContent().stream().map(ticket -> respuestaTicket(ticket, false)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HelpDeskTicketDetalleResponse obtenerMiTicket(Long id, String dni) {
        HelpDeskTicket ticket = buscarTicket(id);
        verificarSolicitante(ticket, dni);
        return detalle(ticket, false);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse crearMiTicket(HelpDeskTicketCrearRequest request, String dni) {
        Usuario solicitante = usuarioAutenticado(dni);
        HelpDeskTicketCategoria categoria = validarCategoria(request.tipo(), request.categoria());
        String impacto = valorPermitido(request.impacto(), IMPACTOS, "impacto");
        String urgencia = valorPermitido(request.urgencia(), URGENCIAS, "urgencia");
        String prioridad = HelpDeskRules.calcularPrioridad(impacto, urgencia);
        LocalDateTime ahora = ahoraUtc();

        HelpDeskTicket ticket = new HelpDeskTicket();
        ticket.setCodigo(siguienteCodigoTicket());
        ticket.setTipo(categoria.getTipo());
        ticket.setCategoria(categoria.getCodigo());
        ticket.setTitulo(request.titulo().trim());
        ticket.setDescripcion(request.descripcion().trim());
        ticket.setEstado("NUEVO");
        ticket.setImpacto(impacto);
        ticket.setUrgencia(urgencia);
        ticket.setPrioridad(prioridad);
        ticket.setSolicitanteId(solicitante.getId());
        ticket.setConcursoId(request.concursoId());
        ticket.setInscripcionId(request.inscripcionId());
        ticket.setCanal("WEB");
        ticket.setFechaCreacion(ahora);
        ticket.setFechaLimiteSla(ahora.plus(HelpDeskRules.plazoSla(prioridad)));
        ticket.setCreadoAutomaticamente(false);

        HelpDeskTicket guardado = ticketRepository.save(ticket);
        registrarHistorial(guardado, solicitante, "CREADO", null, "NUEVO",
                "Ticket creado por el solicitante");
        return detalle(guardado, false);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse comentarMiTicket(
            Long id, HelpDeskComentarioRequest request, String dni) {
        HelpDeskTicket ticket = buscarTicket(id);
        Usuario autor = usuarioAutenticado(dni);
        verificarSolicitante(ticket, dni);
        agregarComentario(ticket, autor, request.mensaje(), false);
        if ("RESUELTO".equals(ticket.getEstado())) {
            cambiarEstadoInterno(ticket, "REABIERTO", autor, "Reabierto por respuesta del solicitante");
        }
        return detalle(ticket, false);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse reabrirMiTicket(Long id, String dni) {
        HelpDeskTicket ticket = buscarTicket(id);
        Usuario solicitante = usuarioAutenticado(dni);
        verificarSolicitante(ticket, dni);
        HelpDeskRules.validarReaperturaSolicitante(ticket.getEstado());
        cambiarEstadoInterno(ticket, "REABIERTO", solicitante, "Reabierto por el solicitante");
        return detalle(ticket, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskTicketResponse> listarTicketsAdmin(
            String estado, String tipo, String categoria, String prioridad, String texto,
            int pagina, int tamanio) {
        String estadoNormalizado = normalizarFiltro(estado, ESTADOS_TICKET, "estado");
        String tipoNormalizado = normalizarFiltro(tipo, TIPOS_TICKET, "tipo");
        String prioridadNormalizada = normalizarFiltro(
                prioridad, Set.of("BAJA", "MEDIA", "ALTA", "CRITICA"), "prioridad");
        String categoriaNormalizada = limpiar(textoVacioANull(categoria));
        String textoNormalizado = limpiar(textoVacioANull(texto));
        int paginaSegura = Math.max(0, pagina);
        int tamanioSeguro = Math.max(1, Math.min(100, tamanio));

        Specification<HelpDeskTicket> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (estadoNormalizado != null) {
                predicates.add(builder.equal(root.get("estado"), estadoNormalizado));
            }
            if (tipoNormalizado != null) {
                predicates.add(builder.equal(root.get("tipo"), tipoNormalizado));
            }
            if (categoriaNormalizada != null) {
                predicates.add(builder.equal(root.get("categoria"), categoriaNormalizada));
            }
            if (prioridadNormalizada != null) {
                predicates.add(builder.equal(root.get("prioridad"), prioridadNormalizada));
            }
            if (textoNormalizado != null) {
                String patron = "%" + textoNormalizado.toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("codigo")), patron),
                        builder.like(builder.lower(root.get("titulo")), patron),
                        builder.like(builder.lower(root.get("descripcion")), patron)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return ticketRepository.findAll(specification,
                        PageRequest.of(paginaSegura, tamanioSeguro,
                                Sort.by(Sort.Direction.DESC, "fechaCreacion")))
                .getContent().stream().map(ticket -> respuestaTicket(ticket, true)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HelpDeskTicketDetalleResponse obtenerTicketAdmin(Long id) {
        return detalle(buscarTicket(id), true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse cambiarEstado(
            Long id, HelpDeskEstadoRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        String estado = valorPermitido(request.estado(), ESTADOS_TICKET, "estado");
        cambiarEstadoInterno(ticket, estado, actor, "Estado actualizado por soporte");
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse asignarTicket(
            Long id, HelpDeskAsignacionRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        Long anteriorId = ticket.getAsignadoAId();
        String anterior = anteriorId == null ? null : nombreUsuario(anteriorId);
        Usuario agente = request.asignadoAId() == null
                ? null
                : usuarioRepository.findById(request.asignadoAId())
                    .filter(u -> u.getRol() == Rol.ADMIN && Boolean.TRUE.equals(u.getActivo()))
                    .orElseThrow(() -> new BusinessException(
                            "El agente debe ser una cuenta administrativa activa"));

        ticket.setAsignadoAId(agente == null ? null : agente.getId());
        ticketRepository.save(ticket);
        registrarHistorial(ticket, actor, "ASIGNADO", anterior,
                agente == null ? null : nombreUsuario(agente),
                agente == null ? "Ticket desasignado" : "Ticket asignado a soporte");

        if (agente != null && "NUEVO".equals(ticket.getEstado())) {
            cambiarEstadoInterno(ticket, "ASIGNADO", actor, "Asignación inicial");
        }
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse cambiarClasificacion(
            Long id, HelpDeskClasificacionRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        String impacto = valorPermitido(request.impacto(), IMPACTOS, "impacto");
        String urgencia = valorPermitido(request.urgencia(), URGENCIAS, "urgencia");
        String prioridadNueva = HelpDeskRules.calcularPrioridad(impacto, urgencia);
        String prioridadAnterior = ticket.getPrioridad();
        ticket.setImpacto(impacto);
        ticket.setUrgencia(urgencia);
        ticket.setPrioridad(prioridadNueva);
        ticket.setFechaLimiteSla(ahoraUtc().plus(HelpDeskRules.plazoSla(prioridadNueva)));
        ticketRepository.save(ticket);
        if (!prioridadAnterior.equals(prioridadNueva)) {
            registrarHistorial(ticket, actor, "CAMBIO_PRIORIDAD", prioridadAnterior,
                    prioridadNueva, "Prioridad recalculada por impacto y urgencia");
        }
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse resolverTicket(
            Long id, HelpDeskSolucionRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        ticket.setSolucionAplicada(request.solucionAplicada().trim());
        ticketRepository.save(ticket);
        cambiarEstadoInterno(ticket, "RESUELTO", actor, "Ticket resuelto por soporte");
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse escalarAJira(
            Long id, HelpDeskEscalamientoRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        if (ticket.getJiraIssueKey() != null) {
            throw new BusinessException("Este ticket ya está vinculado a un issue de Jira");
        }
        String tipo = valorPermitido(
                request.tipo(), Set.of("BUG", "FEATURE", "TECHNICAL_DEBT"), "tipo de issue");
        JiraIntegrationService.JiraIssueReference issue =
                jiraIntegrationService.crearIssue(ticket, tipo);
        ticket.setJiraIssueKey(issue.key());
        ticket.setJiraIssueUrl(issue.url());
        ticket.setJiraIssueType(tipo);
        ticket.setJiraStatusSummary("PENDIENTE");
        ticketRepository.save(ticket);
        registrarHistorial(ticket, actor, "ESCALADO", null, issue.key(),
                "Ticket escalado a Jira como " + tipo);
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public boolean actualizarEstadoJira(String issueKey, String statusName) {
        HelpDeskTicket ticket = ticketRepository.findByJiraIssueKey(issueKey).orElse(null);
        if (ticket == null) {
            return false;
        }
        String summary = resumirEstadoJira(statusName);
        String previousSummary = ticket.getJiraStatusSummary();
        String previousName = ticket.getJiraStatusName();
        if (summary.equals(previousSummary) && statusName.equals(previousName)) {
            return true;
        }
        ticket.setJiraStatusName(statusName);
        ticket.setJiraStatusSummary(summary);
        ticketRepository.save(ticket);
        registrarHistorial(ticket, null, "CAMBIO_ESTADO",
                previousSummary, summary,
                "Estado de Jira actualizado: " + statusName);
        return true;
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse vincularProblema(
            Long id, HelpDeskProblemaLinkRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        Long anterior = ticket.getProblemaId();
        if (request.problemaId() != null && !problemaRepository.existsById(request.problemaId())) {
            throw new ResourceNotFoundException("Problema no encontrado");
        }
        ticket.setProblemaId(request.problemaId());
        ticketRepository.save(ticket);
        registrarHistorial(ticket, actor, "ESCALADO",
                anterior == null ? null : anterior.toString(),
                request.problemaId() == null ? null : request.problemaId().toString(),
                request.problemaId() == null
                        ? "Se quitó la relación con el problema"
                        : "Ticket vinculado al problema " + request.problemaId());
        return detalle(ticket, true);
    }

    @Override
    @Transactional
    public HelpDeskTicketDetalleResponse comentarTicketAdmin(
            Long id, HelpDeskComentarioRequest request, Usuario actor) {
        HelpDeskTicket ticket = buscarTicket(id);
        agregarComentario(ticket, actor, request.mensaje(), request.interno());
        return detalle(ticket, true);
    }

    @Override
    @Transactional(readOnly = true)
    public HelpDeskDashboardResponse obtenerDashboard() {
        return new HelpDeskDashboardResponse(
                ticketRepository.countByEstadoIn(ESTADOS_ABIERTOS),
                ticketRepository.countByPrioridadInAndFechaCierreIsNull(List.of("CRITICA", "ALTA")),
                ticketRepository.countByFechaCierreIsNullAndFechaLimiteSlaBefore(ahoraUtc()),
                eventoRepository.countByProcesadoFalse(),
                problemaRepository.countByEstadoIn(List.of("ABIERTO", "EN_ANALISIS", "ERROR_CONOCIDO")),
                articuloRepository.countByPublicadoTrue());
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskAgenteResponse> listarAgentes() {
        return usuarioRepository.findByRolAndActivoTrueOrderByIdAsc(Rol.ADMIN)
                .stream()
                .map(usuario -> new HelpDeskAgenteResponse(usuario.getId(), nombreUsuario(usuario)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskEventoResponse> listarEventos() {
        return eventoRepository.findAllByOrderByFechaDesc()
                .stream().limit(500).map(this::respuestaEvento).toList();
    }

    @Override
    @Transactional
    public HelpDeskEventoResponse registrarEvento(HelpDeskEventoCrearRequest request, Usuario actor) {
        String tipo = valorPermitido(request.tipo(), TIPOS_EVENTO, "tipo de evento");
        String origen = valorPermitido(request.origen(), ORIGENES_EVENTO, "origen");
        String modo = valorPermitido(request.modo(), MODOS_EVENTO, "modo");
        String codigo = request.codigo().trim();
        String mensaje = request.mensaje().trim();
        HelpDeskRules.validarMensajeEvento(mensaje);

        HelpDeskEvento evento = new HelpDeskEvento();
        evento.setTipo(tipo);
        evento.setOrigen(origen);
        evento.setModo(modo);
        evento.setCodigo(codigo);
        evento.setMensaje(mensaje);
        evento.setMetricaValor(request.metricaValor());
        evento.setUmbralSuperado(request.umbralSuperado());
        evento.setFecha(ahoraUtc());
        evento.setProcesado(false);
        evento = eventoRepository.save(evento);

        boolean requiereTicket = "ACTIVO".equals(modo)
                && (!"INFORMATIVO".equals(tipo) || request.umbralSuperado());
        if (requiereTicket) {
            crearTicketDesdeEvento(evento, actor);
        } else {
            evento.setProcesado(true);
            eventoRepository.save(evento);
        }
        return respuestaEvento(evento);
    }

    @Override
    @Transactional
    public HelpDeskEventoResponse cambiarEventoProcesado(Long id, boolean procesado) {
        HelpDeskEvento evento = eventoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evento no encontrado"));
        evento.setProcesado(procesado);
        return respuestaEvento(eventoRepository.save(evento));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskProblemaResponse> listarProblemas() {
        return problemaRepository.findAllByOrderByFechaAperturaDesc()
                .stream().map(this::respuestaProblema).toList();
    }

    @Override
    @Transactional
    public HelpDeskProblemaResponse crearProblema(HelpDeskProblemaRequest request, Usuario actor) {
        HelpDeskProblema problema = new HelpDeskProblema();
        aplicarProblema(problema, request, ahoraUtc());
        problema.setCodigo(siguienteCodigoProblema());
        problema.setFechaApertura(ahoraUtc());
        problema.setResponsableId(request.responsableId() == null
                ? actor.getId() : validarResponsable(request.responsableId()).getId());
        return respuestaProblema(problemaRepository.save(problema));
    }

    @Override
    @Transactional
    public HelpDeskProblemaResponse actualizarProblema(
            Long id, HelpDeskProblemaRequest request, Usuario actor) {
        HelpDeskProblema problema = problemaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Problema no encontrado"));
        aplicarProblema(problema, request, problema.getFechaApertura());
        problema.setResponsableId(request.responsableId() == null
                ? actor.getId() : validarResponsable(request.responsableId()).getId());
        return respuestaProblema(problemaRepository.save(problema));
    }

    @Override
    @Transactional(readOnly = true)
    public List<HelpDeskArticuloResponse> listarArticulos(
            Boolean publicado, String categoria, String texto) {
        String categoriaNormalizada = limpiar(textoVacioANull(categoria));
        String textoNormalizado = limpiar(textoVacioANull(texto));
        Specification<HelpDeskArticulo> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (publicado != null) {
                predicates.add(builder.equal(root.get("publicado"), publicado));
            }
            if (categoriaNormalizada != null) {
                predicates.add(builder.equal(root.get("categoria"), categoriaNormalizada));
            }
            if (textoNormalizado != null) {
                String patron = "%" + textoNormalizado.toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("titulo")), patron),
                        builder.like(builder.lower(root.get("sintomas")), patron),
                        builder.like(builder.lower(root.get("solucionPasoAPaso")), patron)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return articuloRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "updatedAt"))
                .stream().map(this::respuestaArticulo).toList();
    }

    @Override
    @Transactional
    public HelpDeskArticuloResponse obtenerArticuloPublicado(Long id) {
        HelpDeskArticulo articulo = articuloRepository.findById(id)
                .filter(HelpDeskArticulo::isPublicado)
                .orElseThrow(() -> new ResourceNotFoundException("Artículo no encontrado"));
        articulo.setVecesUtilizado(articulo.getVecesUtilizado() + 1);
        articulo.setUpdatedAt(ahoraUtc());
        return respuestaArticulo(articuloRepository.save(articulo));
    }

    @Override
    @Transactional
    public HelpDeskArticuloResponse crearArticulo(HelpDeskArticuloRequest request, Usuario actor) {
        HelpDeskArticulo articulo = new HelpDeskArticulo();
        articulo.setCreatedAt(ahoraUtc());
        articulo.setAutorId(actor.getId());
        aplicarArticulo(articulo, request);
        return respuestaArticulo(articuloRepository.save(articulo));
    }

    @Override
    @Transactional
    public HelpDeskArticuloResponse actualizarArticulo(
            Long id, HelpDeskArticuloRequest request, Usuario actor) {
        HelpDeskArticulo articulo = articuloRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artículo no encontrado"));
        aplicarArticulo(articulo, request);
        articulo.setUpdatedAt(ahoraUtc());
        return respuestaArticulo(articuloRepository.save(articulo));
    }

    private void crearTicketDesdeEvento(HelpDeskEvento evento, Usuario actor) {
        String categoria = CATEGORIA_POR_ORIGEN.get(evento.getOrigen());
        HelpDeskTicketCategoria categoriaTicket = categoriaRepository
                .findByCodigoAndTipo(categoria, "INCIDENTE")
                .filter(HelpDeskTicketCategoria::isActiva)
                .orElseGet(() -> categoriaRepository.findByCodigoAndTipo("OTRO", "INCIDENTE")
                        .filter(HelpDeskTicketCategoria::isActiva)
                        .orElseThrow(() -> new BusinessException(
                                "No hay una categoría activa para generar el ticket automático")));
        String impacto = "EXCEPCION".equals(evento.getTipo()) ? "ALTO" : "MEDIO";
        String urgencia = "EXCEPCION".equals(evento.getTipo()) ? "ALTA" : "MEDIA";
        String prioridad = HelpDeskRules.calcularPrioridad(impacto, urgencia);
        LocalDateTime ahora = ahoraUtc();

        HelpDeskTicket ticket = new HelpDeskTicket();
        ticket.setCodigo(siguienteCodigoTicket());
        ticket.setTipo("INCIDENTE");
        ticket.setCategoria(categoriaTicket.getCodigo());
        ticket.setTitulo("Evento técnico: " + evento.getCodigo());
        ticket.setDescripcion(evento.getMensaje());
        ticket.setEstado("NUEVO");
        ticket.setImpacto(impacto);
        ticket.setUrgencia(urgencia);
        ticket.setPrioridad(prioridad);
        ticket.setSolicitanteId(actor.getId());
        ticket.setEventoOrigenId(evento.getId());
        ticket.setCanal("SISTEMA");
        ticket.setFechaCreacion(ahora);
        ticket.setFechaLimiteSla(ahora.plus(HelpDeskRules.plazoSla(prioridad)));
        ticket.setCreadoAutomaticamente(true);
        ticket = ticketRepository.save(ticket);

        evento.setTicketId(ticket.getId());
        evento.setProcesado(true);
        eventoRepository.save(evento);
        registrarHistorial(ticket, actor, "CREADO", null, "NUEVO",
                "Generado automáticamente desde el evento " + evento.getCodigo());
    }

    private void cambiarEstadoInterno(
            HelpDeskTicket ticket, String estado, Usuario actor, String detalle) {
        String anterior = ticket.getEstado();
        HelpDeskRules.validarTransicion(anterior, estado);
        if ("RESUELTO".equals(estado)
                && (ticket.getSolucionAplicada() == null || ticket.getSolucionAplicada().isBlank())) {
            throw new BusinessException("Registra la solución aplicada antes de resolver el ticket");
        }

        LocalDateTime ahora = ahoraUtc();
        if ("RESUELTO".equals(estado)) {
            ticket.setFechaResolucion(ahora);
            ticket.setFechaCierre(null);
        } else if ("CERRADO".equals(estado)) {
            ticket.setFechaCierre(ahora);
        } else if ("REABIERTO".equals(estado)) {
            ticket.setFechaResolucion(null);
            ticket.setFechaCierre(null);
            ticket.setSolucionAplicada(null);
        }
        if ("EN_PROCESO".equals(estado) && ticket.getFechaPrimeraRespuesta() == null) {
            ticket.setFechaPrimeraRespuesta(ahora);
        }
        ticket.setEstado(estado);
        ticketRepository.save(ticket);
        String accion = "REABIERTO".equals(estado) ? "REABIERTO"
                : "CERRADO".equals(estado) ? "CERRADO" : "CAMBIO_ESTADO";
        registrarHistorial(ticket, actor, accion, anterior, estado, detalle);
    }

    private void agregarComentario(
            HelpDeskTicket ticket, Usuario autor, String mensaje, boolean interno) {
        if ("CERRADO".equals(ticket.getEstado())) {
            throw new BusinessException("El ticket está cerrado; vuelve a abrirlo antes de comentar");
        }
        HelpDeskTicketComentario comentario = new HelpDeskTicketComentario();
        comentario.setTicketId(ticket.getId());
        comentario.setAutorId(autor.getId());
        comentario.setMensaje(mensaje.trim());
        comentario.setInterno(interno);
        comentario.setFecha(ahoraUtc());
        comentarioRepository.save(comentario);

        if (autor.getRol() == Rol.ADMIN && !interno && ticket.getFechaPrimeraRespuesta() == null) {
            ticket.setFechaPrimeraRespuesta(ahoraUtc());
            ticketRepository.save(ticket);
        }
        registrarHistorial(ticket, autor, "COMENTARIO", null, null,
                interno ? "Nota interna añadida por soporte" : "Comentario añadido al ticket");
    }

    private void verificarSolicitante(HelpDeskTicket ticket, String dni) {
        Usuario usuario = usuarioAutenticado(dni);
        if (!ticket.getSolicitanteId().equals(usuario.getId())) {
            throw new ResourceNotFoundException("Ticket no encontrado");
        }
    }

    private HelpDeskTicketCategoria validarCategoria(String tipo, String codigo) {
        String tipoNormalizado = valorPermitido(tipo, TIPOS_TICKET, "tipo de ticket");
        String codigoNormalizado = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
        return categoriaRepository.findByCodigoAndTipo(codigoNormalizado, tipoNormalizado)
                .filter(HelpDeskTicketCategoria::isActiva)
                .orElseThrow(() -> new BusinessException("La categoría no existe o está inactiva"));
    }

    private void aplicarProblema(
            HelpDeskProblema problema, HelpDeskProblemaRequest request, LocalDateTime fechaApertura) {
        String estado = valorPermitido(request.estado(), ESTADOS_PROBLEMA, "estado del problema");
        String tipo = valorPermitido(request.tipo(), TIPOS_PROBLEMA, "tipo de problema");
        String causa = limpiar(request.causaRaiz());
        String workaround = limpiar(request.workaround());
        if ("ERROR_CONOCIDO".equals(estado) && (causa == null || workaround == null)) {
            throw new BusinessException(
                    "Un error conocido requiere causa raíz y workaround documentados");
        }
        problema.setTitulo(request.titulo().trim());
        problema.setDescripcion(request.descripcion().trim());
        problema.setEstado(estado);
        problema.setTipo(tipo);
        problema.setCausaRaiz(causa);
        problema.setWorkaround(workaround);
        problema.setSolucionDefinitiva(limpiar(request.solucionDefinitiva()));
        problema.setFechaApertura(fechaApertura == null ? ahoraUtc() : fechaApertura);
        problema.setFechaCierre("RESUELTO".equals(estado) || "CERRADO".equals(estado)
                ? ahoraUtc() : null);
    }

    private void aplicarArticulo(HelpDeskArticulo articulo, HelpDeskArticuloRequest request) {
        String categoria = request.categoria().trim().toUpperCase(Locale.ROOT);
        if (!categoriaRepository.existsById(categoria)) {
            throw new BusinessException("La categoría seleccionada no existe");
        }
        if (request.problemaId() != null && !problemaRepository.existsById(request.problemaId())) {
            throw new BusinessException("El problema vinculado no existe");
        }
        articulo.setTitulo(request.titulo().trim());
        articulo.setSintomas(request.sintomas().trim());
        articulo.setCausa(request.causa().trim());
        articulo.setSolucionPasoAPaso(request.solucionPasoAPaso().trim());
        articulo.setCategoria(categoria);
        articulo.setProblemaId(request.problemaId());
        articulo.setPublicado(request.publicado());
        articulo.setUpdatedAt(ahoraUtc());
    }

    private Usuario validarResponsable(Long id) {
        return usuarioRepository.findById(id)
                .filter(u -> u.getRol() == Rol.ADMIN && Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new BusinessException(
                        "El responsable debe ser una cuenta administrativa activa"));
    }

    private HelpDeskTicket buscarTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
    }

    private HelpDeskTicketDetalleResponse detalle(HelpDeskTicket ticket, boolean soporte) {
        List<HelpDeskComentarioResponse> comentarios = (soporte
                ? comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId())
                : comentarioRepository.findByTicketIdAndInternoFalseOrderByFechaAsc(ticket.getId()))
                .stream().map(this::respuestaComentario).toList();
        List<HelpDeskHistorialResponse> historial = historialRepository
                .findByTicketIdOrderByFechaAsc(ticket.getId())
                .stream().map(evento -> respuestaHistorial(evento, soporte)).toList();
        return new HelpDeskTicketDetalleResponse(
                respuestaTicket(ticket, soporte), comentarios, historial);
    }

    private HelpDeskTicketResponse respuestaTicket(HelpDeskTicket ticket, boolean soporte) {
        String nombreCategoria = categoriaRepository.findById(ticket.getCategoria())
                .map(HelpDeskTicketCategoria::getNombre).orElse(ticket.getCategoria());
        return new HelpDeskTicketResponse(
                ticket.getId(), ticket.getCodigo(), ticket.getTipo(), ticket.getCategoria(),
                nombreCategoria, ticket.getTitulo(), ticket.getDescripcion(), ticket.getEstado(),
                ticket.getImpacto(), ticket.getUrgencia(), ticket.getPrioridad(),
                ticket.getSolicitanteId(), nombreUsuario(ticket.getSolicitanteId()),
                ticket.getAsignadoAId(), ticket.getAsignadoAId() == null
                    ? null : nombreUsuario(ticket.getAsignadoAId()),
                ticket.getConcursoId(), ticket.getInscripcionId(), ticket.getProblemaId(),
                ticket.getEventoOrigenId(), ticket.getCanal(), ticket.getFechaCreacion(),
                ticket.getFechaPrimeraRespuesta(), ticket.getFechaResolucion(),
                ticket.getFechaCierre(), ticket.getFechaLimiteSla(), ticket.getSolucionAplicada(),
                ticket.isCreadoAutomaticamente(), ticket.getJiraIssueKey() != null,
                etiquetaEstadoJira(ticket.getJiraStatusSummary()),
                soporte ? ticket.getJiraIssueKey() : null,
                soporte ? ticket.getJiraIssueUrl() : null,
                soporte ? ticket.getJiraIssueType() : null,
                soporte ? ticket.getJiraStatusName() : null);
    }

    private String resumirEstadoJira(String statusName) {
        String normalizado = statusName.trim().toUpperCase(Locale.ROOT);
        if (Set.of("DONE", "CLOSED", "RESOLVED", "COMPLETED", "COMPLETE")
                .contains(normalizado)) {
            return "COMPLETADO";
        }
        if (normalizado.contains("PROGRESS") || normalizado.contains("REVIEW")
                || normalizado.contains("TEST") || normalizado.equals("QA")) {
            return "EN_DESARROLLO";
        }
        if (Set.of("TO DO", "OPEN", "BACKLOG", "PENDING", "REOPENED", "SELECTED FOR DEVELOPMENT")
                .contains(normalizado)) {
            return "PENDIENTE";
        }
        return "EN_SEGUIMIENTO";
    }

    private String etiquetaEstadoJira(String summary) {
        if (summary == null) {
            return null;
        }
        return switch (summary) {
            case "PENDIENTE" -> "Pendiente de desarrollo";
            case "EN_DESARROLLO" -> "En desarrollo";
            case "COMPLETADO" -> "Completado";
            default -> "En seguimiento";
        };
    }

    private HelpDeskComentarioResponse respuestaComentario(HelpDeskTicketComentario comentario) {
        return new HelpDeskComentarioResponse(comentario.getId(), comentario.getAutorId(),
                nombreUsuario(comentario.getAutorId()), comentario.getMensaje(),
                comentario.isInterno(), comentario.getFecha());
    }

    private HelpDeskHistorialResponse respuestaHistorial(
            HelpDeskTicketHistorial historial, boolean soporte) {
        return new HelpDeskHistorialResponse(historial.getId(), historial.getUsuarioId(),
                historial.getAccion(), historial.getValorAnterior(), historial.getValorNuevo(),
                soporte ? historial.getDetalle() : null, historial.getFecha());
    }

    private HelpDeskCategoriaResponse respuestaCategoria(HelpDeskTicketCategoria categoria) {
        return new HelpDeskCategoriaResponse(
                categoria.getCodigo(), categoria.getTipo(), categoria.getNombre(), categoria.isActiva());
    }

    private HelpDeskEventoResponse respuestaEvento(HelpDeskEvento evento) {
        return new HelpDeskEventoResponse(evento.getId(), evento.getTipo(), evento.getOrigen(),
                evento.getModo(), evento.getCodigo(), evento.getMensaje(), evento.getMetricaValor(),
                evento.isUmbralSuperado(), evento.getFecha(), evento.isProcesado(), evento.getTicketId());
    }

    private HelpDeskProblemaResponse respuestaProblema(HelpDeskProblema problema) {
        return new HelpDeskProblemaResponse(problema.getId(), problema.getCodigo(),
                problema.getTitulo(), problema.getDescripcion(), problema.getEstado(),
                problema.getTipo(), problema.getCausaRaiz(), problema.getWorkaround(),
                problema.getSolucionDefinitiva(), problema.getFechaApertura(),
                problema.getFechaCierre(), problema.getResponsableId(),
                problema.getResponsableId() == null ? null : nombreUsuario(problema.getResponsableId()));
    }

    private HelpDeskArticuloResponse respuestaArticulo(HelpDeskArticulo articulo) {
        return new HelpDeskArticuloResponse(articulo.getId(), articulo.getTitulo(),
                articulo.getSintomas(), articulo.getCausa(), articulo.getSolucionPasoAPaso(),
                articulo.getCategoria(), articulo.getProblemaId(), articulo.isPublicado(),
                articulo.getVecesUtilizado(), articulo.getAutorId(), articulo.getCreatedAt(),
                articulo.getUpdatedAt());
    }

    private void registrarHistorial(
            HelpDeskTicket ticket, Usuario actor, String accion,
            String anterior, String nuevo, String detalle) {
        HelpDeskTicketHistorial historial = new HelpDeskTicketHistorial();
        historial.setTicketId(ticket.getId());
        historial.setUsuarioId(actor == null ? null : actor.getId());
        historial.setAccion(accion);
        historial.setValorAnterior(anterior);
        historial.setValorNuevo(nuevo);
        historial.setDetalle(detalle);
        historial.setFecha(ahoraUtc());
        historialRepository.save(historial);
    }

    private String siguienteCodigoTicket() {
        int anio = LocalDate.now(ZoneId.of("America/Lima")).getYear();
        int consecutivo = siguienteConsecutivo(
                """
                INSERT INTO ticket_codigo_consecutivos (anio, consecutivo)
                VALUES (?, 1)
                ON CONFLICT (anio) DO UPDATE
                SET consecutivo = ticket_codigo_consecutivos.consecutivo + 1
                WHERE ticket_codigo_consecutivos.consecutivo < 9999
                RETURNING consecutivo
                """,
                anio, "Se alcanzó el máximo anual de tickets");
        return String.format(Locale.ROOT, "TCK-%04d-%04d", anio, consecutivo);
    }

    private String siguienteCodigoProblema() {
        int anio = LocalDate.now(ZoneId.of("America/Lima")).getYear();
        int consecutivo = siguienteConsecutivo(
                """
                INSERT INTO problema_codigo_consecutivos (anio, consecutivo)
                VALUES (?, 1)
                ON CONFLICT (anio) DO UPDATE
                SET consecutivo = problema_codigo_consecutivos.consecutivo + 1
                WHERE problema_codigo_consecutivos.consecutivo < 999
                RETURNING consecutivo
                """,
                anio, "Se alcanzó el máximo anual de problemas");
        return String.format(Locale.ROOT, "PRB-%04d-%03d", anio, consecutivo);
    }

    private int siguienteConsecutivo(String sql, int anio, String error) {
        try {
            Integer consecutivo = jdbcTemplate.queryForObject(sql, Integer.class, anio);
            if (consecutivo == null) {
                throw new BusinessException(error);
            }
            return consecutivo;
        } catch (EmptyResultDataAccessException ex) {
            throw new BusinessException(error);
        }
    }

    private String nombreUsuario(Long id) {
        return usuarioRepository.findById(id).map(this::nombreUsuario)
                .orElse("Usuario " + id);
    }

    private String nombreUsuario(Usuario usuario) {
        Perfil perfil = usuario.getPerfil();
        if (perfil == null) {
            return "Usuario " + usuario.getId();
        }
        String nombre = ((perfil.getNombre() == null ? "" : perfil.getNombre().trim()) + " "
                + (perfil.getApellido() == null ? "" : perfil.getApellido().trim())).trim();
        return nombre.isEmpty() ? "Usuario " + usuario.getId() : nombre;
    }

    private String valorPermitido(String valor, Set<String> permitidos, String nombre) {
        String normalizado = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!permitidos.contains(normalizado)) {
            throw new BusinessException("El valor de " + nombre + " no es válido");
        }
        return normalizado;
    }

    private String normalizarFiltro(String valor, Set<String> permitidos, String nombre) {
        if (valor == null || valor.isBlank()) return null;
        return valorPermitido(valor, permitidos, nombre);
    }

    private String textoVacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private String limpiar(String valor) {
        if (valor == null) return null;
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private LocalDateTime ahoraUtc() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
