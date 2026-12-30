package com.repair.loans.dao;

import java.time.LocalDateTime;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

/**
 * Requêtes JPQL sur les prêts de monnaie.
 *
 * <p>Aucune logique métier ici : uniquement l'accès aux données via l'{@link EntityManager}
 * fourni par {@code LoanSession} (qui garde la main sur les transactions).</p>
 */
public class PretMonnaieDao {

    public PretMonnaie trouver(EntityManager em, Long id, LockModeType verrou) {
        return em.find(PretMonnaie.class, id, verrou);
    }

    /**
     * Tous les prêts non remboursés créés avant {@code finExclusive}
     * (c'est-à-dire arrivés à échéance aujourd'hui ou lors d'un jour précédent).
     */
    public List<PretMonnaie> pretsNonRembourses(EntityManager em, LocalDateTime finExclusive) {
        return em.createQuery(
                "SELECT p FROM PretMonnaie p "
              + "WHERE p.estRembourse = false AND p.datePret < :fin "
              + "ORDER BY p.datePret ASC, p.id ASC", PretMonnaie.class)
            .setParameter("fin", finExclusive)
            .getResultList();
    }

    /**
     * Prêts non remboursés (échéance aujourd'hui ou antérieure) impliquant le réparateur
     * donné, comme prêteur ou comme emprunteur.
     */
    public List<PretMonnaie> pretsNonRemboursesDeLUtilisateur(
            EntityManager em, Long utilisateurId, LocalDateTime finExclusive) {
        return em.createQuery(
                "SELECT p FROM PretMonnaie p "
              + "WHERE p.estRembourse = false AND p.datePret < :fin "
              + "AND (p.preteurId = :uid OR p.emprunteurId = :uid) "
              + "ORDER BY p.datePret ASC, p.id ASC", PretMonnaie.class)
            .setParameter("fin", finExclusive)
            .setParameter("uid", utilisateurId)
            .getResultList();
    }

    /** Historique complet des prêts d'un réparateur (prêteur ou emprunteur), du plus récent au plus ancien. */
    public List<PretMonnaie> pretsDeLUtilisateur(EntityManager em, Long utilisateurId) {
        return em.createQuery(
                "SELECT p FROM PretMonnaie p "
              + "WHERE p.preteurId = :uid OR p.emprunteurId = :uid "
              + "ORDER BY p.datePret DESC, p.id DESC", PretMonnaie.class)
            .setParameter("uid", utilisateurId)
            .getResultList();
    }

    /** Prêts d'un réparateur créés dans l'intervalle [debut, finExclusive[. */
    public List<PretMonnaie> pretsDuJourDeLUtilisateur(
            EntityManager em, Long utilisateurId, LocalDateTime debut, LocalDateTime finExclusive) {
        return em.createQuery(
                "SELECT p FROM PretMonnaie p "
              + "WHERE (p.preteurId = :uid OR p.emprunteurId = :uid) "
              + "AND p.datePret >= :debut AND p.datePret < :fin "
              + "ORDER BY p.datePret DESC, p.id DESC", PretMonnaie.class)
            .setParameter("uid", utilisateurId)
            .setParameter("debut", debut)
            .setParameter("fin", finExclusive)
            .getResultList();
    }
}
