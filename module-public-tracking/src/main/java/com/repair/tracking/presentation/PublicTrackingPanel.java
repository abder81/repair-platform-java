package com.repair.tracking.presentation;

import com.repair.core.exception.BusinessException;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import com.repair.tracking.session.TrackingSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.math.RoundingMode;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class PublicTrackingPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final Color COULEUR_MESSAGE_INFO = new Color(40, 40, 40);
	private static final Color COULEUR_MESSAGE_ERREUR = new Color(180, 0, 0);
	private static final String VALEUR_VIDE = "-";

	private TrackingSession trackingSession;

	private JTextField txtCode;
	private JButton btnRechercher;
	private JLabel lblEtatGlobal;
	private JLabel lblAvance;
	private JLabel lblResteAPayer;
	private JLabel lblMontantTotal;
	private JLabel lblMessage;
	private JTable tableAppareils;
	private DefaultTableModel tableModel;

	public PublicTrackingPanel() {
		initialize();
	}

	public PublicTrackingPanel(TrackingSession trackingSession) {
		this.trackingSession = trackingSession;
		initialize();
	}

	public void setTrackingSession(TrackingSession trackingSession) {
		this.trackingSession = trackingSession;
	}

	private void initialize() {
		setLayout(new BorderLayout(10, 10));
		setBorder(new EmptyBorder(10, 10, 10, 10));

		JPanel panelRecherche = new JPanel(new BorderLayout(8, 0));
		JLabel lblCodeTitre = new JLabel("Code de réparation :");
		panelRecherche.add(lblCodeTitre, BorderLayout.WEST);

		txtCode = new JTextField();
		txtCode.setName("txtCode");
		txtCode.setColumns(20);
		txtCode.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				rechercher();
			}
		});
		panelRecherche.add(txtCode, BorderLayout.CENTER);

		btnRechercher = new JButton("Rechercher");
		btnRechercher.setName("btnRechercher");
		btnRechercher.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				rechercher();
			}
		});
		panelRecherche.add(btnRechercher, BorderLayout.EAST);

		JPanel panelInfos = new JPanel(new GridLayout(4, 2, 10, 6));
		panelInfos.setBorder(BorderFactory.createTitledBorder("Informations du dossier"));

		panelInfos.add(new JLabel("État global :"));
		lblEtatGlobal = new JLabel(VALEUR_VIDE);
		lblEtatGlobal.setName("lblEtatGlobal");
		panelInfos.add(lblEtatGlobal);

		panelInfos.add(new JLabel("Avance :"));
		lblAvance = new JLabel(VALEUR_VIDE);
		lblAvance.setName("lblAvance");
		panelInfos.add(lblAvance);

		panelInfos.add(new JLabel("Reste à payer :"));
		lblResteAPayer = new JLabel(VALEUR_VIDE);
		lblResteAPayer.setName("lblResteAPayer");
		panelInfos.add(lblResteAPayer);

		panelInfos.add(new JLabel("Montant total :"));
		lblMontantTotal = new JLabel(VALEUR_VIDE);
		lblMontantTotal.setName("lblMontantTotal");
		panelInfos.add(lblMontantTotal);

		JPanel panelNord = new JPanel(new BorderLayout(0, 8));
		panelNord.add(panelRecherche, BorderLayout.NORTH);
		panelNord.add(panelInfos, BorderLayout.SOUTH);
		add(panelNord, BorderLayout.NORTH);

		tableModel = new DefaultTableModel(
				new Object[]{"Type", "Marque", "Panne", "Prix", "État"}, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		tableAppareils = new JTable(tableModel);
		tableAppareils.setName("tableAppareils");
		tableAppareils.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tableAppareils.setFillsViewportHeight(true);

		JScrollPane scrollAppareils = new JScrollPane(tableAppareils);
		scrollAppareils.setBorder(BorderFactory.createTitledBorder("Appareils"));
		add(scrollAppareils, BorderLayout.CENTER);

		JPanel panelSud = new JPanel(new BorderLayout());
		lblMessage = new JLabel(" ");
		lblMessage.setName("lblMessage");
		lblMessage.setForeground(COULEUR_MESSAGE_INFO);
		panelSud.add(lblMessage, BorderLayout.CENTER);
		add(panelSud, BorderLayout.SOUTH);
	}

	public void rechercher() {
		effacerResultat();

		if (trackingSession == null) {
			afficherErreur("La session de suivi n'est pas configurée. Contactez le technicien.");
			return;
		}

		String code = txtCode.getText();
		try {
			Reparation reparation = trackingSession.findByCodeReparation(code);
			afficherReparation(reparation);
		} catch (BusinessException ex) {
			afficherErreur(ex.getMessage());
		} catch (RuntimeException ex) {
			afficherErreur("Impossible d'effectuer la recherche pour le moment. Réessayez plus tard.");
		}
	}

	public void effacerResultat() {
		tableModel.setRowCount(0);
		lblEtatGlobal.setText(VALEUR_VIDE);
		lblAvance.setText(VALEUR_VIDE);
		lblResteAPayer.setText(VALEUR_VIDE);
		lblMontantTotal.setText(VALEUR_VIDE);
		lblMessage.setText(" ");
		lblMessage.setForeground(COULEUR_MESSAGE_INFO);
	}

	private void afficherReparation(Reparation reparation) {
		lblEtatGlobal.setText(reparation.getEtatGlobal() != null
				? reparation.getEtatGlobal().name() : VALEUR_VIDE);
		lblAvance.setText(formatMontant(reparation.getAvance()));
		lblResteAPayer.setText(formatMontant(reparation.getRestant()));
		lblMontantTotal.setText(formatMontant(reparation.getMontantTotal()));

		if (reparation.getAppareils() != null) {
			for (Appareil appareil : reparation.getAppareils()) {
				tableModel.addRow(new Object[]{
						appareil.getType(),
						appareil.getMarque(),
						appareil.getPanne(),
						appareil.getPrix(),
						appareil.getEtat() != null ? appareil.getEtat().name() : ""
				});
			}
		}

		int nbAppareils = reparation.getAppareils() != null ? reparation.getAppareils().size() : 0;
		lblMessage.setForeground(COULEUR_MESSAGE_INFO);
		lblMessage.setText("Dossier " + reparation.getCodeReparation() + " : "
				+ nbAppareils + " appareil(s) trouvé(s).");
	}

	private void afficherErreur(String message) {
		lblMessage.setForeground(COULEUR_MESSAGE_ERREUR);
		lblMessage.setText(message != null && !message.isBlank()
				? message : "Aucune réparation trouvée pour ce code.");
	}

	private static String formatMontant(BigDecimal montant) {
		BigDecimal valeur = montant != null ? montant : BigDecimal.ZERO;
		return valeur.setScale(2, RoundingMode.HALF_UP).toPlainString() + " DH";
	}
}
