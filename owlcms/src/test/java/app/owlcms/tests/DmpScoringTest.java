package app.owlcms.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.math.BigDecimal;

import org.junit.Test;

import app.owlcms.data.athlete.Gender;
import app.owlcms.data.scoring.DmpScoring;

public class DmpScoringTest {

    @Test
    public void ageBonusesAreAppliedAfterTheWomensMultiplier() {
        int[] ages = { 12, 13, 15, 16, 17, 18, 20, 21 };
        int[] men = { 0, 23000, 23000, 22000, 22000, 21000, 21000, 20000 };
        int[] women = { 0, 31000, 31000, 30000, 30000, 29000, 29000, 28000 };
        for (int i = 0; i < ages.length; i++) {
            assertEquals(men[i], DmpScoring.scoreInHundredths(202, 90, 110, Gender.M, ages[i], false));
            assertEquals(women[i], DmpScoring.scoreInHundredths(202, 90, 110, Gender.F, ages[i], false));
        }
    }

    @Test
    public void onlyCompletedTotalsOfEligibleAthletesEarnAnAgeBonus() {
        assertEquals(0, DmpScoring.scoreInHundredths(202, 0, 0, Gender.F, 15, false));
        assertEquals(12600, DmpScoring.scoreInHundredths(202, 90, 0, Gender.F, 15, false));
        assertEquals(11000, DmpScoring.scoreInHundredths(202, 0, 110, Gender.M, 15, false));
        assertEquals(28000, DmpScoring.scoreInHundredths(202, 90, 110, Gender.F, 15, true));
        assertEquals(0, DmpScoring.scoreInHundredths(Double.NaN, 90, 110, Gender.F, 15, false));
    }

    @Test
    public void reproducesPublishedScoresFromSedziszow() {
        assertEquals(35567, DmpScoring.scoreInHundredths(47.1, 56, 74, Gender.F, 19, false));
        assertEquals(32409, DmpScoring.scoreInHundredths(59.3, 67, 80, Gender.F, 32, false));
        assertEquals(0, DmpScoring.scoreInHundredths(0, 67, 80, Gender.F, 32, false));
    }

    @Test
    public void roundsTheSinclairFactorToSixPlacesBeforeMultiplyingByLiftedWeight() {
        // 1.978665 × 206 = 407.604990, which rounds to 407.60.
        assertEquals(40760, DmpScoring.scoreInHundredths(45.0, 90, 116, Gender.M, 21, false));
        // 1.970696 × 194 = 382.315024, which rounds to 382.32 before the multiplier and age bonus.
        assertEquals(54525, DmpScoring.scoreInHundredths(45.2, 84, 110, Gender.F, 20, false));
    }

    @Test
    public void exposesTheScoringBreakdownForTheLiveBoard() {
        var weighedIn = DmpScoring.score(47.1, 0, 0, Gender.F, 19, false);
        assertEquals(new BigDecimal("2.6590158"), weighedIn.pointsPerKilogram());
        assertEquals(0, weighedIn.ageBonus());
        assertEquals(0, weighedIn.scoreInHundredths());

        var snatchOnly = DmpScoring.score(47.1, 56, 0, Gender.F, 19, false);
        assertEquals(0, snatchOnly.ageBonus());
        assertEquals(14890, snatchOnly.scoreInHundredths());

        var total = DmpScoring.score(47.1, 56, 74, Gender.F, 19, false);
        assertEquals(weighedIn.pointsPerKilogram(), total.pointsPerKilogram());
        assertEquals(10, total.ageBonus());
        assertEquals(35567, total.scoreInHundredths());
    }

    @Test
    public void showsTheMaleRateAndRequiresAValidWeighIn() {
        assertEquals(new BigDecimal("1.899297"), DmpScoring.score(47.1, 0, 0, Gender.M, 19, false).pointsPerKilogram());
        assertNull(DmpScoring.score(null, 0, 0, Gender.F, 19, false).pointsPerKilogram());
        assertNull(DmpScoring.score(47.1, 0, 0, Gender.F, 12, false).pointsPerKilogram());
    }
}
