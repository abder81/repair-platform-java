package com.repair.tracking.session;

import com.repair.core.exception.BusinessException;
import com.repair.core.exception.ResourceNotFoundException;
import com.repair.repairs.dao.Reparation;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;

public class TrackingSession {

	private static final String FIND_BY_CODE_JPQL =
			"SELECT DISTINCT r FROM Reparation r "
					+ "LEFT JOIN FETCH r.appareils "
					+ "WHERE r.codeReparation = :code";

	private final EntityManagerFactory emf;

	public TrackingSession(EntityManagerFactory emf) {
		this.emf = emf;
	}

	public Reparation findByCodeReparation(String code) {
		if (code == null || code.isBlank()) {
			throw new BusinessException("Le code de réparation est obligatoire.");
		}
		String codeNormalise = code.trim();

		EntityManager em = emf.createEntityManager();
		try {
			List<Reparation> resultats = em.createQuery(FIND_BY_CODE_JPQL, Reparation.class)
					.setParameter("code", codeNormalise)
					.getResultList();

			if (resultats.isEmpty()) {
				throw new ResourceNotFoundException(
						"Aucune réparation trouvée pour le code : " + codeNormalise);
			}
			return resultats.get(0);
		} finally {
			em.close();
		}
	}
}
