package com.repair.core.dto;

import java.math.BigDecimal;

public record CaisseSummaryDTO(
    Long reparateurId,
    String nomReparateur,
    BigDecimal soldeActuel
) {}