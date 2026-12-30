/* LotoLab's icon: a white four-leaf clover on the page's violet, one leaf in gold, its stem see-through.
 *
 *     node scripts/icon.js [<file.png>]      writes the app's icons, or one 512 px picture of it (needs Playwright and its Chromium)
 *
 * Its units are 512 across what launchers show, about the middle 72 dp of the adaptive icon's 108. It stands where the eye puts its
 * middle, by what each part weighs, not where its box does. The drawing is Budgetwise's way: white that fades to a tint of the ground, one part in the accent,
 * see-through parts behind and a soft shade.
 */
'use strict';
const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const ROOT = path.join(__dirname, '..'), RES = path.join(ROOT, 'app/src/main/res');
const PARTS = [ // back to front; turn: degrees and what it turns about
  { fill: 'clear', much: 0.55, d: 'M298.7 395.2L299.5 396.6L301.1 398.7L302.2 400.6L303.5 402.3L304.6 403.9L306.1 405.8L307.0 407.3L308.6 409.4L309.9 411.2L311.3 412.9L312.4 414.6L313.9 416.4L315.0 417.9L316.6 420.0L318.0 421.9L319.4 423.5L320.7 425.2L322.3 427.0L323.9 429.1L325.1 430.5L326.1 431.9L328.0 434.0L329.4 435.8L331.0 437.5L333.4 440.3L335.2 442.0L336.5 443.0L337.8 444.0L339.9 445.2L342.2 446.2L344.5 447.0L346.9 447.5L349.3 447.9L351.8 447.9L354.2 447.8L356.6 447.4L359.0 446.7L361.3 445.9L363.5 444.8L365.6 443.5L367.5 442.0L369.3 440.3L370.9 438.5L372.4 436.5L373.6 434.3L374.6 432.1L375.1 430.6L375.8 428.2L376.1 426.6L376.3 424.1L376.3 422.5L376.2 420.1L375.9 418.4L375.6 416.8L374.9 414.5L373.9 412.2L373.2 410.8L371.9 408.7L370.9 407.4L369.3 405.5L367.6 404.0L362.9 406.0L358.9 407.3L354.7 408.3L350.6 409.1L346.3 409.6L341.9 409.8L337.6 409.8L333.3 409.4L327.8 408.5L323.2 407.4L317.9 405.6L313.5 403.7L308.5 401.0L304.5 398.4L299.9 394.9L296.3 391.7L297.2 393.3Z' },
  { fill: 'white', d: 'M423.8 295.1L425.6 290.4L426.3 287.6L427.0 284.6L427.6 279.9L427.8 274.9L427.6 271.8L427.3 269.0L426.3 264.1L424.9 259.5L423.8 256.7L422.5 254.0L420.0 249.7L418.3 247.2L416.4 244.9L413.0 241.3L410.9 239.3L408.5 237.4L404.5 234.8L400.1 232.4L397.3 231.2L394.6 230.2L389.8 229.0L385.1 228.2L382.2 228.0L379.1 227.9L374.4 228.2L369.7 229.0L272.3 253.9L270.9 254.4L269.7 254.9L268.6 255.7L267.5 256.7L266.6 257.7L265.9 258.9L265.3 260.3L265.0 261.5L264.8 262.8L264.8 264.1L265.0 265.4L265.3 266.5L295.2 360.7L296.3 363.9L298.2 367.9L300.7 372.3L302.4 374.8L304.2 377.0L307.5 380.5L311.2 383.8L313.6 385.5L316.1 387.2L320.5 389.5L323.2 390.7L326.1 391.7L330.9 393.0L334.0 393.6L336.9 393.9L340.1 394.1L343.2 394.0L346.3 393.8L349.5 393.3L352.5 392.6L355.5 391.8L358.5 390.7L361.3 389.5L365.8 387.1L368.3 385.4L370.9 383.6L373.3 381.5L375.5 379.3L377.6 377.0L379.6 374.5L382.0 370.8L383.6 368.1L384.9 365.2L386.1 362.3L387.0 359.3L387.8 356.2L388.6 351.3L388.9 348.3L388.9 345.3L388.7 342.0L388.4 338.8L387.8 335.8L386.5 331.0L386.3 329.9L386.3 328.9L386.5 327.8L386.8 326.9L387.3 325.8L388.4 324.3L389.9 323.1L391.2 322.5L394.4 321.6L397.3 320.6L401.7 318.6L406.0 316.1L408.5 314.4L410.8 312.5L414.4 309.1L416.5 306.8L418.3 304.5L421.1 300.4L422.5 297.9Z' },
  { fill: 'white', d: 'M85.8 208.4L84.0 212.8L83.1 215.7L82.4 218.6L81.6 223.5L81.3 226.5L81.3 229.5L81.6 234.4L82.1 237.5L82.7 240.4L84.1 245.1L85.3 248.0L86.5 250.6L89.0 254.9L91.8 258.8L93.8 261.1L95.8 263.2L99.6 266.5L101.9 268.2L104.5 269.9L108.9 272.2L113.3 274.0L116.2 274.9L119.1 275.7L123.9 276.5L128.7 276.7L131.8 276.7L134.6 276.4L139.3 275.7L236.7 250.7L238.1 250.3L239.3 249.7L240.4 249.0L241.4 248.1L242.4 247.0L243.1 245.9L243.6 244.7L244.0 243.3L244.2 242.1L244.3 240.8L244.1 239.5L243.8 238.1L213.9 143.9L212.7 140.7L210.9 136.7L208.4 132.4L206.6 129.9L204.8 127.6L201.6 124.1L197.8 120.9L195.3 119.0L192.9 117.5L188.5 115.1L185.8 114.0L182.9 112.9L178.3 111.7L175.2 111.1L172.1 110.7L169.0 110.6L165.8 110.6L162.7 110.9L159.6 111.4L156.5 112.0L153.6 112.9L150.6 113.9L147.7 115.1L143.3 117.5L140.7 119.2L138.2 121.1L135.8 123.1L133.6 125.3L131.5 127.6L129.5 130.1L127.7 132.7L126.1 135.5L124.2 139.4L123.0 142.3L122.0 145.4L121.2 148.4L120.4 153.3L120.2 156.4L120.2 159.3L120.3 162.7L120.7 165.8L121.3 168.9L122.5 173.6L122.7 174.8L122.7 176.0L122.5 176.9L122.3 177.8L121.8 178.9L121.1 179.8L120.4 180.5L118.9 181.6L117.8 182.1L112.9 183.6L108.5 185.4L105.8 186.9L103.3 188.3L99.3 191.3L96.9 193.3L94.8 195.3L91.6 199.0L89.8 201.4L88.1 204.0Z' },
  { fill: 'white', d: 'M210.6 421.1L213.3 422.2L216.2 423.3L221.0 424.5L223.9 425.1L226.9 425.4L231.7 425.6L236.7 425.3L239.7 424.8L242.6 424.2L247.3 422.7L250.0 421.7L252.8 420.3L256.9 418.0L261.0 415.1L263.3 413.1L265.4 411.1L268.7 407.3L270.4 404.9L272.1 402.4L274.4 398.0L276.2 393.6L277.2 390.6L277.9 387.8L278.7 382.9L279.0 378.2L278.9 375.1L278.7 372.2L277.9 367.5L253.0 270.1L252.5 268.7L251.9 267.5L251.2 266.5L250.3 265.4L249.2 264.5L248.1 263.8L246.9 263.2L245.5 262.8L244.3 262.6L243.0 262.6L241.7 262.7L240.3 263.1L146.1 293.0L143.0 294.1L139.0 296.0L134.6 298.5L132.1 300.2L129.8 302.0L126.2 305.4L123.1 309.0L121.3 311.3L119.7 313.9L117.3 318.3L116.2 321.0L115.1 323.9L113.9 328.5L113.3 331.6L113.0 334.7L112.8 337.9L112.8 341.0L113.1 344.1L113.6 347.2L114.2 350.3L115.1 353.3L116.1 356.3L117.4 359.1L119.7 363.6L121.4 366.1L123.3 368.7L125.3 371.0L127.5 373.3L129.9 375.4L132.4 377.4L136.0 379.8L138.8 381.3L141.7 382.7L144.6 383.9L147.6 384.8L150.6 385.6L155.5 386.4L158.6 386.7L161.5 386.7L164.9 386.5L168.0 386.1L171.1 385.6L175.8 384.3L177.0 384.1L177.9 384.1L179.1 384.3L180.0 384.6L181.1 385.1L182.6 386.2L183.3 387.1L183.8 387.9L184.3 389.0L185.8 393.9L187.7 398.3L189.1 401.0L190.6 403.5L193.5 407.6L195.4 409.8L197.5 412.0L201.2 415.3L203.6 417.0L206.2 418.7Z' },
  { fill: 'accent', d: 'M298.5 83.6L295.8 82.4L292.9 81.4L288.3 80.1L283.4 79.3L280.5 79.1L277.4 79.1L272.4 79.4L269.6 79.8L266.5 80.5L262.0 81.8L257.4 83.8L254.8 85.1L252.2 86.7L248.1 89.6L245.9 91.5L243.7 93.6L240.4 97.3L238.7 99.7L237.0 102.3L234.6 106.7L232.8 111.1L231.9 114.0L231.2 116.9L230.4 121.7L230.1 126.5L230.2 129.6L230.4 132.4L231.2 137.1L256.1 234.5L256.6 235.9L257.1 237.1L257.9 238.2L258.8 239.2L259.9 240.2L261.0 240.9L262.2 241.4L263.5 241.8L264.8 242.0L266.1 242.0L267.4 241.9L268.7 241.6L362.9 211.7L366.1 210.5L370.1 208.7L374.5 206.2L377.0 204.4L379.2 202.6L382.7 199.4L386.0 195.6L387.8 193.1L389.4 190.7L391.7 186.3L392.9 183.6L393.9 180.7L395.2 176.1L395.7 173.0L396.1 169.9L396.3 166.8L396.2 163.7L395.7 158.7L395.2 155.7L394.4 152.6L393.4 149.6L392.3 146.7L390.9 143.9L389.4 141.1L387.7 138.5L385.8 136.0L383.7 133.6L381.5 131.4L379.2 129.2L376.7 127.3L374.1 125.5L370.3 123.3L367.4 121.9L364.5 120.8L361.5 119.8L358.5 119.0L353.5 118.2L350.5 118.0L347.5 118.0L344.2 118.1L341.0 118.5L338.0 119.1L333.2 120.3L332.1 120.5L330.9 120.5L330.0 120.3L329.1 120.1L328.0 119.6L327.0 118.9L326.3 118.2L325.2 116.7L324.8 115.6L323.2 110.7L321.4 106.3L320.0 103.6L318.5 101.1L315.6 97.1L313.7 94.9L311.6 92.6L307.8 89.4L305.5 87.6L302.9 85.9Z' },
];
const CENTRE = [252.6, 257.9], SIZE = 0.96; // the mark's middle, and how large it stands
const CLEAR = '#C6AEF7';

const blend = (id, [x1, y1, x2, y2], stops) => `<linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}">${stops.map(([at, c]) => `<stop offset="${at}" stop-color="${c}"/>`).join('')}</linearGradient>`;
const DEFS = `<defs>${blend('ground', [0, 0, 0, 512], [[0, '#3A2C68'], [1, '#0A0714']])}
  ${blend('white', [0, 90, 0, 400], [[0, '#FFFFFF'], [.35, '#FDFDFE'], [.6, '#F5F2FB'], [.82, '#E9E1F6'], [1, '#DDD2F2']])}
  ${blend('accent', [250, 70, 400, 230], [[0, '#FFE6A6'], [1, '#C89A4E']])}
  <filter id="shade" filterUnits="userSpaceOnUse" x="-60" y="-60" width="640" height="640" color-interpolation-filters="sRGB"><feDropShadow dx="0" dy="13" stdDeviation="13" flood-color="#000" flood-opacity=".4"/></filter></defs>`;
const GROUP = {}; // parts of one light share their shade, so none falls on its neighbour
for (const p of PARTS) (GROUP[p.fill] ||= []).push(p);
const about = ({ turn, size = 1 }) => (turn ? ` transform="rotate(${turn.join(' ')})"` : size !== 1 ? ` transform="translate(256 256) scale(${size}) translate(-256 -256)"` : '');
const MARK = `<g transform="translate(256 256) scale(${SIZE}) translate(${-CENTRE[0]} ${-CENTRE[1]})">${Object.entries(GROUP).map(([fill, parts]) => fill === 'clear'
  ? parts.map((p) => `<path d="${p.d}" fill="${CLEAR}" fill-opacity="${p.much}" fill-rule="evenodd"${about(p)}/>`).join('')
  : `<g${fill === 'lamps' ? '' : ' filter="url(#shade)"'}>${parts.map((p) => `<path d="${p.d}" fill="url(#${fill === 'white' ? 'white' : 'accent'})"${about(p)}/>`).join('')}</g>`).join('')}</g>`;
const GROUND = '<rect x="-128" y="-128" width="768" height="768" fill="url(#ground)"/>';
const SHOWN = [0, 512], WHOLE = [-128, 768];

/** The silhouette for themed icons, on the 108 grid: the see-through parts see-through, as in the icon. */
function silhouette() {
  const k = 72 / 512, two = (n) => +n.toFixed(5);
  const path = ({ fill, much, turn, size = 1, d }) => {
    const p = `<path android:fillColor="#FFFFFFFF"${fill === 'clear' ? ` android:fillAlpha="${Math.max(.3, much)}" android:fillType="evenOdd"` : ''} android:pathData="${d}" />`;
    if (turn) return `<group android:rotation="${turn[0]}" android:pivotX="${turn[1]}" android:pivotY="${turn[2]}">${p}</group>`;
    return size !== 1 ? `<group android:scaleX="${size}" android:scaleY="${size}" android:pivotX="256" android:pivotY="256">${p}</group>` : p;
  };
  const parts = PARTS;
  return `<?xml version="1.0" encoding="utf-8"?>
<!-- The themed icon's silhouette: the clover, drawn by scripts/icon.js -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <group android:translateX="${two(54 - CENTRE[0] * SIZE * k)}" android:translateY="${two(54 - CENTRE[1] * SIZE * k)}" android:scaleX="${two(SIZE * k)}" android:scaleY="${two(SIZE * k)}">
${parts.map((p) => '        ' + path(p)).join('\n')}
    </group>
</vector>
`;
}

(async () => {
  const browser = await chromium.launch(), page = await browser.newPage();
  const shoot = async (file, w, h, inner, quality = 1) => {
    await page.setViewportSize({ width: w, height: h });
    await page.setContent(`<style>html,body{margin:0;background:none}svg{display:block}</style>${inner}`);
    let shot = await page.screenshot({ omitBackground: true });
    if (file && file.endsWith('.webp')) { // Chromium writes the file; quality 1 keeps every pixel
      const url = await page.evaluate(async ([png, quality]) => {
        const img = new Image();
        img.src = png;
        await img.decode();
        const c = Object.assign(document.createElement('canvas'), { width: img.width, height: img.height });
        c.getContext('2d').drawImage(img, 0, 0);
        return c.toDataURL('image/webp', quality);
      }, ['data:image/png;base64,' + shot.toString('base64'), quality]);
      shot = Buffer.from(url.split(',')[1], 'base64');
    }
    if (file) fs.writeFileSync(file, shot);
    return shot;
  };
  const draw = (file, px, { view = SHOWN, mark = true, back = true, round = 0, quality }) => shoot(file, px, px,
    `<svg width="${px}" height="${px}" viewBox="${view[0]} ${view[0]} ${view[1]} ${view[1]}" style="border-radius:${round * 100}%">${DEFS}${back ? GROUND : ''}${mark ? MARK : ''}</svg>`, quality);
  if (process.argv[2]) await draw(process.argv[2], 512, { round: .22 });
  else {
    for (const [dpi, k] of [['mdpi', 1], ['hdpi', 1.5], ['xhdpi', 2], ['xxhdpi', 3], ['xxxhdpi', 4]]) {
      const to = (name) => path.join(RES, `mipmap-${dpi}`, name + '.webp');
      await draw(to('ic_launcher_foreground'), 108 * k, { view: WHOLE, back: false });
      await draw(to('ic_launcher_background'), 108 * k, { view: WHOLE, mark: false });
    }
    await draw(path.join(ROOT, 'assets/icon.webp'), 1024, { view: WHOLE, quality: .92 });
    fs.writeFileSync(path.join(RES, 'drawable/ic_launcher_monochrome.xml'), silhouette());
  }
  await browser.close();
})();
