package com.repair.finance.presentation;

import com.repair.core.enums.Role;
import com.repair.finance.dao.MouvementCaisse;
import com.repair.finance.session.*;
import java.awt.BorderLayout;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Vue du propriétaire : commissions du mois et consultation en lecture seule des caisses. */
public class OwnerFinanceDashboardPanel extends JPanel {
    private final CashSession session;
    private final Long proprietaireId;
    private final Supplier<List<ReparateurInfo>> reparateurs;

    private final JTextField mois = new JTextField(YearMonth.now().toString(), 7);
    private final JLabel totaux = new JLabel();
    private final DefaultTableModel modeleCommissions = new DefaultTableModel(new String[] {
            "Réparateur", "Solde caisse", "Encaissé (mois)", "Taux %", "Commission"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };
    private final JComboBox<ReparateurInfo> choix = new JComboBox<>();
    private final JLabel soldeCaisse = new JLabel("Solde : -");
    private final DefaultTableModel modeleMouvements = new DefaultTableModel(new String[] {
            "Date", "Type", "Montant (DH)", "Référence"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };

    public OwnerFinanceDashboardPanel(CashSession session, Long proprietaireId,
                                      Supplier<List<ReparateurInfo>> reparateurs) {
        super(new BorderLayout(10, 10));
        this.session = session;
        this.proprietaireId = proprietaireId;
        this.reparateurs = reparateurs;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel haut = new JPanel();
        JButton afficher = new JButton("Afficher");
        afficher.addActionListener(e -> chargerCommissions());
        haut.add(new JLabel("Mois (AAAA-MM) :"));
        haut.add(mois);
        haut.add(afficher);

        choix.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> liste, Object valeur, int index,
                                                          boolean selectionne, boolean focus) {
                super.getListCellRendererComponent(liste, valeur, index, selectionne, focus);
                if (valeur instanceof ReparateurInfo r) {
                    setText(r.nom());
                }
                return this;
            }
        });
        for (ReparateurInfo r : reparateurs.get()) {
            choix.addItem(r);
        }
        choix.addActionListener(e -> chargerCaisse());

        JPanel ongletCommissions = new JPanel(new BorderLayout(5, 5));
        ongletCommissions.add(new JScrollPane(new JTable(modeleCommissions)), BorderLayout.CENTER);
        ongletCommissions.add(totaux, BorderLayout.SOUTH);

        JPanel selection = new JPanel();
        selection.add(new JLabel("Réparateur :"));
        selection.add(choix);
        selection.add(soldeCaisse);
        JPanel ongletCaisses = new JPanel(new BorderLayout(5, 5));
        ongletCaisses.add(selection, BorderLayout.NORTH);
        ongletCaisses.add(new JScrollPane(new JTable(modeleMouvements)), BorderLayout.CENTER);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Commissions", ongletCommissions);
        onglets.addTab("Caisses (lecture seule)", ongletCaisses);

        add(haut, BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);
        chargerCommissions();
        chargerCaisse();
    }

    private void chargerCommissions() {
        try {
            List<ReparateurInfo> liste = reparateurs.get();
            var lignes = session.calculerCommissionMensuelle(
                    Role.PROPRIETAIRE, YearMonth.parse(mois.getText().trim()), liste);
            modeleCommissions.setRowCount(0);
            BigDecimal encaisse = BigDecimal.ZERO;
            BigDecimal commission = BigDecimal.ZERO;
            for (int i = 0; i < lignes.size(); i++) {
                var l = lignes.get(i);
                var caisse = session.getCaisseForUser(proprietaireId, Role.PROPRIETAIRE, liste.get(i).id());
                modeleCommissions.addRow(new Object[] {l.nom(), caisse.getSoldeActuel(), l.encaisse(),
                        BigDecimal.valueOf(l.taux()).stripTrailingZeros().toPlainString() + " %", l.commission()});
                encaisse = encaisse.add(l.encaisse());
                commission = commission.add(l.commission());
            }
            totaux.setText("Total encaissé : " + encaisse + " DH    |    Commissions : " + commission + " DH");
        } catch (RuntimeException ex) {
            modeleCommissions.setRowCount(0);
            totaux.setText("");
            erreur(ex);
        }
    }

    private void chargerCaisse() {
        ReparateurInfo r = (ReparateurInfo) choix.getSelectedItem();
        if (r == null) {
            return;
        }
        try {
            var caisse = session.getCaisseForUser(proprietaireId, Role.PROPRIETAIRE, r.id());
            soldeCaisse.setText("Solde : " + caisse.getSoldeActuel().setScale(2) + " DH");
            modeleMouvements.setRowCount(0);
            for (MouvementCaisse m : session.getMouvements(proprietaireId, Role.PROPRIETAIRE, r.id())) {
                modeleMouvements.addRow(new Object[] {m.getDateMouvement().withNano(0),
                        m.getTypeMouvement(), m.getMontant(), m.getReferenceCode()});
            }
        } catch (RuntimeException ex) {
            modeleMouvements.setRowCount(0);
            erreur(ex);
        }
    }

    private void erreur(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
