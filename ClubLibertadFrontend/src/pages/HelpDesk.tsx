import { FormEvent, useEffect, useMemo, useState } from "react";
import {
  BookOpen,
  CheckCircle2,
  ChevronRight,
  CircleHelp,
  Clock3,
  MessageCircle,
  Plus,
  RefreshCw,
  Search,
  Send,
  Ticket,
  X,
} from "lucide-react";
import {
  HelpDeskArticulo,
  HelpDeskCategoria,
  HelpDeskTicket,
  HelpDeskTicketDetalle,
  helpDeskService,
} from "../services/api";

type Vista = "tickets" | "conocimiento";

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

const estadoLabel: Record<string, string> = {
  NUEVO: "Nuevo",
  ASIGNADO: "Asignado",
  EN_PROCESO: "En proceso",
  PENDIENTE_USUARIO: "Esperando tu respuesta",
  RESUELTO: "Resuelto",
  CERRADO: "Cerrado",
  REABIERTO: "Reabierto",
};

const estadoColor: Record<string, string> = {
  NUEVO: "bg-[#FFF4E0] text-[#9A6B00]",
  ASIGNADO: "bg-[#FFF4E0] text-[#9A6B00]",
  EN_PROCESO: "bg-blue-100 text-blue-800",
  PENDIENTE_USUARIO: "bg-purple-100 text-purple-800",
  RESUELTO: "bg-[#EAF5EF] text-success",
  CERRADO: "bg-cream text-ink-muted",
  REABIERTO: "bg-blush text-primary",
};

const prioridadColor: Record<string, string> = {
  BAJA: "bg-cream text-ink-muted",
  MEDIA: "bg-blue-100 text-blue-800",
  ALTA: "bg-[#FFF4E0] text-[#9A6B00]",
  CRITICA: "bg-blush text-danger",
};

type FormularioTicket = {
  tipo: "INCIDENTE" | "PETICION";
  categoria: string;
  titulo: string;
  descripcion: string;
  impacto: "BAJO" | "MEDIO" | "ALTO";
  urgencia: "BAJA" | "MEDIA" | "ALTA";
};

const formularioInicial: FormularioTicket = {
  tipo: "INCIDENTE" as const,
  categoria: "",
  titulo: "",
  descripcion: "",
  impacto: "MEDIO" as const,
  urgencia: "MEDIA" as const,
};

export default function HelpDesk() {
  const [vista, setVista] = useState<Vista>("tickets");
  const [categorias, setCategorias] = useState<HelpDeskCategoria[]>([]);
  const [tickets, setTickets] = useState<HelpDeskTicket[]>([]);
  const [articulos, setArticulos] = useState<HelpDeskArticulo[]>([]);
  const [detalle, setDetalle] = useState<HelpDeskTicketDetalle | null>(null);
  const [articulo, setArticulo] = useState<HelpDeskArticulo | null>(null);
  const [formulario, setFormulario] = useState(formularioInicial);
  const [mostrarFormulario, setMostrarFormulario] = useState(false);
  const [respuesta, setRespuesta] = useState("");
  const [busqueda, setBusqueda] = useState("");
  const [categoriaFiltro, setCategoriaFiltro] = useState("");
  const [cargando, setCargando] = useState(true);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [mensaje, setMensaje] = useState<string | null>(null);

  const categoriasTipo = useMemo(
    () => categorias.filter((categoria) => categoria.tipo === formulario.tipo),
    [categorias, formulario.tipo]
  );

  const cargarBase = async () => {
    setError(null);
    try {
      const [listaCategorias, listaTickets, listaArticulos] = await Promise.all([
        helpDeskService.listarCategorias(),
        helpDeskService.misTickets(),
        helpDeskService.listarArticulos(),
      ]);
      setCategorias(listaCategorias);
      setTickets(listaTickets);
      setArticulos(listaArticulos);
      setFormulario((actual) => ({
        ...actual,
        categoria: listaCategorias.find((item) => item.tipo === actual.tipo)?.codigo || "",
      }));
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo cargar el centro de ayuda.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    void cargarBase();
  }, []);

  const cargarDetalle = async (id: number) => {
    setError(null);
    try {
      setDetalle(await helpDeskService.obtenerTicket(id));
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo abrir el ticket.");
    }
  };

  const buscarArticulos = async (texto: string, categoria: string) => {
    try {
      setArticulos(await helpDeskService.listarArticulos({ texto, categoria }));
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo buscar en la base de conocimiento.");
    }
  };

  const crearTicket = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setGuardando(true);
    setError(null);
    setMensaje(null);
    try {
      const creado = await helpDeskService.crearTicket(formulario);
      setDetalle(creado);
      setTickets((actuales) => [creado.ticket, ...actuales]);
      setMostrarFormulario(false);
      setFormulario(formularioInicial);
      setMensaje(`Se creó el ticket ${creado.ticket.codigo}. Puedes seguir su avance aquí.`);
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo crear el ticket.");
    } finally {
      setGuardando(false);
    }
  };

  const enviarRespuesta = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!detalle || !respuesta.trim()) return;
    setGuardando(true);
    setError(null);
    try {
      const actualizado = await helpDeskService.comentarTicket(
        detalle.ticket.id,
        respuesta.trim()
      );
      setDetalle(actualizado);
      setRespuesta("");
      setTickets((actuales) =>
        actuales.map((ticket) =>
          ticket.id === actualizado.ticket.id ? actualizado.ticket : ticket
        )
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo enviar la respuesta.");
    } finally {
      setGuardando(false);
    }
  };

  const abrirArticulo = async (id: number) => {
    setError(null);
    try {
      setArticulo(await helpDeskService.obtenerArticulo(id));
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo cargar el artículo.");
    }
  };

  const reabrirTicket = async () => {
    if (!detalle) return;
    setGuardando(true);
    setError(null);
    try {
      const actualizado = await helpDeskService.reabrirTicket(detalle.ticket.id);
      setDetalle(actualizado);
      setTickets((actuales) =>
        actuales.map((ticket) =>
          ticket.id === actualizado.ticket.id ? actualizado.ticket : ticket
        )
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : "No se pudo reabrir el ticket.");
    } finally {
      setGuardando(false);
    }
  };

  const cambiarTipo = (tipo: "INCIDENTE" | "PETICION") => {
    const categoria = categorias.find((item) => item.tipo === tipo)?.codigo || "";
    setFormulario((actual) => ({ ...actual, tipo, categoria }));
  };

  return (
    <main className="mx-auto min-h-[70vh] max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <header className="mb-8 flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
        <div>
          <div className="mb-2 inline-flex items-center gap-2 rounded-full bg-blush px-3 py-1 text-xs font-semibold text-primary">
            <CircleHelp size={14} /> Centro de ayuda
          </div>
          <h1 className="font-display text-3xl font-bold text-ink">¿Cómo podemos ayudarte?</h1>
          <p className="mt-2 max-w-2xl text-sm text-ink-muted">
            Revisa soluciones, envía una solicitud al equipo de soporte y consulta su seguimiento.
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setVista("tickets");
            setMostrarFormulario(true);
          }}
          className="inline-flex items-center justify-center gap-2 rounded-btn bg-primary px-5 py-3 text-sm font-semibold text-white transition hover:bg-primary-hover"
        >
          <Plus size={17} /> Crear solicitud
        </button>
      </header>

      {error && (
        <div className="mb-5 rounded-xl border border-danger/30 bg-blush px-4 py-3 text-sm text-danger">
          {error}
        </div>
      )}
      {mensaje && (
        <div className="mb-5 rounded-xl border border-success/20 bg-[#EAF5EF] px-4 py-3 text-sm text-success">
          {mensaje}
        </div>
      )}

      <div className="mb-6 flex gap-2 border-b border-line">
        <button
          type="button"
          onClick={() => setVista("tickets")}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-3 text-sm font-semibold ${
            vista === "tickets" ? "border-primary text-primary" : "border-transparent text-ink-muted"
          }`}
        >
          <Ticket size={16} /> Mis solicitudes
        </button>
        <button
          type="button"
          onClick={() => {
            setVista("conocimiento");
            setDetalle(null);
          }}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-3 text-sm font-semibold ${
            vista === "conocimiento" ? "border-primary text-primary" : "border-transparent text-ink-muted"
          }`}
        >
          <BookOpen size={16} /> Guías y soluciones
        </button>
      </div>

      {vista === "tickets" && (
        <section className="grid gap-5 lg:grid-cols-[minmax(280px,0.8fr)_minmax(0,1.4fr)]">
          <div className="overflow-hidden rounded-card border border-line bg-surface shadow-sm2">
            <div className="flex items-center justify-between gap-3 border-b border-line px-5 py-4">
              <h2 className="font-display text-lg font-bold text-ink">Mis tickets</h2>
              <div className="flex shrink-0 items-center gap-1">
                <button
                  type="button"
                  onClick={() => {
                    setError(null);
                    setVista("tickets");
                    setMostrarFormulario(true);
                  }}
                  className="inline-flex items-center gap-1.5 rounded-btn bg-primary px-3 py-2 text-[11px] font-semibold text-white transition hover:bg-primary-hover"
                >
                  <Plus size={14} /> Crear ticket
                </button>
                <button
                  type="button"
                  onClick={() => void cargarBase()}
                  className="rounded-full p-2 text-ink-muted hover:bg-cream"
                  aria-label="Actualizar tickets"
                >
                  <RefreshCw size={15} />
                </button>
              </div>
            </div>
            {cargando ? (
              <p className="p-8 text-center text-sm text-ink-muted">Cargando solicitudes…</p>
            ) : tickets.length === 0 ? (
              <div className="px-6 py-10 text-center">
                <Ticket className="mx-auto mb-3 text-ink-muted/60" size={30} />
                <p className="text-sm font-semibold text-ink">Aún no tienes solicitudes</p>
                <p className="mt-1 text-xs text-ink-muted">Cuando crees un ticket aparecerá aquí.</p>
                <button
                  type="button"
                  onClick={() => {
                    setError(null);
                    setVista("tickets");
                    setMostrarFormulario(true);
                  }}
                  className="mt-5 inline-flex items-center justify-center gap-2 rounded-btn bg-primary px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-primary-hover"
                >
                  <Plus size={15} /> Crear mi primer ticket
                </button>
              </div>
            ) : (
              <div className="max-h-[650px] divide-y divide-line overflow-y-auto">
                {tickets.map((ticket) => (
                  <button
                    key={ticket.id}
                    type="button"
                    onClick={() => void cargarDetalle(ticket.id)}
                    className={`w-full px-5 py-4 text-left transition hover:bg-cream ${
                      detalle?.ticket.id === ticket.id ? "bg-blush/60" : ""
                    }`}
                  >
                    <div className="mb-2 flex items-center justify-between gap-2">
                      <span className="text-[11px] font-bold text-primary">{ticket.codigo}</span>
                      <span className={`rounded-full px-2 py-1 text-[10px] font-bold ${estadoColor[ticket.estado]}`}>
                        {estadoLabel[ticket.estado] || ticket.estado}
                      </span>
                    </div>
                    <p className="line-clamp-2 text-sm font-semibold text-ink">{ticket.titulo}</p>
                    <div className="mt-2 flex items-center justify-between gap-2 text-[11px] text-ink-muted">
                      <span>{ticket.categoriaNombre}</span>
                      <span className="inline-flex items-center gap-1">
                        <Clock3 size={12} /> {fecha(ticket.fechaCreacion)}
                      </span>
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>

          <div className="rounded-card border border-line bg-surface shadow-sm2">
            {mostrarFormulario ? (
              <form onSubmit={crearTicket} className="space-y-4 p-5 sm:p-7">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="font-display text-xl font-bold text-ink">Nueva solicitud</h2>
                    <p className="mt-1 text-xs text-ink-muted">
                      Describe el problema sin incluir contraseñas ni datos sensibles.
                    </p>
                  </div>
                  <button type="button" onClick={() => setMostrarFormulario(false)} aria-label="Cerrar formulario" className="rounded-full p-2 text-ink-muted hover:bg-cream">
                    <X size={18} />
                  </button>
                </div>

                <label className="block text-xs font-semibold text-ink">
                  Tipo
                  <select
                    value={formulario.tipo}
                    onChange={(event) => cambiarTipo(event.target.value as "INCIDENTE" | "PETICION")}
                    className="mt-1.5 w-full rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                  >
                    <option value="INCIDENTE">Reportar un incidente</option>
                    <option value="PETICION">Solicitar un servicio</option>
                  </select>
                </label>

                <label className="block text-xs font-semibold text-ink">
                  Categoría
                  <select
                    required
                    value={formulario.categoria}
                    onChange={(event) => setFormulario((actual) => ({ ...actual, categoria: event.target.value }))}
                    className="mt-1.5 w-full rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                  >
                    <option value="">Selecciona una categoría</option>
                    {categoriasTipo.map((categoria) => (
                      <option key={categoria.codigo} value={categoria.codigo}>{categoria.nombre}</option>
                    ))}
                  </select>
                </label>

                <label className="block text-xs font-semibold text-ink">
                  Asunto
                  <input
                    required
                    maxLength={200}
                    value={formulario.titulo}
                    onChange={(event) => setFormulario((actual) => ({ ...actual, titulo: event.target.value }))}
                    className="mt-1.5 w-full rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                    placeholder="Resume el motivo de contacto"
                  />
                </label>

                <label className="block text-xs font-semibold text-ink">
                  Descripción
                  <textarea
                    required
                    maxLength={10000}
                    rows={5}
                    value={formulario.descripcion}
                    onChange={(event) => setFormulario((actual) => ({ ...actual, descripcion: event.target.value }))}
                    className="mt-1.5 w-full resize-y rounded-2xl border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                    placeholder="¿Qué ocurrió? ¿Qué esperabas que sucediera?"
                  />
                </label>

                <div className="grid gap-4 sm:grid-cols-2">
                  <label className="block text-xs font-semibold text-ink">
                    Impacto
                    <select
                      value={formulario.impacto}
                      onChange={(event) => setFormulario((actual) => ({ ...actual, impacto: event.target.value as typeof actual.impacto }))}
                      className="mt-1.5 w-full rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                    >
                      <option value="BAJO">Bajo — afecta una tarea individual</option>
                      <option value="MEDIO">Medio — afecta una función importante</option>
                      <option value="ALTO">Alto — bloquea una actividad crítica</option>
                    </select>
                  </label>
                  <label className="block text-xs font-semibold text-ink">
                    Urgencia
                    <select
                      value={formulario.urgencia}
                      onChange={(event) => setFormulario((actual) => ({ ...actual, urgencia: event.target.value as typeof actual.urgencia }))}
                      className="mt-1.5 w-full rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                    >
                      <option value="BAJA">Baja — puedo continuar por ahora</option>
                      <option value="MEDIA">Media — necesito respuesta pronto</option>
                      <option value="ALTA">Alta — no puedo continuar</option>
                    </select>
                  </label>
                </div>

                <p className="rounded-xl bg-cream px-4 py-3 text-xs leading-5 text-ink-muted">
                  La prioridad y el plazo de atención se calculan con el impacto y la urgencia.
                </p>
                <button
                  type="submit"
                  disabled={guardando}
                  className="inline-flex w-full items-center justify-center gap-2 rounded-btn bg-primary px-5 py-3 text-sm font-semibold text-white disabled:opacity-60"
                >
                  <Send size={15} /> {guardando ? "Enviando…" : "Enviar solicitud"}
                </button>
              </form>
            ) : detalle ? (
              <div>
                <div className="border-b border-line p-5 sm:p-7">
                  <div className="mb-3 flex flex-wrap items-center gap-2">
                    <span className="text-xs font-bold text-primary">{detalle.ticket.codigo}</span>
                    <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${estadoColor[detalle.ticket.estado]}`}>
                      {estadoLabel[detalle.ticket.estado] || detalle.ticket.estado}
                    </span>
                    <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${prioridadColor[detalle.ticket.prioridad]}`}>
                      Prioridad {detalle.ticket.prioridad.toLowerCase()}
                    </span>
                  </div>
                  <h2 className="font-display text-xl font-bold text-ink">{detalle.ticket.titulo}</h2>
                  <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-ink-muted">{detalle.ticket.descripcion}</p>
                  <div className="mt-4 flex flex-wrap gap-x-5 gap-y-2 text-[11px] text-ink-muted">
                    <span>{detalle.ticket.tipo === "INCIDENTE" ? "Incidente" : "Petición"} · {detalle.ticket.categoriaNombre}</span>
                    <span>Creado {fecha(detalle.ticket.fechaCreacion)}</span>
                    <span>SLA: {fecha(detalle.ticket.fechaLimiteSla)}</span>
                  </div>
                  {detalle.ticket.escaladoDesarrollo && (
                    <div className="mt-4 rounded-xl border border-primary/15 bg-cream p-4">
                      <p className="text-xs font-bold text-ink">En seguimiento del equipo de desarrollo</p>
                      <p className="mt-1 text-xs text-ink-muted">
                        {detalle.ticket.estadoDesarrollo || "Enviado a desarrollo"}
                      </p>
                    </div>
                  )}
                  {detalle.ticket.solucionAplicada && (
                    <div className="mt-4 rounded-xl border border-success/20 bg-[#EAF5EF] p-4 text-sm text-success">
                      <strong className="mb-1 block">Solución aplicada</strong>
                      {detalle.ticket.solucionAplicada}
                    </div>
                  )}
                  {detalle.ticket.estado === "RESUELTO" && (
                    <button
                      type="button"
                      disabled={guardando}
                      onClick={() => void reabrirTicket()}
                      className="mt-4 inline-flex items-center gap-2 rounded-btn border border-primary px-4 py-2 text-xs font-semibold text-primary disabled:opacity-60"
                    >
                      <RefreshCw size={14} /> Reabrir ticket
                    </button>
                  )}
                  {detalle.ticket.estado === "CERRADO" && (
                    <p className="mt-4 rounded-xl bg-cream px-4 py-3 text-xs text-ink-muted">
                      Este ticket ya fue cerrado. Si el problema continúa o vuelve a ocurrir,
                      crea una nueva solicitud con el botón Crear ticket.
                    </p>
                  )}
                </div>

                <div className="max-h-[360px] space-y-3 overflow-y-auto bg-cream/50 p-5 sm:p-7">
                  <h3 className="inline-flex items-center gap-2 text-sm font-bold text-ink">
                    <MessageCircle size={16} /> Conversación
                  </h3>
                  {detalle.comentarios.length === 0 ? (
                    <p className="text-xs text-ink-muted">Todavía no hay respuestas en este ticket.</p>
                  ) : detalle.comentarios.map((comentario) => (
                    <article key={comentario.id} className="rounded-2xl border border-line bg-surface p-4">
                      <div className="mb-2 flex justify-between gap-2 text-[11px]">
                        <strong className="text-ink">{comentario.autorNombre}</strong>
                        <span className="text-ink-muted">{fecha(comentario.fecha)}</span>
                      </div>
                      <p className="whitespace-pre-wrap text-sm leading-5 text-ink-muted">{comentario.mensaje}</p>
                    </article>
                  ))}
                </div>

                {!["CERRADO"].includes(detalle.ticket.estado) && (
                  <form onSubmit={enviarRespuesta} className="flex gap-2 border-t border-line p-4 sm:p-5">
                    <input
                      value={respuesta}
                      onChange={(event) => setRespuesta(event.target.value)}
                      maxLength={5000}
                      placeholder="Escribe una respuesta para soporte…"
                      className="min-w-0 flex-1 rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
                    />
                    <button type="submit" disabled={guardando || !respuesta.trim()} className="inline-flex items-center gap-2 rounded-btn bg-primary px-4 py-3 text-sm font-semibold text-white disabled:opacity-50">
                      <Send size={15} /><span className="hidden sm:inline">Enviar</span>
                    </button>
                  </form>
                )}
              </div>
            ) : (
              <div className="flex min-h-[360px] flex-col items-center justify-center px-6 text-center">
                <MessageCircle className="mb-4 text-primary/50" size={38} />
                <h2 className="font-display text-lg font-bold text-ink">Selecciona una solicitud</h2>
                <p className="mt-2 max-w-sm text-sm text-ink-muted">
                  Elige un ticket para revisar su estado y conversar con el equipo de soporte.
                </p>
              </div>
            )}
          </div>
        </section>
      )}

      {vista === "conocimiento" && (
        <section className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_minmax(280px,0.8fr)]">
          <div className="rounded-card border border-line bg-surface p-5 shadow-sm2 sm:p-7">
            <div className="mb-5">
              <h2 className="font-display text-xl font-bold text-ink">Guías y soluciones</h2>
              <p className="mt-1 text-sm text-ink-muted">Busca una respuesta antes de crear un ticket.</p>
            </div>
            <div className="mb-5 grid gap-3 sm:grid-cols-[1fr_220px]">
              <label className="relative block">
                <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-ink-muted" size={16} />
                <input
                  value={busqueda}
                  onChange={(event) => {
                    setBusqueda(event.target.value);
                    void buscarArticulos(event.target.value, categoriaFiltro);
                  }}
                  placeholder="Buscar por problema o palabra clave"
                  className="w-full rounded-btn border border-line bg-cream py-3 pl-10 pr-4 text-sm outline-none focus:border-primary"
                />
              </label>
              <select
                value={categoriaFiltro}
                onChange={(event) => {
                  setCategoriaFiltro(event.target.value);
                  void buscarArticulos(busqueda, event.target.value);
                }}
                className="rounded-btn border border-line bg-cream px-4 py-3 text-sm outline-none focus:border-primary"
              >
                <option value="">Todas las categorías</option>
                {categorias.map((categoria) => (
                  <option key={categoria.codigo} value={categoria.codigo}>{categoria.nombre}</option>
                ))}
              </select>
            </div>
            {articulos.length === 0 ? (
              <div className="rounded-2xl bg-cream p-8 text-center text-sm text-ink-muted">
                No hay guías que coincidan. Puedes crear una solicitud para soporte.
              </div>
            ) : (
              <div className="space-y-3">
                {articulos.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => void abrirArticulo(item.id)}
                    className={`flex w-full items-center justify-between gap-4 rounded-2xl border p-4 text-left transition hover:border-primary ${
                      articulo?.id === item.id ? "border-primary bg-blush/30" : "border-line"
                    }`}
                  >
                    <span>
                      <span className="mb-1 block text-[10px] font-bold uppercase tracking-wide text-primary">{item.categoria}</span>
                      <strong className="block text-sm text-ink">{item.titulo}</strong>
                      <span className="mt-1 block line-clamp-2 text-xs text-ink-muted">{item.sintomas}</span>
                    </span>
                    <ChevronRight className="shrink-0 text-ink-muted" size={17} />
                  </button>
                ))}
              </div>
            )}
          </div>

          <aside className="rounded-card border border-line bg-surface p-5 shadow-sm2 sm:p-7">
            {articulo ? (
              <article>
                <div className="mb-3 inline-flex items-center gap-2 rounded-full bg-[#EAF5EF] px-3 py-1 text-[10px] font-bold uppercase tracking-wide text-success">
                  <CheckCircle2 size={13} /> Guía de soporte
                </div>
                <h2 className="font-display text-xl font-bold text-ink">{articulo.titulo}</h2>
                <h3 className="mt-5 text-xs font-bold uppercase tracking-wide text-ink-muted">Síntomas</h3>
                <p className="mt-1 whitespace-pre-wrap text-sm leading-6 text-ink-muted">{articulo.sintomas}</p>
                <h3 className="mt-5 text-xs font-bold uppercase tracking-wide text-ink-muted">Causa</h3>
                <p className="mt-1 whitespace-pre-wrap text-sm leading-6 text-ink-muted">{articulo.causa}</p>
                <h3 className="mt-5 text-xs font-bold uppercase tracking-wide text-ink-muted">Pasos para resolverlo</h3>
                <p className="mt-1 whitespace-pre-wrap text-sm leading-6 text-ink">{articulo.solucionPasoAPaso}</p>
                <button
                  type="button"
                  onClick={() => {
                    setVista("tickets");
                    setMostrarFormulario(true);
                    const categoria = categorias.find((item) => item.codigo === articulo.categoria);
                    if (categoria) setFormulario((actual) => ({
                      ...actual,
                      tipo: categoria.tipo,
                      categoria: categoria.codigo,
                      titulo: articulo.titulo,
                    }));
                  }}
                  className="mt-6 inline-flex items-center gap-2 rounded-btn border border-primary px-4 py-2.5 text-xs font-semibold text-primary"
                >
                  <MessageCircle size={14} /> ¿No se resolvió? Crear ticket
                </button>
              </article>
            ) : (
              <div className="flex min-h-[300px] flex-col items-center justify-center text-center">
                <BookOpen className="mb-4 text-primary/50" size={36} />
                <h2 className="font-display text-lg font-bold text-ink">Elige una guía</h2>
                <p className="mt-2 max-w-xs text-sm text-ink-muted">
                  Aquí verás los pasos y recomendaciones de soporte.
                </p>
              </div>
            )}
          </aside>
        </section>
      )}
    </main>
  );
}
