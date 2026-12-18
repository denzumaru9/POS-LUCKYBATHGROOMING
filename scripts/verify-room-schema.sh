#!/usr/bin/env bash
set -euo pipefail

SCHEMA_FILE="app/schemas/17.json"

if [[ ! -s "$SCHEMA_FILE" ]]; then
  echo "::error::Room schema snapshot missing or empty: $SCHEMA_FILE"
  echo "Ensure KSP runs with room.schemaLocation configured and exportSchema=true."
  exit 1
fi

if ! grep -Eq '"version"[[:space:]]*:[[:space:]]*17' "$SCHEMA_FILE"; then
  echo "::error::Room schema snapshot does not declare database version 17."
  exit 1
fi

echo "Room schema snapshot verified: $SCHEMA_FILE"
