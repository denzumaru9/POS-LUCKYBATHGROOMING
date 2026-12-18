#!/usr/bin/env bash
set -euo pipefail

ASSET="app/src/main/res/drawable-nodpi/splashimg.png"
STYLE="app/src/main/res/values/styles.xml"

if [[ ! -f "$ASSET" ]]; then
  echo "ERROR: Required splash image is missing: $ASSET" >&2
  exit 1
fi

if ! grep -q 'windowSplashScreenAnimatedIcon.*@drawable/splashimg' "$STYLE"; then
  echo "ERROR: SplashTheme must reference @drawable/splashimg in $STYLE" >&2
  exit 1
fi

echo "OK: splashimg.png exists and is configured as the Android splash asset."
