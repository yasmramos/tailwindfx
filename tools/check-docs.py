#!/usr/bin/env python3
"""Check the markdown documentation against the compiled Java API.

Three checks, all reported with ``file:line``:

* ``method`` - a documented ``Class.method(...)`` does not resolve, or the
  number of arguments does not match any overload (varargs accept ``n..N``).
* ``class`` - a project class name written in inline code (``TwFoo``,
  ``TailwindFXBar``, ``BP``) is declared neither in the sources nor in the
  compiled output.
* ``link`` - a relative markdown link points at a file that does not exist.

Known offences are recorded in ``tools/doc-audit-baseline.txt`` so the check can
run in CI before the documentation is fixed. Regenerate the file with
``--update-baseline`` once the listed issues are solved.

Usage:
    python3 tools/check-docs.py [--update-baseline] [--verbose]

The API is read through ``javap`` from the output of the Maven build
(``*/target/classes``), so build first: ``mvn -B package -DskipTests``. Type
names are taken from the sources as well, which keeps test helpers in the docs
resolvable without compiling them.
"""

from __future__ import annotations

import argparse
import glob
import os
import re
import shutil
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BASELINE = ROOT / "tools" / "doc-audit-baseline.txt"

PROJECT_PREFIXES = ("Tw", "Tailwind", "BP", "Styles")
# CHANGELOG records the past, so type names it mentions may be gone; links still matter.
HISTORICAL = {"CHANGELOG.md"}
# Removed facade, cited on purpose by the migration notes.
IGNORED_CLASSES = {"TailwindFX"}
CALL_RE = re.compile(r"\b([A-Z][A-Za-z0-9_]{1,})\.([a-z][A-Za-z0-9_]*)\s*\(")
INLINE_CLASS_RE = re.compile(r"`([A-Z][A-Za-z0-9]{2,})`")
LINK_RE = re.compile(r"\[[^\]]*\]\(([^)]+)\)")
JAVAP_METHOD_RE = re.compile(r"^\s+public\s+[\w\s$.<>\[\],?]+?\s(\w+)\(([^)]*)\);?$")
JAVAP_CLASS_RE = re.compile(
    r"^(?:[\w-]+\s+)*(?:class|interface|enum|record) ([\w.$]+)(?:<[^>]*>)?(?: extends ([\w$.]+))?.*\{\s*$"
)


@dataclass(frozen=True)
class Finding:
    kind: str
    path: str
    line: int
    detail: str

    def key(self) -> str:
        return f"{self.path}|{self.kind}|{self.detail}"

    def render(self) -> str:
        return f"{self.path}:{self.line}: {self.kind}: {self.detail}"


def rel(path: Path) -> str:
    return path.relative_to(ROOT).as_posix()


def markdown_files() -> list[Path]:
    skip = ("target/", ".git/", ".openhands/", "node_modules/")
    return sorted(
        path for path in ROOT.rglob("*.md") if not rel(path).startswith(skip)
    )


def source_types() -> set[str]:
    """Every type declared in the Java sources, test sources included."""
    declared = re.compile(r"\b(?:class|interface|enum|record)\s+(\w+)")
    names: set[str] = set()
    for path in ROOT.rglob("*.java"):
        if "target/" in rel(path):
            continue
        names.update(declared.findall(path.read_text(encoding="utf-8", errors="replace")))
    return names


def class_index() -> tuple[dict[str, str], list[str]]:
    """Map a simple class name to its fully qualified name, plus the classpath used."""
    index: dict[str, str] = {}
    directories: list[str] = []
    for pattern in ("*/target/classes",):
        for directory in sorted(glob.glob(str(ROOT / pattern))):
            base = Path(directory)
            if not any(base.rglob("*.class")):
                continue
            directories.append(str(base))
            for path in base.rglob("*.class"):
                name = path.relative_to(base).as_posix()[: -len(".class")]
                if "$" in name or name.endswith(("module-info", "package-info")):
                    continue
                index.setdefault(name.rsplit("/", 1)[-1], name.replace("/", "."))
    return index, directories


def split_top_level(params: str) -> list[str]:
    parts, depth, current = [], 0, ""
    for char in params:
        if char == "<":
            depth += 1
        elif char == ">":
            depth -= 1
        if char == "," and depth == 0:
            parts.append(current)
            current = ""
        else:
            current += char
    if current.strip():
        parts.append(current)
    return parts


class Api:
    """Method names and arities per project class, read through javap."""

    def __init__(self, index: dict[str, str], classpath: list[str]) -> None:
        self.index = index
        self.classpath = classpath
        self.methods: dict[str, set[tuple[str, int, bool]]] = {}
        self.supers: dict[str, str] = {}
        javap = shutil.which("javap")
        if javap is None:
            raise SystemExit("javap not found: run inside a JDK, not a JRE")
        if not index:
            raise SystemExit("no compiled classes found - run `mvn -B package -DskipTests` first")
        self._load(javap)

    def _load(self, javap: str) -> None:
        classpath = os.pathsep.join(self.classpath)
        names = sorted(self.index.values())
        for start in range(0, len(names), 60):
            chunk = names[start : start + 60]
            output = subprocess.run(
                [javap, "-public", "-classpath", classpath, *chunk],
                capture_output=True,
                text=True,
                check=False,
            ).stdout
            self._parse(output)

    def _parse(self, output: str) -> None:
        current = None
        for line in output.splitlines():
            stripped = line.strip()
            if not stripped or stripped.startswith(("Compiled from", "}")):
                continue
            header = JAVAP_CLASS_RE.match(stripped)
            if header:
                current = header.group(1).rsplit(".", 1)[-1]
                if header.group(2):
                    self.supers[current] = header.group(2).rsplit(".", 1)[-1]
                self.methods.setdefault(current, set())
                continue
            if current is None:
                continue
            method = JAVAP_METHOD_RE.match(line)
            if not method:
                continue
            params = method.group(2).strip()
            count = len(split_top_level(params)) if params else 0
            self.methods[current].add((method.group(1), count, "..." in params))

    def overloads(self, cls: str, method: str) -> set[tuple[int, bool]] | None:
        """Arities for ``cls.method``, or ``None`` when the class or method is absent."""
        if cls not in self.methods:
            return None
        found: set[tuple[int, bool]] = set()
        seen: set[str] = set()
        current: str | None = cls
        while current and current not in seen:
            seen.add(current)
            for name, count, varargs in self.methods.get(current, set()):
                if name == method:
                    found.add((count, varargs))
            current = self.supers.get(current)
        return found or None

    def has_class(self, cls: str) -> bool:
        return cls in self.methods


def count_args(text: str, open_index: int) -> int:
    """Number of arguments in the call whose opening parenthesis is at ``open_index``."""
    depth, args, current, quote, i = 0, [], "", None, open_index
    while i < len(text):
        char = text[i]
        if quote:
            if char == "\\":
                current += text[i : i + 2]
                i += 2
                continue
            if char == quote:
                quote = None
            current += char
        elif char in "\"'":
            quote = char
            current += char
        elif char in "([{":
            depth += 1
            if depth > 1:
                current += char
        elif char in ")]}":
            depth -= 1
            if depth == 0:
                if current.strip():
                    args.append(current)
                return len(args)
            current += char
        elif char == "," and depth == 1:
            args.append(current)
            current = ""
        elif char == "\n" and depth == 1:
            current += " "
        else:
            current += char
        i += 1
    return len([argument for argument in args if argument.strip()])


def check_methods(path: Path, text: str, api: Api) -> list[Finding]:
    findings = []
    for match in CALL_RE.finditer(text):
        cls, method = match.group(1), match.group(2)
        if cls not in api.index:
            continue
        line = text.count("\n", 0, match.start()) + 1
        if rel(path) in HISTORICAL:
            continue
        arities = api.overloads(cls, method)
        if arities is None:
            findings.append(Finding("method", rel(path), line, f"{cls}.{method} does not exist"))
            continue
        want = count_args(text, text.index("(", match.end() - 1))
        if want == 0:
            continue  # documented without arguments: the name check is all we can do
        if any(want >= count - 1 if varargs else want == count for count, varargs in arities):
            continue
        available = ", ".join(
            f"{count}{'+' if varargs else ''}" for count, varargs in sorted(arities)
        )
        findings.append(
            Finding(
                "method",
                rel(path),
                line,
                f"{cls}.{method} is called with {want} argument(s), available: {available}",
            )
        )
    return findings


def check_classes(path: Path, text: str, api: Api, sources: set[str]) -> list[Finding]:
    findings = []
    for match in INLINE_CLASS_RE.finditer(text):
        name = match.group(1)
        if (
            not name.startswith(PROJECT_PREFIXES)
            or name in IGNORED_CLASSES
            or name in sources
            or api.has_class(name)
        ):
            continue
        if rel(path) in HISTORICAL:
            continue
        line = text.count("\n", 0, match.start()) + 1
        findings.append(Finding("class", rel(path), line, f"{name} does not exist"))
    return findings


def check_links(path: Path, text: str) -> list[Finding]:
    findings = []
    for match in LINK_RE.finditer(text):
        target = match.group(1).strip()
        if target.startswith(("http://", "https://", "mailto:", "#")):
            continue
        target = target.split("#", 1)[0]
        if not target:
            continue
        if (path.parent / target).resolve().exists():
            continue
        line = text.count("\n", 0, match.start()) + 1
        findings.append(Finding("link", rel(path), line, f"{target} does not exist"))
    return findings


def load_baseline() -> set[str]:
    if not BASELINE.exists():
        return set()
    return {
        line.strip()
        for line in BASELINE.read_text(encoding="utf-8").splitlines()
        if line.strip() and not line.startswith("#")
    }


def write_baseline(findings: list[Finding]) -> None:
    header = (
        "# Known documentation drift, recorded so CI can run before the fixes land.\n"
        "# Format: <path>|<kind>|<detail>. Delete an entry once it is solved.\n"
        "# Regenerate with: python3 tools/check-docs.py --update-baseline\n"
    )
    BASELINE.write_text(
        header + "\n".join(sorted({f.key() for f in findings})) + "\n", encoding="utf-8"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--update-baseline", action="store_true", help="rewrite the baseline file"
    )
    parser.add_argument("--verbose", action="store_true", help="list known findings too")
    args = parser.parse_args()

    index, classpath = class_index()
    api = Api(index, classpath)
    sources = source_types()
    findings: list[Finding] = []
    for path in markdown_files():
        text = path.read_text(encoding="utf-8", errors="replace")
        findings.extend(check_methods(path, text, api))
        findings.extend(check_classes(path, text, api, sources))
        findings.extend(check_links(path, text))

    if args.update_baseline:
        write_baseline(findings)
        print(f"baseline written: {rel(BASELINE)} ({len(findings)} entries)")
        return 0

    baseline = load_baseline()
    known = [f for f in findings if f.key() in baseline]
    new = [f for f in findings if f.key() not in baseline]
    stale = sorted(baseline - {f.key() for f in findings})

    if args.verbose:
        for finding in known:
            print(f"known  {finding.render()}")
    for finding in new:
        print(f"NEW    {finding.render()}")
    for entry in stale:
        print(f"STALE  {entry} (fixed? remove it from the baseline)")

    print(f"{len(findings)} finding(s): {len(new)} new, {len(known)} known, {len(stale)} stale")
    return 1 if new else 0


if __name__ == "__main__":
    sys.exit(main())
