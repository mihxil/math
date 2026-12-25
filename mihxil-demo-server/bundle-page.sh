#!/usr/bin/env bash
# Makes a jar of the demo server with the page of the demo in it, so that it runs on its own: java -jar <jar>
# The page is the published one, in docs/ (by 'publish documentation'). See DemoServer#PAGE for where it goes.
#
# usage: bundle-page.sh <jar of the server> <docs directory> <jar to make>
set -euo pipefail

server_jar=$1
docs=$2
result=$3

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
page="$work/org/meeuw/math/demo/server/page"
mkdir -p "$page"
cp "$docs/DEMO.html" "$page/index.html"
cp "$docs/index.css" "$docs/coderay-asciidoctor.css" "$page/"
# -L: in the project, these may be links
cp -RL "$docs/resources" "$page/"
# the server has its own, which tells the page where the services are
rm -f "$page/resources/js/backend.js"

cp "$server_jar" "$result"
result_path=$(cd "$(dirname "$result")" && pwd)/$(basename "$result")
(cd "$work" && zip -qr "$result_path" org)
echo "Made $result ($(du -h "$result" | cut -f1))"
