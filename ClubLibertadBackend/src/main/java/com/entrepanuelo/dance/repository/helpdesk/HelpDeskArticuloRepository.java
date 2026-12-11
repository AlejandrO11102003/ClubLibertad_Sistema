package com.entrepanuelo.dance.repository.helpdesk;

import com.entrepanuelo.dance.entity.helpdesk.HelpDeskArticulo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HelpDeskArticuloRepository extends
        JpaRepository<HelpDeskArticulo, Long>, JpaSpecificationExecutor<HelpDeskArticulo> {

    long countByPublicadoTrue();
}
