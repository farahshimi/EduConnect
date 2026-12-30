"""Initialise uniquement une nouvelle installation locale, sans écraser .env."""
from pathlib import Path
import os
import secrets

root = Path(__file__).resolve().parents[1]
lines = (root / ".env.example").read_text(encoding="utf-8").splitlines()
try:
    fd = os.open(root / ".env", os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
except FileExistsError:
    raise SystemExit(".env existe déjà, aucune modification.")
with os.fdopen(fd, "w", encoding="utf-8") as out:
    for line in lines:
        print(line + secrets.token_hex(24) if line.endswith("=") else line, file=out)
