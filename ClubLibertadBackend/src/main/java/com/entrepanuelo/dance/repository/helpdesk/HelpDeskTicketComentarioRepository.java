package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicketComentario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HelpDeskTicketComentarioRepository
        extends JpaRepository<HelpDeskTicketComentario, Long> {

    List<HelpDeskTicketComentario> findByTicketIdAndInternoFalseOrderByFechaAsc(Long ticketId);

    List<HelpDeskTicketComentario> findByTicketIdOrderByFechaAsc(Long ticketId);
}
