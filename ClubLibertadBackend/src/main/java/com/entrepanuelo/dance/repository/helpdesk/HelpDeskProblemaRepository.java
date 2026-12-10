package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskProblema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface HelpDeskProblemaRepository extends JpaRepository<HelpDeskProblema, Long> {

    List<HelpDeskProblema> findAllByOrderByFechaAperturaDesc();

    Optional<HelpDeskProblema> findFirstByOrderByCodigoDesc();

    boolean existsByCodigo(String codigo);

    long countByEstadoIn(Collection<String> estados);
}
