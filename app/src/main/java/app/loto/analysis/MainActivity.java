package app.loto.analysis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The one screen, in Nova (Worldly's language): a face and the tab's name at the top, the lotteries' emblems to swipe
 * through, a segmented control for the lottery's draws, and a frosted tab bar at the bottom: Summary brings what
 * matters at a glance; History and Stats go deeper. Each tab's numbers are worked out on a background thread and its
 * cards built when they're ready. Text follows the device language.
 */
public class MainActivity extends Activity {
    static final int SUMMARY = 0, HISTORY = 1, STATS = 2;
    static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final int REQ_NOTIFY = 3;

    /** The page's side margins (dp). */
    private static final int PAD = 18;
    /** The tabs' icons: a ball, a calendar, bars. */
    private static final int[] TAB_GLYPHS = {Glyph.BALL, Glyph.CALENDAR, Glyph.CHART};

    Ui ui;
    History history;
    private ScrollView scroll;
    private LogoCarousel carousel;
    private LinearLayout col, drawBox, body;
    private GlassBar dock;
    private View topShade, bottomFade;
    private TextView headTitle, headSub;
    private final ImageView[] tabIcon = new ImageView[STATS + 1];
    private final TextView[] tabWord = new TextView[STATS + 1];
    /** Fetches the newest results every 15 minutes while the app is in front. */
    private final android.os.Handler ticker = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            fetch();
            ticker.postDelayed(this, REFRESH_MS);
        }
    };
    private static final long REFRESH_MS = 15 * 60_000L;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private int generation;
    private boolean fetching;

    // what's chosen (kept between launches)
    String lottery;
    int gameIdx;       // index into the lottery's draws
    int tab;
    int limit = 40;    // History: days shown
    double checkWager = 1000; // El Dorado's prize list on Summary

    /** A snapshot of the choice, handed to the background work. */
    static final class Sel {
        double checkWager;
        long fetchAt;
        String fetchLog;
        android.content.Context ctx;
        History h;
        String lottery;
        List<Game> games;
        int days;
        Sample sample;
        int limit;
    }

    static String tabName(int i) {
        switch (i) {
            case SUMMARY: return T.t("Summary");
            case HISTORY: return T.t("History");
            default: return T.t("Stats");
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        T.init(Locale.getDefault());
        ui = new Ui(this);
        SharedPreferences sp = Data.sp(this);
        lottery = sp.getString("lottery", "Dorado");
        if (Game.of(lottery).isEmpty()) lottery = "Dorado";
        gameIdx = Math.max(0, Math.min(Game.of(lottery).size() - 1, sp.getInt("game", 0)));
        tab = SUMMARY; // Summary first, every time the app opens
        fromIntent(getIntent());
        edgeToEdge();

        // The room: black, the page over it, both in a frame of their own so the tab bar can show them blurred
        // (BackdropFrame, GlassBar)
        FrameLayout room = new FrameLayout(this);
        BackdropFrame behind = new BackdropFrame(this);
        room.addView(behind, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        behind.addView(new StageView(this), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(0);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        behind.addView(scroll, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        col = ui.vbox();
        scroll.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- the page's head: a kicker (the lottery) over the tab's name ----
        header(col);

        // ---- the lotteries: swipe through their emblems, in ink ----
        carousel = new LogoCarousel(this, Game.LOTTERIES, java.util.Arrays.asList(Game.LOTTERIES).indexOf(lottery), i -> {
            lottery = Game.LOTTERIES[i];
            gameIdx = 0; // always the lottery's first draw (Mañana, Baloto...)
            limit = 40;
            showTab(); // the kicker names the lottery
            buildSelectors();
            render();
        });
        col.addView(carousel, ui.matchWrap(4));

        drawBox = ui.vbox();
        col.addView(drawBox, ui.matchWrap(2));
        body = ui.vbox();
        col.addView(body, ui.matchWrap(0));

        // under the status bar, black
        topShade = new View(this);
        topShade.setBackgroundColor(Theme.BG); // the status bar is black
        room.addView(topShade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(24), Gravity.TOP));
        bottomFade = new View(this);
        bottomFade.setVisibility(View.GONE); // the tab bar is solid black: nothing to fade under
        room.addView(bottomFade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(110), Gravity.BOTTOM));

        // ---- the tab bar: black across the bottom under a #333 line, each tab an icon over its name ----
        dock = new GlassBar(this, behind, 0, true);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i <= STATS; i++) {
            final int t = i;
            LinearLayout item = ui.vbox();
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(0, ui.dp(2), 0, ui.dp(2));
            tabIcon[i] = new ImageView(this);
            item.addView(tabIcon[i], new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22)));
            TextView word = ui.text(tabName(i).toUpperCase(T.L), 10, Theme.uiMedium(this), Theme.OFF);
            word.setLetterSpacing(0.1f);
            word.setPadding(0, ui.dp(6), 0, 0);
            word.setGravity(Gravity.CENTER_HORIZONTAL);
            tabWord[i] = word;
            item.addView(word);
            item.setClickable(true);
            item.setContentDescription(tabName(i));
            item.setOnClickListener(v -> {
                Theme.feel(v, Theme.TAP);
                selectTab(t);
            });
            dock.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        room.addView(dock, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            dock.refresh();
            ui.scrolled(); // figures held below the fold count as they come into view
        });

        room.setOnApplyWindowInsetsListener((v, in) -> {
            int top, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = in.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = in.getSystemWindowInsetTop();
                bottom = in.getSystemWindowInsetBottom();
            }
            applyInsets(top, bottom);
            return in;
        });
        applyInsets(0, 0);
        setContentView(room);
        showTab();

        // Load the history off the main thread (the bundled files hold several thousand draws).
        body.addView(loading(T.t("Loading the draw history…")));
        worker.execute(() -> {
            History loaded;
            try {
                loaded = Data.history(this);
            } catch (Throwable e) {
                android.util.Log.e("LotoLab", "couldn't load the history", e);
                loaded = new History();
            }
            final History h = loaded;
            runOnUiThread(() -> {
                history = h;
                buildSelectors();
                render();
                fetch();
                Notifier.schedule(getApplicationContext());
            });
        });

        // Ask once for permission to announce results (Android 13+).
        if (Build.VERSION.SDK_INT >= 33 && !sp.getBoolean("notifyAsked", false)) {
            sp.edit().putBoolean("notifyAsked", true).apply();
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
            }
        }
    }

    /** The page runs under the status bar and the tab bar under the navigation bar. */
    private void edgeToEdge() {
        Window w = getWindow();
        w.setStatusBarColor(0);
        w.setNavigationBarColor(0);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    /** Room for the status bar ({@code top}) and the navigation bar ({@code bottom}). */
    private void applyInsets(int top, int bottom) {
        int dockH = ui.dp(70) + bottom;
        dock.setPadding(0, ui.dp(12), 0, ui.dp(12) + bottom);
        col.setPadding(ui.dp(PAD), top + ui.dp(18), ui.dp(PAD), dockH + ui.dp(36));
        ViewGroup.LayoutParams sp = topShade.getLayoutParams();
        sp.height = top;
        topShade.setLayoutParams(sp);
        ViewGroup.LayoutParams fp = bottomFade.getLayoutParams();
        fp.height = dockH + ui.dp(40);
        bottomFade.setLayoutParams(fp);
    }

    /**
     * The page's head, as Nova's: a kicker in spaced capitals (the lottery and what it is) over the tab's name, the title,
     * in big Bold capitals.
     */
    private void header(LinearLayout col) {
        LinearLayout words = ui.vbox();
        headSub = ui.text("", 12, Theme.uiMedium(this), Theme.MUTED);
        headSub.setLetterSpacing(0.08f);
        headSub.setAllCaps(true);
        headSub.setSingleLine(true);
        headSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(headSub);
        headTitle = ui.text("", 34, Theme.uiBold(this), Theme.TEXT);
        headTitle.setLetterSpacing(0.02f);
        headTitle.setIncludeFontPadding(false);
        headTitle.setPadding(0, ui.dp(10), 0, 0);
        words.addView(headTitle);
        LinearLayout.LayoutParams lp = ui.matchWrap(0);
        lp.bottomMargin = ui.dp(14);
        col.addView(words, lp);
    }

    /** What each lottery is, under the page's name. */
    static String lotteryLine(String lottery) {
        switch (lottery) {
            case "Dorado": return T.t("Chance · 3 draws a day");
            case "Baloto": return T.t("5 of 43 + superbalota");
            default: return T.t("5 of 39 · 4 draws a week");
        }
    }

    /** The head and the tab bar for the open tab and the chosen lottery. */
    private void showTab() {
        headTitle.setText(tabName(tab).toUpperCase(T.L));
        headSub.setText(lottery + " · " + lotteryLine(lottery));
        for (int i = 0; i <= STATS; i++) {
            boolean on = i == tab;
            tabIcon[i].setImageDrawable(new Glyph(TAB_GLYPHS[i], on ? Theme.ON : Theme.OFF, on, on ? 2f : 1.5f));
            tabWord[i].setTextColor(on ? Theme.ON : Theme.OFF);
            tabWord[i].setTypeface(on ? Theme.uiBold(this) : Theme.uiMedium(this));
        }
        dock.refresh();
    }

    /**
     * Opens tab {@code t}: a light glides along the tab bar's line from the old tab to the new one and the page rises
     * into place (520 ms), as Nova's; the open tab tapped again goes to the top.
     */
    private void selectTab(int t) {
        if (t == tab) {
            scroll.smoothScrollTo(0, 0);
            return;
        }
        dock.glide(tab, t, STATS + 1);
        tab = t;
        showTab();
        scroll.scrollTo(0, 0);
        body.setAlpha(0f);
        body.setTranslationY(ui.dp(28));
        body.animate().alpha(1f).translationY(0).setDuration(520).setInterpolator(Theme.ease()).start();
        render();
    }

    /** Every touch's time, so a start-up it asks for ends within {@link Theme#SETTLED} of it. */
    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) Theme.touchedAt = ev.getEventTime();
        return super.dispatchTouchEvent(ev);
    }

    /** A notification was tapped: show that lottery and draw on the Summary. */
    private boolean fromIntent(Intent i) {
        if (i == null || i.getStringExtra("lottery") == null) return false;
        String l = i.getStringExtra("lottery");
        if (Game.of(l).isEmpty()) return false;
        lottery = l;
        List<Game> games = Game.of(l);
        Game g = Game.byId(i.getStringExtra("game"));
        int idx = g == null ? -1 : games.indexOf(g);
        gameIdx = Math.max(0, idx); // the draw announced, or the lottery's first draw
        tab = SUMMARY;
        return true;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (fromIntent(intent) && history != null) {
            scroll.scrollTo(0, 0);
            buildSelectors(); // moves the carousel, the draws and the head to the new choice
            render();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == REQ_NOTIFY && tab == SUMMARY) render(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // the newest results come by themselves: on opening, on coming back after a while, and every 15 minutes
        if (history != null && System.currentTimeMillis() - Data.sp(this).getLong("fetchAt", 0) > REFRESH_MS) fetch();
        ticker.removeCallbacks(tick);
        ticker.postDelayed(tick, REFRESH_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
        Data.sp(this).edit().putString("lottery", lottery).putInt("game", gameIdx).apply();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }

    // ------------------------------------------------------------------ data

    private void fetch() {
        if (fetching || history == null) return;
        fetching = true;
        new Thread(() -> {
            Fetcher.Status got = null;
            try {
                got = Fetcher.refresh(getApplicationContext(), history, false);
                Notifier.markSeen(getApplicationContext(), got.fresh); // shown here, no need to announce them later
                Notifier.schedule(getApplicationContext());
            } catch (Throwable e) {
                android.util.Log.e("LotoLab", "refresh failed", e); // keep what's stored; try again later
            }
            final Fetcher.Status st = got;
            runOnUiThread(() -> {
                fetching = false;
                if (st == null || st.added > 0 || tab == HISTORY || tab == SUMMARY) render(true);
            });
        }).start();
    }

    // ------------------------------------------------------------------ choices

    List<Game> chosenGames() {
        List<Game> all = Game.of(lottery);
        List<Game> one = new ArrayList<>();
        one.add(all.get(Math.max(0, Math.min(all.size() - 1, gameIdx))));
        return one;
    }

    void buildSelectors() {
        // the lottery's draws as a segmented control (the tabs are in the tab bar)
        drawBox.removeAllViews();
        List<Game> games = Game.of(lottery);
        gameIdx = Math.max(0, Math.min(games.size() - 1, gameIdx));
        if (games.size() > 1) {
            String[] names = new String[games.size()];
            for (int i = 0; i < names.length; i++) names[i] = games.get(i).shortName();
            ui.segmented(drawBox, names, gameIdx, idx -> {
                gameIdx = idx; // the frame slides over by itself: the control isn't built again
                render(true, false); // the page stays till the new one is ready; its figures count from nothing
            }, 6);
        }
        int at = java.util.Arrays.asList(Game.LOTTERIES).indexOf(lottery);
        if (at >= 0 && carousel.index() != at) carousel.select(at);
        showTab();
    }

    Sel snapshot() {
        Sel s = new Sel();
        s.h = history;
        s.lottery = lottery;
        s.games = chosenGames();
        s.days = 0; // every tab looks at the whole history
        s.limit = limit;
        s.checkWager = checkWager;
        s.fetchAt = Data.sp(this).getLong("fetchAt", 0);
        s.fetchLog = Data.sp(this).getString("fetchLog", "");
        s.ctx = getApplicationContext();
        return s;
    }

    // ------------------------------------------------------------------ rendering

    void render() { render(false, false); }

    /**
     * inPlace: a choice made inside a tab, or new results arriving: the current cards stay while working, then are
     * swapped at the same scroll position, and figures count on from what they showed.
     */
    void render(boolean inPlace) { render(inPlace, inPlace); }

    /**
     * keep: the current cards stay while working (no "Working it out…" between), then are swapped at the same scroll
     * position. countOn: the new cards' figures count on from what the old ones showed, not up from nothing.
     */
    void render(boolean keep, boolean countOn) {
        if (history == null) return;
        final int gen = ++generation;
        final Sel sel = snapshot();
        final int t = tab;
        if (!keep || body.getChildCount() == 0) {
            body.removeAllViews();
            body.addView(loading(T.t("Working it out…")));
        }
        worker.execute(() -> {
            Object data;
            try {
                sel.sample = sel.h.sample(sel.games, sel.days);
                switch (t) {
                    case SUMMARY: data = SummaryTab.compute(sel); break;
                    case HISTORY: data = HistoryTab.compute(sel); break;
                    default: data = StatsTab.compute(sel);
                }
            } catch (Throwable e) {
                android.util.Log.e("LotoLab", "couldn't work out tab " + t, e);
                data = e instanceof RuntimeException ? e : new RuntimeException(e);
            }
            final Object result = data;
            // built once a switch's glint has played: building the cards stalls the main thread, and the glint with it
            runOnUiThread(() -> Theme.whenStill(body, () -> {
                if (gen != generation || isFinishing()) return;
                final int y = scroll.getScrollY();
                body.removeAllViews();
                if (result instanceof RuntimeException) {
                    LinearLayout c = ui.card(body, T.t("SOMETHING WENT WRONG"));
                    c.addView(ui.body(T.f("This view couldn't be worked out: %s", ((RuntimeException) result).getMessage())));
                    return;
                }
                ui.inPlace = countOn; // its figures count on from what they showed
                try {
                    switch (t) {
                        case SUMMARY: SummaryTab.show(this, body, sel, result); break;
                        case HISTORY: HistoryTab.show(this, body, sel, result); break;
                        default: StatsTab.show(this, body, sel, result);
                    }
                } catch (RuntimeException e) {
                    android.util.Log.e("LotoLab", "couldn't show tab " + t, e);
                    body.removeAllViews();
                    LinearLayout c = ui.card(body, T.t("SOMETHING WENT WRONG"));
                    c.addView(ui.body(T.f("This view couldn't be worked out: %s", String.valueOf(e))));
                } finally {
                    ui.inPlace = false;
                }
                if (keep) scroll.post(() -> scroll.scrollTo(0, y));
            }));
        });
    }

    /** The tab bar's top, in the window: what's below it is out of view (a counting figure waits there). */
    int floor() {
        if (dock == null || dock.getHeight() == 0) return Integer.MAX_VALUE;
        int[] at = new int[2];
        dock.getLocationInWindow(at);
        return at[1];
    }

    /** Re-renders keeping the scroll position (for choices made inside a tab). */
    void rerenderInPlace() { render(true); }

    private View loading(String msg) {
        LinearLayout c = ui.vbox();
        c.setBackground(Theme.card(this, Ui.CARD_RADIUS));
        c.setPadding(ui.dp(18), ui.dp(20), ui.dp(18), ui.dp(20));
        TextView t = ui.body(msg);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        c.setLayoutParams(ui.matchWrap(30));
        return c;
    }

    /** "Not enough draws" card. */
    static void empty(MainActivity a, LinearLayout body, Sel s) {
        LinearLayout c = a.ui.card(body, T.t("NO DRAWS"));
        c.addView(a.ui.body(T.f("There are no stored results for %s yet; they'll appear as soon as they're fetched.", label(s))));
    }

    static String label(Sel s) {
        return s.games.get(0).name;
    }

    /** "Dorado Mañana · 1,155 draws (10 Jan 2023 – 18 Nov 2026)". */
    static String scope(Sel s) {
        Sample sm = s.sample;
        String base = T.f("%s · %s draws", label(s), Fmt.num(sm.size()));
        return sm.size() == 0 ? base : base + " (" + Fmt.shortDate(sm.from()) + " – " + Fmt.shortDate(sm.to()) + ")";
    }
}
