#!/usr/bin/env python3
"""Print a Markdown table of JaCoCo coverage, one row per module.

Usage: coverage_summary.py <module-name>=<jacocoTestReport.xml> [...]

The CI workflow appends the output to the run's job summary.
A module whose report file is missing gets a "no report" row.
"""
import sys
import xml.etree.ElementTree as ET

COUNTERS = ("LINE", "BRANCH", "METHOD", "CLASS")


def totals(report_path):
    """Return {counter type: (covered, missed)} for the whole report."""
    root = ET.parse(report_path).getroot()
    result = {}
    # Only the <counter> elements directly under <report> hold the totals.
    for counter in root.findall("counter"):
        result[counter.get("type")] = (
            int(counter.get("covered")),
            int(counter.get("missed")),
        )
    return result


def percent(covered, missed):
    total = covered + missed
    if total == 0:
        return "n/a"
    return "%.1f%% (%d/%d)" % (100.0 * covered / total, covered, total)


def main(args):
    if not args:
        sys.stderr.write(__doc__)
        return 2
    print("### Code coverage (JaCoCo)")
    print()
    print("| Module | Lines | Branches | Methods | Classes |")
    print("|---|---|---|---|---|")
    for arg in args:
        name, _, path = arg.partition("=")
        try:
            counts = totals(path)
        except (OSError, ET.ParseError):
            print("| %s | no report | | | |" % name)
            continue
        cells = [percent(*counts.get(kind, (0, 0))) for kind in COUNTERS]
        print("| %s | %s |" % (name, " | ".join(cells)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
