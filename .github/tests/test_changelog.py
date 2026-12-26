"""Exercise the actual git-cliff template against disposable Git history."""
import subprocess
import tempfile
import unittest
from pathlib import Path

CONFIG = Path(__file__).resolve().parents[2] / "cliff.toml"


class ChangelogIntegrationTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.repo = directory.name
        self.git("init", "-b", "main")
        self.git("config", "user.name", "Changelog Test")
        self.git("config", "user.email", "test@example.invalid")
        self.git("config", "commit.gpgSign", "false")

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.repo, text=True).strip()

    def commit(self, message):
        self.git("commit", "--allow-empty", "-m", message)
        return self.git("rev-parse", "HEAD")[:7]

    def render(self, *args):
        return subprocess.run(["git-cliff", "--offline", "--no-exec", "-c", CONFIG, *args],
                              cwd=self.repo, text=True, capture_output=True)

    def test_tagged_and_unreleased_commits(self):
        self.commit("feat(editor): подсказки типов\n\nТип виден рядом с именем.")
        self.git("tag", "v1.0.0")
        self.git("switch", "-q", "-c", "change")
        short = self.commit("fix(editor)!: новый формат\n\nИсправлено смещение.\n\n"
                            "BREAKING CHANGE: Перенесите настройки.")
        self.git("tag", "preview")
        self.git("switch", "-q", "main")
        self.git("merge", "--no-ff", "change", "-m", "Merge change")
        result = self.render()
        self.assertEqual(result.returncode, 0, result.stderr)
        pending, released = result.stdout.split("## v1.0.0")
        self.assertIn("## Ещё не выпущено", pending)
        self.assertIn("### Исправления", pending)
        self.assertIn(f"**editor** — новый формат (`{short}`)", pending)
        self.assertIn("Исправлено смещение.", pending)
        self.assertIn("Перенесите настройки.", pending)
        self.assertIn("### Новые возможности", released)
        self.assertIn("Тип виден рядом с именем.", released)
        self.assertNotIn("preview", result.stdout)
        self.assertNotIn("Merge change", result.stdout)
        preview = self.render("--unreleased")
        self.assertEqual(preview.returncode, 0, preview.stderr)
        self.assertIn("новый формат", preview.stdout)
        self.assertNotIn("подсказки типов", preview.stdout)

    def test_rejects_incomplete_messages(self):
        self.commit("build(releng): сборка\n\nПакет доступен для установки.")
        for message in ("wip", "fix: нет области\n\nОписание.", "fix(editor): нет описания",
                        "feat(editor)!: нет миграции\n\nОписание."):
            with self.subTest(message=message):
                self.git("switch", "-q", "--detach", "main")
                short = self.commit(message)
                result = self.render()
                self.assertNotEqual(result.returncode, 0)
                self.assertIn(short, result.stderr)


if __name__ == "__main__":
    unittest.main()
