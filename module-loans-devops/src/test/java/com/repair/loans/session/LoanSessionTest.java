package com.repair.loans.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repair.core.exception.AccessDeniedException;
import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.loans.dao.PretMonnaie;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests d'intégration JPA de {@link LoanSession} sur une base H2 en mémoire.
 * Couvre les règles métier : prêteur différent de l'emprunteur, montant positif,
 * remboursement unique, alerte fin de journée et filtrage par réparateur.
 */
class LoanSessionTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-30T10:15:00Z");
    private static final Clock HORLOGE = Clock.fixed(MAINTENANT, ZoneOffset.UTC);
    private static final LocalDateTime DATE_ATTENDUE = LocalDateTime.of(2026, 12, 30, 10, 15);

    private static final Long IHAB = 1L;
    private static final Long SAAD = 2L;
    private static final Long HAMZA = 3L;

    private static EntityManagerFactory emf;
    private LoanSession session;

    @BeforeAll
    static void ouvrirUniteDePersistance() {
        emf = Persistence.createEntityManagerFactory("LoansTestPU");
    }

    @AfterAll
    static void fermerUniteDePersistance() {
        if (emf != null) {
            emf.close();
        }
    }

    @BeforeEach
    void viderLaBase() {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createQuery("DELETE FROM PretMonnaie").executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
        session = new LoanSession(emf, HORLOGE);
    }

    // ------------------------------------------------------------------ création d'un prêt

    @Test
    void creerPret_enregistre_un_pret_non_rembourse() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("20"));

        assertNotNull(pret.getId(), "Le prêt doit être persisté avec un identifiant.");
        assertEquals(IHAB, pret.getPreteurId());
        assertEquals(SAAD, pret.getEmprunteurId());
        assertEquals(new BigDecimal("20.00"), pret.getMontant());
        assertEquals(DATE_ATTENDUE, pret.getDatePret());
        assertFalse(pret.isEstRembourse());
        assertNull(pret.getDateRemboursement());

        List<PretMonnaie> nonRembourses = session.getUnsettledLoansForToday();
        assertEquals(1, nonRembourses.size());
        assertEquals(pret.getId(), nonRembourses.get(0).getId());
    }

    @ParameterizedTest(name = "montant {0} -> 12,50")
    @ValueSource(strings = {"12.5", "12.50", "12.500"})
    void creerPret_normalise_le_montant_a_deux_decimales(String montant) {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal(montant));
        assertEquals(new BigDecimal("12.50"), pret.getMontant());
    }

    @Test
    void creerPret_refuse_un_preteur_identique_a_l_emprunteur() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> session.creerPret(IHAB, IHAB, new BigDecimal("10")));
        assertTrue(ex.getMessage().contains("différents"));
        assertTrue(session.getUnsettledLoansForToday().isEmpty());
    }

    @Test
    void creerPret_refuse_un_montant_nul() {
        assertThrows(BusinessException.class, () -> session.creerPret(IHAB, SAAD, null));
        assertTrue(session.getUnsettledLoansForToday().isEmpty());
    }

    @ParameterizedTest(name = "montant refusé : {0}")
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01", "10.123", "9999999999.991", "10000000000"})
    void creerPret_refuse_un_montant_invalide(String montant) {
        assertThrows(BusinessException.class,
                () -> session.creerPret(IHAB, SAAD, new BigDecimal(montant)));
        assertTrue(session.getUnsettledLoansForToday().isEmpty());
    }

    @Test
    void creerPret_refuse_un_identifiant_nul() {
        assertThrows(BusinessException.class, () -> session.creerPret(null, SAAD, BigDecimal.TEN));
        assertThrows(BusinessException.class, () -> session.creerPret(IHAB, null, BigDecimal.TEN));
        assertTrue(session.getUnsettledLoansForToday().isEmpty());
    }

    // ------------------------------------------------------------------ remboursement

    @Test
    void rembourserPret_par_l_emprunteur_solde_le_pret() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("15"));

        PretMonnaie rembourse = session.rembourserPret(SAAD, pret.getId());

        assertTrue(rembourse.isEstRembourse());
        assertEquals(DATE_ATTENDUE, rembourse.getDateRemboursement());
        assertTrue(session.getUnsettledLoansForToday().isEmpty());

        // Vérification en base : le prêt reste présent dans l'historique, marqué remboursé.
        List<PretMonnaie> historique = session.getPretsDeLUtilisateur(IHAB);
        assertEquals(1, historique.size());
        assertTrue(historique.get(0).isEstRembourse());
        assertEquals(DATE_ATTENDUE, historique.get(0).getDateRemboursement());
    }

    @Test
    void rembourserPret_par_le_preteur_est_autorise() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("15"));

        PretMonnaie rembourse = session.rembourserPret(IHAB, pret.getId());

        assertTrue(rembourse.isEstRembourse());
    }

    @Test
    void rembourserPret_refuse_un_reparateur_etranger_au_pret() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("15"));

        assertThrows(AccessDeniedException.class, () -> session.rembourserPret(HAMZA, pret.getId()));
        assertEquals(1, session.getUnsettledLoansForToday().size());
    }

    @Test
    void rembourserPret_refuse_un_double_remboursement() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("15"));
        session.rembourserPret(SAAD, pret.getId());

        assertThrows(BusinessException.class, () -> session.rembourserPret(IHAB, pret.getId()));
    }

    @Test
    void rembourserPret_refuse_un_pret_introuvable() {
        assertThrows(ResourceNotFoundException.class, () -> session.rembourserPret(IHAB, 9999L));
    }

    @Test
    void rembourserPret_refuse_des_identifiants_nuls() {
        assertThrows(BusinessException.class, () -> session.rembourserPret(null, 1L));
        assertThrows(BusinessException.class, () -> session.rembourserPret(IHAB, null));
    }

    // ------------------------------------------------------------------ alerte fin de journée

    @Test
    void getUnsettledLoansForToday_retourne_les_prets_non_soldes_tries_par_date() {
        PretMonnaie premier = session.creerPret(IHAB, SAAD, new BigDecimal("5"));
        PretMonnaie deuxieme = session.creerPret(SAAD, HAMZA, new BigDecimal("10"));

        List<PretMonnaie> nonRembourses = session.getUnsettledLoansForToday();

        assertEquals(2, nonRembourses.size());
        assertEquals(premier.getId(), nonRembourses.get(0).getId());
        assertEquals(deuxieme.getId(), nonRembourses.get(1).getId());
    }

    @Test
    void getUnsettledLoansForToday_par_utilisateur_filtre_sur_preteur_ou_emprunteur() {
        PretMonnaie ihabPreteASaad = session.creerPret(IHAB, SAAD, new BigDecimal("5"));
        PretMonnaie saadPreteAHamza = session.creerPret(SAAD, HAMZA, new BigDecimal("10"));

        assertEquals(List.of(ihabPreteASaad.getId()), ids(session.getUnsettledLoansForToday(IHAB)));
        assertEquals(List.of(ihabPreteASaad.getId(), saadPreteAHamza.getId()),
                ids(session.getUnsettledLoansForToday(SAAD)));
        assertEquals(List.of(saadPreteAHamza.getId()), ids(session.getUnsettledLoansForToday(HAMZA)));
    }

    @Test
    void getUnsettledLoansForToday_inclut_les_prets_des_jours_precedents_non_soldes() {
        Clock hier = Clock.fixed(Instant.parse("2026-12-29T18:00:00Z"), ZoneOffset.UTC);
        PretMonnaie pretDHier = new LoanSession(emf, hier).creerPret(IHAB, SAAD, new BigDecimal("7"));

        PretMonnaie pretDAujourdhui = session.creerPret(SAAD, HAMZA, new BigDecimal("3"));

        List<PretMonnaie> nonRembourses = session.getUnsettledLoansForToday();
        assertEquals(List.of(pretDHier.getId(), pretDAujourdhui.getId()), ids(nonRembourses));

        // Le prêt de la veille reste visible pour ses deux parties tant qu'il n'est pas soldé.
        assertEquals(List.of(pretDHier.getId()), ids(session.getUnsettledLoansForToday(IHAB)));
        assertEquals(List.of(pretDHier.getId(), pretDAujourdhui.getId()), ids(session.getUnsettledLoansForToday(SAAD)));
    }

    @Test
    void getUnsettledLoansForToday_est_vide_quand_tous_les_prets_sont_soldes() {
        PretMonnaie p1 = session.creerPret(IHAB, SAAD, new BigDecimal("5"));
        PretMonnaie p2 = session.creerPret(SAAD, HAMZA, new BigDecimal("10"));
        session.rembourserPret(SAAD, p1.getId());
        session.rembourserPret(HAMZA, p2.getId());

        assertTrue(session.getUnsettledLoansForToday().isEmpty());
        assertTrue(session.getUnsettledLoansForToday(IHAB).isEmpty());
        assertTrue(session.getUnsettledLoansForToday(SAAD).isEmpty());
    }

    @Test
    void getUnsettledLoansForToday_sans_utilisateur_retourne_tous_les_prets() {
        session.creerPret(IHAB, SAAD, new BigDecimal("5"));
        session.creerPret(SAAD, HAMZA, new BigDecimal("10"));
        assertEquals(2, session.getUnsettledLoansForToday(null).size());
    }

    // ------------------------------------------------------------------ listes / historique

    @Test
    void getPretsDuJour_ne_retourne_que_les_prets_du_jour_courant() {
        Clock hier = Clock.fixed(Instant.parse("2026-12-29T18:00:00Z"), ZoneOffset.UTC);
        PretMonnaie pretDHier = new LoanSession(emf, hier).creerPret(IHAB, SAAD, new BigDecimal("7"));
        PretMonnaie pretDAujourdhui = session.creerPret(IHAB, HAMZA, new BigDecimal("3"));

        assertEquals(List.of(pretDAujourdhui.getId()), ids(session.getPretsDuJourDeLUtilisateur(IHAB)));
        assertEquals(List.of(pretDAujourdhui.getId(), pretDHier.getId()),
                ids(session.getPretsDeLUtilisateur(IHAB)));
    }

    @Test
    void getPretsDeLUtilisateur_retourne_les_prets_ou_l_utilisateur_est_preteur_ou_emprunteur() {
        PretMonnaie p1 = session.creerPret(IHAB, SAAD, new BigDecimal("5"));
        session.creerPret(IHAB, HAMZA, new BigDecimal("8"));
        session.creerPret(SAAD, HAMZA, new BigDecimal("12"));

        List<PretMonnaie> pretsDeSaad = session.getPretsDeLUtilisateur(SAAD);

        assertEquals(2, pretsDeSaad.size());
        assertTrue(ids(pretsDeSaad).contains(p1.getId()));
        assertTrue(pretsDeSaad.stream().allMatch(p -> p.implique(SAAD)));
    }

    @Test
    void getPretsDeLUtilisateur_refuse_un_identifiant_nul() {
        assertThrows(BusinessException.class, () -> session.getPretsDeLUtilisateur(null));
        assertThrows(BusinessException.class, () -> session.getPretsDuJourDeLUtilisateur(null));
    }

    private static List<Long> ids(List<PretMonnaie> prets) {
        return prets.stream().map(PretMonnaie::getId).toList();
    }
}
