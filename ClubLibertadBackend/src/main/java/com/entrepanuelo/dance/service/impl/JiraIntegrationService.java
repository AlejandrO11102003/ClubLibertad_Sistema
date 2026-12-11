package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.config.DiagnosticLogUtils;
import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicket;
import com.entrepanuelo.dance.exception.BusinessException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.StringJoiner;

@Service
@Slf4j
public class JiraIntegrationService {

    private final String baseUrl;
    private final String email;
    private final String apiToken;
    private final String projectKey;
    private final String webhookSecret;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public JiraIntegrationService(
            @Value("${app.jira.base-url:}") String baseUrl,
            @Value("${app.jira.email:}") String email,
            @Value("${app.jira.api-token:}") String apiToken,
            @Value("${app.jira.project-key:KAN}") String projectKey,
            @Value("${app.jira.webhook-secret:}") String webhookSecret,
            ObjectMapper objectMapper) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.email = email == null ? "" : email.trim();
        this.apiToken = apiToken == null ? "" : apiToken.trim();
        this.projectKey = projectKey == null ? "" : projectKey.trim();
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret;
        this.objectMapper = objectMapper;
    }

    public JiraIssueReference crearIssue(HelpDeskTicket ticket, String tipo) {
        validarConfiguracion();
        String jiraIssueType = switch (tipo) {
            case "BUG", "TECHNICAL_DEBT" -> "Tarea";
            case "FEATURE" -> "Historia";
            default -> throw new BusinessException("Tipo de cambio no válido para Jira");
        };

        ObjectNode payload = objectMapper.createObjectNode();
        ObjectNode fields = payload.putObject("fields");
        fields.putObject("project").put("key", projectKey);
        fields.put("summary", "[" + ticket.getCodigo() + "] " + ticket.getTitulo());
        fields.putObject("issuetype").put("name", jiraIssueType);
        ObjectNode description = fields.putObject("description");
        description.put("type", "doc");
        description.put("version", 1);
        ArrayNode paragraphs = description.putArray("content");
        paragraphs.addObject().put("type", "paragraph")
                .putArray("content")
                .addObject()
                .put("type", "text")
                .put("text", descripcionJira(ticket, tipo));

        String credentials = Base64.getEncoder().encodeToString(
                (email + ":" + apiToken).getBytes(StandardCharsets.UTF_8));
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(baseUrl + "/rest/api/3/issue"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Basic " + credentials)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                    .build();
        } catch (IllegalArgumentException | JsonProcessingException exception) {
            throw new BusinessException("No se pudo preparar la solicitud de creación en Jira");
        }

        HttpResponse<String> response;
        try {
            response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BusinessException("La comunicación con Jira fue interrumpida");
        } catch (IOException exception) {
            log.warn("Jira issue creation request failed: {}", exception.getClass().getSimpleName());
            throw new BusinessException("No se pudo conectar con Jira para crear el issue");
        }
        if (response.statusCode() != 201) {
            log.warn("Jira issue creation failed status={} validationErrors={}",
                    response.statusCode(), extraerErroresJira(response.body()));
            throw new BusinessException(
                    mensajeErrorJira(response.statusCode()));
        }
        JsonNode responseJson;
        try {
            responseJson = objectMapper.readTree(response.body());
        } catch (JsonProcessingException exception) {
            log.warn("Jira issue creation response was not valid JSON");
            throw new BusinessException("Jira devolvió una respuesta que no se pudo interpretar");
        }
        String issueKey = responseJson.path("key").asText("");
        if (issueKey.isBlank()) {
            log.warn("Jira issue creation returned HTTP 201 without an issue key");
            throw new BusinessException("Jira creó una respuesta incompleta; no se pudo enlazar el issue");
        }
        return new JiraIssueReference(issueKey, baseUrl + "/browse/" + issueKey);
    }

    private String extraerErroresJira(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            StringJoiner details = new StringJoiner("; ");
            JsonNode messages = root.path("errorMessages");
            if (messages.isArray()) {
                messages.forEach(message -> {
                    if (message.isTextual() && !message.asText().isBlank()) {
                        details.add(message.asText());
                    }
                });
            }
            JsonNode errors = root.path("errors");
            if (errors.isObject()) {
                errors.fields().forEachRemaining(entry ->
                        details.add(entry.getKey() + ": " + entry.getValue().asText(
                                entry.getValue().toString())));
            }
            String value = details.toString();
            return value.isBlank()
                    ? "Jira no proporcionó detalles de validación"
                    : DiagnosticLogUtils.sanitize(value);
        } catch (IOException exception) {
            return "Jira devolvió un error sin detalles JSON legibles";
        }
    }

    private String mensajeErrorJira(int statusCode) {
        return switch (statusCode) {
            case 400 -> "Jira rechazó los campos del issue. Revisa los logs del backend para ver el detalle de validación.";
            case 401 -> "Jira rechazó la autenticación. Verifica el correo y el API token configurados.";
            case 403 -> "La cuenta configurada no tiene permiso para crear issues en el proyecto Jira.";
            case 404 -> "Jira no encontró el sitio, el endpoint o el proyecto configurado.";
            default -> "Jira rechazó la creación del issue (HTTP " + statusCode
                    + "). Revisa los logs del backend para ver el detalle.";
        };
    }

    public boolean firmaWebhookValida(byte[] payload, String signature) {
        if (webhookSecret.isBlank() || signature == null || !signature.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String expected = "sha256=" + HexFormat.of().formatHex(mac.doFinal(payload));
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.US_ASCII),
                    signature.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException exception) {
            log.error("HMAC-SHA256 is unavailable for Jira webhook verification", exception);
            return false;
        }
    }

    public Optional<JiraWebhookStatus> parsearWebhook(byte[] payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode issue = root.path("issue");
            String issueKey = issue.path("key").asText("");
            String statusName = issue.path("fields").path("status").path("name").asText("");
            if (issueKey.isBlank() || statusName.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new JiraWebhookStatus(issueKey, statusName));
        } catch (IOException exception) {
            throw new BusinessException("El payload del webhook de Jira no contiene JSON válido");
        }
    }

    private void validarConfiguracion() {
        if (baseUrl.isBlank() || email.isBlank() || apiToken.isBlank() || projectKey.isBlank()) {
            throw new BusinessException(
                    "La integración Jira no está configurada. Define JIRA_BASE_URL, JIRA_EMAIL y JIRA_API_TOKEN.");
        }
        if (!baseUrl.startsWith("https://")
                || !projectKey.matches("[A-Z][A-Z0-9_]{1,9}")) {
            throw new BusinessException("La URL o clave de proyecto configurada para Jira no es válida");
        }
    }

    private String descripcionJira(HelpDeskTicket ticket, String tipo) {
        String categoria = switch (tipo) {
            case "FEATURE" -> "Solicitud de nueva funcionalidad";
            case "TECHNICAL_DEBT" -> "Deuda técnica o mantenimiento";
            default -> "Incidente confirmado que requiere corregir código";
        };
        return "Origen: Help Desk " + ticket.getCodigo()
                + "\nClasificación: " + categoria
                + "\nCategoría: " + ticket.getCategoria()
                + "\nPrioridad de soporte: " + ticket.getPrioridad()
                + "\n\nDescripción reportada:\n" + ticket.getDescripcion();
    }

    public record JiraIssueReference(String key, String url) {
    }

    public record JiraWebhookStatus(String issueKey, String statusName) {
    }
}
