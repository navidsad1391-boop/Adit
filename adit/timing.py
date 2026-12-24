"""Timing helpers: turn a plain transcript into timed words."""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import List

_WORD_RE = re.compile(r"\S+")


@dataclass
class Word:
    """A single word with its on-screen time window (seconds)."""

    text: str
    start: float
    end: float

    @property
    def duration(self) -> float:
        return self.end - self.start


def tokenize(text: str) -> List[str]:
    """Split text into words, keeping attached punctuation."""
    return _WORD_RE.findall(text)


def estimate_word_timings(
    words: List[str],
    start: float = 0.0,
    chars_per_second: float = 14.0,
    min_duration: float = 0.15,
    max_duration: float = 0.9,
) -> List[Word]:
    """Evenly spread words across time at a natural speaking rate.

    This is a stand-in for the speech-to-text engine Sorelo uses under the
    hood: it lets you *preview* the look of word-by-word captions without a
    real transcription. Durations scale with word length so long words stay
    on screen a touch longer.
    """
    out: List[Word] = []
    t = start
    for w in words:
        letters = len(w.strip(".,!?;:،؟!?.،؛:"))
        dur = min(max_duration, max(min_duration, letters / chars_per_second))
        out.append(Word(text=w, start=t, end=t + dur))
        t += dur
    return out
