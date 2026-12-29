package com.repair.repairs.presentation;

import com.repair.core.enums.EtatReparation;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.repairs.session.ReparationSession;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

public class CreateRepairPanel extends JPanel {

	private final ReparationSession session;
	private final Long reparateurId;
	private final Consumer<Reparation> onCreated;

	private final JTextField txtNomClient = new JTextField();
	private final JTextField txtTelClient = new JTextField();
	private final JTextField txtAvance = new JTextField("0.00");

	private final JTextField txtType = new JTextField();
	private final JTextField txtMarque = new JTextField();
	private final JTextField txtPanne = new JTextField();
	private final JTextField txtPrix = new JTextField("0.00");

	private final DefaultTableModel tableModel = new DefaultTableModel(
			new Object[]{"Type", "Marque", "Panne", "Prix"}, 0) {
		@Override
		public void setValueAt(Object aValue, int row, int column) {
			String erreur = validerValeurCellule(column, aValue);
			if (erreur != null) {
				throw new IllegalArgumentException(erreur);
			}
			super.setValueAt(normaliserValeurCellule(column, aValue), row, column);
		}
	};
	private final JTable tableAppareils = new JTable(tableModel);

	public CreateRepairPanel(ReparationSession session, Long reparateurId, Consumer<Reparation> onCreated) {
		this.session = session;
		this.reparateurId = reparateurId;
		this.onCreated = onCreated;

		setLayout(new BorderLayout(10, 10));

		JPanel formClient = new JPanel(new GridLayout(3, 2, 8, 8));
		formClient.add(new JLabel("Nom client :"));
		formClient.add(txtNomClient);
		formClient.add(new JLabel("Téléphone :"));
		formClient.add(txtTelClient);
		formClient.add(new JLabel("Avance (DH) :"));
		formClient.add(txtAvance);
		add(formClient, BorderLayout.NORTH);

		JPanel center = new JPanel(new BorderLayout(6, 6));
		JPanel formAppareil = new JPanel(new GridLayout(2, 4, 6, 6));
		formAppareil.add(new JLabel("Type"));
		formAppareil.add(new JLabel("Marque"));
		formAppareil.add(new JLabel("Panne"));
		formAppareil.add(new JLabel("Prix"));
		formAppareil.add(txtType);
		formAppareil.add(txtMarque);
		formAppareil.add(txtPanne);
		formAppareil.add(txtPrix);

		JButton btnAjouter = new JButton("Ajouter appareil");
		btnAjouter.addActionListener(e -> ajouterAppareil());

		JButton btnSupprimer = new JButton("Supprimer la ligne sélectionnée");
		btnSupprimer.addActionListener(e -> supprimerLigneSelectionnee());

		JPanel boutonsAppareil = new JPanel(new GridLayout(2, 1, 0, 6));
		boutonsAppareil.add(btnAjouter);
		boutonsAppareil.add(btnSupprimer);

		JPanel topCenter = new JPanel(new BorderLayout(6, 0));
		topCenter.add(formAppareil, BorderLayout.CENTER);
		topCenter.add(boutonsAppareil, BorderLayout.EAST);

		center.add(topCenter, BorderLayout.NORTH);

		tableAppareils.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tableAppareils.setDefaultEditor(Object.class, new EditeurCelluleValide());
		center.add(new JScrollPane(tableAppareils), BorderLayout.CENTER);
		add(center, BorderLayout.CENTER);

		JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton btnEnregistrer = new JButton("Enregistrer le dossier");
		btnEnregistrer.addActionListener(e -> enregistrerDossier());
		footer.add(btnEnregistrer);
		add(footer, BorderLayout.SOUTH);
	}

	/**
	 * Retourne un message d'erreur si la valeur est invalide pour la colonne, sinon null.
	 * Colonnes : 0 = Type, 1 = Marque, 2 = Panne, 3 = Prix.
	 */
	private static String validerValeurCellule(int column, Object valeur) {
		String texte = valeur == null ? "" : valeur.toString().trim();
		switch (column) {
		case 0:
			if (texte.isEmpty()) {
				return "Le type de l'appareil est obligatoire.";
			}
			return null;
		case 2:
			if (texte.isEmpty()) {
				return "La panne (cause) de l'appareil est obligatoire.";
			}
			return null;
		case 3:
			if (texte.isEmpty()) {
				return "Le coût (prix) de l'appareil est obligatoire.";
			}
			BigDecimal prix;
			try {
				prix = new BigDecimal(texte.replace(',', '.'));
			} catch (NumberFormatException ex) {
				return "Le coût (prix) doit être un nombre valide.";
			}
			if (prix.compareTo(BigDecimal.ZERO) < 0) {
				return "Le coût (prix) ne peut pas être négatif.";
			}
			return null;
		default:
			return null;
		}
	}

	private static Object normaliserValeurCellule(int column, Object valeur) {
		String texte = valeur == null ? "" : valeur.toString().trim();
		if (column == 3) {
			return new BigDecimal(texte.replace(',', '.'));
		}
		return texte;
	}

	private class EditeurCelluleValide extends DefaultCellEditor {

		EditeurCelluleValide() {
			super(new JTextField());
		}

		@Override
		public boolean stopCellEditing() {
			int row = tableAppareils.getEditingRow();
			int col = tableAppareils.getEditingColumn();
			if (row >= 0 && col >= 0) {
				int modelCol = tableAppareils.convertColumnIndexToModel(col);
				String erreur = validerValeurCellule(modelCol, getCellEditorValue());
				if (erreur != null) {
					JOptionPane.showMessageDialog(CreateRepairPanel.this, erreur, "Erreur", JOptionPane.ERROR_MESSAGE);
					return false;
				}
			}
			return super.stopCellEditing();
		}
	}

	private void ajouterAppareil() {
		String type = txtType.getText().trim();
		String panne = txtPanne.getText().trim();
		String marque = txtMarque.getText().trim();
		String textePrix = txtPrix.getText().trim();

		String erreurType = validerValeurCellule(0, type);
		if (erreurType != null) {
			JOptionPane.showMessageDialog(this, erreurType, "Erreur", JOptionPane.ERROR_MESSAGE);
			return;
		}
		String erreurPanne = validerValeurCellule(2, panne);
		if (erreurPanne != null) {
			JOptionPane.showMessageDialog(this, erreurPanne, "Erreur", JOptionPane.ERROR_MESSAGE);
			return;
		}
		String erreurPrix = validerValeurCellule(3, textePrix);
		if (erreurPrix != null) {
			JOptionPane.showMessageDialog(this, erreurPrix, "Erreur", JOptionPane.ERROR_MESSAGE);
			return;
		}
		BigDecimal prix = new BigDecimal(textePrix.replace(',', '.'));

		tableModel.addRow(new Object[]{type, marque, panne, prix});
		txtType.setText("");
		txtMarque.setText("");
		txtPanne.setText("");
		txtPrix.setText("0.00");
	}

	private void supprimerLigneSelectionnee() {
		if (tableAppareils.isEditing()) {
			tableAppareils.getCellEditor().cancelCellEditing();
		}
		int row = tableAppareils.getSelectedRow();
		if (row < 0) {
			JOptionPane.showMessageDialog(this, "Sélectionnez une ligne dans le tableau.");
			return;
		}
		int modelRow = tableAppareils.convertRowIndexToModel(row);
		tableModel.removeRow(modelRow);
	}

	private void enregistrerDossier() {
		// Valide et termine la cellule en cours d'édition avant de lire le tableau.
		if (tableAppareils.isEditing()) {
			if (!tableAppareils.getCellEditor().stopCellEditing()) {
				return;
			}
		}
		try {
			BigDecimal avance = new BigDecimal(txtAvance.getText().trim().replace(',', '.'));
			List<Appareil> appareils = new ArrayList<>();
			for (int i = 0; i < tableModel.getRowCount(); i++) {
				Appareil a = new Appareil(
						String.valueOf(tableModel.getValueAt(i, 0)),
						String.valueOf(tableModel.getValueAt(i, 1)),
						String.valueOf(tableModel.getValueAt(i, 2)),
						(BigDecimal) tableModel.getValueAt(i, 3),
						EtatReparation.EN_COURS
						);
				appareils.add(a);
			}

			Reparation created = session.creerReparation(
					txtNomClient.getText(),
					txtTelClient.getText(),
					avance,
					reparateurId,
					appareils
					);

			JOptionPane.showMessageDialog(
					this,
					"Dossier créé : " + created.getCodeReparation() + " (Restant : " + created.getRestant() + " DH)",
					"Succès",
					JOptionPane.INFORMATION_MESSAGE
					);

			tableModel.setRowCount(0);
			txtNomClient.setText("");
			txtTelClient.setText("");
			txtAvance.setText("0.00");

			if (onCreated != null) {
				onCreated.accept(created);
			}
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
		}
	}
}
