# Подпись release-сборок

Приватный ключ и пароли **не хранятся в git**. `app/build.gradle.kts` читает их в таком порядке:

1. переменные окружения;
2. `keystore.properties` в корне репозитория (файл в `.gitignore`);
3. старые ключи `KS_FILE` / `KS_PASS` / `KS_ALIAS` из `local.properties` — только для совместимости.

## Переменные окружения

```bash
export MATERIALGRAM_KEYSTORE_FILE=/absolute/path/fork-release.jks
export MATERIALGRAM_KEYSTORE_PASSWORD=...
export MATERIALGRAM_KEY_ALIAS=materialgram
export MATERIALGRAM_KEY_PASSWORD=...
```

## keystore.properties

Скопируйте `keystore.properties.example` в `keystore.properties` и заполните:

```properties
storeFile=fork-release.jks
storePassword=...
keyAlias=materialgram
keyPassword=...
```

`storeFile` может быть относительным (от корня проекта) или абсолютным.

## Какие ключи используются

- `materialgram.jks` и `yougram.jks` — старые ключи, попавшие в публичную историю git. Они сняты с учёта (`git rm --cached`) и больше не используются для сборки. Считать их скомпрометированными.
- `fork-release.jks` — действующий ключ форка, в git не добавлялся. Именно он указан в локальном `keystore.properties`.

Если `fork-release.jks` тоже где-то публиковался, сгенерируйте новый ключ:

```bash
keytool -genkeypair -v \
  -keystore fork-release-new.jks \
  -alias materialgram \
  -keyalg RSA -keysize 4096 -validity 10000
```

и укажите его в `keystore.properties`. Учтите: Android принимает обновление APK только с той же подписью. После смены ключа пользователям придётся удалить приложение и установить заново; OTA-обновления поверх старой подписи не установятся.

## Очистка истории git

Файлы `materialgram.jks` и `yougram.jks` остались в старых коммитах и на GitHub. Удалить их из истории можно только перезаписью истории и force-push. Для этого нужен чистый рабочий каталог:

```bash
./scripts/purge-leaked-keystore.sh
```

Скрипт использует `git filter-repo`, восстанавливает remote и печатает команды для force-push. После force-push все старые клоны нужно переклонировать; открытые PR/форки на GitHub могут остаться со старым объектом.
