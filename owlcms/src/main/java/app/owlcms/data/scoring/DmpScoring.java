/*******************************************************************************
 * Copyright © 2009-present Jean-François Lamy
 *
 * Licensed under the Non-Profit Open Software License version 3.0  ("NPOSL-3.0")
 * License text at https://opensource.org/licenses/NPOSL-3.0
 *******************************************************************************/
package app.owlcms.data.scoring;

import java.math.BigDecimal;
import java.math.RoundingMode;

import app.owlcms.data.athlete.Athlete;
import app.owlcms.data.athlete.Gender;

/** Points for a round of the Polish Team Championships. */
public final class DmpScoring {

	public static final int SCORING_MEMBERS = 5;
	public static final int MAX_ROSTER_SIZE = 6;

	// Published men's Sinclair constants for the 2025–2028 cycle, used for both genders.
	private static final double SINCLAIR_COEFFICIENT = 0.700767819;
	private static final double SINCLAIR_MAX_WEIGHT = 201.159;
	private static final double WOMENS_MULTIPLIER = 1.4;

	private DmpScoring() {
	}

	public record Result(BigDecimal sinclairFactor, BigDecimal pointsPerKilogram, int ageBonus, long scoreInHundredths) {
	}

	public static long scoreInHundredths(double bodyWeight, int snatch, int cleanJerk, Gender gender,
	        int age, boolean foreignLoan) {
		return score(bodyWeight, snatch, cleanJerk, gender, age, foreignLoan).scoreInHundredths();
	}

	public static Result score(Double bodyWeight, int snatch, int cleanJerk, Gender gender,
	        Integer age, boolean foreignLoan) {
		if (bodyWeight == null || !Double.isFinite(bodyWeight) || bodyWeight <= 0
		        || age == null || age < 13 || (gender != Gender.M && gender != Gender.F)) {
			return new Result(null, null, 0, 0);
		}

		double factor = Athlete.sinclairFactor(bodyWeight, SINCLAIR_COEFFICIENT, SINCLAIR_MAX_WEIGHT);
		BigDecimal roundedFactor = BigDecimal.valueOf(factor).setScale(6, RoundingMode.HALF_UP);
		BigDecimal pointsPerKilogram = gender == Gender.F
		        ? roundedFactor.multiply(BigDecimal.valueOf(WOMENS_MULTIPLIER))
		        : roundedFactor;
		if (snatch == 0 && cleanJerk == 0) {
			return new Result(roundedFactor, pointsPerKilogram, 0, 0);
		}

		// Round the base Sinclair to two decimal places before applying the women's multiplier.
		long base = roundedFactor.multiply(BigDecimal.valueOf((long) snatch + cleanJerk))
		        .setScale(2, RoundingMode.HALF_UP)
		        .movePointRight(2)
		        .longValueExact();
		long points = gender == Gender.F ? Math.round(base * WOMENS_MULTIPLIER) : base;
		int ageBonus = 0;
		if (snatch > 0 && cleanJerk > 0 && !foreignLoan) {
			if (age <= 15) {
				ageBonus = 30;
			} else if (age <= 17) {
				ageBonus = 20;
			} else if (age <= 20) {
				ageBonus = 10;
			}
		}
		return new Result(roundedFactor, pointsPerKilogram, ageBonus, points + ageBonus * 100L);
	}
}
