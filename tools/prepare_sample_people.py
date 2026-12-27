"""Prepare local SCAR demo data. No workbook, names or account IDs belong in Git.

Run from the project root with Python 3:
    python tools/prepare_sample_people.py PATH_TO_XLSX
Supply six lines on stdin, each containing an admin ID, a tab and a name.
Only column B of the first roster sheet is used. The output stays in data/.
"""
from datetime import date, timedelta
from pathlib import Path
import random
import re
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile


def names_from_workbook(path):
    with ZipFile(path) as book:
        shared = ET.fromstring(book.read("xl/sharedStrings.xml"))
        strings = ["".join(t.text or "" for t in item.iterfind(".//{*}t")) for item in shared]
        sheet = ET.fromstring(book.read("xl/worksheets/sheet1.xml"))
    for cell in sheet.iterfind(".//{*}c"):
        if not re.fullmatch(r"B[0-9]+", cell.get("r", "")):
            continue
        if cell.get("t") != "s":
            raise ValueError("Expected shared strings in the roster name column")
        name = " ".join(strings[int(cell.findtext("{*}v"))].split())
        if cell.get("r") == "B1":
            if name.casefold() != "student names":
                raise ValueError("Expected Student Names in B1")
        elif len(name.split()) >= 2 and "|" not in name:
            yield name


def key(name):
    return tuple(name.casefold().split()[:2])


def prepare(path, lines, today):
    admins = []
    for line in lines:
        uid, name = line.strip().split("\t")
        if not re.fullmatch(r"SIT-ST-\d{4}-\d{5}", uid) or len(name.split()) < 2 or "|" in name:
            raise ValueError("Check administrator ID and name format")
        admins.append(("ADMIN", uid, name))
    if len(admins) != 6 or len({key(a[2]) for a in admins}) != 6:
        raise ValueError("Expected six distinct administrators")

    # Exclude a longer roster entry even when the supplied admin name omits a surname.
    excluded = {key(a[2]) for a in admins}
    eligible = {n.casefold(): n for n in names_from_workbook(path) if key(n) not in excluded}
    rng = random.Random(20291227)
    selected = rng.sample(list(eligible.values()), 100)
    people = list(admins)
    for i, name in enumerate(selected):
        if i < 80:
            people.append(("STUDENT", f"SIT-ST-2029-{10001+i:05d}", name))
        else:
            people.append(("INSTRUCTOR", f"SIT-IN-2029-{10001+i-80:05d}", name))
    if len({uid for _, uid, _ in people}) != 106:
        raise ValueError("Sample IDs must be unique")

    result = ["role|id|full_name|email|birth_date|age|year|major"]
    for role, uid, name in people:
        if role == "ADMIN":
            alias = ".".join(key(name))
        else:
            alias = role.lower() + uid[-5:]
        email = alias + "@scar.example"
        low, high = {"STUDENT": (18, 24), "INSTRUCTOR": (27, 60), "ADMIN": (24, 45)}[role]
        age = rng.randint(low, high)
        birthday = today - timedelta(days=rng.randrange(365))
        birth = date(birthday.year - age, birthday.month, min(28, birthday.day))
        actual = today.year - birth.year - ((today.month, today.day) < (birth.month, birth.day))
        if role == "STUDENT":
            year, major = str(min(5, age - 17)), "Information Technology"
        else:
            year, major = "", ""
        result.append("|".join([role, uid, name, email, str(birth), str(actual), year, major]))
    return result


if __name__ == "__main__":
    rows = prepare(Path(sys.argv[1]), sys.stdin, date.today())
    target = Path("data/sample-people.txt")
    target.parent.mkdir(exist_ok=True)
    with target.open("x", encoding="utf-8") as output:
        output.write("\n".join(rows) + "\n")
    print(f"Prepared {len(rows)-1} people in {target}")
