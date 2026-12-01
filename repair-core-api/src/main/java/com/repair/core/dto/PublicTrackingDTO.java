package com.repair.core.dto;

import java.math.BigDecimal;
import java.util.List;

public record PublicTrackingDTO(
    String codeReparation,
    String etatGlobal,
    BigDecimal montantTotal,
    BigDecimal avance,
    BigDecimal restant,
    List<AppareilItemDTO> appareils
) {}