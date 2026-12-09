#!/bin/sh
# Desktop test of the ISO reader and XEX parser with synthetic disc images.
set -e
cd "$(dirname "$0")/.."
T=$(mktemp -d)
python3 tools/make_test_iso.py "$T/trimmed.iso"
python3 tools/make_test_iso.py "$T/xgd2.iso" 0xFD90000
javac -d "$T/cls" app/src/main/java/dev/forgeframe/xboxnative/XisoReader.java \
  app/src/main/java/dev/forgeframe/xboxnative/XexInfo.java \
  app/src/main/java/dev/forgeframe/xboxnative/GameCatalog.java \
  app/src/main/java/dev/forgeframe/xboxnative/DiscScanner.java
for f in trimmed xgd2; do
  out=$(java -cp "$T/cls" dev.forgeframe.xboxnative.DiscScanner "$T/$f.iso" "$T/$f.xex" 2>/dev/null)
  echo "$out"
  echo "$out" | grep -q "title 4D5308D6 media 11223344" || { echo "FAIL: $f title"; exit 1; }
  echo "$out" | grep -q "disc 1/2" || { echo "FAIL: $f disc"; exit 1; }
  echo "$out" | grep -q "files 2" || { echo "FAIL: $f files"; exit 1; }
done
echo "disc scanner tests passed"
