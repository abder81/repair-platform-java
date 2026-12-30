package com.repair.loans.presentation;

import com.repair.loans.dao.PretMonnaie;
import com.repair.loans.session.Collegue;
import com.repair.loans.session.LoanSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Écran de gestion des prêts de monnaie entre réparateurs :
 * <ul>
 *   <li>bandeau d'alerte rouge si des prêts ne sont pas remboursés en fin de journée ;</li>
 *   <li>formulaire de création d'un prêt (prêteur, emprunteur, montant) ;</li>
 *   <li>tableau des prêts du réparateur connecté (aujourd'hui ou historique) ;</li>
 *   <li>bouton « Marquer remboursé » pour solder le prêt sélectionné.</li>
 * </ul>
 *
 * <p>Le panneau ne contient ni SQL ni transaction JPA : tous les traitements passent
 * par {@link LoanSession}. La liste des collègues est fournie par le module auth
 * (via un {@link Supplier}), ce qui évite toute dépendance directe à {@code Utilisateur}.</p>
 */
public class LoanPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    static final String FILTRE_JOUR = "Aujourd'hui";
    static final String FILTRE_TOUS = "Tous mes prêts";

    private static final String STATUT_REMBOURSE = "Remboursé";
    private static final String STATUT_NON_REMBOURSE = "Non remboursé";
    private static final Color VERT = new Color(0, 120, 60);
    private static final Color ROUGE = new Color(198, 40, 40);
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final LoanSession session;
    private final Long utilisateurId;
    private final Supplier<List<Collegue>> collegues;
    private final LoanAlertBanner alerte;

    private final JComboBox<Collegue> cmbPreteur = new JComboBox<>();
    private final JComboBox<Collegue> cmbEmprunteur = new JComboBox<>();
    private final JTextField txtMontant = new JTextField("0.00", 8);
    private final JButton btnEnregistrer = new JButton("Enregistrer le prêt");
    private final JComboBox<String> cmbFiltre = new JComboBox<>(new String[] {FILTRE_JOUR, FILTRE_TOUS});
    private final JButton btnRembourser = new JButton("Marquer remboursé");
    private final JButton btnActualiser = new JButton("Actualiser");

    private final DefaultTableModel modele = new DefaultTableModel(
            new String[] {"N°", "Date", "Prêteur", "Emprunteur", "Montant (DH)", "Statut", "Remboursé à"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final Map<Long, String> noms = new HashMap<>();
    private List<PretMonnaie> prets = List.of();

    /**
     * @param session       session des prêts
     * @param utilisateurId identifiant du réparateur connecté (issu du module auth)
     * @param collegues     fournisseur de la liste des réparateurs (id + nom) pour les listes déroulantes
     */
    public LoanPanel(LoanSession session, Long utilisateurId, Supplier<List<Collegue>> collegues) {
        super(new BorderLayout(10, 10));
        if (session == null) {
            throw new IllegalArgumentException("LoanSession obligatoire.");
        }
        if (utilisateurId == null) {
            throw new IllegalArgumentException("L'identifiant du réparateur connecté est obligatoire.");
        }
        this.session = session;
        this.utilisateurId = utilisateurId;
        this.collegues = collegues;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        this.alerte = new LoanAlertBanner(session, utilisateurId);

        // ---------- Formulaire de création ----------
        JPanel formulaire = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        formulaire.setBorder(BorderFactory.createTitledBorder("Nouveau prêt de monnaie"));
        formulaire.add(new JLabel("Prêteur :"));
        formulaire.add(cmbPreteur);
        formulaire.add(new JLabel("Emprunteur :"));
        formulaire.add(cmbEmprunteur);
        formulaire.add(new JLabel("Montant (DH) :"));
        txtMontant.setHorizontalAlignment(JTextField.RIGHT);
        formulaire.add(txtMontant);
        formulaire.add(btnEnregistrer);

        JPanel haut = new JPanel();
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        alerte.setAlignmentX(LEFT_ALIGNMENT);
        formulaire.setAlignmentX(LEFT_ALIGNMENT);
        haut.add(alerte);
        haut.add(formulaire);
        add(haut, BorderLayout.NORTH);

        // ---------- Tableau ----------
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(100);
        table.getColumnModel().getColumn(5).setPreferredWidth(110);
        table.getColumnModel().getColumn(6).setPreferredWidth(130);
        table.getColumnModel().getColumn(5).setCellRenderer(new RendererStatut());
        add(new JScrollPane(table), BorderLayout.CENTER);

        // ---------- Barre d'actions ----------
        JPanel actions = new JPanel(new BorderLayout());
        JPanel actionsGauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actionsGauche.add(new JLabel("Afficher :"));
        actionsGauche.add(cmbFiltre);
        actionsGauche.add(btnActualiser);
        JPanel actionsDroite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actionsDroite.add(btnRembourser);
        actions.add(actionsGauche, BorderLayout.WEST);
        actions.add(actionsDroite, BorderLayout.EAST);
        add(actions, BorderLayout.SOUTH);

        // ---------- Événements ----------
        btnEnregistrer.addActionListener(e -> creerPret());
        btnRembourser.addActionListener(e -> rembourserPret());
        btnActualiser.addActionListener(e -> charger());
        cmbFiltre.addActionListener(e -> charger());

        charger();
    }

    /** Recharge les listes déroulantes, le tableau et le bandeau d'alerte. */
    void rafraichir() {
        charger();
    }

    private void charger() {
        try {
            initialiserCollegues();
            boolean historique = FILTRE_TOUS.equals(cmbFiltre.getSelectedItem());
            prets = historique
                    ? session.getPretsDeLUtilisateur(utilisateurId)
                    : session.getPretsDuJourDeLUtilisateur(utilisateurId);
            modele.setRowCount(0);
            for (PretMonnaie p : prets) {
                modele.addRow(new Object[] {
                        p.getId(),
                        p.getDatePret().format(FORMAT_DATE),
                        nom(p.getPreteurId()),
                        nom(p.getEmprunteurId()),
                        formaterMontant(p.getMontant()),
                        p.isEstRembourse() ? STATUT_REMBOURSE : STATUT_NON_REMBOURSE,
                        p.getDateRemboursement() == null ? "—" : p.getDateRemboursement().format(FORMAT_DATE)
                });
            }
        } catch (RuntimeException ex) {
            prets = List.of();
            modele.setRowCount(0);
            erreur(ex);
        }
        alerte.refresh();
    }

    /**
     * Reconstruit les listes déroulantes de collègues en conservant les sélections.
     * Par défaut : prêteur = réparateur connecté, emprunteur = premier collègue différent.
     */
    private void initialiserCollegues() {
        List<Collegue> liste = collegues == null ? null : collegues.get();
        if (liste == null) {
            liste = List.of();
        }
        Long idPreteurAvant = selectionId(cmbPreteur);
        Long idEmprunteurAvant = selectionId(cmbEmprunteur);

        noms.clear();
        cmbPreteur.removeAllItems();
        cmbEmprunteur.removeAllItems();

        Collegue courant = null;
        for (Collegue c : liste) {
            if (c == null || c.id() == null) {
                continue;
            }
            noms.put(c.id(), c.toString());
            cmbPreteur.addItem(c);
            cmbEmprunteur.addItem(c);
            if (utilisateurId.equals(c.id())) {
                courant = c;
            }
        }

        Long idPreteur = idPreteurAvant != null ? idPreteurAvant : (courant != null ? courant.id() : null);
        if (idPreteur == null && cmbPreteur.getItemCount() > 0) {
            idPreteur = cmbPreteur.getItemAt(0).id();
        }
        selectionner(cmbPreteur, idPreteur);

        Long idEmprunteur = idEmprunteurAvant;
        if (idEmprunteur == null || idEmprunteur.equals(idPreteur)) {
            idEmprunteur = premierIdDifferentDe(cmbEmprunteur, idPreteur);
        }
        selectionner(cmbEmprunteur, idEmprunteur);
    }

    private static Long selectionId(JComboBox<Collegue> combo) {
        Collegue selectionne = (Collegue) combo.getSelectedItem();
        return selectionne == null ? null : selectionne.id();
    }

    private static Long premierIdDifferentDe(JComboBox<Collegue> combo, Long idAExclure) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Collegue c = combo.getItemAt(i);
            if (c != null && c.id() != null && !c.id().equals(idAExclure)) {
                return c.id();
            }
        }
        return null;
    }

    private static void selectionner(JComboBox<Collegue> combo, Long id) {
        if (id == null) {
            combo.setSelectedIndex(-1);
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            Collegue c = combo.getItemAt(i);
            if (c != null && id.equals(c.id())) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.setSelectedIndex(-1);
    }

    private String nom(Long id) {
        return noms.getOrDefault(id, "Réparateur #" + id);
    }

    private void creerPret() {
        Collegue preteur = (Collegue) cmbPreteur.getSelectedItem();
        Collegue emprunteur = (Collegue) cmbEmprunteur.getSelectedItem();
        if (preteur == null || emprunteur == null) {
            JOptionPane.showMessageDialog(this,
                    "Sélectionne le prêteur et l'emprunteur.", "Prêt de monnaie", JOptionPane.WARNING_MESSAGE);
            return;
        }
        BigDecimal montant;
        try {
            montant = new BigDecimal(txtMontant.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Montant invalide : " + txtMontant.getText(), "Erreur", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            session.creerPret(preteur.id(), emprunteur.id(), montant);
            txtMontant.setText("0.00");
            charger();
        } catch (RuntimeException ex) {
            erreur(ex);
            charger();
        }
    }

    private void rembourserPret() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionne un prêt dans le tableau.");
            return;
        }
        PretMonnaie pret = prets.get(table.convertRowIndexToModel(ligne));
        if (pret.isEstRembourse()) {
            JOptionPane.showMessageDialog(this, "Ce prêt est déjà remboursé.",
                    "Information", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Marquer comme remboursé le prêt #" + pret.getId() + " de "
                        + formaterMontant(pret.getMontant()) + " DH ("
                        + nom(pret.getPreteurId()) + " → " + nom(pret.getEmprunteurId()) + ") ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            session.rembourserPret(utilisateurId, pret.getId());
            charger();
        } catch (RuntimeException ex) {
            erreur(ex);
            charger();
        }
    }

    private static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0,00";
        }
        return montant.setScale(2).toPlainString().replace('.', ',');
    }

    private void erreur(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    // ------------------------------------------------------------------ accès pour les tests

    int nombreDeLignes() {
        return modele.getRowCount();
    }

    String valeurCellule(int ligne, int colonne) {
        Object valeur = modele.getValueAt(ligne, colonne);
        return valeur == null ? null : valeur.toString();
    }

    LoanAlertBanner bandeau() {
        return alerte;
    }

    void choisirFiltre(String filtre) {
        cmbFiltre.setSelectedItem(filtre);
    }

    /** Colore le statut : rouge si le prêt n'est pas remboursé, vert s'il est soldé. */
    private static class RendererStatut extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selectionnee,
                                                       boolean focus, int ligne, int colonne) {
            Component c = super.getTableCellRendererComponent(table, valeur, selectionnee, focus, ligne, colonne);
            if (!selectionnee) {
                boolean rembourse = STATUT_REMBOURSE.equals(valeur);
                c.setForeground(rembourse ? VERT : ROUGE);
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            }
            return c;
        }
    }
}
