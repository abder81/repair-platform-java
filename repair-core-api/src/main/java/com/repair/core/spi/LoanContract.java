package com.repair.core.spi;

import com.repair.core.dto.UnsettledLoanAlertDTO;
import java.math.BigDecimal;
import java.util.List;

public interface LoanContract {
    void creerPret(Long preteurId, Long emprunteurId, BigDecimal montant);
    void rembourserPret(Long pretId, Long demandeurId);
    List<UnsettledLoanAlertDTO> getUnsettledLoansForToday();
}