package com.entrepanuelo.dance.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InscripcionVencimientoScheduler {

    private final InscripcionVencimientoService vencimientoService;

    @EventListener(ApplicationReadyEvent.class)
    public void vencerPendientesAlIniciar() {
        vencimientoService.vencerPendientes();
    }

    @Scheduled(cron = "0 0 0 * * *", zone = "America/Lima")
    public void vencerPendientesAlCerrarElPlazo() {
        vencimientoService.vencerPendientes();
    }
}
