package com.repair.finance.dao;

import java.math.BigDecimal;
import javax.persistence.*;

@Entity
@Table(name = "caisse")
public class Caisse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifiant simple : évite une dépendance circulaire avec module-auth-shop
    @Column(name = "reparateur_id", nullable = false, unique = true)
    private Long reparateurId;

    @Column(name = "solde_actuel", nullable = false, precision = 12, scale = 2)
    private BigDecimal soldeActuel = BigDecimal.ZERO;

    protected Caisse() { }
    public Caisse(Long reparateurId) { this.reparateurId = reparateurId; }

    public void crediter(BigDecimal montant) { soldeActuel = soldeActuel.add(montant); }
    public void debiter(BigDecimal montant) { soldeActuel = soldeActuel.subtract(montant); }

    public Long getId() { return id; }
    public Long getReparateurId() { return reparateurId; }
    public BigDecimal getSoldeActuel() { return soldeActuel; }
}
