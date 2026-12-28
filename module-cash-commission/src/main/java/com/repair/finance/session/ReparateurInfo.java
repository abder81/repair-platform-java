package com.repair.finance.session;

/** Données fournies par le module auth. tauxCommission est en pourcentage (30 = 30 %). */
public record ReparateurInfo(Long id, String nom, double tauxCommission) { }
