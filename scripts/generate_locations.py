#!/usr/bin/env python3
"""Generates the location files bundled in app/src/main/assets/locations.

Usage:
    1. Pick a release of https://github.com/dr5hn/countries-states-cities-database/releases and
       download "json-countries+states+cities.json.gz" and "NOTICE-SOURCES.txt" from it.
    2. python3 -I scripts/generate_locations.py \\
           json-countries+states+cities.json.gz NOTICE-SOURCES.txt v6.2.0-export.1

Newer releases rename places. Reviews are searched by city name, so a review saved with an old
name is no longer found by the new one: compare the names before updating.

Format, tab separated, with "#" starting a comment line:
    countries.txt    name, iso2, iso3
    <iso2>.txt       one line "iso2, name" per state, each followed by its cities as
                     "<empty>, id, name"
"""
import gzip
import json
import re
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "app/src/main/assets/locations"
SOURCE = "https://github.com/dr5hn/countries-states-cities-database"


def row(*fields):
    fields = [str(field) for field in fields]
    if any(re.search(r"[\t\r\n]", field) for field in fields) or not fields[-1]:
        sys.exit(f"Invalid value: {fields}")
    return "\t".join(fields)


def main():
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    data_file, sources_file, version = sys.argv[1:]
    opener = gzip.open if data_file.endswith(".gz") else open
    with opener(data_file, "rt", encoding="utf-8") as file:
        countries = json.load(file)
    sources = Path(sources_file).read_text(encoding="utf-8")

    header = f"# Adapted from Countries States Cities Database {version} ({SOURCE}), ODbL v1.0. See NOTICE.txt"
    files = {"countries": [header]}
    for country in countries:
        if not re.fullmatch("[A-Z]{2}", country["iso2"]):
            sys.exit(f"Invalid country code: {country['iso2']!r}")
        files["countries"].append(row(country["name"], country["iso2"], country["iso3"]))
        lines = files[country["iso2"]] = [header]
        for state in country["states"]:
            if not re.fullmatch("[A-Za-z0-9-]+", state["iso2"]):
                sys.exit(f"Invalid state code: {state['iso2']!r}")
            lines.append(row(state["iso2"], state["name"]))
            lines.extend(row("", int(city["id"]), city["name"]) for city in state["cities"])

    ASSETS.mkdir(parents=True, exist_ok=True)
    for old in ASSETS.glob("*.txt"):
        if old.name != "NOTICE.txt":
            old.unlink()
    for name, lines in files.items():
        (ASSETS / f"{name}.txt").write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    (ASSETS / "NOTICE-SOURCES.txt").write_text(sources, encoding="utf-8", newline="\n")
    print(f"{len(countries)} countries, {sum(f.stat().st_size for f in ASSETS.iterdir())} bytes")


if __name__ == "__main__":
    main()
