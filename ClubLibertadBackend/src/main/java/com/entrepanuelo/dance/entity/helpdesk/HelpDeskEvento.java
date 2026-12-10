package com.entrepanuelo.dance.entity.helpdesk;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "eventos_sistema")
@Getter
@Setter
@NoArgsConstructor
public class HelpDeskEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento")
    private Long id;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "origen", nullable = false, length = 30)
    private String origen;

    @Column(name = "modo", nullable = false, length = 10)
    private String modo;

    @Column(name = "codigo", nullable = false, length = 80)
    private String codigo;

    @Column(name = "mensaje", nullable = false, length = 1000)
    private String mensaje;

    @Column(name = "metrica_valor", precision = 14, scale = 3)
    private BigDecimal metricaValor;

    @Column(name = "umbral_superado", nullable = false)
    private boolean umbralSuperado;

    @Column(name = "fecha", nullable = false, updatable = false)
    private LocalDateTime fecha;

    @Column(name = "procesado", nullable = false)
    private boolean procesado;

    @Column(name = "ticket_id")
    private Long ticketId;
}
