#!/data/data/com.termux/files/usr/bin/bash
set -e
REPO=xanzzrayway/fluidos
ZIP="${1:-$HOME/storage/downloads/FluidOS.zip}"
DIR="$HOME/fluidos"

pkg install -y git gh unzip
[ -f "$ZIP" ] || { echo "Zip tidak ditemukan: $ZIP"; exit 1; }

if gh auth status >/dev/null 2>&1; then
  gh auth status 2>&1 | grep -q "'workflow'" || gh auth refresh -h github.com -s workflow
else
  gh auth login -h github.com -p https -w -s workflow
fi
gh auth setup-git
gh repo view "$REPO" >/dev/null 2>&1 || gh repo create "$REPO" --private

rm -rf "$DIR"
gh repo clone "$REPO" "$DIR"
cd "$DIR"
rm -f FluidOS.zip
unzip -oq "$ZIP"
git config user.name "xanzzrayway"
git config user.email "$(gh api user -q .id)+xanzzrayway@users.noreply.github.com"
git rev-parse HEAD >/dev/null 2>&1 || git checkout -q -b main
git add -A

if git diff --cached --quiet; then
  gh workflow run fluidos.yml
  sleep 8
  ID=$(gh run list --workflow fluidos.yml -L 1 --json databaseId -q '.[0].databaseId')
else
  git commit -qm "Update Fluid OS"
  git push -u origin HEAD
  ID=""
  for i in $(seq 1 20); do
    sleep 4
    ID=$(gh run list --commit "$(git rev-parse HEAD)" --json databaseId -q '.[0].databaseId')
    [ -n "$ID" ] && break
  done
fi
[ -n "$ID" ] || { echo "Workflow belum muncul, cek tab Actions."; exit 1; }

if gh run watch "$ID" --exit-status; then
  OUT="$HOME/storage/downloads/FluidOS-apk-$ID"
  gh run download "$ID" -n FluidOS-apk -D "$OUT"
  echo "APK ada di: $OUT"
else
  gh run view "$ID" --log-failed | grep -E "^.*(e: |error:|FAILURE|wrong)" | head -40
  echo "Build gagal. Salin error di atas."
fi
