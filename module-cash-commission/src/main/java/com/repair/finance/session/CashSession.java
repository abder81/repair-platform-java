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
        if (montant == null || montant.signum() <= 0 || montant.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("Montant invalide (positif, 2 décimales maximum).");
        }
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
