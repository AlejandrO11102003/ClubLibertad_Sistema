import { FormEvent, useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  BookOpen,
  Check,
  CircleAlert,
  Clock3,
  ExternalLink,
  FileText,
  LifeBuoy,
  MessageSquareText,
  RefreshCw,
  Search,
  Send,
  Ticket,
} from "lucide-react";
import {
  HelpDeskAgente,
  HelpDeskArticulo,
  HelpDeskCategoria,
  HelpDeskDashboard,
  HelpDeskEvento,
  HelpDeskEstadoTicket,
  HelpDeskProblema,
  HelpDeskTicket,
  HelpDeskTicketDetalle,
  adminHelpDeskService,
} from "../../services/api";

type Pestana = "tickets" | "eventos" | "problemas" | "conocimiento" | "categorias";

const TABS: Array<{ id: Pestana; label: string; icon: typeof Ticket }> = [
  { id: "tickets", label: "Tickets", icon: Ticket },
  { id: "eventos", label: "Eventos", icon: CircleAlert },
  { id: "problemas", label: "Problemas", icon: AlertTriangle },
  { id: "conocimiento", label: "Conocimiento", icon: BookOpen },
  { id: "categorias", label: "Categorías", icon: FileText },
];

const estados: HelpDeskEstadoTicket[] = [
  "NUEVO", "ASIGNADO", "EN_PROCESO", "PENDIENTE_USUARIO", "RESUELTO", "CERRADO", "REABIERTO",
];
const estadoLabel: Record<HelpDeskEstadoTicket, string> = {
  NUEVO: "Nuevo",
  ASIGNADO: "Asignado",
  EN_PROCESO: "En proceso",
  PENDIENTE_USUARIO: "Pendiente usuario",
  RESUELTO: "Resuelto",
  CERRADO: "Cerrado",
  REABIERTO: "Reabierto",
};
const fecha = (valor?: string) =>
  valor
    ? new Date(valor).toLocaleString("es-PE", {
        day: "2-digit",
        month: "short",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
      })
    : "—";
const fieldClass =
  "w-full rounded-xl border border-line bg-cream px-3 py-2.5 text-sm text-ink outline-none focus:border-primary";
const buttonClass =
  "inline-flex items-center justify-center gap-2 rounded-btn bg-primary px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-primary-hover disabled:opacity-50";

const initialProblema = {
  titulo: "",
  descripcion: "",
  estado: "ABIERTO" as HelpDeskProblema["estado"],
  tipo: "REACTIVO" as HelpDeskProblema["tipo"],
  causaRaiz: "",
  workaround: "",
  solucionDefinitiva: "",
  responsableId: undefined as number | undefined,
};
const initialArticulo = {
  titulo: "",
  sintomas: "",
  causa: "",
  solucionPasoAPaso: "",
  categoria: "",
  problemaId: undefined as number | undefined,
  publicado: false,
};

export default function AdminHelpDesk() {
  const [pestana, setPestana] = useState<Pestana>("tickets");
  const [dashboard, setDashboard] = useState<HelpDeskDashboard | null>(null);
  const [tickets, setTickets] = useState<HelpDeskTicket[]>([]);
  const [detalle, setDetalle] = useState<HelpDeskTicketDetalle | null>(null);
  const [eventos, setEventos] = useState<HelpDeskEvento[]>([]);
  const [problemas, setProblemas] = useState<HelpDeskProblema[]>([]);
  const [articulos, setArticulos] = useState<HelpDeskArticulo[]>([]);
  const [categorias, setCategorias] = useState<HelpDeskCategoria[]>([]);
  const [agentes, setAgentes] = useState<HelpDeskAgente[]>([]);
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [filtros, setFiltros] = useState({ estado: "", prioridad: "", texto: "" });
  const [nota, setNota] = useState("");
  const [notaInterna, setNotaInterna] = useState(true);
  const [solucion, setSolucion] = useState("");
  const [impacto, setImpacto] = useState<HelpDeskTicket["impacto"]>("MEDIO");
  const [urgencia, setUrgencia] = useState<HelpDeskTicket["urgencia"]>("MEDIA");
  const [tipoCambio, setTipoCambio] = useState<"BUG" | "FEATURE" | "TECHNICAL_DEBT">("BUG");
  const [problemaEditando, setProblemaEditando] = useState<number | null>(null);
  const [formProblema, setFormProblema] = useState(initialProblema);
  const [articuloEditando, setArticuloEditando] = useState<number | null>(null);
  const [formArticulo, setFormArticulo] = useState(initialArticulo);
  const [eventoForm, setEventoForm] = useState({
    tipo: "ADVERTENCIA" as HelpDeskEvento["tipo"],
    origen: "HEALTH",
    modo: "ACTIVO" as HelpDeskEvento["modo"],
    codigo: "",
    mensaje: "",
    metricaValor: "",
    umbralSuperado: false,
  });

  const ticketsAbiertos = useMemo(
    () => tickets.filter((ticket) => !["RESUELTO", "CERRADO"].includes(ticket.estado)).length,
    [tickets]
  );

  const cargarTodo = async () => {
    setError(null);
    try {
      const [indicadores, listaTickets, listaEventos, listaProblemas, listaArticulos, listaCategorias, listaAgentes] =
        await Promise.all([
          adminHelpDeskService.dashboard(),
          adminHelpDeskService.tickets({ tamanio: 100 }),
          adminHelpDeskService.eventos(),
          adminHelpDeskService.problemas(),
          adminHelpDeskService.articulos(),
          adminHelpDeskService.categorias(),
          adminHelpDeskService.agentes(),
        ]);
      setDashboard(indicadores);
      setTickets(listaTickets);
      setEventos(listaEventos);
      setProblemas(listaProblemas);
      setArticulos(listaArticulos);
      setCategorias(listaCategorias);
      setAgentes(listaAgentes);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo cargar el Help Desk.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    void cargarTodo();
  }, []);

  const aplicarFiltros = async (event?: FormEvent<HTMLFormElement>) => {
    event?.preventDefault();
    setError(null);
    try {
      const resultado = await adminHelpDeskService.tickets({
        estado: filtros.estado || undefined,
        prioridad: filtros.prioridad || undefined,
        texto: filtros.texto || undefined,
        tamanio: 100,
      });
      setTickets(resultado);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudieron filtrar los tickets.");
    }
  };

  const abrirTicket = async (ticket: HelpDeskTicket) => {
    setError(null);
    try {
      const respuesta = await adminHelpDeskService.ticket(ticket.id);
      setDetalle(respuesta);
      setSolucion(respuesta.ticket.solucionAplicada || "");
      setImpacto(respuesta.ticket.impacto);
      setUrgencia(respuesta.ticket.urgencia);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo cargar el ticket.");
    }
  };

  const guardarAccion = async <T,>(accion: () => Promise<T>, exitoTexto: string): Promise<boolean> => {
    setGuardando(true);
    setError(null);
    setExito(null);
    try {
      await accion();
      setExito(exitoTexto);
      await cargarTodo();
      if (detalle) {
        const actualizado = await adminHelpDeskService.ticket(detalle.ticket.id);
        setDetalle(actualizado);
      }
      return true;
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo guardar el cambio.");
      return false;
    } finally {
      setGuardando(false);
    }
  };

  const cambiarEstado = async (estado: HelpDeskEstadoTicket) => {
    if (!detalle) return;
    setGuardando(true);
    setError(null);
    try {
      const actualizado = await adminHelpDeskService.cambiarEstado(detalle.ticket.id, estado);
      setDetalle(actualizado);
      setTickets((actuales) =>
        actuales.map((ticket) =>
          ticket.id === actualizado.ticket.id ? actualizado.ticket : ticket
        )
      );
      setExito("Estado del ticket actualizado.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo cambiar el estado.");
    } finally {
      setGuardando(false);
    }
  };

  const escalarAJira = async () => {
    if (!detalle) return;
    const confirmado = window.confirm(
      "Se enviarán a Jira el título, la descripción, la categoría y la prioridad de este ticket. Revisa que no incluyan datos personales o sensibles. ¿Continuar?"
    );
    if (!confirmado) return;
    await guardarAccion(
      () => adminHelpDeskService.escalarAJira(detalle.ticket.id, tipoCambio),
      "Ticket escalado a desarrollo en Jira."
    );
  };

  const enviarNota = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!detalle || !nota.trim()) return;
    setGuardando(true);
    setError(null);
    try {
      const actualizado = await adminHelpDeskService.comentar(
        detalle.ticket.id,
        nota.trim(),
        notaInterna
      );
      setDetalle(actualizado);
      setNota("");
      setExito(notaInterna ? "Nota interna añadida." : "Respuesta enviada al solicitante.");
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo guardar el comentario.");
    } finally {
      setGuardando(false);
    }
  };

  const enviarEvento = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const guardado = await guardarAccion(
      () => adminHelpDeskService.registrarEvento({
        ...eventoForm,
        metricaValor: eventoForm.metricaValor ? Number(eventoForm.metricaValor) : undefined,
      }),
      "Evento registrado. Si se generó un ticket activo, ya aparece en la cola."
    );
    if (!guardado) return;
    setEventoForm({
      tipo: "ADVERTENCIA",
      origen: "HEALTH",
      modo: "ACTIVO",
      codigo: "",
      mensaje: "",
      metricaValor: "",
      umbralSuperado: false,
    });
  };

  const guardarProblema = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const data = {
      ...formProblema,
      responsableId: formProblema.responsableId || undefined,
    };
    if (problemaEditando) {
      const guardado = await guardarAccion(
        () => adminHelpDeskService.actualizarProblema(problemaEditando, data),
        "Problema actualizado."
      );
      if (!guardado) return;
    } else {
      const guardado = await guardarAccion(
        () => adminHelpDeskService.crearProblema(data),
        "Problema creado."
      );
      if (!guardado) return;
    }
    setFormProblema(initialProblema);
    setProblemaEditando(null);
  };

  const editarProblema = (problema: HelpDeskProblema) => {
    setProblemaEditando(problema.id);
    setFormProblema({
      titulo: problema.titulo,
      descripcion: problema.descripcion,
      estado: problema.estado,
      tipo: problema.tipo,
      causaRaiz: problema.causaRaiz || "",
      workaround: problema.workaround || "",
      solucionDefinitiva: problema.solucionDefinitiva || "",
      responsableId: problema.responsableId,
    });
  };

  const guardarArticulo = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const data = {
      ...formArticulo,
      problemaId: formArticulo.problemaId || undefined,
    };
    if (articuloEditando) {
      const guardado = await guardarAccion(
        () => adminHelpDeskService.actualizarArticulo(articuloEditando, data),
        "Artículo actualizado."
      );
      if (!guardado) return;
    } else {
      const guardado = await guardarAccion(
        () => adminHelpDeskService.crearArticulo(data),
        "Artículo creado."
      );
      if (!guardado) return;
    }
    setFormArticulo(initialArticulo);
    setArticuloEditando(null);
  };

  const editarArticulo = (articulo: HelpDeskArticulo) => {
    setArticuloEditando(articulo.id);
    setFormArticulo({
      titulo: articulo.titulo,
      sintomas: articulo.sintomas,
      causa: articulo.causa,
      solucionPasoAPaso: articulo.solucionPasoAPaso,
      categoria: articulo.categoria,
      problemaId: articulo.problemaId,
      publicado: articulo.publicado,
    });
  };

  if (cargando) {
    return (
      <div className="rounded-card border border-line bg-surface p-10 text-center shadow-sm2">
        <span className="mx-auto mb-3 block h-6 w-6 animate-spin rounded-full border-2 border-primary/20 border-t-primary" />
        <p className="text-sm text-ink-muted">Cargando Help Desk…</p>
      </div>
    );
  }

  const metricas = [
    { label: "Tickets abiertos", value: dashboard?.ticketsAbiertos ?? 0, icon: Ticket, color: "bg-blush text-primary" },
    { label: "Críticos o altos", value: dashboard?.ticketsCriticosOAltos ?? 0, icon: AlertTriangle, color: "bg-[#FFF4E0] text-[#9A6B00]" },
    { label: "Fuera de SLA", value: dashboard?.ticketsFueraSla ?? 0, icon: Clock3, color: "bg-blush text-danger" },
    { label: "Eventos pendientes", value: dashboard?.eventosPendientes ?? 0, icon: CircleAlert, color: "bg-blue-100 text-blue-800" },
    { label: "Problemas abiertos", value: dashboard?.problemasAbiertos ?? 0, icon: MessageSquareText, color: "bg-purple-100 text-purple-800" },
    { label: "Guías publicadas", value: dashboard?.articulosPublicados ?? 0, icon: BookOpen, color: "bg-[#EAF5EF] text-success" },
  ];

  return (
    <div className="space-y-6">
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div>
          <div className="mb-2 inline-flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-primary">
            <LifeBuoy size={15} /> Operaciones de soporte
          </div>
          <h1 className="font-display text-3xl font-bold text-ink">Help Desk</h1>
          <p className="mt-1 text-sm text-ink-muted">
            Gestiona incidentes, solicitudes, problemas y conocimiento.
          </p>
        </div>
        <button type="button" onClick={() => void cargarTodo()} className="inline-flex items-center justify-center gap-2 rounded-btn border border-line bg-surface px-4 py-2.5 text-xs font-semibold text-ink hover:border-primary">
          <RefreshCw size={14} /> Actualizar
        </button>
      </header>

      {error && <div role="alert" className="rounded-xl border border-danger/30 bg-blush px-4 py-3 text-sm text-danger">{error}</div>}
      {exito && <div role="status" className="rounded-xl border border-success/20 bg-[#EAF5EF] px-4 py-3 text-sm text-success">{exito}</div>}

      <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
        {metricas.map((item) => {
          const Icon = item.icon;
          return (
            <div key={item.label} className="flex items-center justify-between rounded-card border border-line bg-surface p-4 shadow-sm2">
              <div>
                <p className="text-xs font-medium text-ink-muted">{item.label}</p>
                <p className="mt-1 font-display text-2xl font-bold text-ink">{item.value}</p>
              </div>
              <span className={`rounded-xl p-3 ${item.color}`}><Icon size={20} /></span>
            </div>
          );
        })}
      </section>

      <div className="flex gap-1 overflow-x-auto border-b border-line">
        {TABS.map((tab) => {
          const Icon = tab.icon;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setPestana(tab.id)}
              className={`inline-flex shrink-0 items-center gap-2 border-b-2 px-4 py-3 text-xs font-semibold ${
                pestana === tab.id ? "border-primary text-primary" : "border-transparent text-ink-muted hover:text-ink"
              }`}
            >
              <Icon size={15} /> {tab.label}
            </button>
          );
        })}
      </div>

      {pestana === "tickets" && (
        <section className="grid gap-4 xl:grid-cols-[minmax(350px,0.9fr)_minmax(0,1.4fr)]">
          <div className="overflow-hidden rounded-card border border-line bg-surface shadow-sm2">
            <form onSubmit={aplicarFiltros} className="grid gap-2 border-b border-line p-4 sm:grid-cols-[1fr_130px_120px_auto]">
              <label className="relative">
                <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-ink-muted" size={14} />
                <input value={filtros.texto} onChange={(e) => setFiltros((v) => ({ ...v, texto: e.target.value }))} placeholder="Buscar ticket" className={`${fieldClass} pl-9`} />
              </label>
              <select value={filtros.estado} onChange={(e) => setFiltros((v) => ({ ...v, estado: e.target.value }))} className={fieldClass}>
                <option value="">Todos los estados</option>
                {estados.map((estado) => <option key={estado} value={estado}>{estadoLabel[estado]}</option>)}
              </select>
              <select value={filtros.prioridad} onChange={(e) => setFiltros((v) => ({ ...v, prioridad: e.target.value }))} className={fieldClass}>
                <option value="">Prioridad</option>
                {["CRITICA", "ALTA", "MEDIA", "BAJA"].map((item) => <option key={item} value={item}>{item}</option>)}
              </select>
              <button type="submit" className={buttonClass}>Filtrar</button>
            </form>
            <div className="border-b border-line px-4 py-3 text-xs text-ink-muted">
              {tickets.length} tickets · {ticketsAbiertos} abiertos en resultados
            </div>
            <div className="max-h-[720px] divide-y divide-line overflow-y-auto">
              {tickets.length === 0 ? (
                <p className="p-8 text-center text-sm text-ink-muted">No hay tickets para esos filtros.</p>
              ) : tickets.map((ticket) => (
                <button key={ticket.id} type="button" onClick={() => void abrirTicket(ticket)} className={`w-full px-4 py-4 text-left hover:bg-cream ${detalle?.ticket.id === ticket.id ? "bg-blush/50" : ""}`}>
                  <div className="mb-2 flex items-center justify-between gap-2">
                    <span className="text-[11px] font-bold text-primary">{ticket.codigo}</span>
                    <span className="rounded-full bg-cream px-2 py-1 text-[9px] font-bold text-ink-muted">{ticket.prioridad}</span>
                  </div>
                  <p className="text-sm font-semibold text-ink">{ticket.titulo}</p>
                  <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-[10px] text-ink-muted">
                    <span>{ticket.solicitanteNombre} · {ticket.categoriaNombre}</span>
                    <span>{estadoLabel[ticket.estado]}</span>
                  </div>
                  <p className="mt-1 text-[10px] text-ink-muted">{fecha(ticket.fechaCreacion)} · SLA {fecha(ticket.fechaLimiteSla)}</p>
                </button>
              ))}
            </div>
          </div>

          <div className="overflow-hidden rounded-card border border-line bg-surface shadow-sm2">
            {detalle ? (
              <>
                <div className="border-b border-line p-5">
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div>
                      <p className="text-xs font-bold text-primary">{detalle.ticket.codigo} · {detalle.ticket.tipo}</p>
                      <h2 className="mt-1 font-display text-xl font-bold text-ink">{detalle.ticket.titulo}</h2>
                      <p className="mt-1 text-xs text-ink-muted">{detalle.ticket.solicitanteNombre} · {detalle.ticket.categoriaNombre} · {fecha(detalle.ticket.fechaCreacion)}</p>
                    </div>
                    <span className="rounded-full bg-cream px-3 py-1.5 text-[10px] font-bold text-ink">{detalle.ticket.prioridad} · {estadoLabel[detalle.ticket.estado]}</span>
                  </div>
                  <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-ink-muted">{detalle.ticket.descripcion}</p>
                  <div className="mt-4 grid gap-3 sm:grid-cols-2">
                    <label className="text-[10px] font-bold uppercase tracking-wide text-ink-muted">
                      Estado
                      <select value={detalle.ticket.estado} disabled={guardando} onChange={(e) => void cambiarEstado(e.target.value as HelpDeskEstadoTicket)} className={`${fieldClass} mt-1.5 text-xs font-medium normal-case`}>
                        {estados.map((estado) => <option key={estado} value={estado}>{estadoLabel[estado]}</option>)}
                      </select>
                    </label>
                    <label className="text-[10px] font-bold uppercase tracking-wide text-ink-muted">
                      Asignado a
                      <select value={detalle.ticket.asignadoAId ?? ""} disabled={guardando} onChange={(e) => void guardarAccion(() => adminHelpDeskService.asignar(detalle.ticket.id, e.target.value ? Number(e.target.value) : null), "Asignación actualizada.")} className={`${fieldClass} mt-1.5 text-xs font-medium normal-case`}>
                        <option value="">Sin asignar</option>
                        {agentes.map((agente) => <option key={agente.id} value={agente.id}>{agente.nombre}</option>)}
                      </select>
                    </label>
                  </div>
                  <label className="mt-3 block text-[10px] font-bold uppercase tracking-wide text-ink-muted">
                    Problema relacionado
                    <select
                      value={detalle.ticket.problemaId ?? ""}
                      disabled={guardando}
                      onChange={(e) => void guardarAccion(
                        () => adminHelpDeskService.vincularProblema(
                          detalle.ticket.id,
                          e.target.value ? Number(e.target.value) : null
                        ),
                        "Relación con problema actualizada."
                      )}
                      className={`${fieldClass} mt-1.5 text-xs font-medium normal-case`}
                    >
                      <option value="">Sin problema relacionado</option>
                      {problemas.map((problema) => (
                        <option key={problema.id} value={problema.id}>
                          {problema.codigo} · {problema.titulo}
                        </option>
                      ))}
                    </select>
                  </label>
                  <form onSubmit={(e) => {
                    e.preventDefault();
                    void guardarAccion(
                      () => adminHelpDeskService.clasificar(detalle.ticket.id, impacto, urgencia),
                      "Prioridad y SLA recalculados."
                    );
                  }} className="mt-3 grid gap-2 sm:grid-cols-[1fr_1fr_auto]">
                    <select value={impacto} onChange={(e) => setImpacto(e.target.value as HelpDeskTicket["impacto"])} className={fieldClass}>
                      <option value="BAJO">Impacto bajo</option><option value="MEDIO">Impacto medio</option><option value="ALTO">Impacto alto</option>
                    </select>
                    <select value={urgencia} onChange={(e) => setUrgencia(e.target.value as HelpDeskTicket["urgencia"])} className={fieldClass}>
                      <option value="BAJA">Urgencia baja</option><option value="MEDIA">Urgencia media</option><option value="ALTA">Urgencia alta</option>
                    </select>
                    <button className="rounded-btn border border-line px-3 py-2 text-[10px] font-bold text-ink hover:border-primary">Recalcular</button>
                  </form>
                  <section className="mt-4 rounded-xl border border-line bg-cream p-4">
                    <h3 className="text-xs font-bold uppercase tracking-wide text-ink-muted">Desarrollo · Jira</h3>
                    {detalle.ticket.escaladoDesarrollo ? (
                      <div className="mt-2 flex flex-wrap items-center justify-between gap-2 text-xs">
                        <div>
                          <p className="font-semibold text-ink">
                            {detalle.ticket.jiraIssueKey} · {detalle.ticket.jiraIssueType}
                          </p>
                          <p className="mt-1 text-ink-muted">
                            Estado: {detalle.ticket.estadoDesarrollo || "Enviado a desarrollo"}
                            {detalle.ticket.jiraStatusName ? ` (${detalle.ticket.jiraStatusName})` : ""}
                          </p>
                        </div>
                        {detalle.ticket.jiraIssueUrl && (
                          <a
                            href={detalle.ticket.jiraIssueUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1 font-semibold text-primary hover:underline"
                          >
                            Abrir Jira <ExternalLink size={13} />
                          </a>
                        )}
                      </div>
                    ) : (
                      <>
                        <p className="mt-1 text-[11px] leading-5 text-ink-muted">
                          Escala solo defectos confirmados o trabajo que requiera cambios de software. El usuario seguirá el caso desde Help Desk.
                        </p>
                        <div className="mt-3 flex flex-wrap gap-2">
                          <select
                            value={tipoCambio}
                            disabled={guardando}
                            onChange={(event) => setTipoCambio(
                              event.target.value as "BUG" | "FEATURE" | "TECHNICAL_DEBT"
                            )}
                            className={`${fieldClass} min-w-[190px] flex-1`}
                          >
                            <option value="BUG">Bug confirmado</option>
                            <option value="FEATURE">Nueva funcionalidad</option>
                            <option value="TECHNICAL_DEBT">Deuda técnica</option>
                          </select>
                          <button
                            type="button"
                            disabled={guardando}
                            onClick={() => void escalarAJira()}
                            className={buttonClass}
                          >
                            <ExternalLink size={14} /> Escalar a Jira
                          </button>
                        </div>
                      </>
                    )}
                  </section>
                  {detalle.ticket.estado !== "RESUELTO" && detalle.ticket.estado !== "CERRADO" && (
                    <form onSubmit={(e) => {
                      e.preventDefault();
                      void guardarAccion(
                        () => adminHelpDeskService.resolver(detalle.ticket.id, solucion),
                        "Ticket resuelto."
                      );
                    }} className="mt-3 flex gap-2">
                      <input value={solucion} onChange={(e) => setSolucion(e.target.value)} required maxLength={10000} placeholder="Describe la solución aplicada para resolver" className={fieldClass} />
                      <button disabled={guardando} className={buttonClass}><Check size={14} /> Resolver</button>
                    </form>
                  )}
                  {detalle.ticket.solucionAplicada && (
                    <div className="mt-3 rounded-xl bg-[#EAF5EF] p-3 text-xs text-success"><strong>Solución: </strong>{detalle.ticket.solucionAplicada}</div>
                  )}
                </div>

                <div className="grid gap-4 border-b border-line p-5 lg:grid-cols-2">
                  <div>
                    <h3 className="mb-3 text-xs font-bold uppercase tracking-wide text-ink-muted">Conversación</h3>
                    <div className="max-h-60 space-y-2 overflow-y-auto">
                      {detalle.comentarios.map((comentario) => (
                        <article key={comentario.id} className={`rounded-xl border p-3 ${comentario.interno ? "border-accent/30 bg-[#FFF9E8]" : "border-line bg-cream"}`}>
                          <div className="flex justify-between gap-2 text-[10px]">
                            <strong className="text-ink">{comentario.autorNombre}{comentario.interno ? " · Nota interna" : ""}</strong>
                            <span className="text-ink-muted">{fecha(comentario.fecha)}</span>
                          </div>
                          <p className="mt-1 whitespace-pre-wrap text-xs leading-5 text-ink-muted">{comentario.mensaje}</p>
                        </article>
                      ))}
                    </div>
                    <form onSubmit={enviarNota} className="mt-3 space-y-2">
                      <textarea value={nota} onChange={(e) => setNota(e.target.value)} required maxLength={5000} rows={3} placeholder="Responder o dejar una nota…" className={fieldClass} />
                      <div className="flex items-center justify-between gap-2">
                        <label className="inline-flex items-center gap-2 text-[10px] font-medium text-ink-muted">
                          <input type="checkbox" checked={notaInterna} onChange={(e) => setNotaInterna(e.target.checked)} />
                          Nota privada para soporte
                        </label>
                        <button disabled={guardando} className={buttonClass}><Send size={13} /> Enviar</button>
                      </div>
                    </form>
                  </div>
                  <div>
                    <h3 className="mb-3 text-xs font-bold uppercase tracking-wide text-ink-muted">Historial de cambios</h3>
                    <ol className="max-h-72 space-y-3 overflow-y-auto">
                      {detalle.historial.map((item) => (
                        <li key={item.id} className="relative border-l border-line pl-4">
                          <span className="absolute -left-[5px] top-1 h-2 w-2 rounded-full bg-primary" />
                          <p className="text-xs font-semibold text-ink">{item.accion.replaceAll("_", " ")}</p>
                          {item.valorNuevo && <p className="text-[10px] text-ink-muted">{item.valorAnterior || "—"} → {item.valorNuevo}</p>}
                          {item.detalle && <p className="mt-0.5 text-[10px] text-ink-muted">{item.detalle}</p>}
                          <time className="text-[9px] text-ink-muted">{fecha(item.fecha)}</time>
                        </li>
                      ))}
                    </ol>
                  </div>
                </div>
                <div className="grid gap-2 p-5 text-[10px] text-ink-muted sm:grid-cols-3">
                  <span>Impacto: <strong>{detalle.ticket.impacto}</strong></span>
                  <span>Urgencia: <strong>{detalle.ticket.urgencia}</strong></span>
                  <span>Vence SLA: <strong>{fecha(detalle.ticket.fechaLimiteSla)}</strong></span>
                </div>
              </>
            ) : (
              <div className="flex min-h-[430px] flex-col items-center justify-center p-8 text-center">
                <Ticket className="mb-3 text-primary/50" size={36} />
                <h2 className="font-display text-lg font-bold text-ink">Selecciona un ticket</h2>
                <p className="mt-2 max-w-sm text-sm text-ink-muted">La cola muestra los tickets más recientes. Abre uno para revisar el historial y gestionarlo.</p>
              </div>
            )}
          </div>
        </section>
      )}

      {pestana === "eventos" && (
        <section className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_340px]">
          <div className="overflow-x-auto rounded-card border border-line bg-surface shadow-sm2">
            <table className="w-full min-w-[760px] text-left text-xs">
              <thead className="bg-cream text-[10px] uppercase tracking-wide text-ink-muted">
                <tr><th className="px-4 py-3">Evento</th><th className="px-4 py-3">Tipo / modo</th><th className="px-4 py-3">Fecha</th><th className="px-4 py-3">Ticket</th><th className="px-4 py-3">Procesado</th></tr>
              </thead>
              <tbody>
                {eventos.map((evento) => (
                  <tr key={evento.id} className="border-t border-line">
                    <td className="max-w-sm px-4 py-3"><strong className="block text-ink">{evento.codigo}</strong><span className="mt-1 block text-ink-muted">{evento.origen} · {evento.mensaje}</span></td>
                    <td className="px-4 py-3 text-ink-muted">{evento.tipo} · {evento.modo}</td>
                    <td className="px-4 py-3 text-ink-muted">{fecha(evento.fecha)}</td>
                    <td className="px-4 py-3 text-ink-muted">{evento.ticketId ? `#${evento.ticketId}` : "—"}</td>
                    <td className="px-4 py-3">
                      <button type="button" onClick={() => void guardarAccion(() => adminHelpDeskService.cambiarEventoProcesado(evento.id, !evento.procesado), "Evento actualizado.")} className={`rounded-full px-2.5 py-1 text-[9px] font-bold ${evento.procesado ? "bg-[#EAF5EF] text-success" : "bg-[#FFF4E0] text-[#9A6B00]"}`}>
                        {evento.procesado ? "Sí" : "Pendiente"}
                      </button>
                    </td>
                  </tr>
                ))}
                {eventos.length === 0 && <tr><td colSpan={5} className="p-8 text-center text-ink-muted">Todavía no hay eventos registrados.</td></tr>}
              </tbody>
            </table>
          </div>

          <form onSubmit={enviarEvento} className="space-y-3 rounded-card border border-line bg-surface p-5 shadow-sm2">
            <div><h2 className="font-display text-lg font-bold text-ink">Registrar evento</h2><p className="mt-1 text-xs text-ink-muted">En modo activo, advertencias y excepciones crean un ticket automáticamente.</p></div>
            <select value={eventoForm.tipo} onChange={(e) => setEventoForm((v) => ({ ...v, tipo: e.target.value as HelpDeskEvento["tipo"] }))} className={fieldClass}>
              <option value="INFORMATIVO">Informativo</option><option value="ADVERTENCIA">Advertencia</option><option value="EXCEPCION">Excepción</option>
            </select>
            <select value={eventoForm.origen} onChange={(e) => setEventoForm((v) => ({ ...v, origen: e.target.value }))} className={fieldClass}>
              {["OCR", "IMPORTACION_EXCEL", "VENCIMIENTOS_JOB", "AUTH", "HEALTH", "INSCRIPCIONES"].map((origen) => <option key={origen} value={origen}>{origen}</option>)}
            </select>
            <select value={eventoForm.modo} onChange={(e) => setEventoForm((v) => ({ ...v, modo: e.target.value as HelpDeskEvento["modo"] }))} className={fieldClass}>
              <option value="ACTIVO">Activo — generar tickets</option><option value="PASIVO">Pasivo — solo registrar</option>
            </select>
            <input required maxLength={80} value={eventoForm.codigo} onChange={(e) => setEventoForm((v) => ({ ...v, codigo: e.target.value }))} placeholder="Código técnico" className={fieldClass} />
            <textarea required maxLength={1000} rows={4} value={eventoForm.mensaje} onChange={(e) => setEventoForm((v) => ({ ...v, mensaje: e.target.value }))} placeholder="Mensaje sin documentos, correos ni credenciales" className={fieldClass} />
            <input type="number" step="0.001" value={eventoForm.metricaValor} onChange={(e) => setEventoForm((v) => ({ ...v, metricaValor: e.target.value }))} placeholder="Métrica (opcional)" className={fieldClass} />
            <label className="flex items-center gap-2 text-xs text-ink-muted"><input type="checkbox" checked={eventoForm.umbralSuperado} onChange={(e) => setEventoForm((v) => ({ ...v, umbralSuperado: e.target.checked }))} /> Umbral superado</label>
            <button disabled={guardando} className={`${buttonClass} w-full`}>Registrar evento</button>
          </form>
        </section>
      )}

      {pestana === "problemas" && (
        <section className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_380px]">
          <div className="overflow-x-auto rounded-card border border-line bg-surface shadow-sm2">
            <table className="w-full min-w-[650px] text-left text-xs">
              <thead className="bg-cream text-[10px] uppercase tracking-wide text-ink-muted">
                <tr><th className="px-4 py-3">Código / título</th><th className="px-4 py-3">Estado</th><th className="px-4 py-3">Tipo</th><th className="px-4 py-3">Responsable</th><th className="px-4 py-3" /></tr>
              </thead>
              <tbody>
                {problemas.map((problema) => (
                  <tr key={problema.id} className="border-t border-line">
                    <td className="px-4 py-3"><span className="font-bold text-primary">{problema.codigo}</span><strong className="mt-1 block text-ink">{problema.titulo}</strong></td>
                    <td className="px-4 py-3 text-ink-muted">{problema.estado.replaceAll("_", " ")}</td>
                    <td className="px-4 py-3 text-ink-muted">{problema.tipo}</td>
                    <td className="px-4 py-3 text-ink-muted">{problema.responsableNombre || "—"}</td>
                    <td className="px-4 py-3"><button type="button" onClick={() => editarProblema(problema)} className="font-semibold text-primary">Editar</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <form onSubmit={guardarProblema} className="space-y-3 rounded-card border border-line bg-surface p-5 shadow-sm2">
            <h2 className="font-display text-lg font-bold text-ink">{problemaEditando ? "Editar problema" : "Nuevo problema"}</h2>
            <input required maxLength={200} value={formProblema.titulo} onChange={(e) => setFormProblema((v) => ({ ...v, titulo: e.target.value }))} placeholder="Título" className={fieldClass} />
            <textarea required rows={3} maxLength={10000} value={formProblema.descripcion} onChange={(e) => setFormProblema((v) => ({ ...v, descripcion: e.target.value }))} placeholder="Descripción" className={fieldClass} />
            <div className="grid grid-cols-2 gap-2">
              <select value={formProblema.tipo} onChange={(e) => setFormProblema((v) => ({ ...v, tipo: e.target.value as HelpDeskProblema["tipo"] }))} className={fieldClass}><option value="REACTIVO">Reactivo</option><option value="PROACTIVO">Proactivo</option></select>
              <select value={formProblema.estado} onChange={(e) => setFormProblema((v) => ({ ...v, estado: e.target.value as HelpDeskProblema["estado"] }))} className={fieldClass}>{["ABIERTO", "EN_ANALISIS", "ERROR_CONOCIDO", "RESUELTO", "CERRADO"].map((estado) => <option key={estado} value={estado}>{estado.replaceAll("_", " ")}</option>)}</select>
            </div>
            <textarea rows={2} maxLength={10000} value={formProblema.causaRaiz} onChange={(e) => setFormProblema((v) => ({ ...v, causaRaiz: e.target.value }))} placeholder="Causa raíz" className={fieldClass} />
            <textarea rows={2} maxLength={10000} value={formProblema.workaround} onChange={(e) => setFormProblema((v) => ({ ...v, workaround: e.target.value }))} placeholder="Workaround / solución temporal" className={fieldClass} />
            <textarea rows={2} maxLength={10000} value={formProblema.solucionDefinitiva} onChange={(e) => setFormProblema((v) => ({ ...v, solucionDefinitiva: e.target.value }))} placeholder="Solución definitiva" className={fieldClass} />
            <select value={formProblema.responsableId ?? ""} onChange={(e) => setFormProblema((v) => ({ ...v, responsableId: e.target.value ? Number(e.target.value) : undefined }))} className={fieldClass}>
              <option value="">Asignarme como responsable</option>
              {agentes.map((agente) => <option key={agente.id} value={agente.id}>{agente.nombre}</option>)}
            </select>
            <div className="flex gap-2">
              <button disabled={guardando} className={`${buttonClass} flex-1`}>{problemaEditando ? "Guardar cambios" : "Crear problema"}</button>
              {problemaEditando && <button type="button" onClick={() => { setProblemaEditando(null); setFormProblema(initialProblema); }} className="rounded-btn border border-line px-4 text-xs font-semibold text-ink-muted">Cancelar</button>}
            </div>
          </form>
        </section>
      )}

      {pestana === "conocimiento" && (
        <section className="grid gap-5 xl:grid-cols-[minmax(0,1fr)_400px]">
          <div className="overflow-x-auto rounded-card border border-line bg-surface shadow-sm2">
            <table className="w-full min-w-[620px] text-left text-xs">
              <thead className="bg-cream text-[10px] uppercase tracking-wide text-ink-muted">
                <tr><th className="px-4 py-3">Artículo</th><th className="px-4 py-3">Categoría</th><th className="px-4 py-3">Estado</th><th className="px-4 py-3">Uso</th><th className="px-4 py-3" /></tr>
              </thead>
              <tbody>
                {articulos.map((articulo) => (
                  <tr key={articulo.id} className="border-t border-line">
                    <td className="px-4 py-3 font-semibold text-ink">{articulo.titulo}</td>
                    <td className="px-4 py-3 text-ink-muted">{articulo.categoria}</td>
                    <td className="px-4 py-3"><span className={articulo.publicado ? "text-success" : "text-ink-muted"}>{articulo.publicado ? "Publicado" : "Borrador"}</span></td>
                    <td className="px-4 py-3 text-ink-muted">{articulo.vecesUtilizado}</td>
                    <td className="px-4 py-3"><button type="button" onClick={() => editarArticulo(articulo)} className="font-semibold text-primary">Editar</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <form onSubmit={guardarArticulo} className="space-y-3 rounded-card border border-line bg-surface p-5 shadow-sm2">
            <h2 className="font-display text-lg font-bold text-ink">{articuloEditando ? "Editar artículo" : "Nuevo artículo"}</h2>
            <input required maxLength={200} value={formArticulo.titulo} onChange={(e) => setFormArticulo((v) => ({ ...v, titulo: e.target.value }))} placeholder="Título" className={fieldClass} />
            <textarea required rows={2} maxLength={10000} value={formArticulo.sintomas} onChange={(e) => setFormArticulo((v) => ({ ...v, sintomas: e.target.value }))} placeholder="Síntomas o situación" className={fieldClass} />
            <textarea required rows={2} maxLength={10000} value={formArticulo.causa} onChange={(e) => setFormArticulo((v) => ({ ...v, causa: e.target.value }))} placeholder="Causa conocida" className={fieldClass} />
            <textarea required rows={4} maxLength={10000} value={formArticulo.solucionPasoAPaso} onChange={(e) => setFormArticulo((v) => ({ ...v, solucionPasoAPaso: e.target.value }))} placeholder="Solución paso a paso" className={fieldClass} />
            <select required value={formArticulo.categoria} onChange={(e) => setFormArticulo((v) => ({ ...v, categoria: e.target.value }))} className={fieldClass}>
              <option value="">Selecciona categoría</option>
              {categorias.map((categoria) => <option key={categoria.codigo} value={categoria.codigo}>{categoria.nombre}</option>)}
            </select>
            <select value={formArticulo.problemaId ?? ""} onChange={(e) => setFormArticulo((v) => ({ ...v, problemaId: e.target.value ? Number(e.target.value) : undefined }))} className={fieldClass}>
              <option value="">Sin problema relacionado</option>
              {problemas.map((problema) => <option key={problema.id} value={problema.id}>{problema.codigo} · {problema.titulo}</option>)}
            </select>
            <label className="flex items-center gap-2 text-xs text-ink-muted"><input type="checkbox" checked={formArticulo.publicado} onChange={(e) => setFormArticulo((v) => ({ ...v, publicado: e.target.checked }))} /> Publicar para bailarines</label>
            <div className="flex gap-2">
              <button disabled={guardando} className={`${buttonClass} flex-1`}>{articuloEditando ? "Guardar cambios" : "Crear artículo"}</button>
              {articuloEditando && <button type="button" onClick={() => { setArticuloEditando(null); setFormArticulo(initialArticulo); }} className="rounded-btn border border-line px-4 text-xs font-semibold text-ink-muted">Cancelar</button>}
            </div>
          </form>
        </section>
      )}

      {pestana === "categorias" && (
        <section className="overflow-x-auto rounded-card border border-line bg-surface shadow-sm2">
          <table className="w-full min-w-[600px] text-left text-xs">
            <thead className="bg-cream text-[10px] uppercase tracking-wide text-ink-muted">
              <tr><th className="px-5 py-3">Tipo</th><th className="px-5 py-3">Código</th><th className="px-5 py-3">Nombre visible</th><th className="px-5 py-3">Estado</th><th className="px-5 py-3" /></tr>
            </thead>
            <tbody>
              {categorias.map((categoria) => (
                <CategoriaFila key={categoria.codigo} categoria={categoria} onGuardar={async (nombre, activa) => {
                  await guardarAccion(
                    () => adminHelpDeskService.actualizarCategoria(categoria.codigo, nombre, activa),
                    "Categoría actualizada."
                  );
                }} />
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  );
}

function CategoriaFila({
  categoria,
  onGuardar,
}: {
  categoria: HelpDeskCategoria;
  onGuardar: (nombre: string, activa: boolean) => Promise<void>;
}) {
  const [nombre, setNombre] = useState(categoria.nombre);
  const [activa, setActiva] = useState(categoria.activa);
  const [guardando, setGuardando] = useState(false);
  return (
    <tr className="border-t border-line">
      <td className="px-5 py-3 text-ink-muted">{categoria.tipo}</td>
      <td className="px-5 py-3 font-mono text-[10px] text-ink-muted">{categoria.codigo}</td>
      <td className="px-5 py-3"><input value={nombre} onChange={(e) => setNombre(e.target.value)} maxLength={100} className="w-full rounded-lg border border-line bg-cream px-3 py-2 text-xs outline-none focus:border-primary" /></td>
      <td className="px-5 py-3"><label className="inline-flex items-center gap-2 text-xs text-ink-muted"><input type="checkbox" checked={activa} onChange={(e) => setActiva(e.target.checked)} /> Activa</label></td>
      <td className="px-5 py-3"><button type="button" disabled={guardando} onClick={async () => { setGuardando(true); try { await onGuardar(nombre, activa); } finally { setGuardando(false); } }} className="inline-flex items-center gap-1 font-semibold text-primary disabled:opacity-50"><Check size={13} /> Guardar</button></td>
    </tr>
  );
}
