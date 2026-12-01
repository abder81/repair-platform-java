package com.repair.core.spi;

import com.repair.core.dto.CaisseSummaryDTO;
import com.repair.core.dto.DashboardFinanceDTO;
import java.math.BigDecimal;
import java.time.YearMonth;

public interface CashContract {
    void enregistrerEncaissement(Long reparateurId, BigDecimal montant, String codeReparation, String type);
    CaisseSummaryDTO getCaisseForUser(Long requesterId, Long targetReparateurId);
    DashboardFinanceDTO getMonthlyDashboard(YearMonth mois);
}