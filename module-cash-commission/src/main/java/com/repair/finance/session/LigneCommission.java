package com.repair.finance.session;

import java.math.BigDecimal;

public record LigneCommission(String nom, BigDecimal encaisse, double taux, BigDecimal commission) { }
