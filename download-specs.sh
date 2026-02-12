#!/usr/bin/env bash
set -euo pipefail

ROCQ_BASE="https://rocq-prover.org/doc/v9.0/refman"
ROCQ_DIR="spec/rocq/9.0.1/html"

ROCQ_CORE_PAGES=(
  index basic sorts assumptions definitions
  conversion variants records inductive coinductive
  sections modules primitive
)

FASTPARSE_DIR="spec/fastparse/3.1.1"

mkdir -p "$ROCQ_DIR" "$FASTPARSE_DIR"

echo "Downloading Rocq 9.0.1 core language reference..."
for page in "${ROCQ_CORE_PAGES[@]}"; do
  echo "  $page.html"
  curl -sfL "$ROCQ_BASE/language/core/$page.html" -o "$ROCQ_DIR/$page.html"
done

# cic.html lives one level up (language/cic.html, not language/core/)
echo "  cic.html"
curl -sfL "$ROCQ_BASE/language/cic.html" -o "$ROCQ_DIR/cic.html"

echo "Downloading FastParse 3.1.1 documentation..."
curl -sfL "https://com-lihaoyi.github.io/fastparse/" -o "$FASTPARSE_DIR/index.html"

echo "Done."
