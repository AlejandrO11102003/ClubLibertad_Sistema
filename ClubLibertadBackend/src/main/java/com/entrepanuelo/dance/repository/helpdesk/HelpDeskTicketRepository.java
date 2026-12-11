package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskTicket;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.Optional;

public interface HelpDeskTicketRepository extends
        JpaRepository<HelpDeskTicket, Long>, JpaSpecificationExecutor<HelpDeskTicket> {

    Page<HelpDeskTicket> findBySolicitanteIdOrderByFechaCreacionDesc(
            Long solicitanteId, Pageable pageable);

    Optional<HelpDeskTicket> findByCodigo(String codigo);

    Optional<HelpDeskTicket> findByJiraIssueKey(String jiraIssueKey);

    boolean existsByCodigo(String codigo);

    long countByEstadoIn(Collection<String> estados);

    long countByPrioridadInAndFechaCierreIsNull(Collection<String> prioridades);

    long countByFechaCierreIsNullAndFechaLimiteSlaBefore(java.time.LocalDateTime ahora);
}
