package com.repair.loans.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repair.loans.dao.PretMonnaie;
import com.repair.loans.session.Collegue;
import com.repair.loans.session.LoanSession;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests des composants Swing du module prêts (bandeau d'alerte et écran LoanPanel)
 * sur une base H2 en mémoire. Les composants sont créés sur l'EDT comme dans l'application.
 */
class LoanPresentationTest {

    private static final Long IHAB = 1L;
    private static final Long SAAD = 2L;
    private static final Long HAMZA = 3L;
    private static final Clock HORLOGE =
            Clock.fixed(Instant.parse("2026-12-30T10:15:00Z"), ZoneOffset.UTC);
    private static final List<Collegue> COLLEGUES = List.of(
            new Collegue(IHAB, "Ihab"),
            new Collegue(SAAD, "Saad"),
            new Collegue(HAMZA, "Hamza"));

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

    // ------------------------------------------------------------------ bandeau d'alerte

    @Test
    void bandeau_masque_quand_aucun_pret_non_rembourse() {
        surEdt(() -> {
            LoanAlertBanner bandeau = new LoanAlertBanner(session, IHAB);
            assertFalse(bandeau.isVisible());
            assertEquals("", bandeau.texteAffiche());
        });
    }

    @Test
    void bandeau_affiche_le_nombre_et_le_total_puis_se_masque_apres_remboursement() {
        PretMonnaie pretIhabPreteASaad = session.creerPret(IHAB, SAAD, new BigDecimal("20"));
        PretMonnaie pretSaadPreteAIhab = session.creerPret(SAAD, IHAB, new BigDecimal("10.5"));

        surEdt(() -> {
            LoanAlertBanner bandeau = new LoanAlertBanner(session, IHAB);
            assertTrue(bandeau.isVisible());
            assertTrue(bandeau.texteAffiche().contains("2 prêt(s)"), bandeau.texteAffiche());
            assertTrue(bandeau.texteAffiche().contains("30,50 DH"), bandeau.texteAffiche());

            session.rembourserPret(IHAB, pretIhabPreteASaad.getId());
            bandeau.refresh();
            assertTrue(bandeau.isVisible());
            assertTrue(bandeau.texteAffiche().contains("1 prêt(s)"), bandeau.texteAffiche());
            assertTrue(bandeau.texteAffiche().contains("10,50 DH"), bandeau.texteAffiche());

            session.rembourserPret(IHAB, pretSaadPreteAIhab.getId());
            bandeau.refresh();
            assertFalse(bandeau.isVisible());
            assertEquals("", bandeau.texteAffiche());
        });
    }

    @Test
    void bandeau_global_surveille_tous_les_reparateurs() {
        session.creerPret(IHAB, SAAD, new BigDecimal("5"));

        surEdt(() -> {
            LoanAlertBanner bandeauGlobal = new LoanAlertBanner(session);
            assertTrue(bandeauGlobal.isVisible());
            assertTrue(bandeauGlobal.texteAffiche().contains("5,00 DH"), bandeauGlobal.texteAffiche());

            assertTrue(new LoanAlertBanner(session, IHAB).isVisible());
            assertTrue(new LoanAlertBanner(session, SAAD).isVisible());
            assertFalse(new LoanAlertBanner(session, HAMZA).isVisible());
        });
    }

    @Test
    void bandeau_signale_une_erreur_de_chargement_sans_planter() {
        LoanSession sessionEnErreur = new LoanSession(emf, HORLOGE) {
            @Override
            public List<PretMonnaie> getUnsettledLoansForToday(Long utilisateurId) {
                throw new IllegalStateException("base indisponible");
            }
        };
        surEdt(() -> {
            LoanAlertBanner bandeau = new LoanAlertBanner(sessionEnErreur, IHAB);
            assertTrue(bandeau.isVisible());
            assertTrue(bandeau.texteAffiche().contains("base indisponible"), bandeau.texteAffiche());
        });
    }

    // ------------------------------------------------------------------ LoanPanel

    @Test
    void panneau_affiche_les_prets_du_jour_avec_les_noms_des_collegues() {
        session.creerPret(IHAB, SAAD, new BigDecimal("20"));

        surEdt(() -> {
            LoanPanel panneau = new LoanPanel(session, IHAB, () -> COLLEGUES);
            assertEquals(1, panneau.nombreDeLignes());
            assertEquals("Ihab", panneau.valeurCellule(0, 2));
            assertEquals("Saad", panneau.valeurCellule(0, 3));
            assertEquals("20,00", panneau.valeurCellule(0, 4));
            assertEquals("Non remboursé", panneau.valeurCellule(0, 5));
            assertTrue(panneau.bandeau().isVisible());
        });
    }

    @Test
    void panneau_bascule_entre_les_prets_du_jour_et_l_historique() {
        Clock hier = Clock.fixed(Instant.parse("2026-12-29T18:00:00Z"), ZoneOffset.UTC);
        new LoanSession(emf, hier).creerPret(IHAB, SAAD, new BigDecimal("7"));
        session.creerPret(IHAB, HAMZA, new BigDecimal("3"));

        surEdt(() -> {
            LoanPanel panneau = new LoanPanel(session, IHAB, () -> COLLEGUES);
            assertEquals(1, panneau.nombreDeLignes());
            assertEquals("Hamza", panneau.valeurCellule(0, 3));

            panneau.choisirFiltre(LoanPanel.FILTRE_TOUS);
            assertEquals(2, panneau.nombreDeLignes());

            panneau.choisirFiltre(LoanPanel.FILTRE_JOUR);
            assertEquals(1, panneau.nombreDeLignes());
        });
    }

    @Test
    void panneau_se_met_a_jour_apres_remboursement() {
        PretMonnaie pret = session.creerPret(IHAB, SAAD, new BigDecimal("20"));

        surEdt(() -> {
            LoanPanel panneau = new LoanPanel(session, IHAB, () -> COLLEGUES);
            assertTrue(panneau.bandeau().isVisible());

            session.rembourserPret(SAAD, pret.getId());
            panneau.rafraichir();

            assertEquals(1, panneau.nombreDeLignes());
            assertEquals("Remboursé", panneau.valeurCellule(0, 5));
            assertFalse(panneau.bandeau().isVisible());
        });
    }

    @Test
    void panneau_supporte_une_liste_de_collegues_vide() {
        surEdt(() -> {
            LoanPanel panneau = new LoanPanel(session, IHAB, () -> List.<Collegue>of());
            assertEquals(0, panneau.nombreDeLignes());
            assertFalse(panneau.bandeau().isVisible());
        });
    }

    @Test
    void panneau_refuse_un_utilisateur_nul() {
        assertThrows(IllegalArgumentException.class,
                () -> new LoanPanel(session, null, () -> COLLEGUES));
    }

    // ------------------------------------------------------------------ utilitaire EDT

    private static void surEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
            return;
        }
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            if (cause instanceof Error err) {
                throw err;
            }
            throw new RuntimeException(cause);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(ex);
        }
    }
}
