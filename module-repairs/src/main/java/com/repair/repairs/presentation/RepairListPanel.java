package com.repair.repairs.presentation;

import com.repair.core.enums.EtatReparation;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.repairs.session.ReparationSession;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class RepairListPanel extends JPanel {

	private final ReparationSession session;
	private List<Reparation> reparations = new ArrayList<>();
	private List<Appareil> appareils = new ArrayList<>();

	private final DefaultTableModel model = new DefaultTableModel(
			new Object[]{"ID", "Code", "Client", "Total", "Avance", "Restant", "État global", "Appareils"}, 0) {
		@Override
		public boolean isCellEditable(int row, int column) {
			return false;
		}
	};
	private final JTable table = new JTable(model);

	private final DefaultTableModel appareilModel = new DefaultTableModel(
			new Object[]{"Type", "Marque", "Panne", "Prix", "État"}, 0) {
		@Override
		public boolean isCellEditable(int row, int column) {
			return false;
		}
	};
	private final JTable tableAppareils = new JTable(appareilModel);

	private final JComboBox<EtatReparation> cmbEtatAppareil = new JComboBox<>(EtatReparation.values());

	public RepairListPanel(ReparationSession session) {
		this.session = session;
		setLayout(new BorderLayout(8, 8));

		table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tableAppareils.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		table.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				chargerAppareilsSelectionnes();
			}
		});

		JScrollPane scrollReparations = new JScrollPane(table);
		JScrollPane scrollAppareils = new JScrollPane(tableAppareils);
		scrollAppareils.setBorder(BorderFactory.createTitledBorder("Appareils du dossier sélectionné"));

		JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollReparations, scrollAppareils);
		split.setResizeWeight(0.65);
		add(split, BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
		JButton btnRafraichir = new JButton("Rafraîchir");
		btnRafraichir.addActionListener(e -> chargerDonnees());

		actions.add(btnRafraichir);
		actions.add(cmbEtatAppareil);

		JButton btnChangerEtat = new JButton("Mettre à jour l'état de l'appareil");
		btnChangerEtat.addActionListener(e -> changerEtatAppareilSelectionne());
		actions.add(btnChangerEtat);

		JButton btnEncaisser = new JButton("Encaisser solde");
		btnEncaisser.addActionListener(e -> encaisserSoldeSelection());
		actions.add(btnEncaisser);

		add(actions, BorderLayout.SOUTH);
		chargerDonnees();
	}

	public final void chargerDonnees() {
		try {
			Long selectedId = null;
			Reparation courante = getSelectedReparationOuNull();
			if (courante != null) {
				selectedId = courante.getId();
			}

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

			if (selectedId != null) {
				for (int i = 0; i < reparations.size(); i++) {
					if (selectedId.equals(reparations.get(i).getId())) {
						table.setRowSelectionInterval(i, i);
						break;
					}
				}
			} else {
				appareils = new ArrayList<>();
				appareilModel.setRowCount(0);
			}
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur chargement", JOptionPane.ERROR_MESSAGE);
		}
	}

	private Reparation getSelectedReparationOuNull() {
		int row = table.getSelectedRow();
		if (row < 0) {
			return null;
		}
		int modelRow = table.convertRowIndexToModel(row);
		if (modelRow < 0 || modelRow >= reparations.size()) {
			return null;
		}
		return reparations.get(modelRow);
	}

	private Reparation getSelectedReparation() {
		Reparation r = getSelectedReparationOuNull();
		if (r == null) {
			JOptionPane.showMessageDialog(this, "Sélectionnez un dossier.");
		}
		return r;
	}

	private void chargerAppareilsSelectionnes() {
		appareils = new ArrayList<>();
		appareilModel.setRowCount(0);

		Reparation r = getSelectedReparationOuNull();
		if (r == null || r.getAppareils() == null) {
			return;
		}
		for (Appareil a : r.getAppareils()) {
			appareils.add(a);
			appareilModel.addRow(new Object[]{
					a.getType(),
					a.getMarque(),
					a.getPanne(),
					a.getPrix(),
					a.getEtat()
			});
		}
	}

	private void changerEtatAppareilSelectionne() {
		Reparation r = getSelectedReparation();
		if (r == null) {
			return;
		}
		if (r.getAppareils().isEmpty()) {
			JOptionPane.showMessageDialog(this, "Aucun appareil dans ce dossier.");
			return;
		}
		int rowAppareil = tableAppareils.getSelectedRow();
		if (rowAppareil < 0) {
			JOptionPane.showMessageDialog(this, "Sélectionnez un appareil dans le dossier.");
			return;
		}
		int modelRow = tableAppareils.convertRowIndexToModel(rowAppareil);
		if (modelRow < 0 || modelRow >= appareils.size()) {
			JOptionPane.showMessageDialog(this, "Sélectionnez un appareil dans le dossier.");
			return;
		}
		Appareil cible = appareils.get(modelRow);
		EtatReparation nouvelEtat = (EtatReparation) cmbEtatAppareil.getSelectedItem();
		try {
			Reparation miseAJour = session.mettreAJourEtatAppareil(r.getId(), cible.getId(), nouvelEtat);
			chargerDonnees();

			BigDecimal dejaPaye = miseAJour.getAvance().add(miseAJour.getSoldeEncaisse());
			BigDecimal tropPercu = dejaPaye.subtract(miseAJour.getMontantTotal());
			if (tropPercu.compareTo(BigDecimal.ZERO) > 0) {
				// Point à voir avec le module caisse (Hamza) : aucun remboursement automatique ici.
				JOptionPane.showMessageDialog(
						this,
						"Montant à rembourser au client : " + tropPercu + " DH",
						"Trop-perçu",
						JOptionPane.WARNING_MESSAGE);
			}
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
