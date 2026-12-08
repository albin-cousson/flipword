#!/usr/bin/env python3
"""Validate deck/*.txt and write the app assets (cards.tsv, testwords.tsv).

deck/<level>.txt lines: word|pos|clue|example. Checks that the clue never gives the word away,
that the example actually uses it, and that no word is duplicated across levels.
Run from the project root: python3 tools/build_deck.py
"""
import csv, re, sys, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
LEVELS = ["A1", "A2", "B1", "B2", "C1", "C2"]
POS = {"n": "noun", "v": "verb", "adj": "adjective", "adv": "adverb"}
ASSETS = ROOT / "app/src/main/assets"


def stem(word: str) -> str:
    w = word.lower()
    for suf in ("ies", "ied", "ing", "ed", "es", "e", "y", "s"):
        if len(w) > 4 and w.endswith(suf):
            return w[: -len(suf)]
    return w


def cefr_levels():
    out = {}
    for f in ["cefrj-vocabulary-profile-1.5.csv", "octanove-vocabulary-profile-c1c2-1.0.csv"]:
        for r in csv.DictReader(open(ROOT / "data-src" / f, encoding="utf-8")):
            out.setdefault(r["headword"].strip().lower(), r["CEFR"].strip())
    return out


def french(level):
    out = {}
    for n, line in enumerate(open(ROOT / "deck" / "fr" / f"{level.lower()}.txt", encoding="utf-8"), 1):
        line = line.rstrip("\n")
        if line and not line.startswith("#"):
            word, _, fr = line.partition("|")
            out[word.strip()] = fr.strip()
    return out


def usage(errors):
    items = []
    for n, line in enumerate(open(ROOT / "deck" / "usage.txt", encoding="utf-8"), 1):
        line = line.rstrip("\n")
        if not line or line.startswith("#"):
            continue
        f = [p.strip() for p in line.split("|")]
        if len(f) != 6 or f[0] not in LEVELS or "___" not in f[1] or len(set(f[2:])) != 4:
            errors.append(f"usage:{n} expected level|sentence with ___|answer|3 distinct wrong options: {line}")
            continue
        items.append(f)
    return items


def main():
    errors, warnings, cards, seen = [], [], [], {}
    ref = cefr_levels()
    for level in LEVELS:
        fr = french(level)
        for n, line in enumerate(open(ROOT / "deck" / f"{level.lower()}.txt", encoding="utf-8"), 1):
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            parts = line.split("|")
            where = f"{level}:{n}"
            if len(parts) != 4:
                errors.append(f"{where} expected 4 fields: {line}")
                continue
            word, pos, clue, example = (p.strip() for p in parts)
            if pos not in POS:
                errors.append(f"{where} bad pos {pos}")
            if word in seen:
                errors.append(f"{where} duplicate '{word}' (also {seen[word]})")
            seen[word] = level
            s = stem(word)
            if re.search(rf"\b{re.escape(s)}", clue.lower()):
                errors.append(f"{where} clue gives away '{word}': {clue}")
            if not re.search(rf"\b{re.escape(s[:max(3, len(s) - 1)])}", example.lower()):
                errors.append(f"{where} example does not use '{word}': {example}")
            if "\t" in clue + example:
                errors.append(f"{where} tab in text")
            r = ref.get(word)
            if r and abs(LEVELS.index(r) - LEVELS.index(level)) > 1:
                warnings.append(f"{where} '{word}' is {r} in CEFR-J")
            if not fr.get(word):
                errors.append(f"{where} no French translation for '{word}' in deck/fr/{level.lower()}.txt")
            cards.append((f"{level.lower()}_{word}", word, POS[pos], level, clue, example, fr.get(word, "")))
    gaps = usage(errors)
    for w in warnings:
        print("warn:", w)
    for e in errors:
        print("ERROR:", e)
    if errors:
        sys.exit(1)
    ASSETS.mkdir(parents=True, exist_ok=True)
    with open(ASSETS / "cards.tsv", "w", encoding="utf-8") as o:
        for c in cards:
            o.write("\t".join(c) + "\n")
    # Yes/no test words: single lowercase content words, first POS wins, deck words excluded
    keep = {"noun", "verb", "adjective", "adverb"}
    test = {}
    for f in ["cefrj-vocabulary-profile-1.5.csv", "octanove-vocabulary-profile-c1c2-1.0.csv"]:
        for r in csv.DictReader(open(ROOT / "data-src" / f, encoding="utf-8")):
            w, p, l = r["headword"].strip(), r["pos"].strip(), r["CEFR"].strip()
            if p in keep and re.fullmatch(r"[a-z]{4,}", w) and w not in seen and l in LEVELS:
                test.setdefault(w, l)
    with open(ASSETS / "testwords.tsv", "w", encoding="utf-8") as o:
        for w, l in test.items():
            o.write(f"{w}\t{l}\n")
    with open(ASSETS / "usage.tsv", "w", encoding="utf-8") as o:
        for g in gaps:
            o.write("\t".join(g) + "\n")
    per = {l: sum(1 for c in cards if c[3] == l) for l in LEVELS}
    print(f"cards: {len(cards)} {per}; test words: {len(test)}; gap-fill items: {len(gaps)}")


if __name__ == "__main__":
    main()
