/*******************************************************************************
 * Copyright © 2009-present Jean-François Lamy
 *
 * Licensed under the Non-Profit Open Software License version 3.0  ("NPOSL-3.0")
 * License text at https://opensource.org/licenses/NPOSL-3.0
 *******************************************************************************/
package app.owlcms.spreadsheet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;

import app.owlcms.data.agegroup.Championship;
import app.owlcms.data.athlete.Athlete;
import app.owlcms.data.athlete.Gender;
import app.owlcms.data.athleteSort.Ranking;
import app.owlcms.data.competition.Competition;
import app.owlcms.data.group.Group;
import app.owlcms.data.team.TeamRanker;
import app.owlcms.data.team.TeamResultsTreeData;
import app.owlcms.data.team.TeamTreeItem;

/** Data and print formatting for the Polish mixed-team DMP template. */
public final class DmpTeamProtocol {

	private static final int TITLE_ROWS = 6;
	private static final short PRINT_SCALE = 92;
	// Available height of a landscape A4 page with the template's 0.35-inch margins.
	private static final float PRINTABLE_HEIGHT = 540 * 100f / PRINT_SCALE;
	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final Comparator<TeamTreeItem> START_ORDER = Comparator
			.comparing((TeamTreeItem member) -> member.getAthlete().getGroup(), Group.groupWeighinTimeComparator)
			.thenComparing(member -> member.getAthlete().getLotNumber(), Comparator.nullsLast(Comparator.naturalOrder()))
			.thenComparing(TeamTreeItem::getName);

	private DmpTeamProtocol() {
	}

	public record TeamRow(String name, List<AthleteRow> athletes, double finalPoints) {
	}

	public record AthleteRow(int number, Integer lotNumber, String group, String gender, String name,
			Integer birthYear, Double bodyWeight, List<Integer> lifts, Integer total, BigDecimal sinclairFactor,
			Integer ageBonus, BigDecimal finalPoints) {
	}

	static void populate(Map<String, Object> beans, Championship championship, String ageGroupPrefix, Gender gender) {
		Competition competition = (Competition) beans.get("competition");
		LocalDate date = competition.getCompetitionDate();
		String city = competition.getCompetitionCity();
		beans.put("dmpLocation", city != null && !city.isBlank() ? city : competition.getCompetitionSite());
		beans.put("dmpDate", date != null ? DATE_FORMAT.format(date) : "");

		if (championship == null || championship.getMixedTeamScoringSystem() != Ranking.DMP
				|| (gender != null && gender != Gender.MF)) {
			beans.put("dmpTeams", List.of());
			beans.put("dmpNotice", "Wybierz klasyfikację z punktacją DMP i drużyny mieszane.");
			return;
		}

		List<TeamTreeItem> finalTeams = new TeamResultsTreeData(ageGroupPrefix, championship, Gender.MF, Ranking.DMP, false)
				.getTeamItemsByGender().getOrDefault(Gender.MF, List.of());
		List<TeamRow> rows = TeamRanker.sortAndRank(finalTeams, TeamTreeItem.scoreComparator).stream()
				.filter(team -> !team.getTeamMembers().isEmpty())
				.map(team -> toTeamRow(team, date))
				.toList();
		beans.put("dmpTeams", rows);
		beans.put("dmpNotice", rows.isEmpty() ? "Brak zgłoszonych drużyn w wybranej klasyfikacji."
				: "* Wynik zaliczony do sumy drużyny");
	}

	private static TeamRow toTeamRow(TeamTreeItem team, LocalDate date) {
		List<TeamTreeItem> members = team.getTeamMembers().stream().sorted(START_ORDER).toList();
		List<AthleteRow> athletes = new ArrayList<>();
		for (TeamTreeItem member : members) {
			Athlete athlete = member.getAthlete();
			var result = athlete.getDmpResult(date);
			Integer lotNumber = athlete.getLotNumber();
			Double bodyWeight = athlete.getBodyWeight();
			Integer total = athlete.getTotal();
			BigDecimal points = BigDecimal.valueOf(result.scoreInHundredths(), 2);
			List<Integer> lifts = IntStream.rangeClosed(1, 6).mapToObj(athlete::getActualLiftOrNull).toList();
			Gender gender = athlete.getGender();
			String genderLabel = gender == Gender.F ? "K" : gender != null ? gender.name() : "";
			athletes.add(new AthleteRow(athletes.size() + 1, lotNumber != null && lotNumber > 0 ? lotNumber : null,
					groupName(athlete), genderLabel,
					member.getName() + (member.isCountedForTeam() ? " *" : ""), athlete.getYearOfBirth(),
					bodyWeight != null && bodyWeight > 0 ? bodyWeight : null, lifts,
					total != null && total > 0 ? total : null, result.sinclairFactor(),
					result.sinclairFactor() != null && (member.isLifted() || member.isDone()) ? result.ageBonus() : null,
					member.isDone() && member.isLifted() ? points : null));
		}
		return new TeamRow(team.getName(), athletes, team.getScore());
	}

	private static String groupName(Athlete athlete) {
		return athlete.getGroup() != null ? athlete.getGroup().getName() : "";
	}

	static void formatPrintout(Workbook workbook) {
		var sheet = workbook.getSheetAt(0);
		var print = sheet.getPrintSetup();
		print.setPaperSize(PrintSetup.A4_PAPERSIZE);
		print.setLandscape(true);
		print.setScale(PRINT_SCALE);
		sheet.setFitToPage(false);
		sheet.setHorizontallyCenter(true);
		sheet.setDisplayGridlines(false);
		sheet.setRepeatingRows(new CellRangeAddress(0, TITLE_ROWS - 1, -1, -1));
		workbook.setPrintArea(0, 0, 16, 0, sheet.getLastRowNum());

		Map<Short, CellStyle> missedStyles = new HashMap<>();
		Map<Short, CellStyle> bestStyles = new HashMap<>();
		for (var row : sheet) {
			var number = row.getCell(0);
			if (number == null || number.getCellType() != CellType.NUMERIC) {
				continue;
			}
			String name = row.getCell(4).getStringCellValue();
			if (name.length() > 32) {
				row.setHeightInPoints(name.length() > 62 ? 42 : 29);
			}
			for (int firstAttempt : new int[] { 7, 10 }) {
				double best = 0;
				for (int column = firstAttempt; column < firstAttempt + 3; column++) {
					var cell = row.getCell(column);
					if (cell != null && cell.getCellType() == CellType.NUMERIC) {
						best = Math.max(best, cell.getNumericCellValue());
					}
				}
				for (int column = firstAttempt; column < firstAttempt + 3; column++) {
					var cell = row.getCell(column);
					if (cell == null || cell.getCellType() != CellType.NUMERIC) {
						continue;
					}
					double weight = cell.getNumericCellValue();
					CellStyle original = cell.getCellStyle();
					if (weight < 0) {
						cell.setCellStyle(missedStyles.computeIfAbsent(original.getIndex(),
								key -> attemptStyle(workbook, original, true)));
					} else if (best > 0 && weight == best) {
						cell.setCellStyle(bestStyles.computeIfAbsent(original.getIndex(),
								key -> attemptStyle(workbook, original, false)));
					}
				}
			}
		}
		keepTeamBlocksTogether(sheet);
	}

	private static void keepTeamBlocksTogether(Sheet sheet) {
		List<Integer> teamStarts = new ArrayList<>();
		for (Row row : sheet) {
			var heading = row.getCell(0);
			if (heading != null && heading.getCellType() == CellType.STRING && "Lp.".equals(heading.getStringCellValue())) {
				teamStarts.add(row.getRowNum() - 1);
			}
		}
		teamStarts.add(sheet.getLastRowNum() + 1);
		float titleHeight = rowsHeight(sheet, 0, TITLE_ROWS);
		float pageHeight = titleHeight;
		for (int i = 0; i + 1 < teamStarts.size(); i++) {
			int start = teamStarts.get(i);
			float blockHeight = rowsHeight(sheet, start, teamStarts.get(i + 1));
			if (pageHeight + blockHeight > PRINTABLE_HEIGHT && pageHeight > titleHeight) {
				sheet.setRowBreak(start - 1);
				pageHeight = titleHeight;
			}
			pageHeight += blockHeight;
		}
	}

	private static float rowsHeight(Sheet sheet, int first, int end) {
		float height = 0;
		for (int i = first; i < end; i++) {
			var row = sheet.getRow(i);
			height += row != null ? row.getHeightInPoints() : sheet.getDefaultRowHeightInPoints();
		}
		return height;
	}

	private static CellStyle attemptStyle(Workbook workbook, CellStyle original, boolean missed) {
		var reference = workbook.getFontAt(original.getFontIndexAsInt());
		var font = workbook.createFont();
		font.setFontName(reference.getFontName());
		font.setFontHeight(reference.getFontHeight());
		font.setBold(!missed);
		if (missed) {
			font.setColor(IndexedColors.RED.getIndex());
			font.setStrikeout(true);
		}
		var style = workbook.createCellStyle();
		style.cloneStyleFrom(original);
		style.setFont(font);
		return style;
	}
}
