#!/usr/bin/env bash
# Bangun dokumen desain dengan pakem template tugas matkul.
# Sumber tunggal: desain-pena-lansia.md. Badan tanpa YAML dan tanpa TOC ganda
# ditulis ke tmp/ lalu dikompilasi dengan preamble + cover milik laporan.
set -euo pipefail
cd "$(dirname "$0")"

mkdir -p tmp
python3 - <<'PY'
from pathlib import Path
s = Path("desain-pena-lansia.md").read_text()
if s.startswith("---\n"):
    s = s.split("\n---\n", 1)[1]
blok = "```{=latex}\n\\vspace{1.2em}\n\\tableofcontents\n\\newpage\n```\n"
s = s.replace(blok, "")
Path("tmp/desain-body.md").write_text(s.lstrip("\n"))
print("badan desain:", len(s.split()), "kata")
PY

pandoc tmp/desain-body.md -o 2042241115_Abdurrauf_Desain.pdf \
  --pdf-engine=xelatex \
  -V documentclass=article -V classoption=12pt -V lang=id \
  -H preamble-desain.tex -B cover.tex \
  --resource-path=.:figures

pdfinfo 2042241115_Abdurrauf_Desain.pdf | awk '/^Pages/{print "halaman:", $2}'
