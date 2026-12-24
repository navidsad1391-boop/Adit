"""Adit — a tiny Sorelo-inspired subtitle styling & generation toolkit.

Adit turns a plain transcript into timed, styled captions and exports them to
the formats Sorelo and other editors speak: SRT, WebVTT and ASS (with karaoke
and per-word animation: pop, focus-blur, glow, fades).
"""

from .styles import CaptionStyle, STYLES, get_style, list_styles
from .timing import Word, tokenize, estimate_word_timings
from .core import Segment, group_into_segments
from .formats import to_srt, to_vtt, to_ass

__all__ = [
    "CaptionStyle",
    "STYLES",
    "get_style",
    "list_styles",
    "Word",
    "tokenize",
    "estimate_word_timings",
    "Segment",
    "group_into_segments",
    "to_srt",
    "to_vtt",
    "to_ass",
    "__version__",
]

__version__ = "0.2.0"
