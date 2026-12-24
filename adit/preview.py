"""Self-contained live HTML gallery for the caption style catalog.

The page is intentionally dependency-free: open ``preview.html`` in a browser
or serve it with ``python -m http.server``.  JavaScript drives one shared
timeline so every card demonstrates the same word-by-word rhythm.
"""

from __future__ import annotations

import argparse
import html
from typing import List, Optional

from .styles import STYLES, CaptionStyle

SAMPLE_FA = "همین الان این"
SAMPLE_EN = "right now this"


def _css_background(style: CaptionStyle) -> str:
    """ASS alpha is inverted relative to CSS alpha (00 opaque, FF clear)."""
    r = int(style.bg_color[0:2], 16)
    g = int(style.bg_color[2:4], 16)
    b = int(style.bg_color[4:6], 16)
    alpha = (255 - int(style.bg_alpha, 16)) / 255.0
    return f"rgba({r}, {g}, {b}, {alpha:.3f})"


def _word_html(style: CaptionStyle, word: str, index: int) -> str:
    sticker = ""
    if style.emoji:
        sticker = f'<span class="sticker" aria-hidden="true">{html.escape(style.emoji)}</span>'
    return (
        f'<span class="word" data-index="{index}" style="--rotation:{style.rotation:g}deg">'
        f'{sticker}<span class="word-text">{html.escape(word)}</span></span>'
    )


def _caption_html(style: CaptionStyle, sample: str) -> str:
    words = sample.split()
    rendered = [_word_html(style, word, i) for i, word in enumerate(words)]
    if style.layout == "stacked":
        line = "".join(f'<div class="stack-line">{word}</div>' for word in rendered)
    elif style.layout == "two_line" and len(rendered) > 1:
        line = f'<div class="line first">{rendered[0]}</div><div class="line rest">{" ".join(rendered[1:])}</div>'
    else:
        line = f'<div class="line">{" ".join(rendered)}</div>'
    cursor = '<span class="cursor" aria-hidden="true">|</span>' if style.entrance == "typewriter" else ""
    return f'<div class="caption">{line}{cursor}</div>'


def _card(style: CaptionStyle, sample: str) -> str:
    badges = []
    if style.trending_rank:
        badges.append(f'<span class="badge rank">#{style.trending_rank}</span>')
    if style.pro:
        badges.append('<span class="badge pro">PRO</span>')
    if style.is_new:
        badges.append('<span class="badge new">جدید</span>')
    if style.rtl:
        badges.append('<span class="badge rtl">RTL</span>')

    wave = ""
    if style.entrance == "wave":
        wave = '<span class="waveform" aria-hidden="true">' + "".join(
            f'<i style="--bar:{i};--h:{10 + (i % 5) * 5}px;--delay:{i * -80}ms"></i>' for i in range(17)
        ) + "</span>"
    emoji_above = " has-emoji-above" if style.emoji and style.emoji_position == "above" else ""
    pill_border = ""
    if style.layout == "pill" and style.bg_alpha == "FF":
        pill_border = f"2px solid #{style.outline_color}"
    has_rtl_text = any("\u0600" <= ch <= "\u06ff" for ch in sample)
    direction = "rtl" if style.rtl or has_rtl_text else "ltr"
    return f"""
    <article class="card" data-trend="{'1' if style.trending_rank else '0'}"
             data-new="{'1' if style.is_new else '0'}" data-pro="{'1' if style.pro else '0'}"
             data-rtl="{'1' if style.rtl else '0'}">
      <div class="stage layout-{style.layout} ent-{style.entrance} act-{style.active_effect}{emoji_above}"
           data-entrance="{style.entrance}" data-effect="{style.active_effect}"
           data-mode="{style.highlight_mode}" data-emoji-pos="{style.emoji_position}"
           data-glow="{'1' if style.glow else '0'}"
           style="--tc:#{style.text_color};--hl:#{style.highlight_color};
                  --bg:{_css_background(style)};--ol:#{style.outline_color};
                  --sc:#{style.shadow_color};--ow:{style.outline}px;--sh:{style.shadow}px;
                  --pill-border:{pill_border};--glow:{'1' if style.glow else '0'}"
           dir="{direction}">{wave}{_caption_html(style, sample)}</div>
      <div class="meta">
        <div class="name">{html.escape(style.name_en)} <span class="fa">{html.escape(style.name_fa)}</span></div>
        <div class="badges">{''.join(badges)}</div>
      </div>
      <div class="desc">{html.escape(style.description)}</div>
    </article>"""


_CSS = r"""
:root{--page:#0d0d10;--card:#17171c;--txt:#f2f2f5;--mut:#9a9aa5;--font-scale:1}
*{box-sizing:border-box;margin:0;padding:0}
body{background:var(--page);color:var(--txt);font-family:system-ui,-apple-system,'Segoe UI',Tahoma,sans-serif;padding:24px}
header, .toolbar, .grid{max-width:1100px;margin-left:auto;margin-right:auto}
header{margin-bottom:16px}h1{font-size:27px;margin-bottom:7px}.sub{color:var(--mut);font-size:14px;line-height:1.8}
.toolbar{display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin:16px 0}
button,.tab{background:#1e1e24;border:1px solid #34343e;color:var(--txt);padding:8px 14px;border-radius:999px;cursor:pointer;font-size:14px}
button:hover,.tab:hover{border-color:#777784}.tab.on{background:#fff;color:#111;border-color:#fff}
.size{display:flex;align-items:center;gap:8px;color:var(--mut);font-size:13px}.size input{accent-color:#fff;width:130px}
.tabs{display:flex;gap:8px;flex-wrap:wrap;margin:12px 0 18px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:16px}
.card{background:var(--card);border:1px solid #26262e;border-radius:16px;padding:14px;min-width:0}
.stage{position:relative;background:#000;border-radius:12px;min-height:126px;display:flex;align-items:center;justify-content:center;text-align:center;padding:20px 14px;overflow:hidden}
.stage.has-emoji-above{padding-top:42px}
.caption{position:relative;z-index:2;max-width:100%;font-size:calc(26px * var(--font-scale));line-height:1.45;font-weight:800}
.line{display:flex;align-items:center;justify-content:center;flex-wrap:wrap;gap:0 7px}.line.first{margin-bottom:5px}.line.rest{display:flex;justify-content:center;flex-wrap:wrap;gap:0 7px}
.stack-line{display:block}.word{position:relative;display:inline-block;color:var(--tc);font-weight:800;white-space:nowrap;
  text-shadow:var(--sh) var(--sh) 0 var(--sc);-webkit-text-stroke:var(--ow) var(--ol);paint-order:stroke fill;
  transform:rotate(var(--rotation));transition:color .12s,transform .16s,filter .2s,opacity .2s,background .12s;opacity:0}
.word.seen{opacity:1}.word.future{opacity:0}.word.active{opacity:1;color:var(--hl);transform:rotate(0deg)}
.stage[data-entrance="none"] .word,.stage[data-entrance="fade"] .word,.stage[data-entrance="blur"] .word,.stage[data-entrance="wave"] .word{opacity:1}
.stage[data-entrance="fade"] .word{opacity:.62}.stage[data-entrance="fade"] .word.active{opacity:1}
.stage[data-entrance="blur"] .word{filter:blur(5px)}.stage[data-entrance="blur"] .word.seen,.stage[data-entrance="blur"] .word.active{filter:blur(0)}
.stage[data-entrance="rise"] .word.future{transform:translateY(18px) rotate(var(--rotation))}
.stage[data-entrance="pop"] .word.active,.stage[data-entrance="wave"] .word.active{transform:rotate(0deg) scale(1.28)}
.stage[data-effect="scale"] .word.active{transform:rotate(0deg) scale(1.38)}
.stage[data-effect="glow"] .word.active,.stage[data-glow="1"] .word.active{text-shadow:0 0 7px var(--hl),0 0 22px var(--hl),var(--sh) var(--sh) 0 var(--sc)}
.stage[data-effect="underline"] .word.active{text-decoration:underline;text-decoration-color:var(--hl);text-decoration-thickness:4px;text-underline-offset:5px}
.stage[data-effect="bracket"] .word.active .word-text::before{content:'[';color:var(--hl)}.stage[data-effect="bracket"] .word.active .word-text::after{content:']';color:var(--hl)}
.stage[data-effect="box"] .word.active,.stage[data-effect="pill"] .word.active{background:var(--hl);color:#111;-webkit-text-stroke:0;padding:2px 9px;border-radius:5px;box-shadow:0 0 16px var(--hl)}
.stage[data-effect="pill"] .word.active{border-radius:999px;padding:2px 15px}
.stage.layout-pill .caption,.stage.layout-box .caption,.stage.layout-bubble .caption{background:var(--bg);padding:8px 15px;border-radius:12px;border:var(--pill-border)}
.stage.layout-box .caption{border-radius:4px}.stage.layout-bubble .caption{border-radius:18px;position:relative}
.stage.layout-bubble .caption::after{content:'';position:absolute;bottom:-10px;right:28px;border-width:10px 10px 0 0;border-style:solid;border-color:var(--bg) transparent transparent transparent}
.stage.layout-stacked .caption{display:flex;flex-direction:column;gap:2px}.stage[data-mode="single"] .caption{font-size:calc(38px * var(--font-scale))}
.stage[data-mode="single"] .word:not(.active){display:none}
.stage[data-entrance="typewriter"] .word.future{display:none}.cursor{display:inline-block;color:var(--hl);font-weight:800;animation:blink 1s steps(1) infinite;margin-inline-start:3px}
.sticker{display:none;position:absolute;z-index:3;font-size:calc(30px * var(--font-scale));line-height:1;filter:drop-shadow(0 3px 3px #0008)}
.stage[data-emoji-pos="above"] .sticker{display:block;top:-37px;left:50%;transform:translateX(-50%) scale(.5);opacity:0;transition:opacity .15s,transform .18s}
.stage[data-emoji-pos="above"] .word.active .sticker{opacity:1;transform:translateX(-50%) scale(1.15)}
.stage[data-emoji-pos="before"] .word.active .sticker,.stage[data-emoji-pos="after"] .word.active .sticker{display:inline-block;position:static;transform:none;opacity:1;margin:0 4px}
.stage[data-emoji-pos="after"] .word{display:inline-flex;align-items:center}.stage[data-emoji-pos="after"] .sticker{order:2}.stage[data-emoji-pos="after"] .word-text{order:1}
.waveform{position:absolute;z-index:1;bottom:12px;left:50%;transform:translateX(-50%);display:flex;align-items:end;gap:4px;height:42px;opacity:.65}
.waveform i{display:block;width:5px;height:var(--h);background:var(--hl);border-radius:3px;animation:wavePulse 1s ease-in-out infinite;animation-delay:var(--delay)}
.meta{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-top:12px}.name{font-weight:700;font-size:15px}.name .fa{color:var(--mut);font-weight:500;font-size:13px}.badges{display:flex;gap:5px;flex-wrap:wrap;justify-content:flex-end}
.badge{font-size:11px;padding:3px 8px;border-radius:999px;font-weight:700;white-space:nowrap}.badge.pro{background:linear-gradient(90deg,#b06bff,#ff5fa2);color:#fff}.badge.new{background:#2c2c34;color:#ffd400}.badge.rank{background:#ffd400;color:#111}.badge.rtl{background:#0a3a2a;color:#39ff6a}
.desc{color:var(--mut);font-size:13px;margin-top:7px;line-height:1.55;min-height:40px}
@keyframes blink{0%,49%{opacity:1}50%,100%{opacity:0}}@keyframes wavePulse{0%,100%{transform:scaleY(.45)}50%{transform:scaleY(1.35)}}
@media(max-width:600px){body{padding:14px}.grid{grid-template-columns:1fr}.stage{min-height:116px}.name .fa{display:block}}
"""

_JS = r"""
(() => {
  const stages = [...document.querySelectorAll('.stage')];
  const tabs = [...document.querySelectorAll('.tab')];
  let running = true;
  let started = performance.now();
  let pausedAt = 0;
  const step = 650;
  const hold = 750;

  function update(now) {
    const elapsed = now - started;
    stages.forEach(stage => {
      const words = [...stage.querySelectorAll('.word')];
      if (!words.length) return;
      const mode = stage.dataset.mode;
      const entrance = stage.dataset.entrance;
      const cycle = words.length * step + hold;
      const t = ((elapsed % cycle) + cycle) % cycle;
      const inHold = t >= words.length * step;
      let current = inHold ? words.length - 1 : Math.floor(t / step);
      let active = inHold ? -1 : current;
      if (mode === 'first') active = 0;
      if (mode === 'last') active = words.length - 1;
      if (mode === 'single' && inHold) active = words.length - 1;
      if (mode === 'none') active = -1;
      const allVisible = ['fade', 'blur', 'wave', 'none'].includes(entrance) || ['first', 'last', 'none'].includes(mode);
      words.forEach((word, i) => {
        const isActive = i === active;
        word.classList.toggle('active', isActive);
        word.classList.toggle('seen', allVisible || (current >= 0 && i <= current));
        word.classList.toggle('future', !allVisible && (current < 0 || i > current));
      });
    });
  }

  function frame(now) {
    if (running) update(now);
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);

  const play = document.getElementById('play');
  play.addEventListener('click', () => {
    const now = performance.now();
    if (running) { running = false; pausedAt = now; play.textContent = '▶ ادامه'; }
    else { started += now - pausedAt; running = true; play.textContent = '⏸ توقف'; }
  });
  document.getElementById('replay').addEventListener('click', () => { started = performance.now(); });
  document.getElementById('size').addEventListener('input', event => {
    document.documentElement.style.setProperty('--font-scale', event.target.value / 100);
  });
  tabs.forEach(tab => tab.addEventListener('click', () => {
    tabs.forEach(item => item.classList.remove('on'));
    tab.classList.add('on');
    const filter = tab.dataset.filter;
    document.querySelectorAll('.card').forEach(card => {
      const show = filter === 'all' || card.dataset[filter] === '1';
      card.style.display = show ? '' : 'none';
    });
  }));
})();
"""


def render_preview_html(sample_fa: str = SAMPLE_FA, sample_en: str = SAMPLE_EN) -> str:
    ordered = sorted(
        STYLES.values(),
        key=lambda s: (s.trending_rank is None, s.trending_rank or 99, s.key),
    )
    cards = []
    for style in ordered:
        # The reference gallery uses the same Persian sample across looks;
        # direction is detected from the text, independently of the style key.
        cards.append(_card(style, sample_fa))
    return f"""<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Adit — Caption Style Gallery</title>
<style>{_CSS}</style>
</head>
<body>
<header>
  <h1>Adit — گالری زنده استایل‌های زیرنویس</h1>
  <p class="sub">{len(ordered)} استایل با انیمیشن کلمه‌به‌کلمه؛ پاپ، فوکوس، درخشش، استیکر، موج صدا، تایپ‌رایتر و چرخش. متن نمونه‌ی همه‌ی کارت‌ها: «{html.escape(sample_fa)}»</p>
</header>
<div class="toolbar">
  <button id="play" type="button">⏸ توقف</button>
  <button id="replay" type="button">↻ از اول</button>
  <label class="size">اندازه متن <input id="size" type="range" min="70" max="140" value="100"></label>
</div>
<div class="tabs" role="tablist">
  <button class="tab on" data-filter="all" type="button">همه</button>
  <button class="tab" data-filter="trend" type="button">🔥 ترند</button>
  <button class="tab" data-filter="new" type="button">جدید</button>
  <button class="tab" data-filter="pro" type="button">PRO</button>
  <button class="tab" data-filter="rtl" type="button">فارسی / عربی</button>
</div>
<main class="grid">{''.join(cards)}</main>
<script>{_JS}</script>
</body>
</html>"""


def write_preview(path: str) -> str:
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(render_preview_html())
    return path


def main(argv: Optional[List[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Generate the live style preview HTML.")
    parser.add_argument("--out", default="preview.html", help="output HTML file")
    args = parser.parse_args(argv)
    write_preview(args.out)
    print(f"wrote {args.out} ({len(STYLES)} styles)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
