package com.repair.core.dto;

import java.math.BigDecimal;
import java.util.List;

public record CreateReparationRequest(
    String nomClient,
    String telClient,
    BigDecimal avance,
    List<AppareilItemDTO> appareils
) {}