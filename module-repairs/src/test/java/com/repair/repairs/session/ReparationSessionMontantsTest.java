package com.repair.repairs.session;

import static com.repair.core.enums.EtatReparation.ANNULE;
import static com.repair.core.enums.EtatReparation.EN_COURS;
import static com.repair.core.enums.EtatReparation.TERMINE;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.repair.core.enums.EtatReparation;
import com.repair.core.exception.BusinessException;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Tests purs du calcul des montants : aucun EntityManagerFactory, aucune connexion MySQL.
 * Le constructeur de ReparationSession ne se connecte pas tant qu'aucune methode de persistance n'est appelee.
 */
class ReparationSessionMontantsTest {

	private final ReparationSession session = new ReparationSession(null);

	private static Appareil appareil(String type, String prix, EtatReparation etat) {
		return new Appareil(type, "", "panne", new BigDecimal(prix), etat);
	}

	private static Reparation dossier(String avance, String soldeEncaisse, Appareil... appareils) {
		Reparation reparation = new Reparation();
		reparation.setAvance(new BigDecimal(avance));
		reparation.setSoldeEncaisse(new BigDecimal(soldeEncaisse));
		for (Appareil appareil : appareils) {
			reparation.addAppareil(appareil);
		}
		return reparation;
	}

	private static void assertMontant(String attendu, BigDecimal reel) {
		assertEquals(0, new BigDecimal(attendu).compareTo(reel),
				() -> "attendu " + attendu + " mais obtenu " + reel);
	}

	@Test
	void soldeEncaisse_par_defaut_est_zero() {
		assertMontant("0", new Reparation().getSoldeEncaisse());
	}

	@Test
	void total_est_la_somme_des_prix_et_restant_est_total_moins_avance() {
		Reparation r = dossier("200.00", "0",
				appareil("PC", "800.00", EN_COURS),
				appareil("Phone", "300.00", EN_COURS));

		session.recalculerMontants(r);

		assertMontant("1100.00", r.getMontantTotal());
		assertMontant("200.00", r.getAvance());
		assertMontant("0", r.getSoldeEncaisse());
		assertMontant("900.00", r.getRestant());
	}

	@Test
	void appareil_annule_ne_entre_pas_dans_le_total() {
		Reparation r = dossier("200.00", "0",
				appareil("PC", "800.00", EN_COURS),
				appareil("Phone", "300.00", ANNULE));

		session.recalculerMontants(r);

		assertMontant("800.00", r.getMontantTotal());
		assertMontant("200.00", r.getAvance());
		assertMontant("600.00", r.getRestant());
	}

	@Test
	void tous_les_appareils_annules_donnent_total_zero() {
		Reparation r = dossier("0.00", "0",
				appareil("PC", "800.00", ANNULE),
				appareil("Phone", "300.00", ANNULE));

		session.recalculerMontants(r);

		assertMontant("0", r.getMontantTotal());
		assertMontant("0", r.getRestant());
	}

	@Test
	void solde_encaisse_est_deduit_du_restant_sans_modifier_avance() {
		Reparation r = dossier("200.00", "900.00",
				appareil("PC", "800.00", EN_COURS),
				appareil("Phone", "300.00", EN_COURS));

		session.recalculerMontants(r);

		assertMontant("1100.00", r.getMontantTotal());
		assertMontant("200.00", r.getAvance());
		assertMontant("900.00", r.getSoldeEncaisse());
		assertMontant("0", r.getRestant());
	}

	@Test
	void solde_encaisse_partiel_reduit_le_restant() {
		Reparation r = dossier("200.00", "400.00",
				appareil("PC", "800.00", EN_COURS),
				appareil("Phone", "300.00", EN_COURS));

		session.recalculerMontants(r);

		assertMontant("1100.00", r.getMontantTotal());
		assertMontant("500.00", r.getRestant());
	}

	@Test
	void restant_jamais_negatif_quand_deja_paye_depasse_le_total() {
		// 200 avance + 900 solde = 1100 deja paye, mais un appareil de 300 est annule -> total 800
		Reparation r = dossier("200.00", "900.00",
				appareil("PC", "800.00", EN_COURS),
				appareil("Phone", "300.00", ANNULE));

		assertDoesNotThrow(() -> session.recalculerMontants(r));

		assertMontant("800.00", r.getMontantTotal());
		assertMontant("200.00", r.getAvance());
		assertMontant("900.00", r.getSoldeEncaisse());
		assertMontant("0", r.getRestant());
	}

	@Test
	void restant_jamais_negatif_quand_tous_les_appareils_sont_annules_avec_avance() {
		Reparation r = dossier("200.00", "0",
				appareil("PC", "800.00", ANNULE),
				appareil("Phone", "300.00", ANNULE));

		assertDoesNotThrow(() -> session.recalculerMontants(r));

		assertMontant("0", r.getMontantTotal());
		assertMontant("200.00", r.getAvance());
		assertMontant("0", r.getRestant());
	}

	@Test
	void avance_superieure_au_total_refusee_a_la_creation() {
		Reparation r = dossier("200.00", "0",
				appareil("PC", "100.00", EN_COURS));

		session.recalculerMontants(r);

		assertMontant("0", r.getRestant());
		BusinessException ex = assertThrows(BusinessException.class, () -> session.verifierAvanceCreation(r));
		assertEquals("L'avance ne peut pas dépasser le montant total.", ex.getMessage());
	}

	@Test
	void avance_egale_au_total_acceptee_a_la_creation() {
		Reparation r = dossier("100.00", "0",
				appareil("PC", "100.00", EN_COURS));

		session.recalculerMontants(r);

		assertDoesNotThrow(() -> session.verifierAvanceCreation(r));
		assertMontant("0", r.getRestant());
	}

	@Test
	void avance_negative_refusee() {
		Reparation r = dossier("-1.00", "0",
				appareil("PC", "100.00", EN_COURS));

		BusinessException ex = assertThrows(BusinessException.class, () -> session.recalculerMontants(r));
		assertEquals("L'avance ne peut pas être négative.", ex.getMessage());
	}

	@Test
	void solde_encaisse_negatif_refuse() {
		Reparation r = dossier("0.00", "-1.00",
				appareil("PC", "100.00", EN_COURS));

		BusinessException ex = assertThrows(BusinessException.class, () -> session.recalculerMontants(r));
		assertEquals("Le solde encaissé ne peut pas être négatif.", ex.getMessage());
	}

	@Test
	void prix_zero_et_appareil_termine_sont_pris_en_compte() {
		Reparation r = dossier("0.00", "0",
				appareil("PC", "0.00", TERMINE),
				appareil("Phone", "50.00", TERMINE));

		session.recalculerMontants(r);

		assertMontant("50.00", r.getMontantTotal());
		assertMontant("50.00", r.getRestant());
	}
}
