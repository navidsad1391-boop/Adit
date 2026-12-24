"""High-level caption model and grouping helpers."""

from __future__ import annotations

from dataclasses import dataclass
from typing import List

from .timing import Word


@dataclass
class Segment:
    """A line-level caption made of one or more timed words."""

    start: float
    end: float
    words: List[Word]

    @property
    def text(self) -> str:
        return " ".join(w.text for w in self.words)


def group_into_segments(words: List[Word], max_words: int = 7) -> List[Segment]:
    """Group timed words into readable line segments (used for SRT/VTT/ASS)."""
    if not words:
        return []
    segs: List[Segment] = []
    for i in range(0, len(words), max_words):
        group = words[i : i + max_words]
        segs.append(
            Segment(start=group[0].start, end=group[-1].end, words=group)
        )
    return segs
