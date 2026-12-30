package com.repair.loans.session;

/**
 * Représentation minimale d'un réparateur pour l'interface Swing (liste déroulante).
 * Les données proviennent du module auth : {@code id} = identifiant de l'utilisateur,
 * {@code nom} = nom affiché (ex. « Ihab » ou « Prénom Nom »).
 */
public record Collegue(Long id, String nom) {
    @Override
    public String toString() {
        return nom != null ? nom : "Réparateur #" + id;
    }
}
