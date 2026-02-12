#!/bin/bash

# Usage: ./extract_links.sh <file> <from> <to>

FILE=$1
FROM=$2
TO=$3

  sed -n '${FROM},${TO}p' $FILE \
| grep -oP 'href="\K[^"#]+' \
| sort -u 