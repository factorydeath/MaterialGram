#!/usr/bin/env bash
# Проверка гигиены репозитория: в git не должно быть build-артефактов, keystore и секретов.
# Запускается локально и в CI (.github/workflows/ci.yml).
set -euo pipefail

cd "$(dirname "$0")/.."

fail=0

# 1. Запрещённые пути среди отслеживаемых файлов.
bad_paths="$(git ls-files | grep -E '(^|/)(build|\.gradle|\.kotlin|\.cxx|\.idea)/|\.(jks|keystore)$|(^|/)keystore\.properties$|(^|/)local\.properties$' || true)"
if [ -n "$bad_paths" ]; then
    echo "В git найдены артефакты сборки или секреты:" >&2
    echo "$bad_paths" | head -40 >&2
    fail=1
fi

# 2. Секреты в отслеживаемых текстовых файлах.
# Вендорный tgvoip содержит тестовые ключи апстрима — его не сканируем.
secret_hits="$(git grep -n -I -E 'nvapi-[A-Za-z0-9_-]{20,}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|AIza[0-9A-Za-z_-]{35}' -- . ':!scripts/check-repo-hygiene.sh' ':!docs/*' ':!voip/src/main/cpp/tgvoip/*' || true)"
if [ -n "$secret_hits" ]; then
    echo "В отслеживаемых файлах найдены секреты:" >&2
    echo "$secret_hits" | head -20 >&2
    fail=1
fi

if [ "$fail" -ne 0 ]; then
    exit 1
fi
echo "Гигиена репозитория: OK"
