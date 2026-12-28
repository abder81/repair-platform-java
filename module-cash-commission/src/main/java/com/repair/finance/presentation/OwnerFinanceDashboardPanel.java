package com.repair.finance.presentation;

import com.repair.core.enums.Role;
import com.repair.finance.session.*;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Tableau de bord mensuel du propriétaire : soldes, encaissements et commissions. */
public class OwnerFinanceDashboardPanel extends JPanel {
    private final JTextField mois = new JTextField(YearMonth.now().toString(), 7);
    private final JLabel totaux = new JLabel();
    private final DefaultTableModel modele = new DefaultTableModel(new String[] {
            "Réparateur", "Solde caisse", "Encaissé (mois)", "Taux %", "Commission"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };

    public OwnerFinanceDashboardPanel(CashSession session, Long proprietaireId,
                                      Supplier<List<ReparateurInfo>> reparateurs) {
        super(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel haut = new JPanel();
        JButton afficher = new JButton("Afficher");
        haut.add(new JLabel("Mois (AAAA-MM) :"));
        haut.add(mois);
        haut.add(afficher);
        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(modele)), BorderLayout.CENTER);
        add(totaux, BorderLayout.SOUTH);
        afficher.addActionListener(e -> charger(session, proprietaireId, reparateurs));
        charger(session, proprietaireId, reparateurs);
    }

    private void charger(CashSession session, Long proprietaireId,
                         Supplier<List<ReparateurInfo>> source) {
        try {
            List<ReparateurInfo> liste = source.get();
            var lignes = session.calculerCommissionMensuelle(
                    Role.PROPRIETAIRE, YearMonth.parse(mois.getText().trim()), liste);
            modele.setRowCount(0);
            BigDecimal encaisse = BigDecimal.ZERO;
            BigDecimal commission = BigDecimal.ZERO;
            for (int i = 0; i < lignes.size(); i++) {
                var l = lignes.get(i);
                var caisse = session.getCaisseForUser(
                        proprietaireId, Role.PROPRIETAIRE, liste.get(i).id());
                modele.addRow(new Object[] {l.nom(), caisse.getSoldeActuel(),
                        l.encaisse(), l.taux(), l.commission()});
                encaisse = encaisse.add(l.encaisse());
                commission = commission.add(l.commission());
            }
            totaux.setText("Total encaissé : " + encaisse + " DH    |    Commissions : "
                    + commission + " DH");
        } catch (RuntimeException ex) {
            modele.setRowCount(0);
            totaux.setText("");
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}
