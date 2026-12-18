#!/usr/bin/env bash
set -euo pipefail

ASSET="app/src/main/res/drawable-nodpi/splash_screen.png"
STYLE="app/src/main/res/values/styles.xml"

if [[ ! -f "$ASSET" ]]; then
  echo "ERROR: Required splash image is missing: $ASSET" >&2
  exit 1
fi

if ! grep -q 'windowSplashScreenAnimatedIcon.*@drawable/splash_screen' "$STYLE"; then
  echo "ERROR: SplashTheme must reference @drawable/splash_screen in $STYLE" >&2
  exit 1
fi

echo "OK: splash_screen.png exists and is configured as the Android splash asset."
