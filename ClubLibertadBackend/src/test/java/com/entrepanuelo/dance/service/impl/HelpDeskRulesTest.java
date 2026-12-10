package com.entrepanuelo.dance.service.impl;

import com.entrepanuelo.dance.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HelpDeskRulesTest {

    @Test
    void calculaPrioridadConImpactoYUrgencia() {
        assertEquals("CRITICA", HelpDeskRules.calcularPrioridad("ALTO", "ALTA"));
        assertEquals("ALTA", HelpDeskRules.calcularPrioridad("MEDIO", "ALTA"));
        assertEquals("BAJA", HelpDeskRules.calcularPrioridad("BAJO", "MEDIA"));
        assertEquals("ALTA", HelpDeskRules.calcularPrioridad("ALTO", "MEDIA"));
        assertEquals("MEDIA", HelpDeskRules.calcularPrioridad("ALTO", "BAJA"));
        assertEquals("MEDIA", HelpDeskRules.calcularPrioridad("MEDIO", "MEDIA"));
        assertEquals("BAJA", HelpDeskRules.calcularPrioridad("MEDIO", "BAJA"));
        assertEquals("MEDIA", HelpDeskRules.calcularPrioridad("BAJO", "ALTA"));
        assertEquals("BAJA", HelpDeskRules.calcularPrioridad("BAJO", "BAJA"));
    }

    @Test
    void asignaPlazosSlaPorPrioridad() {
        assertEquals(Duration.ofHours(1), HelpDeskRules.plazoSla("CRITICA"));
        assertEquals(Duration.ofHours(72), HelpDeskRules.plazoSla("BAJA"));
    }

    @Test
    void rechazaSaltosDeEstadoNoPermitidos() {
        assertThrows(BusinessException.class,
                () -> HelpDeskRules.validarTransicion("NUEVO", "CERRADO"));
    }

    @Test
    void bloqueaDatosPersonalesEnMensajesDeEventos() {
        assertThrows(BusinessException.class,
                () -> HelpDeskRules.validarMensajeEvento("Error para DNI 12345678"));
        assertThrows(BusinessException.class,
                () -> HelpDeskRules.validarMensajeEvento("password=secreto"));
    }

    @Test
    void permiteMensajesTecnicosSinDatosSensibles() {
        HelpDeskRules.validarMensajeEvento("Health check falló en el servicio de inscripciones");
    }
}
