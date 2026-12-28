package com.repair.repairs.session;

import com.repair.core.enums.EtatReparation;
import java.util.Collection;

public class EtatCalculator {

	public EtatReparation global(Collection<EtatReparation> etats) {
		if (etats == null || etats.isEmpty()) {
			return EtatReparation.EN_COURS;
		}

		boolean allAnnule = true;
		boolean allLivre = true;
		boolean allTermineOrLivre = true;
		boolean hasTermine = false;
		boolean hasBloque = false;

		for (EtatReparation raw : etats) {
			EtatReparation etat = raw != null ? raw : EtatReparation.EN_COURS;
			if (etat != EtatReparation.ANNULE) {
				allAnnule = false;
			}
			if (etat != EtatReparation.LIVRE) {
				allLivre = false;
			}
			if (etat != EtatReparation.TERMINE && etat != EtatReparation.LIVRE) {
				allTermineOrLivre = false;
			}
			if (etat == EtatReparation.TERMINE) {
				hasTermine = true;
			}
			if (etat == EtatReparation.BLOQUE) {
				hasBloque = true;
			}
		}

		if (allAnnule) {
			return EtatReparation.ANNULE;
		}
		if (allLivre) {
			return EtatReparation.LIVRE;
		}
		if (allTermineOrLivre && hasTermine) {
			return EtatReparation.TERMINE;
		}
		if (hasBloque) {
			return EtatReparation.BLOQUE;
		}
		return EtatReparation.EN_COURS;
	}
}
