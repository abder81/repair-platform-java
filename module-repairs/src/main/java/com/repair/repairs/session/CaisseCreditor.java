package com.repair.repairs.session;

import com.repair.core.enums.TypeMouvement;
import java.math.BigDecimal;
import javax.persistence.EntityManager;

@FunctionalInterface
public interface CaisseCreditor {
	void crediter(
			EntityManager em,
			Long reparateurId,
			BigDecimal montant,
			TypeMouvement typeMouvement,
			String referenceCode);
}
