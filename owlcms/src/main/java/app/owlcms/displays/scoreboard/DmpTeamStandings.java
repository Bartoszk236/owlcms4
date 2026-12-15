/*******************************************************************************
 * Copyright © 2009-present Jean-François Lamy
 *
 * Licensed under the Non-Profit Open Software License version 3.0  ("NPOSL-3.0")
 * License text at https://opensource.org/licenses/NPOSL-3.0
 *******************************************************************************/
package app.owlcms.displays.scoreboard;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import app.owlcms.data.agegroup.Championship;
import app.owlcms.data.athlete.Gender;
import app.owlcms.data.athleteSort.Ranking;
import app.owlcms.data.team.TeamRanker;
import app.owlcms.data.team.TeamResultsTreeData;
import app.owlcms.data.team.TeamTreeItem;
import app.owlcms.utils.JsonUtils;
import tools.jackson.databind.node.ArrayNode;

/** Publishes the live mixed-team results, including the lifts from sessions in progress. */
final class DmpTeamStandings {

	private static final Logger logger = LoggerFactory.getLogger(DmpTeamStandings.class);
	private static final long REFRESH_MILLIS = 1500;
	private static final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(task ->
	        Thread.ofPlatform().name("DMP team standings").daemon().inheritInheritableThreadLocals(false).unstarted(task));
	// All displays share the results while the snapshot is fresh. Only the worker accesses this map.
	private static final Map<Championship, Snapshot> snapshots = new WeakHashMap<>();

	private record Snapshot(long loadedAt, ArrayNode teams) {
	}

	private DmpTeamStandings() {
	}

	static ScheduledFuture<?> refresh(List<Championship> championships, Consumer<ArrayNode> publish) {
		return worker.scheduleWithFixedDelay(new Runnable() {
			private ArrayNode previous;

			@Override
			public void run() {
				try {
					ArrayNode standings = JsonUtils.array();
					for (Championship championship : championships) {
						var section = standings.addObject();
						section.put("name", championship.getName());
						section.set("teams", liveTeams(championship));
					}
					if (!standings.equals(this.previous)) {
						publish.accept(standings);
						this.previous = standings;
					}
				} catch (RuntimeException e) {
					logger.warn("Could not refresh DMP team standings", e);
				}
			}
		}, 0, REFRESH_MILLIS, TimeUnit.MILLISECONDS);
	}

	private static ArrayNode liveTeams(Championship championship) {
		Snapshot snapshot = snapshots.get(championship);
		if (snapshot != null && System.nanoTime() - snapshot.loadedAt() < TimeUnit.MILLISECONDS.toNanos(REFRESH_MILLIS)) {
			return snapshot.teams();
		}

		var results = new TeamResultsTreeData(null, championship, Gender.MF, Ranking.DMP, true);
		var ranked = TeamRanker.sortAndRank(results.getTeamItemsByGender().get(Gender.MF), TeamTreeItem.scoreComparator);
		ArrayNode teams = JsonUtils.array();
		for (TeamTreeItem team : ranked) {
			var item = teams.addObject();
			item.put("name", team.getName());
			item.put("points", team.getScore());
		}
		snapshots.put(championship, new Snapshot(System.nanoTime(), teams));
		return teams;
	}
}
