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
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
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
	private final JComboBox<EtatReparation> cmbEtat = new JComboBox<>(EtatReparation.values());

	private final DefaultTableModel tableModel = new DefaultTableModel(
			new Object[]{"Type", "Marque", "Panne", "Prix", "État"}, 0);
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
		JPanel formAppareil = new JPanel(new GridLayout(2, 5, 6, 6));
		formAppareil.add(new JLabel("Type"));
		formAppareil.add(new JLabel("Marque"));
		formAppareil.add(new JLabel("Panne"));
		formAppareil.add(new JLabel("Prix"));
		formAppareil.add(new JLabel("État"));
		formAppareil.add(txtType);
		formAppareil.add(txtMarque);
		formAppareil.add(txtPanne);
		formAppareil.add(txtPrix);
		formAppareil.add(cmbEtat);

		JButton btnAjouter = new JButton("Ajouter appareil");
		btnAjouter.addActionListener(e -> ajouterAppareil());

		JPanel topCenter = new JPanel(new BorderLayout());
		topCenter.add(formAppareil, BorderLayout.CENTER);
		topCenter.add(btnAjouter, BorderLayout.EAST);

		center.add(topCenter, BorderLayout.NORTH);
		center.add(new JScrollPane(tableAppareils), BorderLayout.CENTER);
		add(center, BorderLayout.CENTER);

		JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		JButton btnEnregistrer = new JButton("Enregistrer le dossier");
		btnEnregistrer.addActionListener(e -> enregistrerDossier());
		footer.add(btnEnregistrer);
		add(footer, BorderLayout.SOUTH);
	}

	private void ajouterAppareil() {
		try {
			BigDecimal prix = new BigDecimal(txtPrix.getText().trim().replace(',', '.'));
			tableModel.addRow(new Object[]{
					txtType.getText().trim(),
					txtMarque.getText().trim(),
					txtPanne.getText().trim(),
					prix,
					cmbEtat.getSelectedItem()
			});
			txtType.setText("");
			txtMarque.setText("");
			txtPanne.setText("");
			txtPrix.setText("0.00");
		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "Prix invalide.", "Erreur", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void enregistrerDossier() {
		try {
			BigDecimal avance = new BigDecimal(txtAvance.getText().trim().replace(',', '.'));
			List<Appareil> appareils = new ArrayList<>();
			for (int i = 0; i < tableModel.getRowCount(); i++) {
				Appareil a = new Appareil(
						String.valueOf(tableModel.getValueAt(i, 0)),
						String.valueOf(tableModel.getValueAt(i, 1)),
						String.valueOf(tableModel.getValueAt(i, 2)),
						(BigDecimal) tableModel.getValueAt(i, 3),
						(EtatReparation) tableModel.getValueAt(i, 4)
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
