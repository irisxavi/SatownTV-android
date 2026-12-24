#!/usr/bin/env bash
# Xuất mã nguồn của HEAD (KHÔNG kèm lịch sử) ra một thư mục git riêng để đưa lên repo công khai.
# Script này KHÔNG push. File đánh dấu `export-ignore` trong .gitattributes bị bỏ lại.
# Chuỗi riêng tư cần chặn nằm trong .private-denylist (gitignore, mỗi dòng một chuỗi) — đừng viết vào đây.
#   scripts/export-public.sh <thư-mục-đích>
set -euo pipefail
DEST="${1:?Thiếu thư mục đích}"
cd "$(dirname "$0")/.."
command -v gitleaks >/dev/null || { echo "Cần gitleaks (brew install gitleaks)" >&2; exit 1; }
[ -s .private-denylist ] || { echo "Thiếu .private-denylist, dừng để khỏi xuất nhầm." >&2; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "Còn thay đổi chưa commit, dừng." >&2; exit 1; }

if [ -e "$DEST" ] && [ ! -d "$DEST/.git" ] && [ -n "$(ls -A "$DEST")" ]; then
  echo "$DEST không rỗng và không phải repo git, dừng." >&2; exit 1
fi
TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
git archive HEAD | tar -x -C "$TMP"

# Quét TRƯỚC khi chạm vào thư mục đích. -e từng dòng, không phân biệt hoa thường.
if grep -rIilF -f <(grep -v '^$' .private-denylist) "$TMP"; then
  echo "Các file trên chứa chuỗi riêng tư, dừng." >&2; exit 1
fi
gitleaks dir "$TMP" --no-banner --redact

mkdir -p "$DEST"; [ -d "$DEST/.git" ] || git init -q -b main "$DEST"
rsync -a --delete --exclude .git "$TMP"/ "$DEST"/
NAME=$(sed -nE 's/.*versionName = "([^"]+)".*/\1/p' app/build.gradle.kts | head -1)
git -C "$DEST" add -A
git -C "$DEST" diff --cached --quiet && { echo "Không có gì mới."; exit 0; }
git -C "$DEST" -c user.name="Satown Studio" -c user.email="$(git config user.email)" commit -qm "SatownTV $NAME"
echo "Đã xuất vào $DEST"
