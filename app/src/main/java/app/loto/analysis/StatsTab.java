package app.loto.analysis;

import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * The numbers behind the draw, in three cards: the chance of the top prize (from the rules alone), the hot and cold
 * digits or numbers (always beside what a fair draw would give), and today's model ranking.
 */
final class StatsTab {
    private StatsTab() {}

    static final class Out {
        Game game;
        double jackpot;
        Analysis.Freq freq;
        Recommender.Rec rec;
    }

    static Object compute(MainActivity.Sel s) {
        Out o = new Out();
        o.game = s.games.get(0);
        o.jackpot = Odds.jackpot(o.game);
        Sample sm = s.sample;
        if (sm.size() == 0) return o;
        o.freq = Analysis.frequency(sm);
        if (sm.size() >= Recommender.WARMUP) {
            ZonedDateTime now = ZonedDateTime.now(MainActivity.BOGOTA);
            LocalDate target = SummaryTab.nextDraw(o.game, now);
            o.rec = Recommender.recommend(sm, target != null ? target : now.toLocalDate(), true);
        }
        return o;
    }

    static void show(MainActivity a, LinearLayout body, MainActivity.Sel s, Object data) {
        Out o = (Out) data;
        if (o.freq == null) {
            MainActivity.empty(a, body, s);
            return;
        }
        hotCold(a, body, s, o);
        if (o.rec != null && !o.rec.ranking.isEmpty()) ranking(a, body, o.rec);
    }

    // ------------------------------------------------------------------ the top prize

    /** The chance of the top prize, from the rules alone: on the picture. */
    static void lead(MainActivity a, LinearLayout at, MainActivity.Sel s) {
        Ui ui = a.ui;
        Game g = s.games.get(0);
        double p = Odds.jackpot(g);
        LinearLayout c = ui.lead(at, T.t("Chance of the top prize"), Combi.percent(p), Theme.TEXT_SOFT);
        // smaller only where it wouldn't fit; it counts up to the odds
        TextView big = ui.chrome(Combi.oneIn(p), Ui.TOTAL);
        ui.fitSize(big, Combi.oneIn(p), Ui.TOTAL);
        if (p > 0 && 1 / p >= 10) ui.count(big, "jackpot:" + g.id, 1 / p, Combi::oneInCount);
        c.addView(big, ui.matchWrap(8));
        c.addView(ui.note(g.digits() ? T.t("4 cifras: the four digits in order")
                : g.extraMax > 0 ? T.f("%d numbers from 1–%d plus the superbalota (1–%d)", g.count, g.max, g.extraMax)
                : T.f("%d numbers from 1–%d", g.count, g.max)), ui.matchWrap(8));
    }

    // ------------------------------------------------------------------ hot & cold

    private static void hotCold(MainActivity a, LinearLayout body, MainActivity.Sel s, Out o) {
        Ui ui = a.ui;
        Game g = o.game;
        int D = s.sample.size();
        LinearLayout hot = ui.card(body, g.digits() ? T.t("Hot & cold digits") : T.t("Hot & cold numbers"), T.f("%s draws", Fmt.num(D)));
        if (g.digits()) hot.addView(new Charts.Heat(a, o.freq.positions), ui.matchWrap(0));
        LinearLayout cols = ui.hbox();
        cols.addView(cellList(a, T.t("Most frequent"), o.freq.hot(5)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rp.leftMargin = ui.dp(24);
        cols.addView(cellList(a, T.t("Least frequent"), o.freq.cold(5)), rp);
        hot.addView(cols, ui.matchWrap(g.digits() ? 16 : 0));
        hot.addView(verdict(a, o.freq.p, T.f("Overall chi-square p = %s: %s", Combi.pText(o.freq.p),
                o.freq.p >= 0.05 ? T.t("the spread is what fair draws produce.") : T.t("more spread than fair draws usually produce."))));
        LinearLayout hd = ui.details(hot, T.t("Longest absent and the most extreme value"));
        StringBuilder ab = new StringBuilder();
        for (Analysis.Cell c : o.freq.overdue(5)) {
            if (ab.length() > 0) ab.append("   ");
            ab.append(c.label).append(": ").append(c.gap);
        }
        hd.addView(ui.body(T.f("%s  draws  (a value waits %s draws on average)", ab, Fmt.num(o.freq.meanGap))));
        hd.addView(ui.note(T.f("The single most extreme value, allowing for the %d values compared: p = %s. Being absent for a long "
                + "time doesn't make a value more likely next.", g.digits() ? 40 : g.max, Combi.pText(o.freq.extremeP()))), ui.matchWrap(6));
        ui.hint(body, g.digits() ? T.f("How often each digit came up in each position. A fair draw gives every cell %s; lit cells came "
                + "up more, dark ones less.", Fmt.num(D / 10.0))
                : T.f("Times each number was drawn; a fair draw gives each %s.", Fmt.num(o.freq.values.get(0).expected)));
    }

    private static LinearLayout cellList(MainActivity a, String title, List<Analysis.Cell> cells) {
        Ui ui = a.ui;
        LinearLayout l = ui.vbox();
        l.addView(ui.label(title, Theme.MUTED));
        for (Analysis.Cell c : cells) {
            LinearLayout row = ui.hbox();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, ui.dp(8), 0, 0);
            TextView name = ui.text(c.label, Ui.NAME, Theme.uiMedium(a), Ui.zColor(c.z));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView n = ui.text(Fmt.num(c.observed) + "  " + Fmt.signed(c.z) + "σ", Ui.NOTE, Theme.uiMedium(a), Theme.TEXT_SOFT);
            n.setFontFeatureSettings("tnum");
            row.addView(n);
            l.addView(row);
        }
        return l;
    }

    // ------------------------------------------------------------------ model ranking

    private static void ranking(MainActivity a, LinearLayout body, Recommender.Rec r) {
        Ui ui = a.ui;
        Game g = r.game;
        LinearLayout c = ui.card(body, T.t("Model ranking"), T.f("last %d draws", r.ranking.get(0).n));
        Recommender.Rank best = r.ranking.get(0);
        String what = (T.f("Each model forecasts every draw from the earlier ones only. Score: how much more probability its "
                + "forecasts gave the actual results than a fair guess, over the last %d draws (above 0 = better).", best.n));
        // a row a model: its name, and at the end its score over its 95% interval
        c.addView(ui.row(new String[]{T.t("Model"), T.t("Score") + " · " + T.t("CI (95%)")}, new float[]{1, 1}, true, null),
                ui.matchWrap(0));
        int i = 0;
        for (Recommender.Rank k : r.ranking) {
            i++;
            boolean top = i == 1;
            int col = !Double.isNaN(k.lo) && k.lo > 0 ? Theme.GREEN : !Double.isNaN(k.hi) && k.hi < 0 ? Theme.MUTED : Theme.TEXT;
            LinearLayout row = ui.hbox();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, ui.dp(8), 0, ui.dp(8));
            row.addView(ui.text((top ? "★ " : i + ". ") + k.model.shortTitle(), Ui.NAME, Theme.uiMedium(a), top ? Theme.TEXT : Theme.TEXT_SOFT),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout fig = ui.vbox();
            fig.setGravity(Gravity.END);
            TextView score = ui.text(SummaryTab.score(k.mean), Ui.NAME, Theme.uiMedium(a), col);
            TextView ci = ui.text(SummaryTab.score(k.lo) + " … " + SummaryTab.score(k.hi), Ui.NOTE, Theme.uiMedium(a), Theme.MUTED);
            for (TextView t : new TextView[]{score, ci}) {
                t.setFontFeatureSettings("tnum");
                t.setSingleLine(true);
                t.setGravity(Gravity.END);
            }
            ci.setPadding(0, ui.dp(3), 0, 0);
            fig.addView(score);
            fig.addView(ci);
            row.addView(fig, ui.wrap(12));
            if (i > 1) c.addView(ui.hairline(0));
            c.addView(row, ui.matchWrap(0));
        }
        String evidence = Double.isNaN(r.mcP) ? T.t("Too few draws to test for an advantage.")
                : r.advantage ? T.f("The top model beats chance (Monte Carlo p = %s, allowing for picking the best of %d).", Combi.pText(r.mcP), r.ranking.size())
                : T.f("No real advantage: in simulated fair draws the best of %d models scores this well %s of the time (p = %s). "
                + "The ranking only decides which candidate is shown.", r.ranking.size(), Combi.percent(r.mcP), Combi.pText(r.mcP));
        c.addView(verdict(a, r.advantage ? 0.01 : 0.5, evidence));
        LinearLayout cand = ui.details(c, T.t("Each model's candidate today"));
        for (Recommender.Rank k : r.ranking) {
            TextView name = ui.text(k.model.title(), Ui.NAME, Theme.uiMedium(a), k == best ? Theme.TEXT : Theme.TEXT_SOFT);
            name.setPadding(0, ui.dp(12), 0, ui.dp(8));
            cand.addView(name);
            cand.addView(ui.balls(g, k.nums, k.extra, Ui.NUM_S));
            cand.addView(ui.note(T.f("Model's estimate %s · theoretical %s", Combi.oneIn(k.modelP), Combi.oneIn(r.theoryP))), ui.matchWrap(4));
        }
        LinearLayout how = ui.details(c, T.t("How the ranking works"));
        how.addView(ui.note(T.t("The log score is a proper scoring rule: a model can only score above 0 on average by putting more "
                + "probability on what actually comes out. The Ensemble mixes the four forecasters by Bayesian model averaging. "
                + "The Monte Carlo test runs the same models on 99 simulated fair histories of the same length, so picking the best "
                + "of several doesn't pass for skill. Ties are broken with a seed made from the lottery and the draw date, so the "
                + "same data always gives the same recommendation.")));
        ui.hint(body, what);
    }

    /** A verdict line with a dot by its p-value: sage within chance, the accent (worth a look) below 0.05. */
    static LinearLayout verdict(MainActivity a, double p, String text) {
        int color = Double.isNaN(p) ? Theme.DIM : p < 0.05 ? Theme.AMBER : Theme.GREEN;
        LinearLayout v = a.ui.status(color, Double.isNaN(p) ? T.t("Not enough data") : p < 0.001 ? T.t("Very unlikely by chance")
                : p < 0.05 ? T.t("Unusual (p < 0.05)") : T.t("Within chance"), text);
        v.setPadding(0, a.ui.dp(12), 0, 0);
        return v;
    }
}
