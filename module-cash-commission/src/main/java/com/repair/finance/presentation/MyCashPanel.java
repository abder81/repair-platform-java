package com.repair.finance.presentation;

import com.repair.core.enums.Role;
import com.repair.finance.session.CashSession;
import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Caisse privée du réparateur connecté. */
public class MyCashPanel extends JPanel {
    private final JLabel solde = new JLabel("Solde : -");
    private final DefaultTableModel modele =
            new DefaultTableModel(new String[] {"Date", "Type", "Montant (DH)", "Référence"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };

    public MyCashPanel(CashSession session, Long reparateurId) {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        solde.setFont(solde.getFont().deriveFont(Font.BOLD, 20f));
        JButton actualiser = new JButton("Actualiser");
        actualiser.addActionListener(e -> charger(session, reparateurId));
        add(solde, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(modele)), BorderLayout.CENTER);
        add(actualiser, BorderLayout.SOUTH);
        charger(session, reparateurId);
    }

    private void charger(CashSession session, Long id) {
        try {
            var caisse = session.getCaisseForUser(id, Role.REPARATEUR, id);
            solde.setText("Solde : " + caisse.getSoldeActuel().setScale(2) + " DH");
            modele.setRowCount(0);
            for (var m : session.getMouvements(id, Role.REPARATEUR, id)) {
                modele.addRow(new Object[] {m.getDateMouvement().withNano(0),
                        m.getTypeMouvement(), m.getMontant(), m.getReferenceCode()});
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}
