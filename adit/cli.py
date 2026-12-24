"""Command-line interface for Adit.

Examples
--------
List available styles::

    python -m adit.cli list-styles

Build captions from inline text::

    python -m adit.cli build --text "hello world this is adit" \
        --style bold-highlight --format vtt --out captions.vtt

Build captions from a transcript file (auto-detect Persian for RTL)::

    python -m adit.cli build --file transcript.txt --style rtl-classic \
        --format ass --out fa.ass
"""

from __future__ import annotations

import argparse
import sys
from typing import List

from . import __version__
from .core import group_into_segments
from .formats import to_ass, to_srt, to_vtt
from .preview import write_preview
from .styles import STYLES, list_styles
from .timing import estimate_word_timings, tokenize


def _read_text(args: argparse.Namespace) -> str:
    if args.file:
        with open(args.file, "r", encoding="utf-8") as fh:
            return fh.read()
    if args.text:
        return args.text
    return sys.stdin.read()


def _looks_rtl(text: str) -> bool:
    rtl_letters = sum(1 for ch in text if "\u0600" <= ch <= "\u06ff")
    latin = sum(1 for ch in text if "a" <= ch.lower() <= "z")
    return rtl_letters > latin


def _build(words: List[str], args: argparse.Namespace, style):
    start = args.start
    wps = 1.0 / args.rate if args.rate else None
    if wps:
        # estimate_word_timings uses chars/second; convert for convenience
        cps = max(1.0, args.rate * 6.0)
    else:
        cps = 14.0
    return estimate_word_timings(
        words, start=start, chars_per_second=cps
    )


def cmd_build(args: argparse.Namespace) -> int:
    text = _read_text(args).strip()
    if not text:
        print("error: no input text (use --text, --file, or pipe via stdin)", file=sys.stderr)
        return 2

    # Auto-detect RTL (Persian/Arabic) and switch to the RTL style unless the
    # user explicitly asked for something else.
    if args.style == "auto":
        style = STYLES["rtl-classic"] if _looks_rtl(text) else STYLES["bold-highlight"]
        print(f"auto-selected style: {style.name_en} ({style.name_fa})", file=sys.stderr)
    else:
        style = STYLES.get(args.style)
        if style is None:
            print(f"error: unknown style '{args.style}'.\n{list_styles()}", file=sys.stderr)
            return 2

    words = tokenize(text)
    timed = _build(words, args, style)

    if args.format == "srt":
        content = to_srt(timed, style, word_level=not args.lines)
    elif args.format == "vtt":
        content = to_vtt(timed, style, word_level=not args.lines)
    else:  # ass
        content = to_ass(timed, style, title=args.title)

    if args.out:
        with open(args.out, "w", encoding="utf-8") as fh:
            fh.write(content)
        print(f"wrote {args.format.upper()} ({len(timed)} words) -> {args.out}", file=sys.stderr)
    else:
        sys.stdout.write(content)
    return 0


def cmd_preview(args: argparse.Namespace) -> int:
    write_preview(args.out)
    print(f"wrote live style gallery ({len(STYLES)} styles) -> {args.out}", file=sys.stderr)
    return 0


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(
        prog="adit",
        description="Sorelo-inspired subtitle styling & generation toolkit.",
    )
    p.add_argument("--version", action="version", version=f"adit {__version__}")
    sub = p.add_subparsers(dest="command", required=True)

    ls = sub.add_parser("list-styles", help="list built-in caption styles")
    ls.set_defaults(func=lambda a: (print(list_styles()), 0)[1])

    pv = sub.add_parser("preview", help="generate the live animated style gallery")
    pv.add_argument("--out", default="preview.html", help="output HTML file")
    pv.set_defaults(func=cmd_preview)

    b = sub.add_parser("build", help="generate styled captions")
    src = b.add_mutually_exclusive_group()
    src.add_argument("--text", help="inline transcript text")
    src.add_argument("--file", help="path to a transcript .txt file")
    b.add_argument(
        "--style",
        default="auto",
        help="caption style key (default: auto-detect from language)",
    )
    b.add_argument(
        "--format",
        choices=["srt", "vtt", "ass"],
        default="vtt",
        help="output subtitle format",
    )
    b.add_argument("--out", help="output file (default: stdout)")
    b.add_argument("--start", type=float, default=0.0, help="start time in seconds")
    b.add_argument(
        "--rate",
        type=float,
        default=2.5,
        help="approximate speaking rate in words/second (affects timing)",
    )
    b.add_argument(
        "--lines",
        action="store_true",
        help="emit one cue per line instead of word-by-word",
    )
    b.add_argument("--title", default="Adit captions", help="ASS script title")
    b.set_defaults(func=cmd_build)
    return p


def main(argv: List[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
