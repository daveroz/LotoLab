package app.loto.analysis;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Only what matters at a glance, for the chosen draw: the latest result, the next draw, today's recommendation, for
 * El Dorado what each bet wins, and the notifications switch. Everything else is in the other tabs.
 */
final class SummaryTab {
    private SummaryTab() {}

    static final class Latest {
        Game game;
        Draw draw;
        Randomness.DrawScore audit;
        LocalDate nextDate;
        int nextTime = -1;
        long minutesToNext;
        boolean awaiting;
        int awaitingTime;
        /** The latest scheduled draw whose result should be out by now but isn't stored. */
        LocalDate missing;
        Recommender.Rec rec;
    }

    static final class Out {
        final List<Latest> latest = new ArrayList<>();
        long fetchAt;
        int failedSources;
        boolean stale;
    }

    /** The first card's: the latest result and what there is to say about it, quick to work out. */
    static Object lead(MainActivity.Sel s) {
        return latest(s, false);
    }

    /** The rest's: the same, with today's recommendation. */
    static Object compute(MainActivity.Sel s) {
        return latest(s, true);
    }

    private static Out latest(MainActivity.Sel s, boolean recommend) {
        Out o = new Out();
        ZonedDateTime now = ZonedDateTime.now(MainActivity.BOGOTA);
        o.fetchAt = s.fetchAt;
        if (s.fetchLog != null) for (String line : s.fetchLog.split("\n")) if (line.contains("\tfail\t")) o.failedSources++;
        o.stale = s.fetchAt == 0 || System.currentTimeMillis() - s.fetchAt > 6 * 3600_000L;
        for (Game g : s.games) {
            Latest l = new Latest();
            l.game = g;
            List<Game> one = new ArrayList<>();
            one.add(g);
            Sample full = s.h.sample(one, 0);
            if (full.size() > 0) {
                l.draw = full.draws.get(full.size() - 1);
                List<Draw> pair = new ArrayList<>(full.draws.subList(Math.max(0, full.size() - 2), full.size()));
                List<Randomness.DrawScore> sc = Randomness.drawScores(new Sample(one, pair));
                l.audit = sc.get(sc.size() - 1);
            }
            for (int i = 0; i <= 8; i++) {
                LocalDate d = now.toLocalDate().plusDays(i);
                int t = g.timeOn(d);
                if (t < 0) continue;
                ZonedDateTime at = ZonedDateTime.of(d, LocalTime.of(t / 60, t % 60), MainActivity.BOGOTA);
                if (at.isAfter(now)) {
                    l.nextDate = d;
                    l.nextTime = t;
                    l.minutesToNext = java.time.Duration.between(now, at).toMinutes();
                    break;
                }
                if (i == 0 && s.h.on(g, d) == null && java.time.Duration.between(at, now).toMinutes() < 240) {
                    l.awaiting = true;
                    l.awaitingTime = t;
                }
            }
            if (!l.awaiting) l.missing = missing(s.h, g, now);
            if (recommend && full.size() >= Recommender.WARMUP) {
                // always a draw still to come, so the recommendation can be played
                LocalDate target = l.nextDate != null ? l.nextDate : now.toLocalDate();
                l.rec = Recommender.recommend(full, target, true);
                if (s.ctx != null) Data.logRec(s.ctx, l.rec, System.currentTimeMillis());
            }
            o.latest.add(l);
        }
        return o;
    }

    /** The date of the game's next draw still to come (today if it hasn't been held yet), or null within a week. */
    static LocalDate nextDraw(Game g, ZonedDateTime now) {
        for (int i = 0; i <= 8; i++) {
            LocalDate d = now.toLocalDate().plusDays(i);
            int t = g.timeOn(d);
            if (t >= 0 && ZonedDateTime.of(d, LocalTime.of(t / 60, t % 60), MainActivity.BOGOTA).isAfter(now)) return d;
        }
        return null;
    }

    /**
     * The latest scheduled draw (in the past week) whose result should have been published by now (4 hours after the
     * draw) but isn't stored, or null when the history is up to date.
     */
    static LocalDate missing(History h, Game g, ZonedDateTime now) {
        for (int i = 0; i <= 7; i++) {
            LocalDate d = now.toLocalDate().minusDays(i);
            int t = g.timeOn(d);
            if (t < 0) continue;
            ZonedDateTime at = ZonedDateTime.of(d, LocalTime.of(t / 60, t % 60), MainActivity.BOGOTA);
            if (at.plusHours(4).isAfter(now)) continue; // not due yet
            return h.on(g, d) == null && h.size(g) > 0 && d.isAfter(h.last(g)) ? d : null;
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers shared with other tabs

    static String inTime(long minutes) {
        if (minutes < 60) return T.f("in %d min", minutes);
        if (minutes < 48 * 60) return T.f("in %d h %d min", minutes / 60, minutes % 60);
        return T.f("in %d days", (minutes + 12 * 60) / (24 * 60));
    }

    /** An audit's colour: green when the draw is ordinary, quiet when a little unusual, amber (a look) when unusual. */
    static int auditColor(int score) {
        if (score >= 50) return Theme.GREEN;
        if (score >= 10) return Theme.TEXT_SOFT;
        return Theme.AMBER;
    }

    /** Evens, odds, sum and, for four digits, la pata: the figures of a result, each with its name. */
    static String[][] figures(Game g, int[] nums) {
        int ev = 0, sum = 0;
        for (int v : nums) {
            sum += v;
            if (v % 2 == 0) ev++;
        }
        List<String[]> out = new ArrayList<>();
        out.add(new String[]{T.t("Evens"), String.valueOf(ev)});
        out.add(new String[]{T.t("Odds"), String.valueOf(nums.length - ev)});
        out.add(new String[]{T.t("Sum"), String.valueOf(sum)});
        if (g.digits()) out.add(new String[]{T.t("Pata"), "" + nums[nums.length - 2] + nums[nums.length - 1]});
        return out.toArray(new String[0][]);
    }

    static String when(long millis) {
        ZonedDateTime z = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), java.time.ZoneId.systemDefault());
        return Fmt.shortDate(z.toLocalDate()) + ", " + String.format(java.util.Locale.US, "%02d:%02d", z.getHour(), z.getMinute());
    }

    /**
     * A mean log score as how much more (or less) probability the forecasts gave the actual results than a fair
     * guess, in percent: e^score − 1. Decimals adapt so tiny differences don't all read as 0.
     */
    static String score(double v) {
        if (Double.isNaN(v)) return "–";
        double pct = (Math.exp(v) - 1) * 100;
        double a = Math.abs(pct);
        int dec = a == 0 || a >= 1 ? 1 : a >= 0.1 ? 2 : a >= 0.01 ? 3 : 4;
        String s = String.format(T.L, "%+." + dec + "f%%", pct);
        return s.replace("-", "−");
    }

    // ------------------------------------------------------------------ display

    /** The latest result, on the picture: when it was drawn, how ordinary it is, its numbers and their figures. */
    static void lead(MainActivity a, LinearLayout at, MainActivity.Sel s, Object data) {
        Out o = (Out) data;
        Ui ui = a.ui;
        Latest l = o.latest.get(0);
        LinearLayout c;
        if (l.draw == null) {
            c = ui.lead(at, T.t("Latest result"), null, 0);
            c.addView(ui.body(T.t("No results stored yet.")), ui.matchWrap(8));
        } else {
            int time = l.game.usualTime(l.draw.date);
            c = ui.lead(at, Fmt.dayMonthShort(l.draw.date) + (time >= 0 ? " · " + Fmt.time(time) : ""),
                    l.audit == null ? null : l.audit.label() + " · " + l.audit.score, l.audit == null ? 0 : auditColor(l.audit.score));
            c.addView(ui.ballsTraced(l.game, l.draw.nums, l.draw.extra, Ui.NUM_L), ui.matchWrap(12));
            c.addView(ui.figures(figures(l.game, l.draw.nums)), ui.matchWrap(16));
        }
        // only what needs a look: a result due, one missing, old data
        if (l.awaiting) warn(a, c, T.f("Today's %s draw: result soon.", Fmt.time(l.awaitingTime)));
        if (l.missing != null) warn(a, c, T.f("Result of %s missing; checking again soon.", Fmt.dayMonthInline(l.missing)));
        if (o.fetchAt == 0) warn(a, c, T.t("Not updated yet: showing the bundled history."));
        else if (o.stale) warn(a, c, T.f("Last updated %s.", when(o.fetchAt)));
        if (o.failedSources > 0) warn(a, c, T.f("%d source(s) didn't answer (see History).", o.failedSources));
    }

    static void show(MainActivity a, LinearLayout body, MainActivity.Sel s, Object data) {
        Out o = (Out) data;
        Latest l = o.latest.get(0);
        next(a, body, l);
        if (s.games.get(0).digits()) prizes(a, body, s);
        notifications(a, body, s);
    }

    private static void warn(MainActivity a, LinearLayout c, String text) {
        TextView t = a.ui.note(text);
        t.setTextColor(Theme.AMBER);
        c.addView(t, a.ui.matchWrap(12));
    }

    /** The next draw: when it is, and today's recommendation for it. */
    private static void next(MainActivity a, LinearLayout body, Latest l) {
        Ui ui = a.ui;
        Recommender.Rec r = l.rec;
        LinearLayout c = ui.card(body, T.t("Next draw"), l.nextDate == null ? null : inTime(l.minutesToNext));
        c.addView(ui.text(l.nextDate == null ? T.t("No draw scheduled in the next week.")
                : Fmt.dayMonth(l.nextDate) + "\u00A0· " + Fmt.time(l.nextTime).replace(' ', '\u00A0'), Ui.NAME, Theme.uiMedium(a), Theme.TEXT));
        if (r == null || r.nums == null) return;
        c.addView(ui.note(T.f("Today's recommendation, by the %s model", r.model.shortTitle())), ui.matchWrap(4));
        c.addView(ui.balls(l.game, r.nums, r.extra, Ui.NUM_L), ui.matchWrap(12));
        c.addView(ui.figures(figures(l.game, r.nums)), ui.matchWrap(16));
        View line = ui.divider();
        ((LinearLayout.LayoutParams) line.getLayoutParams()).topMargin = ui.dp(16);
        ((LinearLayout.LayoutParams) line.getLayoutParams()).bottomMargin = 0;
        c.addView(line);
        TextView odds = ui.value(Combi.oneIn(r.theoryP), Theme.TEXT);
        if (r.theoryP > 0 && 1 / r.theoryP >= 10) ui.count(odds, "odds:" + l.game.id, 1 / r.theoryP, Combi::oneInCount);
        LinearLayout p = ui.kv(T.t("Probability"), odds,
                r.advantage ? T.t("The model beats chance in the tests (see Stats).") : T.t("Same as any other number: no model beats chance."));
        p.setPadding(0, ui.dp(12), 0, 0);
        c.addView(p, ui.matchWrap(0));
    }

    /** El Dorado: what each bet wins, net, for the amount chosen. */
    private static void prizes(MainActivity a, LinearLayout body, MainActivity.Sel s) {
        Ui ui = a.ui;
        LinearLayout c = ui.card(body, T.t("What you win"));
        // the five amounts in a segmented control across the card
        final double[] amounts = {200, 500, 1000, 2000, 5000};
        String[] labels = new String[amounts.length];
        int chosen = -1;
        for (int i = 0; i < amounts.length; i++) {
            labels[i] = Prizes.cop(amounts[i]);
            if (Math.abs(s.checkWager - amounts[i]) < 0.5) chosen = i;
        }
        int year = ZonedDateTime.now(MainActivity.BOGOTA).getYear();
        Prizes.Bet[] bets = {Prizes.Bet.FOUR, Prizes.Bet.THREE, Prizes.Bet.TWO, Prizes.Bet.ONE, Prizes.Bet.FOUR_ANY, Prizes.Bet.THREE_ANY};
        java.util.function.DoubleFunction<String> cop = v -> Prizes.cop(Math.rint(v));
        TextView[] won = new TextView[bets.length];
        // another amount: the prizes count on to it at once, from the touch; nothing else on the page depends on it,
        // so nothing is built again (a page built again waits for the switch, and its figures with it)
        ui.chips(c, labels, chosen, i -> {
            a.checkWager = amounts[i];
            for (int k = 0; k < bets.length; k++) {
                ui.recount(won[k], "prize:" + bets[k], Prizes.payout(bets[k], amounts[i], year).net, cop);
            }
        }, 0);
        LinearLayout list = ui.vbox();
        for (int k = 0; k < bets.length; k++) {
            if (k > 0) list.addView(ui.hairline(0));
            // each prize counts up as the page comes in
            won[k] = ui.count(ui.value("", Theme.TEXT), "prize:" + bets[k], Prizes.payout(bets[k], s.checkWager, year).net, cop);
            list.addView(ui.kv(bets[k].label(), won[k], null));
        }
        list.setPadding(0, 0, 0, ui.dp(4));
        c.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), 0);
        c.addView(list, ui.matchWrap(4));
        ui.hint(body, T.t("Net prize, after withholding where it applies."));
    }

    /**
     * Notifications: just a switch beside the section's title. It shows on only while results can really be
     * announced; turning it on when Android blocks LotoLab's notifications asks to allow them (or opens the
     * settings where that's done).
     */
    private static void notifications(MainActivity a, LinearLayout body, MainActivity.Sel s) {
        boolean wanted = Notifier.enabled(a, s.lottery);
        boolean allowed = Notifier.allowed(a);
        a.ui.switchRow(body, T.t("Notifications"), T.f("%s results", s.lottery), wanted && allowed, v -> {
            boolean on = !(wanted && allowed);
            Notifier.setEnabled(a, s.lottery, on);
            if (on && !allowed) {
                if (Build.VERSION.SDK_INT >= 33 && a.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3);
                } else {
                    a.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName()));
                }
            }
            a.rerenderInPlace();
        });
    }
}
