package com.repair.core.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record DashboardFinanceDTO(
    YearMonth mois,
    BigDecimal totalEncaisseGlobal,
    BigDecimal totalCommissionsProprietaire,
    List<CaisseSummaryDTO> caissesParReparateur
) {}