import type { Concurso } from "../services/api";

export const calcularFechaLimiteInscripcion = (fechaInicio: string): string => {
  const [anio, mes, dia] = fechaInicio.split("-").map(Number);
  const fechaLimite = new Date(Date.UTC(anio, mes - 1, dia - 1));
  return fechaLimite.toISOString().slice(0, 10);
};

export const obtenerFechaActualPeru = (ahora = new Date()): string => {
  const partes = new Intl.DateTimeFormat("en-US", {
    timeZone: "America/Lima",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(ahora);
  const valor = (tipo: string) => partes.find((parte) => parte.type === tipo)?.value || "";

  return `${valor("year")}-${valor("month")}-${valor("day")}`;
};

export const estaEnPlazoInscripcion = (
  fechaInicio: string,
  fechaActual = obtenerFechaActualPeru()
): boolean => fechaActual <= calcularFechaLimiteInscripcion(fechaInicio);

export const concursoTieneInscripcionesAbiertas = (
  concurso: Pick<Concurso, "fechaInicio" | "estado">,
  fechaActual?: string
): boolean =>
  concurso.estado === "PUBLICADO" && estaEnPlazoInscripcion(concurso.fechaInicio, fechaActual);
