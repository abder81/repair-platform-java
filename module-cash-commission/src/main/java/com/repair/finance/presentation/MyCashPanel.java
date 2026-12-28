package com.repair.finance.presentation;

import com.repair.core.enums.Role;
import com.repair.finance.dao.Vente;
import com.repair.finance.session.CashSession;
import java.awt.BorderLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Caisse privée du réparateur connecté : solde, ventes (ajout, modification, suppression) et historique. */
public class MyCashPanel extends JPanel {
    private final CashSession session;
    private final Long reparateurId;
    private final JLabel solde = new JLabel("Solde : -");
    private final DefaultTableModel modeleVentes = new DefaultTableModel(
            new String[] {"N°", "Date", "Libellé", "Montant (DH)"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };
    private final DefaultTableModel modeleMouvements = new DefaultTableModel(
            new String[] {"Date", "Type", "Montant (DH)", "Référence"}, 0) {
        @Override public boolean isCellEditable(int l, int c) { return false; }
    };
    private final JTable tableVentes = new JTable(modeleVentes);
    private List<Vente> ventes = List.of();

    public MyCashPanel(CashSession session, Long reparateurId) {
        super(new BorderLayout(10, 10));
        this.session = session;
        this.reparateurId = reparateurId;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        solde.setFont(solde.getFont().deriveFont(Font.BOLD, 20f));

        JButton ajouter = new JButton("Ajouter");
        JButton modifier = new JButton("Modifier");
        JButton supprimer = new JButton("Supprimer");
        JButton actualiser = new JButton("Actualiser");
        ajouter.addActionListener(e -> ajouter());
        modifier.addActionListener(e -> modifier());
        supprimer.addActionListener(e -> supprimer());
        actualiser.addActionListener(e -> charger());

        JPanel boutons = new JPanel();
        boutons.add(ajouter);
        boutons.add(modifier);
        boutons.add(supprimer);
        boutons.add(actualiser);

        JPanel ongletVentes = new JPanel(new BorderLayout(5, 5));
        ongletVentes.add(new JScrollPane(tableVentes), BorderLayout.CENTER);
        ongletVentes.add(boutons, BorderLayout.SOUTH);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Ventes", ongletVentes);
        onglets.addTab("Historique", new JScrollPane(new JTable(modeleMouvements)));

        add(solde, BorderLayout.NORTH);
        add(onglets, BorderLayout.CENTER);
        charger();
    }

    private void charger() {
        try {
            var caisse = session.getCaisseForUser(reparateurId, Role.REPARATEUR, reparateurId);
            solde.setText("Solde : " + caisse.getSoldeActuel().setScale(2) + " DH");
            ventes = session.getVentes(reparateurId, Role.REPARATEUR, reparateurId);
            modeleVentes.setRowCount(0);
            for (var v : ventes) {
                modeleVentes.addRow(new Object[] {v.getId(), v.getDateVente().withNano(0),
                        v.getLibelle(), v.getMontant()});
            }
            modeleMouvements.setRowCount(0);
            for (var m : session.getMouvements(reparateurId, Role.REPARATEUR, reparateurId)) {
                modeleMouvements.addRow(new Object[] {m.getDateMouvement().withNano(0),
                        m.getTypeMouvement(), m.getMontant(), m.getReferenceCode()});
            }
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private void ajouter() {
        String libelle = JOptionPane.showInputDialog(this, "Libellé de la vente :");
        if (libelle == null) {
            return;
        }
        BigDecimal montant = saisirMontant(null);
        if (montant == null) {
            return;
        }
        executer(() -> session.ajouterVente(reparateurId, Role.REPARATEUR, reparateurId, libelle, montant));
    }

    private void modifier() {
        Vente vente = venteSelectionnee();
        if (vente == null) {
            return;
        }
        String libelle = JOptionPane.showInputDialog(this, "Libellé de la vente :", vente.getLibelle());
        if (libelle == null) {
            return;
        }
        BigDecimal montant = saisirMontant(vente.getMontant());
        if (montant == null) {
            return;
        }
        executer(() -> session.modifierVente(reparateurId, Role.REPARATEUR, vente.getId(), libelle, montant));
    }

    private void supprimer() {
        Vente vente = venteSelectionnee();
        if (vente == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer la vente « " + vente.getLibelle() + " » ? Son montant sera retiré de la caisse.",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix == JOptionPane.YES_OPTION) {
            executer(() -> session.supprimerVente(reparateurId, Role.REPARATEUR, vente.getId()));
        }
    }

    private Vente venteSelectionnee() {
        int ligne = tableVentes.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionne une vente dans la liste.");
            return null;
        }
        return ventes.get(ligne);
    }

    private BigDecimal saisirMontant(BigDecimal actuel) {
        String texte = actuel == null
                ? JOptionPane.showInputDialog(this, "Montant (DH) :")
                : JOptionPane.showInputDialog(this, "Montant (DH) :", actuel.toPlainString());
        if (texte == null) {
            return null;
        }
        try {
            return new BigDecimal(texte.trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            erreur(new IllegalArgumentException("Montant invalide : " + texte));
            return null;
        }
    }

    private void executer(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            erreur(ex);
        }
        charger();
    }

    private void erreur(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
