#!/bin/sh
# Rebuilds palette.css files and renders all PNG previews with headless Chrome (needs network for fonts).
set -eu
cd "$(dirname "$0")"
CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
PROFILE="$(mktemp -d)"
trap 'rm -rf "$PROFILE"' EXIT
node build-palettes.mjs
shot() { # query, output, height
  "$CHROME" --headless=new --user-data-dir="$PROFILE" --hide-scrollbars --allow-file-access-from-files \
    --window-size="1570,$3" --virtual-time-budget=8000 --screenshot="$2" "file://$PWD/preview.html?$1" 2>/dev/null
}
shot "palette=modrotisk" "$PWD/../modrotisk/preview.png" 1756
shot "palette=modrotisk&view=layout" "$PWD/../layout.png" 3172
