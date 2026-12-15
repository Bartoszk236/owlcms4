package app.owlcms.displays.scoreboard;

import static org.junit.Assert.assertEquals;

import java.util.Locale;

import org.junit.Test;

import app.owlcms.utils.JsonUtils;

public class DmpScoreboardLabelsTest {

	@Test
	public void fillsLabelsMissingFromAnOlderTranslationFile() {
		var translations = JsonUtils.object();
		translations.put("DmpWeight", " ");
		translations.put("DmpTeamStandings", "Własny nagłówek");

		Results.addDmpTranslationFallbacks(translations, Locale.forLanguageTag("pl-PL"));

		assertEquals("Nr startowy", translations.get("DmpStart").asString());
		assertEquals("Waga (kg)", translations.get("DmpWeight").asString());
		assertEquals("1 kg → pkt", translations.get("DmpPointsPerKilogram").asString());
		assertEquals("Punkty dodatkowe", translations.get("DmpAgeBonus").asString());
		assertEquals("Punkty końcowe", translations.get("DmpFinalPoints").asString());
		assertEquals("Własny nagłówek", translations.get("DmpTeamStandings").asString());
	}

	@Test
	public void suppliesEnglishLabelsWhenTheLocaleHasNoDmpBundle() {
		var translations = JsonUtils.object();

		Results.addDmpTranslationFallbacks(translations, Locale.GERMAN);

		assertEquals(6, translations.size());
		assertEquals("Team scores", translations.get("DmpTeamStandings").asString());
	}
}
