package com.repair.core.dto;

public record ReparateurSummaryDTO(
    Long id,
    String nomComplet,
    String login,
    Double tauxCommission
) {}