# Adit

Adit is a small, dependency-free Python toolkit for making Sorelo-inspired
word-by-word captions. It is an independent experiment, not an official Sorelo
product. The current milestone is the caption system: **41 styled templates,
live animated previews, Persian/Arabic RTL, and SRT / WebVTT / ASS export**.

## See the animations

```bash
python -m adit.cli preview --out preview.html
# Open preview.html in a browser, or:
python -m http.server 8000
```

The gallery is a self-contained HTML page. It loops every template with the
Persian sample text «همین الان این», and includes play/pause, replay,
text-size, trending, new, Pro, and RTL filters. English demo captions are in
`examples/`.

## Caption styles and motion

The catalog in `adit/styles.py` includes the trending looks (Frost Capsule,
Wild Type Flow, Bold Highlight, Glass Style, Writer Line), screenshot-inspired
styles, named Sorelo changelog styles, RTL styles, and original Adit looks.

| Effect | ASS implementation |
| --- | --- |
| Word color / karaoke | `\kf` with PrimaryColour = highlight and SecondaryColour = normal text |
| Pop / bounce | two `\t` transforms: scale up to 125%, then settle to 100% |
| Focus / blur | `\blur6` on inactive words and `\t(..., \blur0)` on the active word |
| Neon glow | colored `\3c` / `\4c`, outline, shadow, and soft edges |
| Underline | `\u1` on the active word only |
| Brackets / emoji | active-word text and timed sticker overlay events |
| Typewriter | progressive word events plus a cursor |
| Waveform | animated vector-drawing bars behind the caption |
| Orbit / scrapbook tilt | `\frz` rotation transforms |
| Fade / rise | alpha and transform animations |

ASS uses short, non-overlapping word events. Each event contains the complete
line, while only the spoken word receives the highlight and motion. This keeps
the rest of the line readable and avoids the limitation that a plain `\k` tag
cannot scale or move a word.

## Export formats

- **SRT** — universal plain-text cues with optional font highlighting.
- **WebVTT** — `WEBVTT` header, CSS highlight classes, and optional backgrounds.
- **ASS** — richest output: karaoke, transforms, blur, glow, drawings, emoji,
  and right-to-left alignment.

## Quick start

```bash
# List all styles
python -m adit.cli list-styles

# Build English captions
python -m adit.cli build --text "hello world this is adit" \
    --style bold-highlight --format vtt --out captions.vtt

# Persian is auto-detected and selects an RTL style
python -m adit.cli build --text "همین الان این" \
    --style auto --format ass --out fa.ass

# Build from a transcript file
python -m adit.cli build --file transcript.txt --style rtl-classic \
    --format ass --out captions.ass

# Line-level cues instead of one cue per word
python -m adit.cli build --text "hello world" --format srt --lines
```

Or use the library API:

```python
from adit import STYLES, estimate_word_timings, tokenize, to_ass

style = STYLES["neon-glow"]
words = estimate_word_timings(tokenize("hello world this is adit"))
print(to_ass(words, style))
```

## Demo and research

```bash
python examples/demo.py
```

This writes `examples/demo_en.vtt`, `demo_en.srt`, `demo_en.ass`, and
`demo_fa.ass`. Drop the ASS files into an ASS-compatible player/editor such as
VLC, mpv, Premiere, or CapCut to inspect the exported animation.

The exhaustive Persian research and screenshot catalog are in:

- `docs/sorelo-complete-guide-fa.md`
- `docs/sorelo-templates-catalog-fa.md`
- `docs/sorelo-covers-gallery-fa.md`

## Project layout

```text
adit/
  __init__.py   public API
  styles.py     CaptionStyle dataclass + 41-style registry
  timing.py     Word, tokenize(), estimate_word_timings()
  core.py       Segment model + line grouping
  formats.py    SRT / WebVTT / animated ASS exporters
  preview.py    self-contained live HTML gallery
  cli.py        list-styles, build, and preview commands
examples/       runnable demo and generated samples
docs/           Persian Sorelo research and template catalog
preview.html    generated live gallery
```

## Timing note

The Python text-only helper estimates word timings from text length; the native
Android app additionally provides real Vosk word timestamps for recorded or
imported media. Replace `estimate_word_timings()` with real word timestamps when
integrating another STT provider; exporters consume the same
`Word(start, end, text)` objects. ASS animation
is best inspected with an ASS/libass-compatible renderer; SRT and WebVTT are
intentionally simpler formats.

## Android APK

The native Android editor is in `android/`. It includes 43 cover presets, 41
caption styles, offline Vosk word-timestamp STT, microphone recording, video
trim/split/concat/transitions, color and audio cleanup, ASS burn-in, motion
rendering, on-device ML Kit background removal, AI Studio, Publish Kit,
SRT/VTT/ASS export and user-initiated sharing to installed mobile apps. Build
instructions, external-service privacy notes
and the runtime verification boundary are in `android/README.md`;
`.github/workflows/adit-android.yml` builds/tests the APK and publishes it as a
CI artifact and release asset.

## License

MIT
