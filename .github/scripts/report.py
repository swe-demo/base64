#!/usr/bin/env python3
"""Summarise Checkstyle, JaCoCo and SpotBugs results for a GitHub Actions run.

Writes a Markdown summary to $GITHUB_STEP_SUMMARY and emits workflow
annotations (::warning / ::error) for Checkstyle and SpotBugs findings.
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

TARGET = Path("target")
MAX_ANNOTATIONS = 50
MAX_TABLE_ROWS = 100


def rel(path: str) -> str:
    try:
        return os.path.relpath(path)
    except ValueError:
        return path


def escape_cell(text: str) -> str:
    return text.replace("|", "\\|").replace("\n", " ")


def annotate(level: str, file: str, line: str, title: str, message: str) -> None:
    message = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    title = title.replace(",", "%2C").replace(":", "%3A")
    print(f"::{level} file={file},line={line or 1},title={title}::{message}")


def pct(covered: int, missed: int) -> str:
    total = covered + missed
    return f"{100 * covered / total:.1f}%" if total else "n/a"


def checkstyle() -> list[str]:
    path = TARGET / "checkstyle-result.xml"
    if not path.exists():
        return ["_No Checkstyle report found._"]
    counts: dict[str, int] = {}
    findings = []
    for f in ET.parse(path).getroot().iter("file"):
        for e in f.iter("error"):
            sev = e.get("severity", "error")
            counts[sev] = counts.get(sev, 0) + 1
            findings.append((sev, rel(f.get("name", "")), e.get("line", ""),
                             e.get("source", "").rsplit(".", 1)[-1], e.get("message", "")))
    detail = ", ".join(f"{k}: {v}" for k, v in sorted(counts.items()))
    lines = [f"**{len(findings)} violation(s)**" + (f" ({detail})" if detail else "")]
    if findings:
        lines += ["", "| Severity | Location | Rule | Message |", "|---|---|---|---|"]
        for sev, name, line, rule, msg in findings[:MAX_TABLE_ROWS]:
            lines.append(f"| {sev} | `{name}:{line}` | {rule} | {escape_cell(msg)} |")
        if len(findings) > MAX_TABLE_ROWS:
            lines.append(f"\n_…and {len(findings) - MAX_TABLE_ROWS} more._")
    for sev, name, line, rule, msg in findings[:MAX_ANNOTATIONS]:
        annotate("error" if sev == "error" else "warning", name, line, f"Checkstyle: {rule}", msg)
    return lines


def jacoco() -> list[str]:
    path = TARGET / "site" / "jacoco" / "jacoco.xml"
    if not path.exists():
        return ["_No JaCoCo report found._"]
    root = ET.parse(path).getroot()
    lines = ["| Metric | Covered | Missed | Coverage |", "|---|---:|---:|---:|"]
    for c in root.findall("counter"):
        covered, missed = int(c.get("covered", 0)), int(c.get("missed", 0))
        lines.append(f"| {c.get('type', '').title()} | {covered} | {missed} | {pct(covered, missed)} |")

    def package_pct(el: ET.Element, kind: str) -> str:
        c = next((x for x in el.findall("counter") if x.get("type") == kind), None)
        return "n/a" if c is None else pct(int(c.get("covered", 0)), int(c.get("missed", 0)))

    lines += ["", "| Package | Instructions | Branches |", "|---|---:|---:|"]
    for p in root.findall("package"):
        name = p.get("name", "").replace("/", ".")
        lines.append(f"| `{name}` | {package_pct(p, 'INSTRUCTION')} | {package_pct(p, 'BRANCH')} |")
    return lines


def spotbugs() -> list[str]:
    path = TARGET / "spotbugsXml.xml"
    if not path.exists():
        return ["_No SpotBugs report found._"]
    bugs = ET.parse(path).getroot().findall("BugInstance")
    lines = [f"**{len(bugs)} bug(s)**"]
    if bugs:
        lines += ["", "| Priority | Category | Type | Location |", "|---|---|---|---|"]
    prio = {"1": "High", "2": "Medium", "3": "Low"}
    for b in bugs[:MAX_TABLE_ROWS]:
        sl = b.find("SourceLine")
        loc = f"{sl.get('sourcepath', '')}:{sl.get('start', '')}" if sl is not None else ""
        lines.append(f"| {prio.get(b.get('priority'), b.get('priority'))} | {b.get('category')} "
                     f"| {b.get('type')} | `{loc}` |")
    for b in bugs[:MAX_ANNOTATIONS]:
        sl = b.find("SourceLine")
        if sl is None:
            continue
        msg = b.findtext("LongMessage") or b.get("type", "")
        annotate("warning", "src/main/java/" + sl.get("sourcepath", ""), sl.get("start", ""),
                 f"SpotBugs: {b.get('type')}", msg)
    return lines


def main() -> int:
    out = ["## Static & dynamic analysis", "",
           "### Checkstyle", "", *checkstyle(), "",
           "### JaCoCo coverage", "", *jacoco(), "",
           "### SpotBugs", "", *spotbugs(), ""]
    text = "\n".join(out)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as fh:
            fh.write(text)
    else:
        print(text, file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
