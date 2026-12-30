# module-loans-devops — Prêts de monnaie entre réparateurs

Module 5 (Ihab) de la plateforme de gestion d'atelier de réparation.

Package racine : `com.repair.loans` — architecture en 3 packages :

```
module-loans-devops/src/main/java/com/repair/loans/
├── dao/
│   ├── PretMonnaie.java        @Entity : table pret_monnaie
│   └── PretMonnaieDao.java     requêtes JPQL (lecture / recherche)
├── session/
│   ├── LoanSession.java        règles métier + transactions JPA
│   └── Collegue.java           record (id, nom) pour les listes déroulantes
└── presentation/
    ├── LoanPanel.java          écran de gestion des prêts
    └── LoanAlertBanner.java    bandeau d'alerte rouge réutilisable
```

## Règles métier implémentées

| Règle | Implémentation |
|---|---|
| Prêteur ≠ emprunteur | `LoanSession.creerPret` lève `BusinessException` si `preteurId.equals(emprunteurId)` |
| Montant strictement positif | `LoanSession.creerPret` refuse `null`, `<= 0`, plus de 2 décimales ou > `9 999 999 999.99` DH |
| Un prêt = deux réparateurs | `PretMonnaie(preteurId, emprunteurId, montant, datePret, estRembourse = false)` |
| Remboursement unique | `LoanSession.rembourserPret(acteurId, pretId)` : seul le prêteur ou l'emprunteur peut solder ; un prêt déjà soldé lève `BusinessException` |
| Alerte fin de journée | `LoanSession.getUnsettledLoansForToday()` : tous les prêts encore non remboursés (créés aujourd'hui ou lors d'un jour précédent) ; variante par réparateur `getUnsettledLoansForToday(utilisateurId)` |
| Bandeau rouge réutilisable | `LoanAlertBanner` : visible uniquement s'il reste au moins un prêt non remboursé, masqué quand tout est soldé |

Tous les montants utilisent `BigDecimal` (colonne `NUMERIC(12, 2)`).

## API principale

```java
LoanSession loanSession = new LoanSession(entityManagerFactory);

// Créer un prêt (non remboursé) : prêteur Ihab (id 1) -> emprunteur Saad (id 2), 20 DH
PretMonnaie pret = loanSession.creerPret(1L, 2L, new BigDecimal("20.00"));

// Rembourser (l'acteur doit être le prêteur ou l'emprunteur)
loanSession.rembourserPret(2L, pret.getId());

// Prêts non remboursés (alerte fin de journée)
List<PretMonnaie> tous      = loanSession.getUnsettledLoansForToday();
List<PretMonnaie> deIhab    = loanSession.getUnsettledLoansForToday(1L);

// Listes pour l'écran
List<PretMonnaie> duJour    = loanSession.getPretsDuJourDeLUtilisateur(1L);
List<PretMonnaie> historique = loanSession.getPretsDeLUtilisateur(1L);
```

Exceptions utilisées (de `repair-core-api`) :

- `BusinessException` : validation (identifiants nuls, prêteur = emprunteur, montant invalide, prêt déjà remboursé) ;
- `AccessDeniedException` : remboursement tenté par un réparateur étranger au prêt ;
- `ResourceNotFoundException` : prêt introuvable.

## Intégration dans `repair-app-runner`

```java
LoanSession loanSession = new LoanSession(emf);

// Écran complet du réparateur connecté (id issu du module auth)
LoanPanel loanPanel = new LoanPanel(loanSession, utilisateur.getId(), () -> listeDesCollegues);

// Ou seulement le bandeau d'alerte à placer dans un tableau de bord existant
LoanAlertBanner alerte = new LoanAlertBanner(loanSession, utilisateur.getId());
tableauDeBord.add(alerte, BorderLayout.NORTH);
// appeler alerte.refresh() après toute opération sur les prêts
// new LoanAlertBanner(loanSession) surveille les prêts de tous les réparateurs (vue propriétaire)
```

`listeDesCollegues` est une `List<Collegue>` (`new Collegue(id, nom)`) fournie par le module auth
(`Utilisateur.getId()` / `getPrenom()` + `getNom()`).

### Choix de conception : identifiants plutôt que `@ManyToOne Utilisateur`

Comme les modules `module-repairs` et `module-cash-commission`, l'entité stocke
`preteurId` / `emprunteurId` (`Long`) et non des références `@ManyToOne Utilisateur`.
Cela évite une dépendance circulaire avec `module-auth-shop` (non encore fusionné) et permet
au module de compiler et d'être testé de façon autonome. Le branchage vers les utilisateurs
se fait dans `LoanPanel` via `Supplier<List<Collegue>>`.

## Base de données

Hibernate crée automatiquement la table `pret_monnaie` (`hibernate.hbm2ddl.auto=update`) :

| Colonne | Type | Contraintes |
|---|---|---|
| `id` | BIGINT | PK, auto-increment |
| `preteur_id` | BIGINT | NOT NULL |
| `emprunteur_id` | BIGINT | NOT NULL |
| `montant` | NUMERIC(12, 2) | NOT NULL |
| `date_pret` | DATETIME | NOT NULL |
| `est_rembourse` | BOOLEAN | NOT NULL |
| `date_remboursement` | DATETIME | NULL |

L'entité `com.repair.loans.dao.PretMonnaie` est déjà déclarée dans
`repair-app-runner/src/main/resources/META-INF/persistence.xml` (unité `RepairPU`).

## Tests

Tests JUnit 5 + H2 en mémoire (autonomes, aucune base externe requise) :

- `LoanSessionTest` : création, validations, remboursement, droits, alerte fin de journée, historique ;
- `LoanPresentationTest` : bandeau d'alerte (affichage / masquage / total), `LoanPanel` (lignes, filtres, rafraîchissement).

```bash
mvn -pl module-loans-devops -am test
```

Résultat : 37 tests, 0 échec.
