#!/usr/bin/env bash
set -euo pipefail

# Keep this value aligned with POS_DATABASE_VERSION in PosDatabase.kt.
SCHEMA_VERSION=23
SCHEMA_FILE="app/schemas/com.luckybathgrooming.pos.data.local.PosDatabase/${SCHEMA_VERSION}.json"

if [[ ! -s "$SCHEMA_FILE" ]]; then
  echo "::error::Room schema snapshot missing or empty: $SCHEMA_FILE"
  echo "Generate the schema from the current Room database definition before validation."
  exit 1
fi

if ! grep -Eq '"version"[[:space:]]*:[[:space:]]*${SCHEMA_VERSION}([,}])' "$SCHEMA_FILE"; then
  echo "::error::Room schema snapshot does not declare database version ${SCHEMA_VERSION}."
  exit 1
fi

echo "Room schema snapshot verified: $SCHEMA_FILE"
