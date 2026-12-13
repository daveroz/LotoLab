package app.loto.analysis;

import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every stored result by date, with its weekday and time, each with its randomness audit (ordinary or unusual, and
 * why). Then how much history is stored and where it comes from.
 */
final class HistoryTab {
    private HistoryTab() {}

    static final class Out {
        /** Newest day first; each day's draws morning to night. */
        final TreeMap<LocalDate, List<Draw>> days = new TreeMap<>(java.util.Collections.reverseOrder());
        final Map<String, Randomness.DrawScore> audits = new HashMap<>();
        int totalDays;
    }

    static String key(Draw d) { return d.game.id + "@" + d.date; }

    static Object compute(MainActivity.Sel s) {
        Out o = new Out();
        TreeMap<LocalDate, List<Draw>> all = new TreeMap<>(java.util.Collections.reverseOrder());
        for (Draw d : s.sample.draws) {
            List<Draw> l = all.get(d.date);
            if (l == null) all.put(d.date, l = new ArrayList<>());
            l.add(d);
        }
        o.totalDays = all.size();
        int n = 0;
        for (LocalDate d : all.keySet()) {
            if (n++ >= s.limit) break;
            o.days.put(d, all.get(d));
        }
        // audits over each series' whole history, so every draw is compared with the one before it
        for (Game g : s.games) {
            List<Game> one = new ArrayList<>();
            one.add(g);
            for (Randomness.DrawScore ds : Randomness.drawScores(s.h.sample(one, 0))) o.audits.put(key(ds.draw), ds);
        }
        return o;
    }

    static void show(MainActivity a, LinearLayout body, MainActivity.Sel s, Object data) {
        Out o = (Out) data;
        Ui ui = a.ui;

        // ---- the draws, a row a day, hairlines between ----
        LinearLayout res = ui.listCard(body, T.t("HISTORY"), null);
        LinearLayout scope = ui.listRow(res, true);
        LinearLayout sc = ui.vbox();
        TextView what = ui.text(MainActivity.scope(s), 15, Theme.uiMedium(a), Theme.TEXT_SOFT);
        Theme.lines(what, 1.3f);
        sc.addView(what);
        for (Game g : s.games) {
            TextView sch = ui.note(T.f("%s plays %s", g.name, g.scheduleText()));
            sch.setPadding(0, ui.dp(4), 0, 0);
            sc.addView(sch);
        }
        scope.addView(sc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (o.days.isEmpty()) {
            LinearLayout none = ui.listRow(res, false);
            none.addView(ui.body(T.t("No results stored for this selection.")));
        }
        boolean several = s.games.size() > 1;
        for (LocalDate day : o.days.keySet()) {
            for (Draw d : o.days.get(day)) {
                // the day (16) over its time (13) with the draw's audit at its end, then the numbers
                LinearLayout row = ui.listRow(res, false);
                LinearLayout block = ui.vbox();
                int time = d.game.usualTime(day);
                block.addView(ui.text(Fmt.dayHeading(day), Ui.NAME, Theme.uiMedium(a), Theme.TEXT));
                LinearLayout when = ui.hbox();
                when.setGravity(Gravity.CENTER_VERTICAL);
                String sub = (several ? d.game.shortName() + " · " : "") + (time >= 0 ? Fmt.time(time) : d.game.slot.label())
                        + (d.drawNo.isEmpty() ? "" : " · #" + d.drawNo);
                when.addView(ui.note(sub), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Randomness.DrawScore ds = o.audits.get(key(d));
                if (ds != null) when.addView(ui.tag(T.f("%s · %d", ds.label(), ds.score), SummaryTab.auditColor(ds.score)), ui.wrap(10));
                block.addView(when, ui.matchWrap(4));
                block.addView(ui.balls(d.game, d.nums, d.extra, Ui.NUM_S), ui.matchWrap(12));
                if (ds != null && ds.score < 50) block.addView(ui.note(String.join(" ", ds.reasons)), ui.matchWrap(10));
                row.addView(block, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
        }
        if (o.totalDays > o.days.size()) {
            body.addView(ui.secondaryButton(T.f("Show %d more days", Math.min(60, o.totalDays - o.days.size())), Glyph.PLUS, v -> {
                a.limit += 60;
                a.rerenderInPlace();
            }), ui.matchWrap(14));
        }
        if (!o.days.isEmpty()) {
            Game g0 = s.games.get(0);
            String key = g0.digits() ? T.t("The tile framed in clay is the quinta (fifth digit), where it was published.")
                    : g0.extraMax > 0 ? T.t("The tile framed in clay is the superbalota.") : null;
            String audit = T.t("Audit: how ordinary each draw is, from 100 (completely typical) down; unusual draws are "
                    + "expected now and then (about 3 in 100 fair draws score below 10).");
            ui.hint(body, key == null ? audit : key + " " + audit);
        }

        // ---- coverage ----
        LinearLayout cov = ui.card(body, T.t("HISTORY STORED"));
        boolean firstGame = true;
        java.time.ZonedDateTime now = java.time.ZonedDateTime.now(MainActivity.BOGOTA);
        for (Game g : Game.of(s.lottery)) {
            int n = s.h.size(g);
            LocalDate missing = SummaryTab.missing(s.h, g, now);
            if (!firstGame) cov.addView(ui.hairline(0));
            firstGame = false;
            TextView stored = ui.count(ui.value("", missing != null ? Theme.AMBER : Theme.TEXT), "draws:" + g.id, n,
                    v -> T.f("%s draws", Fmt.num(Math.rint(v))));
            cov.addView(ui.kv(g.name, stored,
                    n == 0 ? T.t("None yet.") : Fmt.shortDate(s.h.first(g)) + " – " + Fmt.shortDate(s.h.last(g)) + " · " + g.source
                            + (missing != null ? " · " + T.f("missing the result of %s", Fmt.dayMonthInline(missing)) : "")));
        }
        long at = Data.sp(a).getLong("fetchAt", 0);
        TextView up = ui.note(at == 0 ? T.t("Not refreshed yet on this phone.") : T.f("Last refresh: %s.", SummaryTab.when(at)));
        if (at == 0 || System.currentTimeMillis() - at > 6 * 3600_000L) up.setTextColor(Theme.AMBER);
        cov.addView(ui.divider());
        cov.addView(up);
        ui.hint(body, T.t("Bundled with the app, completed from the repository's copy (updated twice a day) and from "
                + "the sites below each time the app refreshes. Results are only ever added, never removed."));

        // ---- sources ----
        String log = Data.sp(a).getString("fetchLog", "");
        if (!log.isEmpty()) {
            LinearLayout src = ui.listCard(body, T.t("LAST REFRESH"), null);
            boolean firstSource = true;
            for (String line : log.split("\n")) {
                String[] f = line.split("\t", -1);
                if (f.length < 3) continue;
                LinearLayout row = ui.listRow(src, firstSource);
                firstSource = false;
                LinearLayout st = ui.status(f[1].equals("ok") ? Theme.GREEN : Theme.AMBER, f[0], f[2]);
                st.setPadding(0, 0, 0, 0);
                row.addView(st, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
        }
    }
}
