package com.repair.repairs.session;

import static com.repair.core.enums.EtatReparation.ANNULE;
import static com.repair.core.enums.EtatReparation.BLOQUE;
import static com.repair.core.enums.EtatReparation.EN_COURS;
import static com.repair.core.enums.EtatReparation.LIVRE;
import static com.repair.core.enums.EtatReparation.TERMINE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.repair.core.enums.EtatReparation;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class EtatCalculatorTest {

	private final EtatCalculator calculator = new EtatCalculator();

	@Test
	void liste_vide_ou_nulle_donne_EN_COURS() {
		assertEquals(EN_COURS, calculator.global(List.of()));
		assertEquals(EN_COURS, calculator.global(null));
	}

	static Stream<Arguments> cas() {
		return Stream.of(
				// Un seul appareil
				Arguments.of("un seul EN_COURS", List.of(EN_COURS), EN_COURS),
				Arguments.of("un seul BLOQUE", List.of(BLOQUE), BLOQUE),
				Arguments.of("un seul TERMINE", List.of(TERMINE), TERMINE),
				Arguments.of("un seul LIVRE", List.of(LIVRE), LIVRE),
				Arguments.of("un seul ANNULE", List.of(ANNULE), ANNULE),

				// Priorite 1 : tous ANNULE
				Arguments.of("tous ANNULE", List.of(ANNULE, ANNULE), ANNULE),

				// Priorite 2 : tous LIVRE
				Arguments.of("tous LIVRE", List.of(LIVRE, LIVRE), LIVRE),

				// Priorite 3 : tous TERMINE ou LIVRE avec au moins 1 TERMINE
				Arguments.of("TERMINE + LIVRE", List.of(TERMINE, LIVRE), TERMINE),
				Arguments.of("TERMINE + LIVRE + LIVRE", List.of(TERMINE, LIVRE, LIVRE), TERMINE),

				// Priorite 4 : au moins 1 BLOQUE
				Arguments.of("BLOQUE + TERMINE", List.of(BLOQUE, TERMINE), BLOQUE),
				Arguments.of("BLOQUE + LIVRE", List.of(BLOQUE, LIVRE), BLOQUE),
				Arguments.of("BLOQUE + EN_COURS", List.of(BLOQUE, EN_COURS), BLOQUE),
				Arguments.of("TERMINE + LIVRE + BLOQUE", List.of(TERMINE, LIVRE, BLOQUE), BLOQUE),

				// Priorite 5 : sinon EN_COURS
				Arguments.of("EN_COURS + TERMINE", List.of(EN_COURS, TERMINE), EN_COURS),
				Arguments.of("EN_COURS + LIVRE", List.of(EN_COURS, LIVRE), EN_COURS),
				Arguments.of("EN_COURS + BLOQUE", List.of(EN_COURS, BLOQUE), BLOQUE),

				// Les ANNULE sont ignores s'il reste au moins un appareil non annule
				Arguments.of("TERMINE + ANNULE", List.of(TERMINE, ANNULE), TERMINE),
				Arguments.of("LIVRE + ANNULE", List.of(LIVRE, ANNULE), LIVRE),
				Arguments.of("TERMINE + LIVRE + ANNULE", List.of(TERMINE, LIVRE, ANNULE), TERMINE),
				Arguments.of("BLOQUE + ANNULE", List.of(BLOQUE, ANNULE), BLOQUE),
				Arguments.of("EN_COURS + ANNULE", List.of(EN_COURS, ANNULE), EN_COURS),
				Arguments.of("TERMINE + BLOQUE + ANNULE", List.of(TERMINE, BLOQUE, ANNULE), BLOQUE),
				Arguments.of("LIVRE + LIVRE + ANNULE", List.of(LIVRE, LIVRE, ANNULE), LIVRE),
				Arguments.of("ANNULE + ANNULE + TERMINE", List.of(ANNULE, ANNULE, TERMINE), TERMINE)
		);
	}

	@ParameterizedTest(name = "{0} -> {2}")
	@MethodSource("cas")
	void calcule_etat_global(String description, List<EtatReparation> etats, EtatReparation attendu) {
		assertEquals(attendu, calculator.global(etats));
	}
}
