package com.entrepanuelo.dance.entity.helpdesk;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_categorias")
@Getter
@Setter
@NoArgsConstructor
public class HelpDeskTicketCategoria {

    @Id
    @Column(name = "codigo", length = 40)
    private String codigo;

    @Column(name = "tipo", nullable = false, length = 20)
    private String tipo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "activa", nullable = false)
    private boolean activa;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
