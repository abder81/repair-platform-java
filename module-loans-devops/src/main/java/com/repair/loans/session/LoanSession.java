package com.repair.loans.session;

import com.repair.core.exception.AccessDeniedException;
import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.loans.dao.PretMonnaie;
import com.repair.loans.dao.PretMonnaieDao;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.LockModeType;

/**
 * Logique métier des prêts de monnaie entre réparateurs (module {@code module-loans-devops}).
 *
 * <p>Règles :</p>
 * <ul>
 *   <li>un prêt lie deux réparateurs différents ({@code preteurId != emprunteurId}) ;</li>
 *   <li>le montant est strictement positif ({@link BigDecimal}, 2 décimales maximum) ;</li>
 *   <li>tout prêt non remboursé à la fin de la journée déclenche l'alerte rouge
 *       ({@link #getUnsettledLoansForToday()}) ;</li>
 *   <li>un prêt est remboursé par le prêteur ou l'emprunteur ; il ne peut pas l'être deux fois.</li>
 * </ul>
 *
 * <p>Aucun code Swing ici : les transactions JPA sont ouvertes et fermées dans cette classe.</p>
 */
public class LoanSession {

    /** Montant maximal compatible avec la colonne NUMERIC(12, 2). */
    private static final BigDecimal MONTANT_MAX = new BigDecimal("9999999999.99");

    private final EntityManagerFactory emf;
    private final Clock clock;
    private final PretMonnaieDao dao = new PretMonnaieDao();

    public LoanSession(EntityManagerFactory emf) {
        this(emf, Clock.systemDefaultZone());
    }

    /**
     * Variante utilisée par les tests pour maîtriser la date/heure courante.
     */
    public LoanSession(EntityManagerFactory emf, Clock clock) {
        if (emf == null) {
            throw new IllegalArgumentException("EntityManagerFactory obligatoire.");
        }
        this.emf = emf;
        this.clock = clock != null ? clock : Clock.systemDefaultZone();
    }

    /**
     * Enregistre un nouveau prêt de monnaie (non remboursé) avec la date/heure courante.
     *
     * @throws BusinessException si les identifiants sont nuls, identiques, ou si le montant
     *                           est nul, négatif, supérieur au maximum ou avec plus de 2 décimales
     */
    public PretMonnaie creerPret(Long preteurId, Long emprunteurId, BigDecimal montant) {
        verifierCreation(preteurId, emprunteurId, montant);
        BigDecimal montantNormalise = montant.setScale(2);
        return transaction(em -> {
            PretMonnaie pret = new PretMonnaie(preteurId, emprunteurId, montantNormalise,
                    LocalDateTime.now(clock));
            em.persist(pret);
            return pret;
        });
    }

    /**
     * Marque un prêt comme remboursé (la date de remboursement est l'heure courante).
     *
     * @param acteurId réparateur connecté : doit être le prêteur ou l'emprunteur du prêt
     * @param pretId   identifiant du prêt à solder
     * @return le prêt mis à jour
     * @throws BusinessException        si l'acteur ou le prêt est manquant, ou si le prêt est déjà remboursé
     * @throws AccessDeniedException    si l'acteur n'est ni le prêteur ni l'emprunteur
     * @throws ResourceNotFoundException si le prêt n'existe pas
     */
    public PretMonnaie rembourserPret(Long acteurId, Long pretId) {
        if (acteurId == null) {
            throw new BusinessException("Le réparateur connecté est obligatoire.");
        }
        if (pretId == null) {
            throw new BusinessException("L'identifiant du prêt est obligatoire.");
        }
        return transaction(em -> {
            PretMonnaie pret = dao.trouver(em, pretId, LockModeType.PESSIMISTIC_WRITE);
            if (pret == null) {
                throw new ResourceNotFoundException("Prêt introuvable : #" + pretId);
            }
            if (!pret.implique(acteurId)) {
                throw new AccessDeniedException(
                        "Seuls le prêteur ou l'emprunteur peuvent rembourser ce prêt.");
            }
            if (pret.isEstRembourse()) {
                throw new BusinessException("Ce prêt est déjà remboursé.");
            }
            pret.marquerRembourse(LocalDateTime.now(clock));
            return pret;
        });
    }

    /**
     * Prêts non remboursés à la fin de la journée, tous réparateurs confondus
     * (prêts créés aujourd'hui ou lors d'un jour précédent et toujours non soldés),
     * du plus ancien au plus récent.
     *
     * <p>Liste vide = aucun prêt en attente, l'alerte rouge ne doit pas s'afficher.</p>
     */
    public List<PretMonnaie> getUnsettledLoansForToday() {
        LocalDateTime finExclusive = debutDemain();
        return transaction(em -> dao.pretsNonRembourses(em, finExclusive));
    }

    /**
     * Prêts non remboursés à la fin de la journée impliquant le réparateur donné
     * (comme prêteur ou comme emprunteur). C'est la vue utilisée par le bandeau
     * d'alerte du tableau de bord d'un réparateur.
     */
    public List<PretMonnaie> getUnsettledLoansForToday(Long utilisateurId) {
        if (utilisateurId == null) {
            return getUnsettledLoansForToday();
        }
        LocalDateTime finExclusive = debutDemain();
        return transaction(em -> dao.pretsNonRemboursesDeLUtilisateur(em, utilisateurId, finExclusive));
    }

    /** Historique complet des prêts d'un réparateur (prêteur ou emprunteur), du plus récent au plus ancien. */
    public List<PretMonnaie> getPretsDeLUtilisateur(Long utilisateurId) {
        if (utilisateurId == null) {
            throw new BusinessException("L'identifiant du réparateur est obligatoire.");
        }
        return transaction(em -> dao.pretsDeLUtilisateur(em, utilisateurId));
    }

    /** Prêts d'un réparateur créés aujourd'hui (prêteur ou emprunteur), du plus récent au plus ancien. */
    public List<PretMonnaie> getPretsDuJourDeLUtilisateur(Long utilisateurId) {
        if (utilisateurId == null) {
            throw new BusinessException("L'identifiant du réparateur est obligatoire.");
        }
        LocalDateTime debut = LocalDate.now(clock).atStartOfDay();
        LocalDateTime finExclusive = debut.plusDays(1);
        return transaction(em -> dao.pretsDuJourDeLUtilisateur(em, utilisateurId, debut, finExclusive));
    }

    // ------------------------------------------------------------------ validation

    private void verifierCreation(Long preteurId, Long emprunteurId, BigDecimal montant) {
        if (preteurId == null || emprunteurId == null) {
            throw new BusinessException("Le prêteur et l'emprunteur sont obligatoires.");
        }
        if (preteurId.equals(emprunteurId)) {
            throw new BusinessException(
                    "Le prêteur et l'emprunteur doivent être deux réparateurs différents.");
        }
        if (montant == null || montant.signum() <= 0) {
            throw new BusinessException("Le montant du prêt doit être strictement positif.");
        }
        if (montant.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("Le montant ne peut pas avoir plus de 2 décimales.");
        }
        if (montant.compareTo(MONTANT_MAX) > 0) {
            throw new BusinessException("Le montant du prêt est trop élevé (maximum " + MONTANT_MAX + " DH).");
        }
    }

    private LocalDateTime debutDemain() {
        return LocalDate.now(clock).plusDays(1).atStartOfDay();
    }

    // ------------------------------------------------------------------ transaction

    private <T> T transaction(Function<EntityManager, T> action) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            T resultat = action.apply(em);
            em.getTransaction().commit();
            return resultat;
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }
}
