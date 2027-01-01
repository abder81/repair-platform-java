package com.repair.tracking.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repair.core.enums.EtatReparation;
import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.repairs.dao.Appareil;
import com.repair.repairs.dao.Reparation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TrackingSessionTest {

	private static EntityManagerFactory emfReel;
	private static EntityManagerFactory emfSurveille;
	private static final List<EntityManager> entityManagersCrees = new ArrayList<>();

	private TrackingSession trackingSession;

	@BeforeEach
	void setUp() {
		if (emfReel == null) {
			emfReel = Persistence.createEntityManagerFactory("TrackingTestPU");
			emfSurveille = creerEmfSurveille(emfReel, entityManagersCrees);
		}
		entityManagersCrees.clear();
		viderBase();
		trackingSession = new TrackingSession(emfSurveille);
	}

	@AfterAll
	static void tearDownClass() {
		if (emfReel != null && emfReel.isOpen()) {
			emfReel.close();
		}
	}

	@Test
	void codeExistant_retourneDossierCompletEtAppareilsCharges() {
		insererDossierExistant();

		Reparation trouvee = trackingSession.findByCodeReparation("REP-2026-001");

		assertNotNull(trouvee);
		assertEquals("REP-2026-001", trouvee.getCodeReparation());
		assertEquals(EtatReparation.BLOQUE, trouvee.getEtatGlobal());
		assertEquals(0, new BigDecimal("200.00").compareTo(trouvee.getAvance()));
		assertEquals(0, new BigDecimal("900.00").compareTo(trouvee.getRestant()));
		assertEquals(0, new BigDecimal("1100.00").compareTo(trouvee.getMontantTotal()));

		assertEquals(2, trouvee.getAppareils().size());
		List<String> types = trouvee.getAppareils().stream().map(Appareil::getType).toList();
		assertTrue(types.contains("PC"));
		assertTrue(types.contains("Téléphone"));
		for (Appareil appareil : trouvee.getAppareils()) {
			assertNotNull(appareil.getPrix());
		}

		verifierTousLesEntityManagersFermes(1);
	}

	@Test
	void codeExistantAvecEspaces_autour_estNormaliseEtTrouve() {
		insererDossierExistant();

		Reparation trouvee = trackingSession.findByCodeReparation("   REP-2026-001   ");

		assertEquals("REP-2026-001", trouvee.getCodeReparation());
		assertEquals(2, trouvee.getAppareils().size());
		verifierTousLesEntityManagersFermes(1);
	}

	@Test
	void codeIntrouvable_leveResourceNotFoundEtFermeEntityManager() {
		insererDossierExistant();

		ResourceNotFoundException ex = assertThrows(
				ResourceNotFoundException.class,
				() -> trackingSession.findByCodeReparation("REP-9999-999"));

		assertTrue(ex.getMessage().contains("REP-9999-999"));
		verifierTousLesEntityManagersFermes(1);
	}

	@ParameterizedTest
	@NullSource
	@EmptySource
	@ValueSource(strings = {"   ", "\t  ", "\n\t"})
	void codeVideOuNull_leveBusinessExceptionSansOuvrirEntityManager(String codeInvalide) {
		BusinessException ex = assertThrows(
				BusinessException.class,
				() -> trackingSession.findByCodeReparation(codeInvalide));

		assertNotNull(ex.getMessage());
		assertFalse(ex instanceof ResourceNotFoundException);
		assertTrue(entityManagersCrees.isEmpty(),
				"Aucun EntityManager ne doit être ouvert pour un code vide");
	}

	@Test
	void lectureSeule_neModifiePasLesDonneesEnBase() {
		insererDossierExistant();

		Reparation trouvee = trackingSession.findByCodeReparation("REP-2026-001");
		trouvee.setEtatGlobal(EtatReparation.LIVRE);
		trouvee.getAppareils().get(0).setEtat(EtatReparation.LIVRE);

		Reparation relue = trackingSession.findByCodeReparation("REP-2026-001");
		assertEquals(EtatReparation.BLOQUE, relue.getEtatGlobal());
		assertEquals(2, relue.getAppareils().size());
		verifierTousLesEntityManagersFermes(2);
	}

	private static void verifierTousLesEntityManagersFermes(int nombreAttendu) {
		assertEquals(nombreAttendu, entityManagersCrees.size());
		for (EntityManager em : entityManagersCrees) {
			assertFalse(em.isOpen(), "Chaque EntityManager doit être fermé après l'appel");
		}
	}

	private static void viderBase() {
		EntityManager em = emfReel.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();
			em.createQuery("DELETE FROM Appareil").executeUpdate();
			em.createQuery("DELETE FROM Reparation").executeUpdate();
			tx.commit();
		} finally {
			em.close();
		}
	}

	private static void insererDossierExistant() {
		EntityManager em = emfReel.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();

			Reparation reparation = new Reparation();
			reparation.setCodeReparation("REP-2026-001");
			reparation.setNomClient("Client Test");
			reparation.setTelClient("0600000000");
			reparation.setAvance(new BigDecimal("200.00"));
			reparation.setSoldeEncaisse(BigDecimal.ZERO);
			reparation.setMontantTotal(new BigDecimal("1100.00"));
			reparation.setRestant(new BigDecimal("900.00"));
			reparation.setEtatGlobal(EtatReparation.BLOQUE);

			Appareil a1 = new Appareil("PC", "Dell", "Écran cassé",
					new BigDecimal("800.00"), EtatReparation.EN_COURS);
			Appareil a2 = new Appareil("Téléphone", "Samsung", "Batterie HS",
					new BigDecimal("300.00"), EtatReparation.BLOQUE);
			reparation.addAppareil(a1);
			reparation.addAppareil(a2);

			em.persist(reparation);
			tx.commit();
		} catch (RuntimeException ex) {
			if (tx.isActive()) {
				tx.rollback();
			}
			throw ex;
		} finally {
			em.close();
		}
	}

	private static EntityManagerFactory creerEmfSurveille(
			EntityManagerFactory delegate, List<EntityManager> crees) {
		InvocationHandler handler = (_, method, args) -> {
			if ("createEntityManager".equals(method.getName())) {
				EntityManager em = (EntityManager) invoker(method, delegate, args);
				crees.add(em);
				return em;
			}
			return invoker(method, delegate, args);
		};
		return (EntityManagerFactory) Proxy.newProxyInstance(
				EntityManagerFactory.class.getClassLoader(),
				new Class<?>[]{EntityManagerFactory.class},
				handler);
	}

	private static Object invoker(Method method, Object target, Object[] args) throws Throwable {
		try {
			return method.invoke(target, args);
		} catch (java.lang.reflect.InvocationTargetException e) {
			throw e.getCause();
		}
	}
}
