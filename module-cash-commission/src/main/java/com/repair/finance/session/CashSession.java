package com.repair.finance.session;

import com.repair.core.enums.Role;
import com.repair.core.enums.TypeMouvement;
import com.repair.core.exception.AccessDeniedException;
import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.finance.dao.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;
import javax.persistence.*;

public class CashSession {
    private final EntityManagerFactory emf;
    private final CaisseDao dao = new CaisseDao();

    public CashSession(EntityManagerFactory emf) { this.emf = emf; }

    /** Appelé par le module auth à la création d'un réparateur (sans effet si la caisse existe). */
    public void initialiserCaisse(Long reparateurId) {
        transaction(em -> {
            if (dao.trouver(em, reparateurId, LockModeType.NONE) == null) {
                em.persist(new Caisse(reparateurId));
            }
            return null;
        });
    }

    public void enregistrerEncaissement(Long reparateurId, BigDecimal montant,
                                        String code, TypeMouvement type) {
        transaction(em -> {
            enregistrerMouvement(em, reparateurId, montant, code, type);
            return null;
        });
    }

    /** Variante pour le module réparations : réutilise SA transaction (tout ou rien). */
    public void enregistrerMouvement(EntityManager em, Long reparateurId, BigDecimal montant,
                                     String code, TypeMouvement type) {
        verifierMontant(montant);
        if (type == null) {
            throw new BusinessException("Type de mouvement obligatoire.");
        }
        Caisse caisse = dao.trouver(em, reparateurId, LockModeType.PESSIMISTIC_WRITE);
        if (caisse == null) {
            throw new ResourceNotFoundException("Aucune caisse pour ce réparateur.");
        }
        if (type == TypeMouvement.SORTIE) {
            if (caisse.getSoldeActuel().compareTo(montant) < 0) {
                throw new BusinessException("Solde insuffisant.");
            }
            caisse.debiter(montant);
        } else {
            caisse.crediter(montant);
        }
        em.persist(new MouvementCaisse(caisse, montant, type, LocalDateTime.now(), code));
    }

    public Caisse getCaisseForUser(Long demandeurId, Role role, Long reparateurId) {
        verifierAcces(demandeurId, role, reparateurId);
        return transaction(em -> {
            Caisse c = dao.trouver(em, reparateurId, LockModeType.NONE);
            if (c == null) {
                throw new ResourceNotFoundException("Aucune caisse pour ce réparateur.");
            }
            return c;
        });
    }

    public List<MouvementCaisse> getMouvements(Long demandeurId, Role role, Long reparateurId) {
        verifierAcces(demandeurId, role, reparateurId);
        return transaction(em -> dao.mouvements(em, reparateurId));
    }

    public List<Vente> getVentes(Long demandeurId, Role role, Long reparateurId) {
        verifierAcces(demandeurId, role, reparateurId);
        return transaction(em -> dao.ventes(em, reparateurId));
    }

    /** Ajoute une vente : crédite la caisse du réparateur et trace un mouvement ENTREE. */
    public Vente ajouterVente(Long acteurId, Role role, Long reparateurId, String libelle, BigDecimal montant) {
        verifierVendeur(acteurId, role, reparateurId);
        verifierVente(libelle, montant);
        return transaction(em -> {
            Vente vente = new Vente(reparateurId, libelle.trim(), montant, LocalDateTime.now());
            em.persist(vente);
            enregistrerMouvement(em, reparateurId, montant, "VENTE #" + vente.getId(), TypeMouvement.ENTREE);
            return vente;
        });
    }

    /** Modifie une vente : la différence de montant est répercutée sur la caisse. */
    public void modifierVente(Long acteurId, Role role, Long venteId, String libelle, BigDecimal montant) {
        verifierVente(libelle, montant);
        transaction(em -> {
            Vente vente = venteDuVendeur(em, acteurId, role, venteId);
            int comparaison = montant.compareTo(vente.getMontant());
            if (comparaison > 0) {
                enregistrerMouvement(em, vente.getReparateurId(), montant.subtract(vente.getMontant()),
                        "VENTE #" + venteId + " (modifiée)", TypeMouvement.ENTREE);
            } else if (comparaison < 0) {
                enregistrerMouvement(em, vente.getReparateurId(), vente.getMontant().subtract(montant),
                        "VENTE #" + venteId + " (modifiée)", TypeMouvement.SORTIE);
            }
            vente.modifier(libelle.trim(), montant);
            return null;
        });
    }

    /** Supprime une vente : retire son montant de la caisse par un mouvement SORTIE. */
    public void supprimerVente(Long acteurId, Role role, Long venteId) {
        transaction(em -> {
            Vente vente = venteDuVendeur(em, acteurId, role, venteId);
            enregistrerMouvement(em, vente.getReparateurId(), vente.getMontant(),
                    "VENTE #" + venteId + " (supprimée)", TypeMouvement.SORTIE);
            em.remove(vente);
            return null;
        });
    }

    public List<LigneCommission> calculerCommissionMensuelle(Role role, YearMonth mois,
                                                             List<ReparateurInfo> reparateurs) {
        if (role != Role.PROPRIETAIRE) {
            throw new AccessDeniedException("Réservé au propriétaire.");
        }
        LocalDateTime debut = mois.atDay(1).atStartOfDay();
        LocalDateTime fin = mois.plusMonths(1).atDay(1).atStartOfDay();
        return transaction(em -> reparateurs.stream().map(r -> {
            BigDecimal total = dao.totalEncaisse(em, r.id(), debut, fin);
            BigDecimal commission = total.multiply(BigDecimal.valueOf(r.tauxCommission()))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            return new LigneCommission(r.nom(), total, r.tauxCommission(), commission);
        }).toList());
    }

    private Vente venteDuVendeur(EntityManager em, Long acteurId, Role role, Long venteId) {
        Vente vente = em.find(Vente.class, venteId, LockModeType.PESSIMISTIC_WRITE);
        if (vente == null) {
            throw new ResourceNotFoundException("Vente introuvable.");
        }
        verifierVendeur(acteurId, role, vente.getReparateurId());
        return vente;
    }

    private void verifierVendeur(Long acteurId, Role role, Long reparateurId) {
        if (role != Role.REPARATEUR || acteurId == null || !acteurId.equals(reparateurId)) {
            throw new AccessDeniedException("Seul le réparateur peut gérer les ventes de sa propre caisse.");
        }
    }

    private void verifierVente(String libelle, BigDecimal montant) {
        if (libelle == null || libelle.isBlank()) {
            throw new BusinessException("Le libellé de la vente est obligatoire.");
        }
        if (libelle.trim().length() > 150) {
            throw new BusinessException("Le libellé ne peut pas dépasser 150 caractères.");
        }
        verifierMontant(montant);
    }

    private void verifierMontant(BigDecimal montant) {
        if (montant == null || montant.signum() <= 0 || montant.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("Montant invalide (positif, 2 décimales maximum).");
        }
    }

    private void verifierAcces(Long demandeurId, Role role, Long reparateurId) {
        if (role != Role.PROPRIETAIRE && (demandeurId == null || !demandeurId.equals(reparateurId))) {
            throw new AccessDeniedException("Vous ne pouvez consulter que votre propre caisse.");
        }
    }

    private <T> T transaction(Function<EntityManager, T> action) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            T resultat = action.apply(em);
            em.getTransaction().commit();
            return resultat;
        } finally {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            em.close();
        }
    }
}
