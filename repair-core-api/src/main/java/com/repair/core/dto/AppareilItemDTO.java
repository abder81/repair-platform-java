package com.repair.core.dto;

import java.math.BigDecimal;

public record AppareilItemDTO(
    String typeAppareil,
    String marque,
    String modele,
    String causePanne,
    BigDecimal montant
) {}