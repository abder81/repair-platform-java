package com.repair.loans.presentation;

import com.repair.loans.dao.PretMonnaie;
import com.repair.loans.session.LoanSession;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Bandeau d'alerte rouge réutilisable signalant les prêts de monnaie non remboursés
 * à la fin de la journée.
 *
 * <p>Utilisation dans n'importe quel tableau de bord :</p>
 * <pre>{@code
 * LoanAlertBanner alerte = new LoanAlertBanner(loanSession, reparateurId); // ou (loanSession) pour tous
 * tableauDeBord.add(alerte, BorderLayout.NORTH);
 * // après chaque opération : alerte.refresh();
 * }</pre>
 *
 * <p>Le bandeau est visible uniquement lorsqu'au moins un prêt reste non remboursé ;
 * il se masque automatiquement quand tout est soldé.</p>
 */
public class LoanAlertBanner extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Rouge d'alerte lisible (contraste blanc). */
    public static final Color FOND_ALERTE = new Color(198, 40, 40);

    private final LoanSession session;
    /** {@code null} = surveillance de tous les prêts (vue propriétaire). */
    private final Long utilisateurId;

    private final JLabel icone = new JLabel("\u26A0");
    private final JLabel message = new JLabel();

    /** Bandeau global : surveille les prêts non remboursés de tous les réparateurs. */
    public LoanAlertBanner(LoanSession session) {
        this(session, null);
    }

    /**
     * @param session       session des prêts
     * @param utilisateurId réparateur à surveiller (prêteur ou emprunteur) ;
     *                      {@code null} = tous les réparateurs
     */
    public LoanAlertBanner(LoanSession session, Long utilisateurId) {
        super(new BorderLayout(10, 0));
        if (session == null) {
            throw new IllegalArgumentException("LoanSession obligatoire.");
        }
        this.session = session;
        this.utilisateurId = utilisateurId;

        setOpaque(true);
        setBackground(FOND_ALERTE);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        icone.setForeground(Color.WHITE);
        icone.setFont(icone.getFont().deriveFont(Font.BOLD, 20f));
        message.setForeground(Color.WHITE);
        message.setFont(message.getFont().deriveFont(Font.BOLD, 14f));

        add(icone, BorderLayout.WEST);
        add(message, BorderLayout.CENTER);

        refresh();
    }

    /**
     * Recharge les prêts non remboursés depuis la base et met à jour la visibilité
     * et le texte du bandeau. À appeler après chaque création ou remboursement de prêt.
     */
    public void refresh() {
        try {
            List<PretMonnaie> nonRembourses = utilisateurId == null
                    ? session.getUnsettledLoansForToday()
                    : session.getUnsettledLoansForToday(utilisateurId);
            if (nonRembourses.isEmpty()) {
                message.setText("");
                setVisible(false);
            } else {
                BigDecimal total = BigDecimal.ZERO;
                for (PretMonnaie pret : nonRembourses) {
                    total = total.add(pret.getMontant());
                }
                message.setText("Alerte fin de journée : " + nonRembourses.size()
                        + " prêt(s) de monnaie non remboursé(s) — total " + formaterMontant(total) + " DH");
                setVisible(true);
            }
        } catch (RuntimeException ex) {
            message.setText("Vérification des prêts impossible : " + ex.getMessage());
            setVisible(true);
        }
        revalidate();
        if (getParent() != null) {
            getParent().revalidate();
            getParent().repaint();
        }
    }

    /** Montant au format français : « 30,50 ». */
    private static String formaterMontant(BigDecimal montant) {
        return montant.setScale(2).toPlainString().replace('.', ',');
    }

    /** Texte actuellement affiché par le bandeau (utile aux tests). */
    String texteAffiche() {
        return message.getText();
    }
}
