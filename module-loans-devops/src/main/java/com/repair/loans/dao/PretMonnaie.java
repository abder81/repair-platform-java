package com.repair.loans.dao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.PrePersist;
import javax.persistence.Table;

/**
 * Prêt de petite monnaie entre deux réparateurs.
 *
 * <p>Les références vers les réparateurs sont stockées sous forme d'identifiants
 * ({@code preteurId}, {@code emprunteurId}) afin d'éviter une dépendance circulaire
 * avec {@code module-auth-shop} (même choix que les modules réparations et caisse).</p>
 *
 * <p>Règle métier : un prêt est créé non remboursé ({@code estRembourse = false}) ;
 * il est soldé via {@link #marquerRembourse(LocalDateTime)}. Tant qu'il n'est pas
 * remboursé, il déclenche l'alerte rouge de fin de journée.</p>
 */
@Entity
@Table(name = "pret_monnaie")
public class PretMonnaie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "preteur_id", nullable = false)
    private Long preteurId;

    @Column(name = "emprunteur_id", nullable = false)
    private Long emprunteurId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_pret", nullable = false)
    private LocalDateTime datePret;

    @Column(name = "est_rembourse", nullable = false)
    private boolean estRembourse;

    @Column(name = "date_remboursement")
    private LocalDateTime dateRemboursement;

    protected PretMonnaie() {
    }

    public PretMonnaie(Long preteurId, Long emprunteurId, BigDecimal montant, LocalDateTime datePret) {
        this.preteurId = preteurId;
        this.emprunteurId = emprunteurId;
        this.montant = montant;
        this.datePret = datePret;
        this.estRembourse = false;
    }

    @PrePersist
    protected void onCreate() {
        if (datePret == null) {
            datePret = LocalDateTime.now();
        }
    }

    /** Solde le prêt : il n'apparaît plus dans les prêts non remboursés. */
    public void marquerRembourse(LocalDateTime dateRemboursement) {
        this.estRembourse = true;
        this.dateRemboursement = dateRemboursement;
    }

    /** Indique si ce prêt concerne le réparateur donné (comme prêteur ou emprunteur). */
    public boolean implique(Long utilisateurId) {
        return utilisateurId != null
                && (utilisateurId.equals(preteurId) || utilisateurId.equals(emprunteurId));
    }

    public Long getId() {
        return id;
    }

    public Long getPreteurId() {
        return preteurId;
    }

    public Long getEmprunteurId() {
        return emprunteurId;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public LocalDateTime getDatePret() {
        return datePret;
    }

    public boolean isEstRembourse() {
        return estRembourse;
    }

    public LocalDateTime getDateRemboursement() {
        return dateRemboursement;
    }
}
