package com.repair.core.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReparationDetailDTO(
    Long id,
    String codeReparation,
    String nomClient,
    String telClient,
    BigDecimal montantTotal,
    BigDecimal avance,
    BigDecimal restant,
    String etatGlobal,
    LocalDateTime dateCreation,
    List<AppareilItemDTO> appareils
) {}