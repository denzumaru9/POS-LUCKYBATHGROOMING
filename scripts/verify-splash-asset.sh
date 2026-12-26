#!/usr/bin/env bash
set -euo pipefail

ASSET="app/src/main/res/drawable-nodpi/splash_screen.png"
STYLE="app/src/main/res/values/styles.xml"
STYLE_V31="app/src/main/res/values-v31/styles.xml"

if [[ ! -s "$ASSET" ]]; then
  echo "::error::Required splash image is missing or empty: $ASSET" >&2
  exit 1
fi

for theme_file in "$STYLE" "$STYLE_V31"; do
  if [[ ! -f "$theme_file" ]]; then
    echo "::error::Required splash theme file is missing: $theme_file" >&2
    exit 1
  fi
  if ! grep -Eq 'windowSplashScreenAnimatedIcon.*@drawable/splash_screen' "$theme_file"; then
    echo "::error::SplashTheme must reference @drawable/splash_screen in $theme_file" >&2
    exit 1
  fi
done

echo "OK: splash_screen.png exists and both pre-Android-12 and Android-12+ themes reference it."
