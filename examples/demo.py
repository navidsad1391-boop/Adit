"""Demo: generate Sorelo-style word-by-word captions in every format.

Run from the repo root::

    python examples/demo.py

It writes ``demo_en.vtt``, ``demo_en.ass`` and ``demo_fa.ass`` next to this
file so you can drop them into a video editor (Premiere, CapCut, YouTube…)
and see the word-pop effect.
"""

from __future__ import annotations

import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))

from adit import STYLES, estimate_word_timings, tokenize, to_ass, to_srt, to_vtt

HERE = os.path.dirname(os.path.abspath(__file__))


def build(text: str, style_key: str):
    style = STYLES[style_key]
    words = estimate_word_timings(tokenize(text), start=0.0)
    return style, words


def main() -> None:
    # English sample — bold-highlight style, exported as VTT + SRT
    style, words = build(
        "welcome back to the channel today we build captions",
        "bold-highlight",
    )
    with open(os.path.join(HERE, "demo_en.vtt"), "w", encoding="utf-8") as fh:
        fh.write(to_vtt(words, style))
    with open(os.path.join(HERE, "demo_en.srt"), "w", encoding="utf-8") as fh:
        fh.write(to_srt(words, style))
    print("wrote demo_en.vtt / demo_en.srt")

    # English sample — neon-glow style, ASS karaoke (full word-pop)
    style, words = build(
        "welcome back to the channel today we build captions",
        "neon-glow",
    )
    with open(os.path.join(HERE, "demo_en.ass"), "w", encoding="utf-8") as fh:
        fh.write(to_ass(words, style))
    print("wrote demo_en.ass")

    # Persian sample — RTL style with right-aligned ASS
    style, words = build(
        "سلام دنیا این یک نمونه زیرنویس فارسی است",
        "rtl-classic",
    )
    with open(os.path.join(HERE, "demo_fa.ass"), "w", encoding="utf-8") as fh:
        fh.write(to_ass(words, style))
    print("wrote demo_fa.ass")

    print("\nDrop the .ass files into Premiere / CapCut / VLC to preview the "
          "word-by-word highlight effect.")


if __name__ == "__main__":
    main()
