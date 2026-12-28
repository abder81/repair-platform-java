package com.repair.app;

import com.repair.repairs.presentation.CreateRepairPanel;
import com.repair.repairs.presentation.RepairListPanel;
import com.repair.repairs.session.ReparationSession;
import java.awt.BorderLayout;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class TestRepairsSwing {

	public static void main(String[] args) {
		EntityManagerFactory emf = Persistence.createEntityManagerFactory("RepairPU");
		ReparationSession session = new ReparationSession(emf);

		SwingUtilities.invokeLater(() -> {
			JFrame frame = new JFrame("Test Module 2 - Réparations");
			frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
			frame.setSize(980, 580);
			frame.setLocationRelativeTo(null);

			RepairListPanel listPanel = new RepairListPanel(session);
			CreateRepairPanel createPanel = new CreateRepairPanel(session, 1L, created -> {
				listPanel.chargerDonnees();
			});

			JTabbedPane tabs = new JTabbedPane();
			tabs.addTab("Nouveau dossier", createPanel);
			tabs.addTab("Liste des réparations", listPanel);

			frame.setLayout(new BorderLayout());
			frame.add(tabs, BorderLayout.CENTER);
			frame.setVisible(true);
		});
	}
}
