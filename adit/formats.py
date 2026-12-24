"""Exporters for SRT, WebVTT and ASS.

The ASS exporter uses short, non-overlapping word events.  Each event contains
the whole caption line, but only the spoken word gets the highlight and its
animation.  This is important: a plain ``\\k`` tag can change colour, while
scale, blur, rotation and glow need real ASS transforms (``\\t``).

The visual effects are deliberately kept in the style catalog
(``adit/styles.py``); this module only translates those specs into subtitle
markup.  See ``docs/sorelo-templates-catalog-fa.md`` for the technique map.
"""

from __future__ import annotations

from typing import List, Optional, Tuple

from .core import Segment, group_into_segments
from .styles import CaptionStyle
from .timing import Word


# --------------------------------------------------------------------------- #
# Time, colour and escaping helpers
# --------------------------------------------------------------------------- #
def _fmt_srt(sec: float) -> str:
    total_ms = max(0, int(round(sec * 1000)))
    h, rem = divmod(total_ms, 3600000)
    m, rem = divmod(rem, 60000)
    s, ms = divmod(rem, 1000)
    return f"{h:02d}:{m:02d}:{s:02d},{ms:03d}"


def _fmt_vtt(sec: float) -> str:
    total_ms = max(0, int(round(sec * 1000)))
    h, rem = divmod(total_ms, 3600000)
    m, rem = divmod(rem, 60000)
    s, ms = divmod(rem, 1000)
    return f"{h:02d}:{m:02d}:{s:02d}.{ms:03d}"


def _fmt_ass(sec: float) -> str:
    total_cs = max(0, int(round(sec * 100)))
    h, rem = divmod(total_cs, 360000)
    m, rem = divmod(rem, 6000)
    s, cs = divmod(rem, 100)
    return f"{h}:{m:02d}:{s:02d}.{cs:02d}"


def _ass_color(rrggbb: str, aa: str = "00") -> str:
    """Convert RRGGBB to ASS's &HAABBGGRR colour notation."""
    r, g, b = rrggbb[0:2], rrggbb[2:4], rrggbb[4:6]
    return f"&H{aa}{b}{g}{r}"


def _ass_color_tag(color: str, tag: str = "1c", aa: str = "00") -> str:
    return f"\\{tag}{_ass_color(color, aa)}&"


def _ass_alpha(alpha: int) -> str:
    return f"\\alpha&H{max(0, min(255, alpha)):02X}&"


def _escape_xml(s: str) -> str:
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def _escape_ass(s: str) -> str:
    return s.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}")


def _has_bg(style: CaptionStyle) -> bool:
    """Whether the style requests an opaque/translucent caption background."""
    return style.layout in ("pill", "bubble", "box") and style.bg_alpha != "FF"


def _css_background(style: CaptionStyle) -> str:
    """Convert ASS alpha (00 opaque, FF transparent) to CSS rgba()."""
    r = int(style.bg_color[0:2], 16)
    g = int(style.bg_color[2:4], 16)
    b = int(style.bg_color[4:6], 16)
    alpha = (255 - int(style.bg_alpha, 16)) / 255.0
    return f"rgba({r}, {g}, {b}, {alpha:.3f})"


# --------------------------------------------------------------------------- #
# SRT
# --------------------------------------------------------------------------- #
def _srt_word(word: str, style: CaptionStyle, active: bool) -> str:
    text = word
    if active and style.active_effect != "none":
        text = f'<font color="#{style.highlight_color}"><b>{text}</b></font>'
        if style.emoji:
            text = f"{style.emoji} {text}"
    return text


def to_srt(words: List[Word], style: CaptionStyle, word_level: bool = True) -> str:
    """Export SRT, optionally as one highlighted cue per spoken word."""
    if word_level:
        items = [(w.start, w.end, [w]) for w in words]
    else:
        items = [(s.start, s.end, s.words) for s in group_into_segments(words)]

    out: List[str] = []
    for i, (start, end, wlist) in enumerate(items, 1):
        out.append(str(i))
        out.append(f"{_fmt_srt(start)} --> {_fmt_srt(end)}")
        if word_level:
            out.append(_srt_word(wlist[0].text, style, active=True))
        else:
            out.append(" ".join(
                _srt_word(w.text, style, active=(j == len(wlist) - 1))
                for j, w in enumerate(wlist)
            ))
        out.append("")
    return "\n".join(out)


# --------------------------------------------------------------------------- #
# WebVTT
# --------------------------------------------------------------------------- #
def to_vtt(words: List[Word], style: CaptionStyle, word_level: bool = True) -> str:
    """Export WebVTT with highlight and optional background CSS classes."""
    out: List[str] = ["WEBVTT", "", "STYLE"]
    out.append("::cue(.hl) {")
    out.append(f"  color: #{style.highlight_color};")
    out.append("  font-weight: bold;")
    out.append("}")
    if _has_bg(style):
        out.append("::cue(.box) {")
        out.append(f"  background-color: {_css_background(style)};")
        out.append("  border-radius: 6px;")
        out.append("}")
    out.append("")

    if word_level:
        items = [(w.start, w.end, [w]) for w in words]
    else:
        items = [(s.start, s.end, s.words) for s in group_into_segments(words)]

    for start, end, wlist in items:
        out.append(f"{_fmt_vtt(start)} --> {_fmt_vtt(end)}")
        if word_level:
            w = wlist[0]
            cls = "hl" + (" box" if _has_bg(style) else "")
            line = f'<c.{cls}>{_escape_xml(w.text)}</c>'
            if style.emoji and style.active_effect != "none":
                line = f"{style.emoji} {line}"
        else:
            parts = []
            for j, w in enumerate(wlist):
                if j == len(wlist) - 1 and style.active_effect != "none":
                    parts.append(f'<c.hl>{_escape_xml(w.text)}</c>')
                else:
                    parts.append(_escape_xml(w.text))
            line = " ".join(parts)
        out.append(line)
        out.append("")
    return "\n".join(out)


# --------------------------------------------------------------------------- #
# ASS — word events + real transforms
# --------------------------------------------------------------------------- #
_ASS_WIDTH = 384
_ASS_HEIGHT = 216
_COLOR_EFFECTS = {"color", "emoji", "glow", "scale"}


def _dialogue(start: float, end: float, text: str, layer: int = 1) -> str:
    return (
        f"Dialogue: {layer},{_fmt_ass(start)},{_fmt_ass(end)},Default,"
        f",0,0,0,,{text}"
    )


def _base_tags(style: CaptionStyle) -> str:
    """Tags for words that are not the currently spoken word."""
    tags: List[str] = []
    if style.entrance == "blur" or style.blur_in:
        tags.append("\\blur6")
    if style.rotation:
        tags.append(f"\\frz{style.rotation:g}")
    return "".join(tags)


def _active_tags(
    style: CaptionStyle,
    duration_cs: int,
    dynamic: bool,
    offset_ms: int = 0,
) -> str:
    """Build the override block for the spoken word.

    ``dynamic=True`` means the event starts at this word's start, so animation
    times are relative to zero.  Static first/last-word styles pass an offset
    to keep the effect aligned with the actual word timestamp.
    """
    tags: List[str] = ["\\r"]
    use_karaoke = dynamic and style.active_effect in _COLOR_EFFECTS
    if use_karaoke:
        # PrimaryColour is the highlight and SecondaryColour is the normal
        # text colour in the style header.  \\kf gives a readable colour sweep.
        tags.append(f"\\kf{max(1, duration_cs)}")
    elif style.active_effect in ("box", "pill", "none"):
        tags.append(_ass_color_tag(style.text_color))
    else:
        tags.append(_ass_color_tag(style.highlight_color))

    effect = style.active_effect
    if effect in ("box", "pill"):
        # A thick coloured outline is the most portable ASS approximation of
        # a highlighter box; BorderStyle=3 supplies the larger pill/box fill.
        tags.append(f"\\bord{max(4, style.outline + 4):g}")
        tags.append(_ass_color_tag(style.highlight_color, "3c"))
        tags.append("\\shad0")
    elif effect == "underline":
        tags.append("\\u1")

    if style.glow or effect == "glow":
        tags.append(f"\\bord{max(2, style.outline + 1):g}")
        tags.append(f"\\shad{max(2, style.shadow + 1):g}")
        tags.append(_ass_color_tag(style.highlight_color, "3c"))
        tags.append(_ass_color_tag(style.highlight_color, "4c"))
        tags.append("\\be1")

    entrance = style.entrance
    t1 = max(0, int(offset_ms))
    if entrance in ("pop", "wave"):
        # Two transforms make a real bounce: 70% -> 125% -> 100%.  A single
        # transform would leave the word at 125% after the animation.
        tags.append("\\fscx70\\fscy70")
        tags.append(f"\\t({t1},{t1 + 80},\\fscx125\\fscy125)")
        tags.append(f"\\t({t1 + 80},{t1 + 160},\\fscx100\\fscy100)")
        tags.append(f"{_ass_alpha(255)}\\t({t1},{t1 + 80},{_ass_alpha(0)})")
    elif entrance == "rise":
        if style.rotation:
            tags.append(f"\\frz{style.rotation:g}")
            tags.append(f"\\t({t1},{t1 + 180},\\frz0)")
        else:
            tags.append(f"\\frz-6\\t({t1},{t1 + 160},\\frz0)")
        tags.append(f"{_ass_alpha(255)}\\t({t1},{t1 + 160},{_ass_alpha(0)})")
    elif entrance == "fade":
        tags.append(f"{_ass_alpha(255)}\\t({t1},{t1 + 120},{_ass_alpha(0)})")
    elif entrance == "blur" or style.blur_in:
        tags.append(f"\\blur6\\t({t1},{t1 + 200},\\blur0)")
    elif entrance == "typewriter":
        tags.append(f"{_ass_alpha(255)}\\t({t1},{t1 + 100},{_ass_alpha(0)})")
    elif style.rotation:
        tags.append(f"\\frz{style.rotation:g}\\t({t1},{t1 + 180},\\frz0)")

    # Orbit/scrapbook styles keep a tilt even when their entrance is pop.
    if style.rotation and entrance not in ("rise",):
        tags.append(f"\\frz{style.rotation:g}\\t({t1},{t1 + 180},\\frz0)")
    return "{" + "".join(tags) + "}"


def _render_word(
    style: CaptionStyle,
    word: Word,
    active: bool,
    dynamic: bool,
    duration_cs: int,
    offset_ms: int,
) -> str:
    text = _escape_ass(word.text)
    if not active:
        # Explicitly set the normal colour: \\r alone would reset to the
        # style's PrimaryColour, which is the highlight for karaoke styles.
        return "{\\r" + _ass_color_tag(style.text_color) + _base_tags(style) + "}" + text

    tags = _active_tags(style, duration_cs, dynamic, offset_ms)
    if style.active_effect == "bracket":
        text = f"[{text}]"
    if style.emoji and style.emoji_position in ("before", "after"):
        if style.emoji_position == "before":
            text = f"{style.emoji} {text}"
        else:
            text = f"{text} {style.emoji}"
    return tags + text


def _render_ass_line(
    seg: Segment,
    style: CaptionStyle,
    active_index: Optional[int] = None,
    current_index: Optional[int] = None,
    dynamic: bool = True,
    duration_cs: int = 1,
    offset_ms: int = 0,
) -> str:
    """Render one complete line, preserving its layout and active word."""
    rendered: List[str] = []
    active_render_index: Optional[int] = None
    for j, word in enumerate(seg.words):
        if style.highlight_mode == "single" and current_index is not None and j != current_index:
            continue
        if style.entrance == "typewriter" and current_index is not None and j > current_index:
            continue
        is_active = active_index is not None and j == active_index
        rendered.append(_render_word(style, word, is_active, dynamic, duration_cs, offset_ms))
        if is_active:
            active_render_index = len(rendered) - 1

    if style.entrance == "typewriter" and active_render_index is not None:
        cursor = "{\\r" + _ass_color_tag(style.highlight_color) + "}|"
        rendered[active_render_index] += cursor

    if not rendered:
        return ""
    if style.layout == "stacked":
        return "\\N".join(rendered)
    if style.layout == "two_line" and len(rendered) > 1:
        return rendered[0] + "\\N" + " ".join(rendered[1:])
    return " ".join(rendered)


def _word_window(seg: Segment, index: int) -> Tuple[float, float]:
    """Return a non-empty event window ending at the next word's start."""
    word = seg.words[index]
    start = word.start
    if index + 1 < len(seg.words):
        end = seg.words[index + 1].start
    else:
        end = seg.end
    if end <= start:
        end = max(word.end, start + 0.10)
    return start, end


def _emoji_overlay(seg: Segment, style: CaptionStyle, start: float, end: float, dynamic: bool) -> str:
    """Place an above-word sticker without disturbing caption line layout."""
    tags = f"\\pos({_ASS_WIDTH // 2},48)\\an8\\fad(80,80)"
    if dynamic:
        tags += "\\fscx60\\fscy60\\t(0,100,\\fscx125\\fscy125)\\t(100,200,\\fscx100\\fscy100)"
    return _dialogue(start, end, "{" + tags + "}" + _escape_ass(style.emoji), layer=2)


def _waveform_events(seg: Segment, style: CaptionStyle) -> List[str]:
    """Draw a small animated audio waveform behind the caption line."""
    heights = [8, 14, 22, 12, 28, 18, 32, 20, 26, 14, 30, 18, 24, 12, 20, 10, 16]
    color = _ass_color(style.highlight_color)
    duration_ms = max(100, int(round((seg.end - seg.start) * 1000)))
    half = max(1, duration_ms // 2)
    events: List[str] = []
    start_x = _ASS_WIDTH // 2 - (len(heights) * 8) // 2
    for i, height in enumerate(heights):
        x = start_x + i * 8
        y = 190 - height
        tags = (
            f"\\pos({x},{y})\\an7\\fs1\\p1\\1c{color}&\\bord0\\shad0"
            f"\\fscx100\\fscy100\\t(0,{half},\\fscy180)"
            f"\\t({half},{duration_ms},\\fscy100)"
        )
        drawing = f"m 0 0 l 3 0 3 {height} 0 {height}"
        events.append(_dialogue(seg.start, seg.end, "{" + tags + "}" + drawing + "{\\p0}", layer=0))
    return events


def _segment_ass_events(seg: Segment, style: CaptionStyle) -> List[str]:
    if not seg.words:
        return []
    events: List[str] = []
    mode = style.highlight_mode

    if mode == "none" or style.active_effect == "none":
        text = _render_ass_line(seg, style, active_index=None, dynamic=False)
        events.append(_dialogue(seg.start, seg.end, text))
    elif mode in ("first", "last"):
        # These screenshot styles keep one particular word emphasized for the
        # whole line instead of moving the highlight from word to word.
        target = 0 if mode == "first" else len(seg.words) - 1
        offset = max(0, int(round((seg.words[target].start - seg.start) * 1000)))
        text = _render_ass_line(
            seg, style, active_index=target, dynamic=False, offset_ms=offset
        )
        if style.entrance == "fade":
            text = "{\\fad(120,120)}" + text
        events.append(_dialogue(seg.start, seg.end, text))
        if style.emoji and style.emoji_position == "above":
            events.append(_emoji_overlay(seg, style, seg.start, seg.end, dynamic=False))
    else:
        # One event per word makes pop/blur/glow/underline/bracket effects
        # apply only to the spoken word, without fragile absolute positions.
        for i, word in enumerate(seg.words):
            start, end = _word_window(seg, i)
            duration_cs = max(1, int(round((end - start) * 100)))
            text = _render_ass_line(
                seg,
                style,
                active_index=i,
                current_index=i,
                dynamic=True,
                duration_cs=duration_cs,
            )
            events.append(_dialogue(start, end, text))
            if style.emoji and style.emoji_position == "above":
                events.append(_emoji_overlay(seg, style, start, end, dynamic=True))

    if style.entrance == "wave":
        events.extend(_waveform_events(seg, style))
    return events


def to_ass(words: List[Word], style: CaptionStyle, title: str = "Adit captions") -> str:
    """Export animated ASS captions for the selected catalog style.

    Word events are non-overlapping and cover each segment from its first word
    to its last word.  Color styles use ASS karaoke (``\\kf``); motion styles
    additionally use ``\\t`` transforms, and focus styles use ``\\blur``.
    """
    lines: List[str] = [
        "[Script Info]",
        f"Title: {title}",
        "ScriptType: v4.00+",
        "WrapStyle: 0",
        "ScaledBorderAndShadow: yes",
        f"PlayResX: {_ASS_WIDTH}",
        f"PlayResY: {_ASS_HEIGHT}",
        "",
        "[V4+ Styles]",
        "Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, "
        "OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, "
        "ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, "
        "Alignment, MarginL, MarginR, MarginV, Encoding",
    ]

    if style.active_effect in _COLOR_EFFECTS:
        primary = _ass_color(style.highlight_color)
        secondary = _ass_color(style.text_color)
    else:
        primary = _ass_color(style.text_color)
        secondary = _ass_color(style.text_color)
    outline_c = _ass_color(style.outline_color)
    back = _ass_color(style.bg_color, style.bg_alpha if _has_bg(style) else "FF")
    bold = "-1" if style.bold else "0"
    border_style = 3 if _has_bg(style) else 1
    align = 3 if style.rtl else 2
    lines.append(
        f"Style: Default,Arial,28,{primary},{secondary},{outline_c},{back},"
        f"{bold},0,0,0,100,100,0,0,{border_style},{style.outline},{style.shadow},"
        f"{align},20,20,20,1"
    )
    lines.extend([
        "",
        "[Events]",
        "Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text",
    ])

    for seg in group_into_segments(words, max_words=8):
        lines.extend(_segment_ass_events(seg, style))
    return "\n".join(lines) + "\n"
