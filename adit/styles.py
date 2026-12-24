"""Caption style catalog — Sorelo-inspired, with animation specs.

Every style describes *how* it looks and *how* it animates:

- ``layout``      — how words are arranged (line / stacked / two_line / pill / bubble / box)
- ``entrance``    — how a word appears (pop / fade / rise / blur / typewriter / wave / none)
- ``active_effect`` — how the spoken word is marked (color / box / pill / glow /
  underline / bracket / scale / emoji / none)
- ``highlight_mode`` — each word, only the first/last word, one word at a time,
  or no highlight
- ``rotation`` — a static tilt that can be animated back to zero

The ASS exporter (``formats.to_ass``) turns these specs into real override
tags: ``\\k`` karaoke for color flips, ``\\t`` for scale-pop and blur-focus,
``\\bord``/``\\shad`` for outline/shadow, ``\\fad`` for fades.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Dict, List, Optional


@dataclass
class CaptionStyle:
    key: str
    name_en: str
    name_fa: str
    description: str

    # Colors as RRGGBB (ASS exporter converts to &HAABBGGRR)
    text_color: str = "FFFFFF"
    highlight_color: str = "FFD400"
    bg_color: str = "000000"
    bg_alpha: str = "00"          # ASS alpha: 00 = opaque, FF = invisible
    outline_color: str = "000000"
    shadow_color: str = "000000"

    # Typography
    bold: bool = True
    outline: int = 2              # border width (ASS \bord)
    shadow: int = 1               # shadow distance (ASS \shad)

    # Layout & animation
    layout: str = "line"          # line | stacked | two_line | pill | bubble | box
    entrance: str = "pop"         # pop | fade | rise | blur | typewriter | wave | none
    active_effect: str = "color"  # color | box | pill | glow | underline | bracket | scale | emoji | none
    glow: bool = False            # neon glow on the active word
    blur_in: bool = False         # words pull from blur into focus (Focus style)
    emoji: str = ""               # sticker emoji (e.g. "🔥")
    emoji_position: str = "above" # above | before | after
    highlight_mode: str = "each"  # each | first | last | single | none
    rotation: float = 0.0         # static tilt; animated back to 0 on entry

    # Meta
    rtl: bool = False
    pro: bool = False
    is_new: bool = False
    trending_rank: Optional[int] = None


def _s(
    key: str,
    name_en: str,
    name_fa: str,
    description: str,
    **kw,
) -> CaptionStyle:
    return CaptionStyle(key=key, name_en=name_en, name_fa=name_fa,
                        description=description, **kw)


# --------------------------------------------------------------------------- #
# The catalog — ordered by trending rank, then the rest.
# --------------------------------------------------------------------------- #
STYLES: Dict[str, CaptionStyle] = {
    # --- Trending Top 5 (ranked by real use, last 30 days) ---------------- #
    "frost-capsule": _s(
        "frost-capsule", "Frost Capsule", "کپسول شیشه‌ای",
        "Frosted-glass capsule behind the line; the spoken word pops in gold.",
        layout="pill", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        bg_color="3A2A1A", bg_alpha="40", outline=1, shadow=0,
        trending_rank=1, pro=True,
    ),
    "wild-type-flow": _s(
        "wild-type-flow", "Wild Type Flow", "تایپ روان",
        "Flowing kinetic typography; words stream in with a smooth rise.",
        layout="line", entrance="rise", active_effect="scale",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=2, trending_rank=2, pro=True,
    ),
    "bold-highlight": _s(
        "bold-highlight", "Bold Highlight", "هایلایت پررنگ",
        "White bold text; the spoken word pops in yellow. The classic viral look.",
        layout="line", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1, trending_rank=3,
    ),
    "glass-style": _s(
        "glass-style", "Glass Style", "استایل شیشه‌ای",
        "Frosted translucent box behind soft cyan-highlighted words.",
        layout="pill", entrance="fade", active_effect="color",
        text_color="FFFFFF", highlight_color="7FE7FF",
        bg_color="0A2A3A", bg_alpha="60", outline=1, shadow=0,
        trending_rank=4,
    ),
    "writer-line": _s(
        "writer-line", "Writer Line", "خط نویسنده",
        "Clean editorial look; the active word turns pink.",
        layout="line", entrance="fade", active_effect="color",
        text_color="FFFFFF", highlight_color="FF7AB8",
        outline=1, shadow=0, trending_rank=5,
    ),

    # --- From the real app gallery (screenshots) -------------------------- #
    "plain-bold": _s(
        "plain-bold", "Plain Bold", "پررنگ ساده",
        "Just bold white text. No effects — pure and readable.",
        layout="line", entrance="none", active_effect="none",
        text_color="FFFFFF", outline=2, shadow=1,
    ),
    "gold-capsule": _s(
        "gold-capsule", "Gold Capsule", "کپسول طلایی",
        "Brown-gold capsule with gold text — premium and warm.",
        layout="pill", entrance="pop", active_effect="color",
        text_color="FFD98A", highlight_color="FFB300",
        bg_color="2A1A0A", bg_alpha="30", outline=1, shadow=0, pro=True,
    ),
    "focus-blur": _s(
        "focus-blur", "Focus", "فوکوس",
        "The whole line sits soft and out of focus; each word pulls sharp as it is spoken.",
        layout="line", entrance="blur", active_effect="color",
        text_color="FFFFFF", highlight_color="FFFFFF",
        outline=2, shadow=1, blur_in=True,
    ),
    "sticker-pop": _s(
        "sticker-pop", "Sticker Pop", "استیکر پاپ",
        "A 🔥 sticker drops onto the spoken word, which flashes green.",
        layout="line", entrance="pop", active_effect="emoji",
        text_color="FFFFFF", highlight_color="39FF6A",
        outline=2, shadow=1, emoji="🔥", emoji_position="above", pro=True,
    ),
    "glow-pill-top": _s(
        "glow-pill-top", "Glow Pill Top", "کپسول درخشان بالا",
        "Two lines: the first word glows in a blue pill on top, the rest below.",
        layout="two_line", entrance="pop", active_effect="pill",
        text_color="FFFFFF", highlight_color="4DA6FF",
        bg_color="0A1A3A", bg_alpha="20", outline=2, shadow=2,
        glow=True, pro=True, is_new=True, highlight_mode="first",
    ),
    "red-first-word": _s(
        "red-first-word", "Red First Word", "کلمه اول قرمز",
        "Two lines: the first word in bold red, the rest in white below.",
        layout="two_line", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FF3B30",
        outline=2, shadow=1, pro=True, highlight_mode="first",
    ),
    "marker-box": _s(
        "marker-box", "Marker Box", "هایلایت ماژیکی",
        "A red highlighter box swipes behind the whole line.",
        layout="box", entrance="fade", active_effect="box",
        text_color="FFFFFF", highlight_color="FF2D2D",
        bg_color="FF2D2D", bg_alpha="00", outline=0, shadow=0, is_new=True,
    ),
    "split-boxes": _s(
        "split-boxes", "Split Boxes", "باکس‌های جدا",
        "A red box behind the first word, a white box behind the rest — slightly tilted.",
        layout="box", entrance="pop", active_effect="box",
        text_color="FFFFFF", highlight_color="FF2D2D",
        bg_color="FF2D2D", bg_alpha="00", outline=0, shadow=0, pro=True,
        rotation=4,
    ),
    "white-pill": _s(
        "white-pill", "White Pill", "کپسول سفید",
        "A clean white pill outline wraps the line.",
        layout="pill", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        bg_color="000000", bg_alpha="FF", outline=3, shadow=0, pro=True,
        outline_color="FFFFFF",
    ),
    "yellow-word": _s(
        "yellow-word", "Yellow Word", "کلمه زرد",
        "The spoken word turns yellow; the rest stays white.",
        layout="line", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1,
    ),
    "neon-green": _s(
        "neon-green", "Neon Green", "سبز نئونی",
        "The spoken word burns with a green neon glow.",
        layout="line", entrance="pop", active_effect="glow",
        text_color="FFFFFF", highlight_color="39FF6A",
        outline=2, shadow=3, glow=True, pro=True,
    ),
    "yellow-last": _s(
        "yellow-last", "Yellow Last", "آخرین کلمه زرد",
        "Only the final word lands in yellow — a clean punchline.",
        layout="line", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1, is_new=True, highlight_mode="last",
    ),
    "red-underline": _s(
        "red-underline", "Red Underline", "زیرخط قرمز",
        "A red underline sweeps under the spoken word.",
        layout="line", entrance="fade", active_effect="underline",
        text_color="FFFFFF", highlight_color="FF3B30",
        outline=2, shadow=1,
    ),
    "waveform": _s(
        "waveform", "Waveform", "موج صدا",
        "Green audio bars pulse behind the line as you speak.",
        layout="line", entrance="wave", active_effect="color",
        text_color="FFFFFF", highlight_color="39FF6A",
        outline=2, shadow=1, pro=True, is_new=True,
    ),
    "typewriter": _s(
        "typewriter", "Typewriter", "تایپ‌رایتر",
        "Words type in with a blinking cursor after the active word.",
        layout="line", entrance="typewriter", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1,
    ),
    "green-box-pill": _s(
        "green-box-pill", "Green Box Pill", "باکس سبز در کپسول",
        "The spoken word sits in a green box inside a white pill.",
        layout="pill", entrance="pop", active_effect="box",
        text_color="FFFFFF", highlight_color="39FF6A",
        bg_color="39FF6A", bg_alpha="00", outline=2, shadow=0,
    ),
    "gray-gradient": _s(
        "gray-gradient", "Gray Gradient", "گرادیان خاکستری",
        "Soft gray gradient text — quiet and premium.",
        layout="line", entrance="fade", active_effect="color",
        text_color="C0C0C0", highlight_color="FFFFFF",
        outline=1, shadow=0, pro=True,
    ),
    "neon-ring": _s(
        "neon-ring", "Neon Ring", "حلقه نئونی",
        "A purple-blue neon ring wraps the line.",
        layout="pill", entrance="pop", active_effect="glow",
        text_color="FFFFFF", highlight_color="B388FF",
        bg_color="1A0A3A", bg_alpha="40", outline=3, shadow=3,
        glow=True, pro=True,
    ),
    "chat-bubble": _s(
        "chat-bubble", "Chat Bubble", "حباب چت",
        "A white speech bubble with the line and a 🔥 inside — like a message.",
        layout="bubble", entrance="pop", active_effect="emoji",
        text_color="1A1A1A", highlight_color="FF6B00",
        bg_color="FFFFFF", bg_alpha="00", outline=0, shadow=2,
        emoji="🔥", emoji_position="before", pro=True,
    ),
    "orange-underline": _s(
        "orange-underline", "Orange Underline", "زیرخط نارنجی",
        "An orange underline marks the spoken word.",
        layout="line", entrance="fade", active_effect="underline",
        text_color="FFFFFF", highlight_color="FF9500",
        outline=2, shadow=1,
    ),
    "red-brackets": _s(
        "red-brackets", "Red Brackets", "براکت قرمز",
        "The spoken word is framed in red brackets [word].",
        layout="line", entrance="pop", active_effect="bracket",
        text_color="FFFFFF", highlight_color="FF3B30",
        outline=2, shadow=1, pro=True,
    ),
    "stacked": _s(
        "stacked", "Stacked", "چیده عمودی",
        "Words stack vertically, one per line; the spoken word turns yellow.",
        layout="stacked", entrance="rise", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1, pro=True,
    ),
    "cyan-fire": _s(
        "cyan-fire", "Cyan Fire", "فیروزه‌ای آتشین",
        "The spoken word in cyan with a 🔥 drop above it.",
        layout="line", entrance="pop", active_effect="emoji",
        text_color="FFFFFF", highlight_color="00E5FF",
        outline=2, shadow=2, glow=True,
        emoji="🔥", emoji_position="above", pro=True, is_new=True,
    ),
    "single-word": _s(
        "single-word", "Single Word", "تک‌کلمه",
        "One giant word at a time — maximum punch.",
        layout="line", entrance="pop", active_effect="scale",
        text_color="FFD400", highlight_color="FFD400",
        outline=3, shadow=2, highlight_mode="single",
    ),
    "cyan-glow": _s(
        "cyan-glow", "Cyan Glow", "درخشش فیروزه‌ای",
        "The spoken word glows cyan.",
        layout="line", entrance="pop", active_effect="glow",
        text_color="FFFFFF", highlight_color="00E5FF",
        outline=2, shadow=3, glow=True,
    ),
    "dark-pill": _s(
        "dark-pill", "Dark Pill", "کپسول تیره",
        "A dark capsule behind white bold text.",
        layout="pill", entrance="fade", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        bg_color="111111", bg_alpha="20", outline=1, shadow=0,
    ),

    # --- Named styles from Sorelo changelogs ------------------------------ #
    "paper-collage": _s(
        "paper-collage", "Paper Collage", "کلاژ کاغذی",
        "Torn-paper collage look; words stick on like cut-outs.",
        layout="box", entrance="pop", active_effect="box",
        text_color="1A1A1A", highlight_color="FF6B00",
        bg_color="FFF3E0", bg_alpha="00", outline=0, shadow=2,
    ),
    "sorelo-orbit": _s(
        "sorelo-orbit", "Sorelo Orbit", "مدار سورلو",
        "Words orbit in with a gentle rotation.",
        layout="line", entrance="rise", active_effect="scale",
        text_color="FFFFFF", highlight_color="B388FF",
        outline=2, shadow=2, pro=True, rotation=18,
    ),
    "scrapbook": _s(
        "scrapbook", "Scrapbook", "اسکرپ‌بوک",
        "Handmade scrapbook feel with tilted, taped words.",
        layout="box", entrance="pop", active_effect="box",
        text_color="1A1A1A", highlight_color="FF3B30",
        bg_color="FFF8E1", bg_alpha="00", outline=0, shadow=2, pro=True,
        rotation=-5,
    ),
    "chat": _s(
        "chat", "Chat", "چت",
        "Chat-style bubbles; each line lands like a message.",
        layout="bubble", entrance="pop", active_effect="color",
        text_color="1A1A1A", highlight_color="4DA6FF",
        bg_color="FFFFFF", bg_alpha="00", outline=0, shadow=2, pro=True,
    ),
    "marker": _s(
        "marker", "Marker", "ماژیک",
        "A hand-style highlighter stroke swipes across the spoken word.",
        layout="box", entrance="fade", active_effect="box",
        text_color="1A1A1A", highlight_color="FFD400",
        bg_color="FFD400", bg_alpha="00", outline=0, shadow=0,
    ),

    # --- RTL (Persian / Arabic) ------------------------------------------- #
    "rtl-classic": _s(
        "rtl-classic", "RTL Classic", "کلاسیک راست‌چین",
        "Persian/Arabic right-to-left captions with joined letters and a yellow pop.",
        layout="line", entrance="pop", active_effect="color",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1, rtl=True,
    ),
    "rtl-glow": _s(
        "rtl-glow", "RTL Glow", "درخشش راست‌چین",
        "Right-to-left captions with a glowing active word.",
        layout="line", entrance="pop", active_effect="glow",
        text_color="FFFFFF", highlight_color="00E5FF",
        outline=2, shadow=3, glow=True, rtl=True,
    ),
    "rtl-marker": _s(
        "rtl-marker", "RTL Marker", "ماژیک راست‌چین",
        "Right-to-left captions with a highlighter box behind the spoken word.",
        layout="box", entrance="fade", active_effect="box",
        text_color="1A1A1A", highlight_color="FFD400",
        bg_color="FFD400", bg_alpha="00", outline=0, shadow=0, rtl=True,
    ),

    # --- Original Adit styles --------------------------------------------- #
    "neon-glow": _s(
        "neon-glow", "Neon Glow", "درخشش نئونی",
        "Cyberpunk neon green with a heavy glow on the active word.",
        layout="line", entrance="pop", active_effect="glow",
        text_color="FFFFFF", highlight_color="39FF6A",
        outline=2, shadow=4, glow=True,
    ),
    "emoji-pop": _s(
        "emoji-pop", "Emoji Pop", "ایموجی پاپ",
        "Drops a ✨ sticker next to the word being spoken.",
        layout="line", entrance="pop", active_effect="emoji",
        text_color="FFFFFF", highlight_color="FFD400",
        outline=2, shadow=1, emoji="✨", emoji_position="before",
    ),
}


def list_styles() -> str:
    """Human-readable list of all styles, trending first."""
    ordered = sorted(
        STYLES.values(),
        key=lambda s: (s.trending_rank is None, s.trending_rank or 99, s.key),
    )
    lines = ["Available caption styles (trending first):", ""]
    for s in ordered:
        badges = []
        if s.trending_rank:
            badges.append(f"#{s.trending_rank}")
        if s.pro:
            badges.append("PRO")
        if s.is_new:
            badges.append("NEW")
        if s.rtl:
            badges.append("RTL")
        badge = f"  [{', '.join(badges)}]" if badges else ""
        lines.append(f"  {s.key:<16} {s.name_en} ({s.name_fa}){badge}")
        lines.append(f"                   {s.description}")
    return "\n".join(lines)


def get_style(key: str) -> CaptionStyle:
    """Look up a style by key; raises KeyError with the list of valid keys."""
    try:
        return STYLES[key]
    except KeyError:
        raise KeyError(f"unknown style '{key}'. Valid: {sorted(STYLES)}") from None
