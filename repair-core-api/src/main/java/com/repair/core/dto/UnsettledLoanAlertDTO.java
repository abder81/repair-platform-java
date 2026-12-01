package com.repair.core.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UnsettledLoanAlertDTO(
    Long pretId,
    String nomPreteur,
    String nomEmprunteur,
    BigDecimal montant,
    LocalDateTime datePret
) {}