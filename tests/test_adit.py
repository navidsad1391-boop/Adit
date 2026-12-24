import io
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

from adit import STYLES, estimate_word_timings, tokenize, to_ass, to_srt, to_vtt
from adit.cli import main as cli_main
from adit.preview import render_preview_html


class AditCaptionTests(unittest.TestCase):
    def setUp(self):
        self.words = estimate_word_timings(tokenize("همین الان این"))

    def test_catalog_and_preview_cover_every_style(self):
        self.assertGreaterEqual(len(STYLES), 40)
        page = render_preview_html()
        self.assertEqual(page.count('<article class="card"'), len(STYLES))
        self.assertIn('id="play"', page)
        self.assertIn('id="size"', page)
        self.assertIn("requestAnimationFrame", page)

    def test_ass_events_have_the_declared_shape(self):
        for key, style in STYLES.items():
            with self.subTest(style=key):
                ass = to_ass(self.words, style)
                self.assertIn("[Script Info]", ass)
                self.assertIn("[V4+ Styles]", ass)
                self.assertIn("[Events]", ass)
                dialogues = [line for line in ass.splitlines() if line.startswith("Dialogue:")]
                self.assertTrue(dialogues)
                for line in dialogues:
                    # Nine commas separate the ten fields; Text is the last field.
                    self.assertEqual(len(line.split(",", 9)), 10)

    def test_ass_contains_real_motion_techniques(self):
        pop = to_ass(self.words, STYLES["bold-highlight"])
        self.assertIn("\\kf", pop)
        self.assertIn("\\t(0,80,\\fscx125\\fscy125)", pop)
        self.assertIn("\\t(80,160,\\fscx100\\fscy100)", pop)

        focus = to_ass(self.words, STYLES["focus-blur"])
        self.assertIn("\\blur6", focus)
        self.assertIn("\\blur0", focus)

        glow = to_ass(self.words, STYLES["neon-green"])
        self.assertIn("\\3c", glow)
        self.assertIn("\\4c", glow)

        underline = to_ass(self.words, STYLES["red-underline"])
        self.assertIn("\\u1", underline)

        brackets = to_ass(self.words, STYLES["red-brackets"])
        self.assertIn("[همین]", brackets)

        sticker = to_ass(self.words, STYLES["sticker-pop"])
        self.assertIn("🔥", sticker)
        self.assertIn("\\pos(", sticker)

        wave = to_ass(self.words, STYLES["waveform"])
        self.assertIn("\\p1", wave)
        self.assertIn("m 0 0", wave)

        orbit = to_ass(self.words, STYLES["sorelo-orbit"])
        self.assertIn("\\frz18", orbit)

        rtl = to_ass(self.words, STYLES["rtl-classic"])
        self.assertIn(",3,20,20,20,1", rtl)

    def test_special_highlight_modes(self):
        last = to_ass(self.words, STYLES["yellow-last"])
        self.assertEqual(last.count("Dialogue:"), 1)
        single = to_ass(self.words, STYLES["single-word"])
        self.assertEqual(single.count("Dialogue:"), 3)

    def test_srt_and_vtt_are_generated(self):
        srt = to_srt(self.words, STYLES["bold-highlight"])
        vtt = to_vtt(self.words, STYLES["bold-highlight"])
        self.assertIn("00:00:00,000 -->", srt)
        self.assertTrue(vtt.startswith("WEBVTT"))
        self.assertIn("::cue(.hl)", vtt)

    def test_cli_auto_and_preview_commands(self):
        stdout = io.StringIO()
        stderr = io.StringIO()
        with redirect_stdout(stdout), redirect_stderr(stderr):
            result = cli_main(["build", "--text", "همین الان این", "--style", "auto", "--format", "ass"])
        self.assertEqual(result, 0)
        self.assertIn("[Events]", stdout.getvalue())
        self.assertIn("RTL Classic", stderr.getvalue())

        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory) / "gallery.html"
            with redirect_stdout(io.StringIO()), redirect_stderr(io.StringIO()):
                result = cli_main(["preview", "--out", str(output)])
            self.assertEqual(result, 0)
            self.assertIn('<article class="card"', output.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
