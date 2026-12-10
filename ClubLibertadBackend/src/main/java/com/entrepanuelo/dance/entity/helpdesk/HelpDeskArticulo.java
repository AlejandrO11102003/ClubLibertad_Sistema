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

import java.time.LocalDateTime;

@Entity
@Table(name = "base_conocimiento")
@Getter
@Setter
@NoArgsConstructor
public class HelpDeskArticulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_articulo")
    private Long id;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "sintomas", nullable = false, columnDefinition = "TEXT")
    private String sintomas;

    @Column(name = "causa", nullable = false, columnDefinition = "TEXT")
    private String causa;

    @Column(name = "solucion_paso_a_paso", nullable = false, columnDefinition = "TEXT")
    private String solucionPasoAPaso;

    @Column(name = "categoria", nullable = false, length = 40)
    private String categoria;

    @Column(name = "problema_id")
    private Long problemaId;

    @Column(name = "publicado", nullable = false)
    private boolean publicado;

    @Column(name = "veces_utilizado", nullable = false)
    private int vecesUtilizado;

    @Column(name = "autor_id")
    private Long autorId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
