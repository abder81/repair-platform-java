package com.repair.finance.dao;

import com.repair.core.enums.TypeMouvement;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

public class CaisseDao {

    /** Retourne null si le réparateur n'a pas encore de caisse. */
    public Caisse trouver(EntityManager em, Long reparateurId, LockModeType verrou) {
        List<Caisse> res = em.createQuery(
                "SELECT c FROM Caisse c WHERE c.reparateurId = :id", Caisse.class)
            .setParameter("id", reparateurId)
            .setLockMode(verrou)
            .getResultList();
        return res.isEmpty() ? null : res.get(0);
    }

    public List<MouvementCaisse> mouvements(EntityManager em, Long reparateurId) {
        return em.createQuery(
                "SELECT m FROM MouvementCaisse m WHERE m.caisse.reparateurId = :id "
              + "ORDER BY m.dateMouvement DESC", MouvementCaisse.class)
            .setParameter("id", reparateurId)
            .getResultList();
    }

    public List<Vente> ventes(EntityManager em, Long reparateurId) {
        return em.createQuery(
                "SELECT v FROM Vente v WHERE v.reparateurId = :id ORDER BY v.dateVente DESC", Vente.class)
            .setParameter("id", reparateurId)
            .getResultList();
    }

    /** Avances + soldes encaissés dans [debut, fin[. */
    public BigDecimal totalEncaisse(EntityManager em, Long reparateurId,
                                    LocalDateTime debut, LocalDateTime fin) {
        BigDecimal total = em.createQuery(
                "SELECT SUM(m.montant) FROM MouvementCaisse m "
              + "WHERE m.caisse.reparateurId = :id AND m.typeMouvement IN (:a, :s) "
              + "AND m.dateMouvement >= :debut AND m.dateMouvement < :fin", BigDecimal.class)
            .setParameter("id", reparateurId)
            .setParameter("a", TypeMouvement.AVANCE)
            .setParameter("s", TypeMouvement.SOLDE)
            .setParameter("debut", debut)
            .setParameter("fin", fin)
            .getSingleResult();
        return total == null ? BigDecimal.ZERO : total;
    }
}
