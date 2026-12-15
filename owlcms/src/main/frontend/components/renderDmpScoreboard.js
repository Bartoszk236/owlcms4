import { css, html } from "lit";

export const dmpScoreboardStyles = css`
  .wrapper.dmpScoreboard {
    box-sizing: border-box;
    height: 100vh;
    height: 100dvh;
    min-height: 0;
  }
  .dmpScoreboard .blockPositioningWrapper {
    min-height: 0;
  }
  .dmpResults {
    min-height: 0;
    overflow: auto;
  }
  .dmpTable {
    display: table;
    width: 100%;
    min-width: 60rem;
    table-layout: fixed;
    border-collapse: collapse;
    font-size: clamp(0.82rem, 1.5vw, 2rem);
    font-variant-numeric: tabular-nums;
    text-align: center;
  }
  .dmpTable thead {
    display: table-header-group;
  }
  .dmpTable tbody {
    display: table-row-group;
  }
  .dmpTable tr {
    display: table-row;
  }
  .dmpTable th, .dmpTable td {
    display: table-cell;
    white-space: normal;
    text-overflow: clip;
    vertical-align: middle;
    padding: 0.3em 0.4em;
    border-bottom: 1px solid color-mix(in srgb, currentColor 25%, transparent);
  }
  .dmpTable thead th {
    position: sticky;
    top: 0;
    background: var(--TitleBackgroundColor, var(--pageBackgroundColor, black));
    color: var(--TitleTextColor, inherit);
    font-size: 0.88em;
    line-height: 1.15;
    overflow-wrap: anywhere;
  }
  .dmpStartColumn { width: 6.7%; }
  .dmpNameColumn { width: 17.6%; }
  .dmpBirthColumn { width: 5%; }
  .dmpWeightColumn { width: 6%; }
  .dmpTeamColumn { width: 14.5%; }
  .dmpAttemptColumn { width: 3.2%; }
  .dmpTotalColumn { width: 6.4%; }
  .dmpRateColumn { width: 9%; }
  .dmpBonusColumn { width: 8.3%; }
  .dmpPointsColumn { width: 7.3%; }
  .dmpTable .dmpText {
    min-width: 8ch;
    text-align: left;
    overflow-wrap: anywhere;
  }
  .dmpTable .dmpNumber, .dmpTable .dmpAttempt {
    white-space: nowrap;
  }
  .dmpTable .dmpAttempt {
    padding-inline: 0.1em;
  }
  .dmpTable .dmpCurrent {
    color: var(--CurrentTextColor, inherit);
    background: var(--CurrentBackgroundColor, transparent);
  }
  .dmpTable .dmpNext {
    color: var(--NextTextColor, inherit);
    background: var(--NextBackgroundColor, transparent);
  }
  .dmpTable .dmpAttempt.good > span {
    color: var(--GoodTextColor, black);
    background: var(--GoodBackgroundColor, white);
  }
  .dmpTable .dmpAttempt.fail > span {
    color: var(--FailTextColor, white);
    background: var(--FailBackgroundColor, darkred);
  }
  .dmpTable .dmpAttempt > span {
    display: inline-block;
    min-width: 2.4ch;
    padding: 0.1em 0.22em;
    border-radius: 0.12em;
  }
  .dmpTable .dmpFinal {
    font-weight: 700;
  }
  .dmpTeams {
    flex-shrink: 0;
    max-height: 30vh;
    overflow-y: auto;
    margin-block-start: auto;
    padding-block-start: 1rem;
    font-size: clamp(1rem, 1.55vw, 1.8rem);
  }
  .dmpTeams h2, .dmpTeams h3 {
    margin-block: 0.3em;
    font-size: 1em;
  }
  .dmpTeams dl {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 12rem), 1fr));
    gap: 0.4em;
    margin: 0 0 0.4em;
  }
  .dmpTeam {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 0.5em;
    padding: 0.3em 0.55em;
    background: color-mix(in srgb, currentColor 9%, transparent);
  }
  .dmpTeam dt {
    overflow-wrap: anywhere;
  }
  .dmpTeam dd {
    margin: 0;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
  }
`;

function numberFormat(decimals) {
  const locale = document.documentElement.lang || undefined;
  return new Intl.NumberFormat(locale, {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
    useGrouping: false,
  });
}

function attempts(lifts, label) {
  return [0, 1, 2].map((index) => {
    const lift = lifts?.[index];
    return html`<td class="dmpAttempt ${lift?.liftStatus ?? ""}" aria-label="${label} ${index + 1}: ${lift?.stringValue ?? ""}">
      ${lift?.stringValue ? html`<span>${lift.stringValue}</span>` : ""}
    </td>`;
  });
}

export function renderDmpResults({ athletes, mode, t }) {
  if (mode === "WAIT" || !athletes?.length) {
    return html``;
  }
  const rate = numberFormat(6);
  const points = numberFormat(2);
  const cleanAndJerk = t?.Clean_and_Jerk?.replaceAll("&amp;", "&");
  return html`
    <div class="dmpResults">
      <table class="dmpTable">
        <colgroup>
          <col class="dmpStartColumn">
          <col class="dmpNameColumn">
          <col class="dmpBirthColumn">
          <col class="dmpWeightColumn">
          <col class="dmpTeamColumn">
        </colgroup>
        <colgroup span="3" class="dmpAttemptColumn"></colgroup>
        <colgroup span="3" class="dmpAttemptColumn"></colgroup>
        <colgroup>
          <col class="dmpTotalColumn">
          <col class="dmpRateColumn">
          <col class="dmpBonusColumn">
          <col class="dmpPointsColumn">
        </colgroup>
        <thead>
          <tr>
            <th scope="col">${t?.DmpStart}</th>
            <th scope="col" class="dmpText">${t?.Name}</th>
            <th scope="col">${t?.Birth}</th>
            <th scope="col">${t?.DmpWeight}</th>
            <th scope="col" class="dmpText">${t?.Team}</th>
            <th scope="colgroup" colspan="3">${t?.Snatch}</th>
            <th scope="colgroup" colspan="3">${cleanAndJerk}</th>
            <th scope="col">${t?.Total}</th>
            <th scope="col">${t?.DmpPointsPerKilogram}</th>
            <th scope="col">${t?.DmpAgeBonus}</th>
            <th scope="col">${t?.DmpFinalPoints}</th>
          </tr>
        </thead>
        <tbody>
          ${athletes.filter((item) => item && !item.isSpacer).map((item) => {
            const highlight = item.classname?.trim().split(/\s+/) ?? [];
            return html`<tr class="${highlight.includes("current") ? "dmpCurrent" : highlight.includes("next") ? "dmpNext" : ""}">
              <td>${item.startNumber}</td>
              <th scope="row" class="dmpText">${item.fullName}</th>
              <td>${item.yearOfBirth}</td>
              <td class="dmpNumber">${item.bodyWeight || "–"}</td>
              <td class="dmpText">${item.teamName}</td>
              ${attempts(item.sattempts, t?.Snatch)}
              ${attempts(item.cattempts, cleanAndJerk)}
              <td>${item.total}</td>
              <td class="dmpNumber">${item.dmpPointsPerKilogram == null ? "–" : rate.format(item.dmpPointsPerKilogram)}</td>
              <td>${item.dmpAgeBonus}</td>
              <td class="dmpNumber dmpFinal">${item.dmpPoints == null ? "–" : points.format(item.dmpPoints)}</td>
            </tr>`;
          })}
        </tbody>
      </table>
    </div>
  `;
}

export function renderDmpTeams({ dmpTeamStandings, t }) {
  const sections = dmpTeamStandings?.filter((section) => section.teams.length);
  if (!sections?.length) {
    return html``;
  }
  const points = numberFormat(2);
  return html`
    <section class="dmpTeams" aria-label="${t?.DmpTeamStandings}">
      <h2>${t?.DmpTeamStandings}</h2>
      ${sections.map((section) => html`
        ${sections.length > 1 ? html`<h3>${section.name}</h3>` : html``}
        <dl>
          ${section.teams.map((team) => html`<div class="dmpTeam">
            <dt>${team.name}</dt>
            <dd>${points.format(team.points)}</dd>
          </div>`)}
        </dl>
      `)}
    </section>
  `;
}
