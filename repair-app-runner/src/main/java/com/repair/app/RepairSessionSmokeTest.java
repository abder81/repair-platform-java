package com.repair.app;

import com.repair.core.enums.EtatReparation;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.repairs.session.ReparationSession;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;

public class RepairSessionSmokeTest {

	public static void main(String[] args) {
		EntityManagerFactory emf = Persistence.createEntityManagerFactory("RepairPU");
		try {
			ReparationSession session = new ReparationSession(emf);

			Appareil a1 = new Appareil(
					"PC", "Dell", "Écran cassé", new BigDecimal("800.00"), EtatReparation.EN_COURS);
			Appareil a2 = new Appareil(
					"Phone", "Samsung", "Batterie", new BigDecimal("300.00"), EtatReparation.BLOQUE);

			Reparation created = session.creerReparation(
					"Client Test",
					"0600000000",
					new BigDecimal("200.00"),
					1L,
					List.of(a1, a2)
					);
			System.out.println("Créé : " + created.getCodeReparation()
			+ " | total=" + created.getMontantTotal()
			+ " | avance=" + created.getAvance()
			+ " | restant=" + created.getRestant()
			+ " | etat=" + created.getEtatGlobal());

			Optional<Reparation> found = session.findByCode(created.getCodeReparation());
			System.out.println("findByCode présent : " + found.isPresent()
			+ " | nb appareils=" + found.map(r -> r.getAppareils().size()).orElse(0));

			Appareil premier = created.getAppareils().get(0);
			Reparation maj = session.mettreAJourEtatAppareil(
					created.getId(), premier.getId(), EtatReparation.TERMINE);
			System.out.println("Après MAJ 1er appareil : etat=" + maj.getEtatGlobal());

			Reparation encaisse = session.encaisserSolde(created.getId());
			System.out.println("Après encaissement : avance=" + encaisse.getAvance()
			+ " | restant=" + encaisse.getRestant());
		} finally {
			emf.close();
		}
	}
}
