package com.repair.repairs.presentation;

import com.repair.core.enums.EtatReparation;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.repairs.session.ReparationSession;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public class RepairListPanel extends JPanel {

	private final ReparationSession session;
	private List<Reparation> reparations = new ArrayList<>();

	private final DefaultTableModel model = new DefaultTableModel(
			new Object[]{"ID", "Code", "Client", "Total", "Avance", "Restant", "État global", "Appareils"}, 0) {
		@Override
		public boolean isCellEditable(int row, int column) {
			return false;
		}
	};
	private final JTable table = new JTable(model);
	private final JComboBox<EtatReparation> cmbEtatAppareil = new JComboBox<>(EtatReparation.values());

	public RepairListPanel(ReparationSession session) {
		this.session = session;
		setLayout(new BorderLayout(8, 8));

		add(new JScrollPane(table), BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
		JButton btnRafraichir = new JButton("Rafraîchir");
		btnRafraichir.addActionListener(e -> chargerDonnees());

		actions.add(btnRafraichir);
		actions.add(cmbEtatAppareil);

		JButton btnChangerEtat = new JButton("Maj état 1er appareil");
		btnChangerEtat.addActionListener(e -> changerEtatPremierAppareil());
		actions.add(btnChangerEtat);

		JButton btnEncaisser = new JButton("Encaisser solde");
		btnEncaisser.addActionListener(e -> encaisserSoldeSelection());
		actions.add(btnEncaisser);

		add(actions, BorderLayout.SOUTH);
		chargerDonnees();
	}

	public final void chargerDonnees() {
		try {
			reparations = session.listerReparations();
			model.setRowCount(0);
			for (Reparation r : reparations) {
				model.addRow(new Object[]{
						r.getId(),
						r.getCodeReparation(),
						r.getNomClient(),
						r.getMontantTotal(),
						r.getAvance(),
						r.getRestant(),
						r.getEtatGlobal(),
						r.getAppareils().size()
				});
			}
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur chargement", JOptionPane.ERROR_MESSAGE);
		}
	}

	private Reparation getSelectedReparation() {
		int row = table.getSelectedRow();
		if (row < 0 || row >= reparations.size()) {
			JOptionPane.showMessageDialog(this, "Sélectionnez un dossier.");
			return null;
		}
		return reparations.get(row);
	}

	private void changerEtatPremierAppareil() {
		Reparation r = getSelectedReparation();
		if (r == null) {
			return;
		}
		if (r.getAppareils().isEmpty()) {
			JOptionPane.showMessageDialog(this, "Aucun appareil dans ce dossier.");
			return;
		}
		Appareil premier = r.getAppareils().get(0);
		EtatReparation nouvelEtat = (EtatReparation) cmbEtatAppareil.getSelectedItem();
		try {
			session.mettreAJourEtatAppareil(r.getId(), premier.getId(), nouvelEtat);
			chargerDonnees();
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void encaisserSoldeSelection() {
		Reparation r = getSelectedReparation();
		if (r == null) {
			return;
		}
		try {
			session.encaisserSolde(r.getId());
			chargerDonnees();
			JOptionPane.showMessageDialog(this, "Solde encaissé avec succès.");
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
		}
	}
}
