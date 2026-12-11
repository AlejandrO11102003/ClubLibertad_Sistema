package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.exception.BusinessException;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class HelpDeskRules {

    private static final Map<String, Duration> SLA = Map.of(
            "CRITICA", Duration.ofHours(1),
            "ALTA", Duration.ofHours(4),
            "MEDIA", Duration.ofHours(24),
            "BAJA", Duration.ofHours(72)
    );

    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
            "NUEVO", Set.of("ASIGNADO", "EN_PROCESO", "PENDIENTE_USUARIO", "RESUELTO"),
            "ASIGNADO", Set.of("EN_PROCESO", "PENDIENTE_USUARIO", "RESUELTO"),
            "EN_PROCESO", Set.of("PENDIENTE_USUARIO", "RESUELTO"),
            "PENDIENTE_USUARIO", Set.of("EN_PROCESO", "RESUELTO"),
            "RESUELTO", Set.of("CERRADO", "REABIERTO"),
            "CERRADO", Set.of("REABIERTO"),
            "REABIERTO", Set.of("ASIGNADO", "EN_PROCESO", "PENDIENTE_USUARIO", "RESUELTO")
    );
    private static final Pattern DATO_PERSONAL = Pattern.compile(
            "(?<!\\d)\\d{8}(?!\\d)|[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}|"
                    + "(?i)(?:password|contrase(?:n|ñ)a|token)\\s*[:=]\\s*\\S+");

    private HelpDeskRules() {
    }

    static String calcularPrioridad(String impacto, String urgencia) {
        return switch (normalizar(impacto)) {
            case "ALTO" -> switch (normalizar(urgencia)) {
                case "ALTA" -> "CRITICA";
                case "MEDIA" -> "ALTA";
                case "BAJA" -> "MEDIA";
                default -> throw new BusinessException("La urgencia no es válida");
            };
            case "MEDIO" -> switch (normalizar(urgencia)) {
                case "ALTA" -> "ALTA";
                case "MEDIA" -> "MEDIA";
                case "BAJA" -> "BAJA";
                default -> throw new BusinessException("La urgencia no es válida");
            };
            case "BAJO" -> switch (normalizar(urgencia)) {
                case "ALTA" -> "MEDIA";
                case "MEDIA", "BAJA" -> "BAJA";
                default -> throw new BusinessException("La urgencia no es válida");
            };
            default -> throw new BusinessException("El impacto no es válido");
        };
    }

    static Duration plazoSla(String prioridad) {
        Duration plazo = SLA.get(normalizar(prioridad));
        if (plazo == null) {
            throw new BusinessException("La prioridad no es válida");
        }
        return plazo;
    }

    static void validarTransicion(String actual, String siguiente) {
        Set<String> permitidos = TRANSICIONES.get(normalizar(actual));
        if (permitidos == null || !permitidos.contains(normalizar(siguiente))) {
            throw new BusinessException("No se permite cambiar el ticket de "
                    + actual + " a " + siguiente);
        }
    }

    static void validarReaperturaSolicitante(String estadoActual) {
        if ("CERRADO".equals(normalizar(estadoActual))) {
            throw new BusinessException(
                    "Este ticket está cerrado y no se puede reabrir. Crea una nueva solicitud.");
        }
        validarTransicion(estadoActual, "REABIERTO");
    }

    static void validarMensajeEvento(String mensaje) {
        if (mensaje == null || DATO_PERSONAL.matcher(mensaje).find()) {
            throw new BusinessException(
                    "El mensaje del evento no puede contener documentos, correos ni credenciales");
        }
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }
}
