package app.loto.analysis;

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
 * why). Over them, how much history is stored; under them, where it comes from.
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

    /** How much is stored of this draw, since when, and when it plays: on the picture. */
    static void lead(MainActivity a, LinearLayout at, MainActivity.Sel s) {
        Ui ui = a.ui;
        Game g = s.games.get(0);
        int n = s.h.size(g);
        LinearLayout c = ui.lead(at, T.t("Results stored"), n == 0 ? null : T.f("since %s", Fmt.shortDate(s.h.first(g))), Theme.TEXT_SOFT);
        c.addView(ui.count(ui.chrome("", Ui.TOTAL), "draws:" + g.id, n, v -> Fmt.num(Math.rint(v))), ui.matchWrap(8));
        c.addView(ui.note(g.scheduleText()), ui.matchWrap(8));
        LocalDate missing = SummaryTab.missing(s.h, g, java.time.ZonedDateTime.now(MainActivity.BOGOTA));
        if (missing != null) {
            TextView t = ui.note(T.f("Result of %s missing; checking again soon.", Fmt.dayMonthInline(missing)));
            t.setTextColor(Theme.AMBER);
            c.addView(t, ui.matchWrap(8));
        }
    }

    static void show(MainActivity a, LinearLayout body, MainActivity.Sel s, Object data) {
        Out o = (Out) data;
        Ui ui = a.ui;

        // ---- the draws, a row a day, hairlines between; the year where it isn't this one ----
        LinearLayout res = ui.listCard(body, null, null);
        ((LinearLayout.LayoutParams) res.getLayoutParams()).topMargin = ui.dp(16);
        if (o.days.isEmpty()) ui.listRow(res, true).addView(ui.body(T.t("No results stored for this selection.")));
        int year = LocalDate.now(MainActivity.BOGOTA).getYear();
        boolean first = true;
        for (LocalDate day : o.days.keySet()) {
            for (Draw d : o.days.get(day)) {
                LinearLayout row = ui.listRow(res, first);
                first = false;
                LinearLayout block = ui.vbox();
                TextView when = ui.text(day.getYear() == year ? Fmt.dayMonth(day) : Fmt.dayHeading(day), Ui.NAME, Theme.uiMedium(a), Theme.TEXT);
                Randomness.DrawScore ds = o.audits.get(key(d));
                TextView audit = ui.text(ds == null ? "" : ds.label() + " · " + ds.score, Ui.NOTE, Theme.uiMedium(a),
                        ds == null ? 0 : SummaryTab.auditColor(ds.score));
                block.addView(ui.ends(when, audit), ui.matchWrap(0));
                block.addView(ui.balls(d.game, d.nums, d.extra, Ui.NUM_S), ui.matchWrap(10));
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
            String key = g0.digits() ? T.t("The coloured tile is the quinta (fifth digit), where it was published.")
                    : g0.extraMax > 0 ? T.t("The coloured tile is the superbalota.") : null;
            String audit = T.t("Audit: how ordinary each draw is, from 100 (completely typical) down; unusual draws are "
                    + "expected now and then (about 3 in 100 fair draws score below 10).");
            ui.hint(body, key == null ? audit : key + " " + audit);
        }

        // ---- sources ----
        String log = Data.sp(a).getString("fetchLog", "");
        if (!log.isEmpty()) {
            long at = Data.sp(a).getLong("fetchAt", 0);
            LinearLayout src = ui.listCard(body, T.t("Last refresh"), at == 0 ? null : SummaryTab.when(at));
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
        ui.hint(body, T.t("Bundled with the app, completed from the repository's copy (updated twice a day) and from "
                + "the sites above each time the app refreshes. Results are only ever added, never removed."));
    }
}
