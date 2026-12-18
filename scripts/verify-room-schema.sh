#!/usr/bin/env bash
set -euo pipefail

# Room exports each database version under its fully-qualified database class.
SCHEMA_FILE="app/schemas/com.luckybathgrooming.pos.data.local.PosDatabase/17.json"

if [[ ! -s "$SCHEMA_FILE" ]]; then
  echo "::error::Room schema snapshot missing or empty: $SCHEMA_FILE"
  echo "Check KSP room.schemaLocation and PosDatabase exportSchema=true."
  echo "Generated Room schemas are stored below app/schemas/<database-class>/."
  exit 1
fi

if ! grep -Eq '"version"[[:space:]]*:[[:space:]]*17' "$SCHEMA_FILE"; then
  echo "::error::Room schema snapshot does not declare database version 17."
  exit 1
fi

echo "Room schema snapshot verified: $SCHEMA_FILE"
