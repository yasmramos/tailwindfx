import unittest
from pathlib import Path
from urllib.parse import parse_qs, urlsplit
import re


class ContributorGuideTest(unittest.TestCase):
    def test_newcomer_section_links_to_unclaimed_open_issues(self):
        guide = Path(__file__).resolve().parents[1] / ".github/ISSUES_FOR_CONTRIBUTORS.md"
        section = guide.read_text(encoding="utf-8").split("## 🟢 Good First Issues")[1].split("\n## ")[0]
        links = re.findall(r"\]\((https://github\.com/yasmramos/tailwindfx/issues\?[^)]+)\)", section)
        queries = [parse_qs(urlsplit(link).query).get("q", []) for link in links]
        self.assertIn(['is:issue is:open label:"good first issue" -label:"in progress"'], queries)


if __name__ == "__main__":
    unittest.main()
