package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskEvento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HelpDeskEventoRepository extends JpaRepository<HelpDeskEvento, Long> {

    List<HelpDeskEvento> findAllByOrderByFechaDesc();

    long countByProcesadoFalse();

    long countByTipo(String tipo);
}
