package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicketCategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HelpDeskTicketCategoriaRepository
        extends JpaRepository<HelpDeskTicketCategoria, String> {

    List<HelpDeskTicketCategoria> findAllByOrderByTipoAscNombreAsc();

    List<HelpDeskTicketCategoria> findByActivaTrueOrderByTipoAscNombreAsc();

    Optional<HelpDeskTicketCategoria> findByCodigoAndTipo(String codigo, String tipo);
}
