package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicketHistorial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HelpDeskTicketHistorialRepository
        extends JpaRepository<HelpDeskTicketHistorial, Long> {

    List<HelpDeskTicketHistorial> findByTicketIdOrderByFechaAsc(Long ticketId);
}
