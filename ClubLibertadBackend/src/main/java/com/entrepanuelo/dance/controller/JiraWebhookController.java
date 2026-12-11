package com.entrepanuelo.dance.controller;

import com.entrepanuelo.dance.service.HelpDeskService;
import com.entrepanuelo.dance.service.impl.JiraIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/webhooks/jira")
@RequiredArgsConstructor
public class JiraWebhookController {

    private static final int MAX_PAYLOAD_BYTES = 1_048_576;

    private final JiraIntegrationService jiraIntegrationService;
    private final HelpDeskService helpDeskService;

    @PostMapping
    public ResponseEntity<Void> recibirEvento(
            @RequestBody byte[] payload,
            @RequestHeader(value = "X-Hub-Signature", required = false) String signature) {
        if (payload.length > MAX_PAYLOAD_BYTES) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
        }
        if (!jiraIntegrationService.firmaWebhookValida(payload, signature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Optional<JiraIntegrationService.JiraWebhookStatus> event =
                jiraIntegrationService.parsearWebhook(payload);
        event.ifPresent(value -> helpDeskService.actualizarEstadoJira(
                value.issueKey(), value.statusName()));
        return ResponseEntity.ok().build();
    }
}
