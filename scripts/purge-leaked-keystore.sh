#!/usr/bin/env bash
# Удаляет скомпрометированные keystore-файлы (yougram.jks, materialgram.jks) из всей истории git.
# Требует git-filter-repo и чистый рабочий каталог: перезапись истории
# пересоздаёт коммиты, поэтому незакоммиченные изменения будут потеряны.
set -euo pipefail

cd "$(dirname "$0")/.."

if ! command -v git-filter-repo >/dev/null 2>&1; then
    echo "git-filter-repo не найден. Установите: pip install git-filter-repo" >&2
    exit 1
fi

if [ -n "$(git status --porcelain)" ]; then
    echo "Рабочий каталог не чист. Закоммитьте или спрячьте изменения и повторите." >&2
    exit 1
fi

remote_url="$(git remote get-url origin 2>/dev/null || true)"

git filter-repo --path yougram.jks --path materialgram.jks --path fork-release.jks --invert-paths --force

# filter-repo по умолчанию удаляет remote, чтобы случайно не запушить переписанную историю.
if [ -n "$remote_url" ]; then
    git remote add origin "$remote_url" 2>/dev/null || git remote set-url origin "$remote_url"
fi

echo
echo "История очищена локально. Проверьте результат и выполните:"
echo "  git push --force --all"
echo "  git push --force --tags"
echo
echo "После force-push старые клоны нужно переклонировать."
