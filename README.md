# LotoLab (Android app: Colombian lottery results, statistics, recommendations and prizes)

Results, statistics and honest predictions for **Dorado, Baloto and MiLoto**: every daily draw
(morning, afternoon, night) with its day of the week, years of history, frequency analysis, an audit of
every result, the chance of the top prize, a daily recommendation chosen by a ranked set of models, El
Dorado's official prizes in pesos, and a notification when a result is announced. In Spanish or English,
following the phone's language. No accounts, no API keys, no ads. A native Android app in plain Java, like
Worldly.

## Get the APK
The newest build is always at
**https://github.com/daveroz/LotoLab/releases/download/latest/LotoLab.apk**
(GitHub Actions builds it on every push; builds of the default branch are published there). Each run's **Actions** page also has
`LotoLab.apk` to download directly, not inside a zip.

(Or open the folder in Android Studio and use Build > Build APK.)

### Signing, so updates install over each other
Android only installs an update that is signed with the same key as the version already on the
phone. Builds are signed with one fixed key, kept in the repository secret
**`SIGNING_KEYSTORE_BASE64`** (Settings → Secrets and variables → Actions): the keystore file,
base64-encoded. The key password and alias default to `android` and `androiddebugkey`; if yours
differ, add them as `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.
Without the secret, builds are signed with a throwaway key, can't install over an existing copy,
and aren't published to the `latest` release. (The same keystore as Worldly's works fine.)

## Install & use
1. Install the APK (allow "install unknown apps").
2. Open **LotoLab**. The bundled history loads at once; the newest results are fetched in the background,
   by themselves: on opening, on coming back after a while, and every 15 minutes while the app is open.
   There's no refresh button: the page starts with the lottery (in small capitals) over the open tab's name, then the
   lotteries' logos.
3. Swipe left or right through the lotteries' logos (or tap the one at the side), choose one of its draws
   (Mañana / Tarde / Noche, Baloto / Revancha), then a tab in the bar at the bottom (Summary, History, Stats).
   Switching lottery always starts on its first draw (Dorado Mañana, Baloto). It opens on **Summary**; the
   other tabs are for going deeper, always over the whole history.
4. Allow notifications when asked (Android 13+) to be told as soon as a result is out.

## Lotteries and draws

| Lottery | Draw | Time of day | When (Colombia time) | Format |
|---|---|---|---|---|
| Dorado | Dorado Mañana | Morning | Mon–Sat 11:00 a.m. (no draw on public holidays) | 4 digits + quinta |
| Dorado | Dorado Tarde | Afternoon | Mon–Sat 3:30 p.m. (no draw on public holidays) | 4 digits + quinta |
| Dorado | Dorado Noche | Night | Mon–Fri 10:05 p.m., Sat 10:15 p.m., Sun 7:25 p.m. | 4 digits + quinta |
| Baloto | Baloto | Night | Mon, Wed, Sat 11:00 p.m. | 5 of 1–43 + superbalota 1–16 |
| Baloto | Revancha | Night | Same draw night, second draw for the same ticket | 5 of 1–43 + superbalota 1–16 |
| MiLoto | MiLoto | Night | Mon, Tue, Thu, Fri 10:00 p.m. | 5 of 1–39 |

Baloto and MiLoto only have night draws. Colombian public holidays (including the
ones moved to Monday by the Ley Emiliani, and Easter) are computed in the app, so "today's draws" and the
data checks know which draws don't play on a holiday.

History bundled with the app (kept current twice a day, see below): Baloto and Revancha from May 2021
(every draw in the official archive), MiLoto from October 2023 (practically every draw since it started),
the chance draws from early 2023. Every result is stored by lottery, draw, date and weekday.

## The three tabs

| Tab | What it shows |
|---|---|
| **Summary** | Only the essentials: the latest result (its figures in one line: evens, odds, sum, la pata, quinta; and its audit), the next draw, a warning only when data is missing or old; **today's recommendation** (the top-ranked model's pick for the next draw, its probability, and whether any model beats chance); for El Dorado, **what you win**: the net prize of each bet (4 cifras, 3 cifras, pata, uña, combinado) for $200, $500, $1.000, $2.000 or $5.000; and **notifications**: one row with an Off / On choice (turning it on when Android blocks LotoLab's notifications asks to allow them) |
| **History** | Every stored result, a row a day with the full weekday name and time, each with its audit (how ordinary the draw is, 0–100); the schedule; how much history is stored, any result that should be out but isn't, the last refresh and which sources answered |
| **Stats** | Three cards, in this order: the **chance of the top prize** (1 in 10,000 for chance, 1 in 15,401,568 for Baloto, 1 in 575,757 for MiLoto); the **hot and cold** digits or numbers (most and least frequent with their expected value and a chi-square p-value; for chance a table of each digit in each position); and today's **model ranking** (out-of-sample score with 95% CI, the Monte Carlo test, each model's candidate). The depth is folded under rows that open with a chevron |

## Notifications
About ten minutes after each draw of a lottery you follow, the app checks that draw's source (only that
one) and posts a notification with the numbers and the draw's audit: "Dorado Mañana · 2820 · quinta 2 —
Tuesday 17 November · ordinary draw (63/100)". If the result isn't published yet it checks again every
15 minutes for up to four hours. It uses an alarm Android lets fire in battery-saving mode (no exact-alarm
permission) and a job that waits for a network; a job every three hours re-arms it, and it's re-armed after
a restart or an update. Each lottery has its own Off / On choice on Summary (all on by default). Tapping a
notification opens that lottery and draw on Summary. Results the app already showed you aren't announced.

## Language
Spanish when the phone is set to Spanish, English otherwise: every text, the statistics' explanations, the
notifications, and the formats (1 entre 15.401.568, martes 17 de noviembre, 3:30 p. m.). `T.java` routes
each English text to its Spanish version in `Es.java`; a unit test fails if any text lacks one or a
translation changes a placeholder.

## Logos
The carousel shows each lottery's logo from `app/src/main/assets/logos/<lottery>.svg` (`dorado.svg`,
`baloto.svg`, `miloto.svg`), drawn at runtime by a small SVG renderer (`Svg.java`: paths, shapes, groups,
transforms, gradients, clip paths) so they stay sharp at any size and keep their proportions. Single-colour
logos are drawn in flat ink (#E9E0D0), as Nova's figures; multicolour ones are mapped tone by tone onto Nova's greys,
black to ink.

## The app icon
Since 3.0, in Nova 2's app icon family (the `Nova_Visuals` repository's `tools/app_icon.py`, copied to
`scripts/app_icon.py`): a lab's flask drawn in one white line (3.2 dp, square ends and mitred corners), its lip at the
mouth, with a lottery ball inside: the draws, studied. It stands on the family's light in purple. Before 3.1 it was a
ball with a 7 on it. The same grid, line and
light as the trip planner's, SAB Monitor's, Fuji Remote's, Worldly's and the TV launcher's icons; only the mark and
the colour differ. `python3 scripts/make_icon.py` (numpy and Pillow) writes the adaptive icon's two layers
(`mipmap-*dpi/ic_launcher_{background,foreground}.webp`), the silhouette for themed icons
(`drawable/ic_launcher_monochrome.xml`) and the master picture (`assets/icon.webp`).

## The mathematics

**Theoretical probability vs. history.** Odds are computed from the rules only: C(43,5) × 16 =
15,401,568 combinations for Baloto, C(39,5) = 575,757 for MiLoto, 10,000 numbers for chance. Every
combination has exactly that probability in every draw. Frequencies describe the past; the app always
shows them next to the theoretical value and never presents a model estimate as a real increase in odds.

**Statistics.** Number frequencies use the chi-square test (for lotto draws Pearson's statistic is scaled by
(N−1)/(N−k) because each draw holds k different balls). The single most extreme value is judged allowing
for how many values were compared.

**The audit of each draw** (100 = completely ordinary): the rarest of its features (sum, even/odd split,
repeated digits or consecutive numbers, repeats from the draw before), corrected for the number looked at.
On simulated fair draws about 3 in 100 score below 10 and about 1 in 1,000 below 1 (checked in the unit
tests), so an "unusual" draw now and then is expected and proves nothing.

**Predictions.** Weight models give each number a weight; a lotto combination's model probability is the
product of its weights divided by the same product summed over all combinations (computed exactly with
elementary symmetric polynomials), so with equal weights it is exactly the theoretical probability. The
Bayesian model shrinks each count towards fair by how much the counts vary beyond chance: on fair data
every number stays equal.

**The daily recommendation.** Five forecasting models (hot numbers, recent form, overdue, Bayesian
fair-adjusted, and an ensemble that mixes the four by Bayesian model averaging) each give every number a
probability for the next draw, using only earlier draws. Each forecast is scored on what then came out
with the log score, a proper scoring rule (it can only be beaten on average by putting more probability on
what actually happens), relative to a fair guess. The models are ranked by their mean score over the last
200 draws, with a 95% confidence interval; the top model's most probable combination is the day's
recommendation. Because picking the best of five flatters the winner, a Monte Carlo test runs the same
models on 99 simulated fair histories of the same length: the recommendation is said to have an advantage
only if the winner's interval is above 0 *and* it beats the fair simulations (p < 0.05). Ties are broken
with a seed made from the lottery and the draw date, so the same data always gives the same
recommendation; it changes when new results change the models, which never makes a number more likely.
On the real history no lottery shows an advantage, and the app says so. On simulated draws with a real
bias the engine finds it (tested).

**El Dorado's prizes.** From the official chance prize plan (Decreto 1068 de 2015, compiled by the DIAN,
as modified by Decreto 1390 de 2024): per peso bet, 4 cifras in order $4.500, 3 cifras $400, 2 cifras (la
pata) $50, 1 cifra (la uña) $5, 4 cifras in any order (combinado) $208, 3 cifras combinado $83; the 3, 2
and 1-digit bets are the last digits of the result, and only the highest category hit is paid. The prize
is paid on the bet before IVA (19%): $1.000 paid is a bet of $840,34. Prizes above 48 UVT ($2.513.952 in
2026, UVT $52.374) have 20% withheld. So $1.000 on 4 cifras wins $3.781.513 gross, $3.025.210 net. The
expected return is 30–42% of what is paid, depending on the bet. Baloto ($6.000, Revancha $3.000 more) and
MiLoto ($4.000) prizes come from each draw's pool and aren't fixed, so the app doesn't show them.

## Data sources (all free, no key, no account)
| Data | Source |
|---|---|
| Baloto, Revancha, MiLoto | baloto.com, the official site (paginated archive) |
| Dorado Mañana / Tarde / Noche | astroluna.co (last 100 draws with the quinta, and per-date pages back to 2023) |
| Chance results if astroluna doesn't answer | loteriasdehoy.co |
| The whole history in one go | this repository's default branch, `app/src/main/assets/history/*.csv` via raw.githubusercontent.com |

## How it updates
- **The repository**: `.github/workflows/history.yml` runs `scripts/update_history.py` twice a day
  (00:41 and 16:23 Colombia time) and commits new draws to `app/src/main/assets/history/`. Run it from the
  Actions tab with *backfill* to walk the whole archive again. The script is standard-library Python and
  waits between requests.
- **The app** merges three layers: the history bundled in the APK, the repository's copy (fetched at most
  every 3 hours, so a phone that was offline for weeks catches up), and the newest results straight from
  the sites. It refreshes on start, when reopened after 15 minutes, and every 15 minutes while it's open. Results are only ever added or
  completed (a quinta or draw number filled in), never removed. Everything is stored on the phone, so it
  works offline with what it has.

## Code map (`app/src/main/java/app/loto/analysis/`)
Engine (plain Java, no Android, tested on the JVM in `app/src/test`): `Game` (the six draw series, their
schedules and formats), `Holidays` (Colombian holidays), `Draw`, `History` (CSV store), `Sample`,
`Combi` (combinatorics, distributions), `Analysis` (frequencies, even/odd, endings, sums), `Randomness`
(the audit of single draws), `Predictor` (the models), `Models`
(incremental forecasting and scoring), `Recommender` (ranking, Monte Carlo test, track record), `Prizes`
(El Dorado's prize plan, IVA, withholding), `Pack` (the betting pack), `Odds`, `Fmt`. The betting pack, the track
record, the model explorer and the lotto prize tiers are still in the engine, with their tests, but no screen
shows them since 1.5.
Language: `T` (device language, number formats) and `Es` (the Spanish texts), plus `Fmt` for dates and times.
App: `MainActivity` (the head, carousel, draws, tab bar, background work), `LogoCarousel` + `Svg` (the logos), `SummaryTab`, `HistoryTab`,
`StatsTab`, `Charts` (the digit table), `Ui` (the type sizes, sections, cards and list rows, expandable details, buttons, number tiles,
tables, figures that count up, numbers that roll), `Reel` (a number's figures on reels),
`Theme` (Nova's colours, type, haptics, cards, rings, wells, lit and quiet buttons, the number tile that fades up), `StageView` (the black page),
`Data` (bundled + stored history, recommendation log), `Fetcher` (sources), `Net`,
`Notifier` + `DrawAlarmReceiver` + `ResultJobService` + `BootReceiver` (notifications). Nova's Android classes,
shared with Worldly, Fuji Remote and the TV launcher: `Scene` (the accent), `Stage` (flat cards), `Segmented` (the
switch), `GlassBar` (the tab bar and its glide), `Glyph` (Nova 2's icons, drawn from the `Nova_Visuals` repository's `icons/icons.js` path data: 24 grid, 1.5 units, 2 and
solid parts filled when chosen); `Look`,
`Optics`, `Lens` and `BackdropFrame` remain from the glass look and draw nothing now.

## Visual language
Since 3.0, **Nova, the driver display** (the `Nova_Visuals` repository), the same as the trip planner's, SAB
Monitor's and the other apps'. Until 2.x, Nova's glass look (navy glass cards, an icy light, silver figures, a face).

- **The page** is black (`StageView`), the status bar black over it.
- **Warm greys, sienna and clay** (Nova's palette since 3.6: muted and earthy, no frames). Text in ecru (#E9E0D0, for
  words and figures only, never a bar, a card or a button), soft (#BDB6A9) and label (#9C958A); hairlines #2A2824
  between rows. **Burnt sienna** (#8B5333) fills what matters most: the extra number's tile. **Clay** (#C18B68) marks
  the open tab, what's live or above expectation: a draw due any minute, the digits that came up more.
  **Sage** (#AAA58C) means fine and clay "needs a look", always with words. No glass, no glow, no gradients.
- **Cards** are flat #12110F, square, with no line round them. Lists are rows of 56 dp at least with #2A2824 hairlines
  16 dp in from each side. A section heading in 13 Bold soft capitals sits over each group, its kind (theoretical,
  descriptive, predictive evidence) in a small round-ended tag at the right.
- **The head** of the page: a kicker in spaced capitals (the lottery and what it is) over the tab's name, the title, in
  34 Bold capitals. Then the logos, in ink, with square dots under them.
- **Choices** of a few are a switch (`Segmented`), after a car's mode selector: cells on one
  ground (#1B1A17, #22201D on a card), the chosen one lighter (#4A463E) with its word in ecru at the same weight, the
  change fading over in 480 ms (until 3.6 a lit frame sliding to the choice, with a glint). Tap a word or swipe across. The lottery's draws, the amount bet on El Dorado and
  notifications Off / On. The amounts are figures, so not letter-spaced; a word that wouldn't fit its cell is drawn
  smaller, never cut short.
- **The tabs** are a near-black bar (#12110F, as the cards), no line (`GlassBar`), each an icon over its name; the open one
  clay with a heavier icon. Changing tab, a clay light glides along its top edge from the old tab to the new one (900 ms) and the
  page rises 28 dp into place (520 ms).
- **Numbers** sit on square tiles (#22201D, no frame; 48, 40 or 34 dp, the figures 0.38 of that, since 3.5), the
  figures in ecru Medium; the extra number (the quinta, the superbalota) has a burnt sienna tile. The latest result's
  tiles fade up one after another, as the display's start-up, all done within 1.2 s of the touch that
  asked for them (`Theme.Frame`).
- **Numbers roll** on reels as the page comes in, as an old counting machine's (`Reel`, `Ui.Roll`, since 3.5): each digit
  on a wheel of its own rolls from 0 up to it, the figures sliding down through the cell (the next coming in at the
  top), flat and inside the tile. A cell starts 45 ms after the one before, as the tiles fade up, on the count's
  ease-out, the row's last cell landing 1.2 s after the touch that asked for the page; a row below the tab bar rolls
  once half of it has scrolled into view (700 ms), and what's folded rolls when it's opened. A page drawn again in
  place (new results, more days) doesn't roll again.
- **Main figures count up**, as Budgetwise's and the trip planner's (`Ui.count`): El Dorado's prizes, the
  recommendation's probability, the chance of the top prize and the draws stored. On an ease-out they land 1.2 s after
  the touch that asked for them; a figure below the tab bar waits until half of it has scrolled into view, then counts
  in 700 ms. Another amount bet counts the prizes on from the old amounts at once, from the touch, landing in 0.7 s as
  Budgetwise's figures do when another month is picked (`Ui.recount`): nothing is built again. Another draw keeps the
  page until the new one is ready, built once the switch's ground has faded over (360 ms), its figures counting from
  nothing.
- **Haptics**: tabs, buttons and rows that open tick (`CONTEXT_CLICK`); a switch's choice moving and the carousel
  landing on another lottery tick as a segment (`SEGMENT_TICK` on Android 14 and up), following the phone's own
  touch-feedback setting.
- **Type** is Jost (SIL Open Font License, `app/src/main/assets/fonts/JOST-OFL.txt`), the face Budgetwise draws in on
  the phone, at Budgetwise's sizes and weights (`Ui.NAME` and the rest, from its `css/app.css`): Regular for what you
  read, a row's name 16 and its figure 16 on one baseline (the figure shrinking only so that the name's longest word
  fits beside it), what you read 14, notes, details and times 13, small notes 12; Medium for kickers, a table's heads,
  switch and tab words (12, 12, 12, 10) and a card's main figure (30, smaller only where it wouldn't fit); Bold for the
  page's title (34), section headings (13). Tags are 9, Medium capitals on a
  round-ended #36332D ground. Rows are 56 dp at least with 12 dp above and below, and the page's margin is 5.6% of the screen's
  width (16–24 dp), as Budgetwise's. Up to 3.3 the type was Futura 100 Text Medium, whose capitals are 8% taller and
  which carries two fifths more ink than Jost Regular: next to Budgetwise it looked big and heavy (3.4).
  Nothing you read is under 12, lines are 1.4–1.5 of the size apart, and a word and its number, or a time, never
  break across lines. Sentence case for what you read; capitals for labels. History's rows put the day (16) over its
  time (13), the draw's audit at its end, then the numbers.

## Play responsibly
Every lottery ticket has a negative expected return. The recommendations are for curiosity and
statistics, not a way to improve your odds: no model has shown an advantage over a fair draw, and the app
says so whenever that's the case.
