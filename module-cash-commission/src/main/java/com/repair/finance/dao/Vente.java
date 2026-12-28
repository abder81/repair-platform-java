package com.repair.finance.dao;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.*;

@Entity
@Table(name = "vente")
public class Vente {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reparateur_id", nullable = false)
    private Long reparateurId;

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_vente", nullable = false)
    private LocalDateTime dateVente;

    protected Vente() { }
    public Vente(Long reparateurId, String libelle, BigDecimal montant, LocalDateTime dateVente) {
        this.reparateurId = reparateurId;
        this.libelle = libelle;
        this.montant = montant;
        this.dateVente = dateVente;
    }

    public void modifier(String libelle, BigDecimal montant) {
        this.libelle = libelle;
        this.montant = montant;
    }

    public Long getId() { return id; }
    public Long getReparateurId() { return reparateurId; }
    public String getLibelle() { return libelle; }
    public BigDecimal getMontant() { return montant; }
    public LocalDateTime getDateVente() { return dateVente; }
}
