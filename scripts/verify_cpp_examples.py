#!/usr/bin/env python3
"""Compile and execute only the authored, bundled output questions (requires g++).

This never downloads or runs learner-supplied or remote source code.
"""
import json
import shutil
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
compiler = shutil.which("g++")
if compiler is None:
    raise SystemExit("Install g++ with C++20 support to run this optional content check.")
bank = json.loads((root / "app/src/main/assets/questions.json").read_text(encoding="utf-8"))
headers = "#include <iostream>\n#include <string>\n#include <vector>\n#include <cstdlib>\nusing namespace std;\n"
checked = 0
with tempfile.TemporaryDirectory(prefix="cppsteps-examples-") as folder:
    folder = Path(folder)
    for question in bank:
        if question.get("expectedOutput") is None:
            continue
        code = question["code"]
        if "int main(" not in code:
            code = "int main() {\n" + code + "\n}\n"
        source = folder / (question["id"] + ".cpp")
        executable = folder / question["id"]
        source.write_text(headers + code, encoding="utf-8")
        subprocess.run([compiler, "-std=c++20", "-Wall", "-Wextra", str(source), "-o", str(executable)],
                       check=True, capture_output=True, timeout=30)
        actual = subprocess.run([str(executable)], check=True, capture_output=True, text=True, timeout=3).stdout
        expected = question["expectedOutput"]
        assert actual == expected, f"{question['id']}: expected {expected!r}, got {actual!r}"
        assert question["options"][question["correctIndex"]] == expected, f"Incorrect key: {question['id']}"
        checked += 1
print(f"PASS: {checked} bundled C++20 output examples compiled and matched their answer keys.")
