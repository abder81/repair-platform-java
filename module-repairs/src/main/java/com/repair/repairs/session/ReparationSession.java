package com.repair.repairs.session;

import com.repair.core.enums.EtatReparation;
import com.repair.core.enums.TypeMouvement;
import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;

public class ReparationSession {

	private final EntityManagerFactory emf;
	private final CaisseCreditor caisseCreditor;
	private final EtatCalculator etatCalculator;

	public ReparationSession(EntityManagerFactory emf) {
		this(emf, (em, uid, montant, type, ref) -> {}, new EtatCalculator());
	}

	public ReparationSession(EntityManagerFactory emf, CaisseCreditor caisseCreditor) {
		this(emf, caisseCreditor, new EtatCalculator());
	}

	public ReparationSession(
			EntityManagerFactory emf,
			CaisseCreditor caisseCreditor,
			EtatCalculator etatCalculator) {
		this.emf = emf;
		this.caisseCreditor = caisseCreditor != null
				? caisseCreditor
						: (em, uid, montant, type, ref) -> {};
						this.etatCalculator = etatCalculator != null ? etatCalculator : new EtatCalculator();
	}

	public String genererCodeReparation(EntityManager em) {
		int year = LocalDate.now().getYear();
		Long count = em.createQuery("SELECT COUNT(r) FROM Reparation r", Long.class)
				.getSingleResult();
		long nextNumber = (count != null ? count : 0L) + 1L;
		String candidate;
		do {
			candidate = String.format(Locale.ROOT, "REP-%d-%03d", year, nextNumber++);
			Long exists = em.createQuery(
					"SELECT COUNT(r) FROM Reparation r WHERE r.codeReparation = :code",
					Long.class)
					.setParameter("code", candidate)
					.getSingleResult();
			if (exists == 0L) {
				return candidate;
			}
		} while (true);
	}

	public void recalculerMontants(Reparation reparation) {
		BigDecimal total = BigDecimal.ZERO;
		if (reparation.getAppareils() != null) {
			for (Appareil app : reparation.getAppareils()) {
				if (app.getEtat() == EtatReparation.ANNULE) {
					continue;
				}
				BigDecimal prix = app.getPrix() != null ? app.getPrix() : BigDecimal.ZERO;
				total = total.add(prix);
			}
		}
		BigDecimal avance = reparation.getAvance() != null ? reparation.getAvance() : BigDecimal.ZERO;
		if (avance.compareTo(BigDecimal.ZERO) < 0) {
			throw new BusinessException("L'avance ne peut pas être négative.");
		}
		BigDecimal soldeEncaisse = reparation.getSoldeEncaisse() != null
				? reparation.getSoldeEncaisse()
				: BigDecimal.ZERO;
		if (soldeEncaisse.compareTo(BigDecimal.ZERO) < 0) {
			throw new BusinessException("Le solde encaissé ne peut pas être négatif.");
		}
		BigDecimal dejaPaye = avance.add(soldeEncaisse);
		BigDecimal restant = total.subtract(dejaPaye);
		if (restant.compareTo(BigDecimal.ZERO) < 0) {
			restant = BigDecimal.ZERO;
		}
		reparation.setMontantTotal(total);
		reparation.setRestant(restant);
	}

	/**
	 * Règle propre à la création : l'avance initiale ne peut pas dépasser le total.
	 * Lors d'un changement d'état ultérieur, un trop-perçu est autorisé (restant ramené à 0).
	 */
	void verifierAvanceCreation(Reparation reparation) {
		if (reparation.getAvance().compareTo(reparation.getMontantTotal()) > 0) {
			throw new BusinessException("L'avance ne peut pas dépasser le montant total.");
		}
	}

	public EtatReparation recalculerEtatGlobal(Reparation reparation) {
		List<EtatReparation> etats = reparation.getAppareils() == null
				? List.of()
						: reparation.getAppareils().stream()
						.map(Appareil::getEtat)
						.collect(Collectors.toList());
		EtatReparation global = etatCalculator.global(etats);
		reparation.setEtatGlobal(global);
		return global;
	}

	private void validerEtNormaliserAppareil(Appareil app) {
		if (app == null) {
			throw new BusinessException("Un appareil de la liste est manquant.");
		}
		if (app.getType() == null || app.getType().trim().isEmpty()) {
			throw new BusinessException("Le type de l'appareil est obligatoire.");
		}
		if (app.getPanne() == null || app.getPanne().trim().isEmpty()) {
			throw new BusinessException("La panne (cause) de l'appareil est obligatoire.");
		}
		if (app.getPrix() == null) {
			throw new BusinessException("Le coût (prix) de l'appareil est obligatoire.");
		}
		if (app.getPrix().compareTo(BigDecimal.ZERO) < 0) {
			throw new BusinessException("Le coût (prix) de l'appareil ne peut pas être négatif.");
		}

		app.setType(app.getType().trim());
		app.setPanne(app.getPanne().trim());
		// La marque n'est pas exigée par le cahier des charges. On enregistre une chaîne vide
		// pour rester compatible avec la colonne NOT NULL sans supprimer le champ.
		app.setMarque(app.getMarque() == null ? "" : app.getMarque().trim());
		// À la création, chaque appareil démarre toujours EN_COURS.
		app.setEtat(EtatReparation.EN_COURS);
	}

	public Optional<Reparation> findByCode(String code) {
		if (code == null || code.isBlank()) {
			return Optional.empty();
		}
		EntityManager em = emf.createEntityManager();
		try {
			return em.createQuery(
					"SELECT DISTINCT r FROM Reparation r "
							+ "LEFT JOIN FETCH r.appareils "
							+ "WHERE r.codeReparation = :code",
							Reparation.class)
					.setParameter("code", code.trim())
					.getResultStream()
					.findFirst();
		} finally {
			em.close();
		}
	}

	public Reparation creerReparation(
			String nomClient,
			String telClient,
			BigDecimal avance,
			Long reparateurId,
			List<Appareil> appareils) {

		if (nomClient == null || nomClient.isBlank()) {
			throw new BusinessException("Le nom du client est obligatoire.");
		}
		if (telClient == null || telClient.isBlank()) {
			throw new BusinessException("Le téléphone du client est obligatoire.");
		}
		if (reparateurId == null) {
			throw new BusinessException("Le réparateur est obligatoire.");
		}
		if (appareils == null || appareils.isEmpty()) {
			throw new BusinessException("Ajoutez au moins un appareil au dossier.");
		}
		for (Appareil app : appareils) {
			validerEtNormaliserAppareil(app);
		}

		EntityManager em = emf.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();

			Reparation reparation = new Reparation();
			reparation.setCodeReparation(genererCodeReparation(em));
			reparation.setNomClient(nomClient.trim());
			reparation.setTelClient(telClient.trim());
			reparation.setAvance(avance != null ? avance : BigDecimal.ZERO);
			reparation.setReparateurId(reparateurId);

			for (Appareil app : appareils) {
				reparation.addAppareil(app);
			}

			recalculerMontants(reparation);
			verifierAvanceCreation(reparation);
			recalculerEtatGlobal(reparation);

			em.persist(reparation);
			em.flush();

			if (reparation.getAvance().compareTo(BigDecimal.ZERO) > 0) {
				caisseCreditor.crediter(
						em,
						reparation.getReparateurId(),
						reparation.getAvance(),
						TypeMouvement.AVANCE,
						reparation.getCodeReparation());
			}

			tx.commit();
			return reparation;
		} catch (RuntimeException ex) {
			if (tx.isActive()) {
				tx.rollback();
			}
			throw ex;
		} finally {
			em.close();
		}
	}

	public List<Reparation> listerReparations() {
		EntityManager em = emf.createEntityManager();
		try {
			return em.createQuery(
					"SELECT DISTINCT r FROM Reparation r "
							+ "LEFT JOIN FETCH r.appareils "
							+ "ORDER BY r.dateCreation DESC",
							Reparation.class)
					.getResultList();
		} finally {
			em.close();
		}
	}

	public Reparation mettreAJourEtatAppareil(Long reparationId, Long appareilId, EtatReparation nouvelEtat) {
		if (nouvelEtat == null) {
			throw new BusinessException("L'état de l'appareil est obligatoire.");
		}
		EntityManager em = emf.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();

			Reparation reparation = em.createQuery(
					"SELECT r FROM Reparation r LEFT JOIN FETCH r.appareils WHERE r.id = :id",
					Reparation.class)
					.setParameter("id", reparationId)
					.getResultStream()
					.findFirst()
					.orElseThrow(() -> new ResourceNotFoundException("Réparation introuvable."));

			Appareil cible = reparation.getAppareils().stream()
					.filter(a -> a.getId().equals(appareilId))
					.findFirst()
					.orElseThrow(() -> new ResourceNotFoundException("Appareil introuvable."));

			cible.setEtat(nouvelEtat);
			recalculerMontants(reparation);
			recalculerEtatGlobal(reparation);

			tx.commit();
			return reparation;
		} catch (RuntimeException ex) {
			if (tx.isActive()) {
				tx.rollback();
			}
			throw ex;
		} finally {
			em.close();
		}
	}

	public Reparation encaisserSolde(Long reparationId) {
		EntityManager em = emf.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();

			Reparation reparation = em.createQuery(
					"SELECT r FROM Reparation r LEFT JOIN FETCH r.appareils WHERE r.id = :id",
					Reparation.class)
					.setParameter("id", reparationId)
					.getResultStream()
					.findFirst()
					.orElseThrow(() -> new ResourceNotFoundException("Réparation introuvable."));

			if (reparation.getEtatGlobal() == EtatReparation.ANNULE) {
				throw new BusinessException("Impossible d'encaisser le solde d'un dossier annulé.");
			}

			BigDecimal restant = reparation.getRestant() != null ? reparation.getRestant() : BigDecimal.ZERO;
			if (restant.compareTo(BigDecimal.ZERO) <= 0) {
				throw new BusinessException("Aucun solde restant à encaisser.");
			}

			BigDecimal soldeEncaisse = reparation.getSoldeEncaisse() != null
					? reparation.getSoldeEncaisse()
					: BigDecimal.ZERO;
			reparation.setSoldeEncaisse(soldeEncaisse.add(restant));
			reparation.setRestant(BigDecimal.ZERO);
			em.flush();

			if (reparation.getReparateurId() != null) {
				caisseCreditor.crediter(
						em,
						reparation.getReparateurId(),
						restant,
						TypeMouvement.SOLDE,
						reparation.getCodeReparation());
			}

			tx.commit();
			return reparation;
		} catch (RuntimeException ex) {
			if (tx.isActive()) {
				tx.rollback();
			}
			throw ex;
		} finally {
			em.close();
		}
	}
}