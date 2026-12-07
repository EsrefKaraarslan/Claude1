#!/bin/bash
# Higgsfield media_upload'un verdiği upload_url'e dosyayı yükler. 200 dönerse media_confirm çağır.
# Kullanım: higgsfield_put.sh <dosya.png> '<upload_url>' [content-type=image/png]
# Not: İmzalı URL "if-none-match" başlığını imzaya dahil ediyor; bu başlık olmadan 403 alınır.
set -euo pipefail
F="$1"; URL="$2"; CT="${3:-image/png}"
CODE=$(curl -s -o /dev/null -w "%{http_code}" -X PUT -H "Content-Type: $CT" -H "If-None-Match: *" --data-binary @"$F" "$URL")
echo "HTTP $CODE"; [ "$CODE" = "200" ]
