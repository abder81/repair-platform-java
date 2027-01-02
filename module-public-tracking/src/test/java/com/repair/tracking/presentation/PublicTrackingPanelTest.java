package com.repair.tracking.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repair.core.enums.EtatReparation;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.tracking.session.TrackingSession;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class PublicTrackingPanelTest {

	@Test
	void rechercheParBouton_afficheEtatAvanceResteEtAppareilsNonModifiables() throws Exception {
		TrackingSession stub = stubAvecDossier("REP-2026-001");

		SwingUtilities.invokeAndWait(() -> {
			PublicTrackingPanel panel = new PublicTrackingPanel(stub);
			txt(panel, "txtCode").setText("REP-2026-001");
			bouton(panel).doClick();

			JTable table = table(panel);
			assertEquals(2, table.getRowCount());
			for (int r = 0; r < table.getRowCount(); r++) {
				for (int c = 0; c < table.getColumnCount(); c++) {
					assertFalse(table.isCellEditable(r, c));
				}
			}
			assertEquals(5, table.getColumnCount());
			assertTrue(table.getValueAt(0, 3) instanceof BigDecimal);
			assertEquals("TERMINE", label(panel, "lblEtatGlobal").getText());
			assertEquals("200.00 DH", label(panel, "lblAvance").getText());
			assertEquals("900.00 DH", label(panel, "lblResteAPayer").getText());
		});
	}

	@Test
	void toucheEntreeDansChampCode_declencheRecherche() throws Exception {
		TrackingSession stub = stubAvecDossier("REP-2026-001");

		SwingUtilities.invokeAndWait(() -> {
			PublicTrackingPanel panel = new PublicTrackingPanel(stub);
			JTextField txtCode = txt(panel, "txtCode");
			txtCode.setText("REP-2026-001");
			txtCode.postActionEvent();

			assertEquals(2, table(panel).getRowCount());
			assertEquals("900.00 DH", label(panel, "lblResteAPayer").getText());
		});
	}

	@Test
	void nouvelleRechercheCodeIntrouvable_effaceAncienResultatEtAfficheMessageClair() throws Exception {
		TrackingSession stub = new TrackingSession(null) {
			@Override
			public Reparation findByCodeReparation(String code) {
				if (code != null && code.trim().equals("REP-2026-001")) {
					return construireDossier("REP-2026-001");
				}
				throw new ResourceNotFoundException("Aucune réparation trouvée pour le code : " + code);
			}
		};

		SwingUtilities.invokeAndWait(() -> {
			PublicTrackingPanel panel = new PublicTrackingPanel(stub);
			txt(panel, "txtCode").setText("REP-2026-001");
			bouton(panel).doClick();
			assertEquals(2, table(panel).getRowCount());

			txt(panel, "txtCode").setText("INCONNU");
			bouton(panel).doClick();

			assertEquals(0, table(panel).getRowCount());
			assertEquals("-", label(panel, "lblEtatGlobal").getText());
			assertEquals("-", label(panel, "lblAvance").getText());
			assertEquals("-", label(panel, "lblResteAPayer").getText());
			assertTrue(label(panel, "lblMessage").getText().contains("INCONNU"));
		});
	}

	@Test
	void codeVide_afficheMessageDErreurEtGardeResultatsVides() throws Exception {
		TrackingSession sessionReelle = new TrackingSession(null);
		TrackingSession stub = new TrackingSession(null) {
			@Override
			public Reparation findByCodeReparation(String code) {
				return sessionReelle.findByCodeReparation(code);
			}
		};

		SwingUtilities.invokeAndWait(() -> {
			PublicTrackingPanel panel = new PublicTrackingPanel(stub);
			txt(panel, "txtCode").setText("   ");
			bouton(panel).doClick();

			assertEquals(0, table(panel).getRowCount());
			assertEquals("-", label(panel, "lblResteAPayer").getText());
			assertFalse(label(panel, "lblMessage").getText().isBlank());
		});
	}

	private static TrackingSession stubAvecDossier(String codeExistant) {
		return new TrackingSession(null) {
			@Override
			public Reparation findByCodeReparation(String code) {
				return construireDossier(codeExistant);
			}
		};
	}

	private static Reparation construireDossier(String code) {
		Reparation r = new Reparation();
		r.setCodeReparation(code);
		r.setEtatGlobal(EtatReparation.TERMINE);
		r.setMontantTotal(new BigDecimal("1100.00"));
		r.setAvance(new BigDecimal("200.00"));
		r.setRestant(new BigDecimal("900.00"));
		r.addAppareil(new Appareil("PC", "Dell", "Écran cassé",
				new BigDecimal("800.00"), EtatReparation.TERMINE));
		r.addAppareil(new Appareil("Téléphone", "Samsung", "Batterie",
				new BigDecimal("300.00"), EtatReparation.EN_COURS));
		return r;
	}

	private static JTextField txt(PublicTrackingPanel panel, String nom) {
		return (JTextField) trouverParNom(panel, nom);
	}

	private static JButton bouton(PublicTrackingPanel panel) {
		return (JButton) trouverParNom(panel, "btnRechercher");
	}

	private static JLabel label(PublicTrackingPanel panel, String nom) {
		return (JLabel) trouverParNom(panel, nom);
	}

	private static JTable table(PublicTrackingPanel panel) {
		return (JTable) trouverParNom(panel, "tableAppareils");
	}

	private static Component trouverParNom(Container parent, String nom) {
		for (Component c : parent.getComponents()) {
			if (nom.equals(c.getName())) {
				return c;
			}
			if (c instanceof Container container) {
				Component trouve = trouverParNom(container, nom);
				if (trouve != null) {
					return trouve;
				}
			}
		}
		return null;
	}
}
