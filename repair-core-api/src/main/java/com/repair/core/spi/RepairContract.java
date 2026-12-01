package com.repair.core.spi;

import com.repair.core.dto.CreateReparationRequest;
import com.repair.core.dto.PublicTrackingDTO;
import com.repair.core.dto.ReparationDetailDTO;
import java.util.Optional;

public interface RepairContract {
    ReparationDetailDTO createReparation(CreateReparationRequest request, Long reparateurId);
    ReparationDetailDTO updateAppareilStatus(Long appareilId, String newStatus, Long reparateurId);
    Optional<PublicTrackingDTO> findByCodeReparation(String codeReparation);
}