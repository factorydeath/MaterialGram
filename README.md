<div align="center">

# MaterialGram

**Независимый Android-клиент Telegram на Kotlin, Jetpack Compose (Material 3 Expressive) и TDLib**

[![Release](https://img.shields.io/github/v/release/factorydeath/MaterialGram?style=for-the-badge&label=release&color=6750A4)](https://github.com/factorydeath/MaterialGram/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-2ea44f?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/factorydeath/MaterialGram/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![TDLib](https://img.shields.io/badge/TDLib-tdl--coroutines%2013.0.0-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](#технологии)

[Скачать APK](https://github.com/factorydeath/MaterialGram/releases/latest) •
[Возможности](#возможности) •
[Установка](#установка) •
[Сборка](#сборка) •
[Документация](#документация) •
[Лицензия](#лицензия)

</div>

---

## О проекте

MaterialGram — независимый клиент Telegram для Android, развитие открытого клиента [Yougram](https://github.com/julfy-0/Yougram). Интерфейс построен на Jetpack Compose и Material 3 Expressive, работа с Telegram — через официальную библиотеку TDLib. Приложение не является официальным клиентом Telegram и не связано с Telegram Messenger LLP.

- Идентификатор приложения: `app.materialgram`
- Минимальная версия: Android 10 (API 29)
- Целевая версия: Android 16 (API 36), compileSdk 37
- Исходный код и релизы: [factorydeath/MaterialGram](https://github.com/factorydeath/MaterialGram)

### Что нового по сравнению с Yougram

- Полноценные подарочные экраны: каталог коллекционных подарков, маркет перепродаж, покупка себе и в подарок, баланс и транзакции Telegram Stars.
- Управление NFT: улучшение, обмен на звёзды, выставление и снятие с продажи, передача, закрепление в профиле.
- Коллекционные `@username` и анонимные номера `+888` из Fragment.
- Переработанная запись голосовых и видеокружков в стиле Telegram, анимации записи, экран «Мой профиль» и переключатель аккаунтов.
- Убран лишний декор интерфейса при сохранении Material You, стабилизированы экраны подарков и обработка ошибок.

## Возможности

### Чаты и сообщения

- Форматирование текста, цитаты, спойлеры, реакции, ответы, пересылка и редактирование сообщений.
- Папки чатов, архив, форумы, комментарии к постам каналов, «Избранное» и Stories.
- Отложенные и бесшумные сообщения, платные сообщения, поиск по чатам и сообщениям.
- Боты, inline- и reply-клавиатуры, команды `/`, Mini Apps и автопрокрутка к новым сообщениям.

### Медиа и музыка

- Альбомы фото и документов, голосовые сообщения, видеокружки, анимированные стикеры TGS/WebM и кастомные эмодзи.
- Опросы, геопозиция и Live-трансляция геопозиции.
- Встроенный музыкальный плеер: треки из Telegram и аудиофайлы устройства, плейлисты, управление из уведомления и с экрана блокировки.

### Подарки, NFT и Stars

- Коллекционные подарки с редкостью, моделью, узором и фоном.
- Маркет перепродаж: фильтры, сортировка, покупка лотов себе или в подарок, баланс Telegram Stars.
- Управление NFT: улучшение подарков, обмен на звёзды, выставление и снятие с продажи, передача, закрепление в профиле.
- Коллекционные `@username` и анонимные номера `+888` из Fragment, история транзакций Stars.

### Приватность и безопасность

- Режим призрака, архив удалённых сообщений и история редактирований.
- Скрытие контактов, теневой бан, локальные заметки, автоответчик и фильтры сообщений.
- Облачный пароль 2FA, активные сеансы, QR-авторизация, PIN/графический ключ/биометрия и защита экрана секретных чатов.
- Поддержка нескольких аккаунтов.

### Звонки и расширения

- Аудио- и видеозвонки через нативный VoIP-движок на C++/JNI (`:voip`).
- Встроенный браузер, Instant View и обновления через GitHub Releases (`:ota`).

## Установка

1. Откройте [последний релиз](https://github.com/factorydeath/MaterialGram/releases/latest) и скачайте `MaterialGram-<версия>.apk` (стабильные теги `vX.Y.Z-r`, беты `vX.Y.Z-bN`).
2. Разрешите установку из неизвестных источников для браузера или проводника.
3. Запустите APK и войдите в аккаунт Telegram. Нужен Android 10 (API 29) или новее.

APK подписан релизным ключом. Если ранее была установлена сборка с другим ключом подписи, её нужно удалить перед установкой — иначе система откажет в обновлении. Сборки из `assembleDebug` подписаны отладочным ключом и не обновляют релизную версию.

## Технологии

| Слой | Стек |
|---|---|
| Язык | Kotlin 2.3.21 |
| UI | Jetpack Compose, Compose BOM 2026.09.00, Material 3 Expressive 1.5.0-beta01 |
| Telegram Core | TDLib через `dev.g000sha256:tdl-coroutines 13.0.0` |
| Медиа | Media3 1.8.0, CameraX 1.4.1 |
| VoIP / Native | C++ / NDK / JNI, CMake 3.22.1 |
| Сборка | Gradle 9.3.1, Android Gradle Plugin 9.1.1, JDK 25 |

## Архитектура

```text
MaterialGram
├── :app          # UI, навигация, чаты, профили, подарки и NFT, Stars, настройки, Stories
├── :voip         # Нативный VoIP-движок (C++ / JNI / WebRTC / tgcalls)
├── :navbar       # Нижняя навигационная панель
└── :ota          # Проверка и установка обновлений из GitHub Releases
```

## Сборка

### Требования

- JDK 25 для Gradle (Gradle wrapper умеет скачать его автоматически).
- Android SDK Platform 37.0 (`platforms;android-37.0`) и Build-Tools 37.0.0.
- Android NDK 28.2.13676358 (`ndk;28.2.13676358`) и CMake 3.22.1 (`cmake;3.22.1`) для модуля `:voip`.
- Минимальная версия Android — 10 (API 29), targetSdk 36, compileSdk 37.

Исходный код компилируется в Java/Kotlin 17, но сам Gradle 9.3.1 запускается на JDK 25.

### Конфигурация

```bash
git clone https://github.com/factorydeath/MaterialGram.git
cd MaterialGram
cp local.properties.example local.properties
```

В `local.properties` укажите:

- `sdk.dir` — путь к Android SDK;
- при необходимости `ndk.dir` — путь к NDK;
- `GOOGLE_FONTS_API_KEY` — ключ Google Fonts для каталога шрифтов (необязательно).

`TG_API_ID` и `TG_API_HASH` уже встроены в сборку. При необходимости их можно переопределить в `local.properties`; свои значения выдаются в [my.telegram.org](https://my.telegram.org) → API development tools.

### Debug

```bash
./gradlew :app:assembleDebug
```

APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

### Release

Release-сборка использует R8, сокращение ресурсов и обязательную подпись:

```bash
./gradlew :app:assembleRelease
```

Готовый APK: `app/build/outputs/apk/release/app-release.apk`.

Подпись задаётся в `keystore.properties` в корне проекта:

```properties
storeFile=fork-release.jks
storePassword=
keyAlias=materialgram
keyPassword=
```

Либо переменными окружения:

```bash
export MATERIALGRAM_KEYSTORE_FILE=/absolute/path/fork-release.jks
export MATERIALGRAM_KEYSTORE_PASSWORD=...
export MATERIALGRAM_KEY_ALIAS=materialgram
export MATERIALGRAM_KEY_PASSWORD=...
```

Сборка **fail-closed**: без полного набора данных для подписи `assembleRelease` завершится ошибкой, а не выпустит неподписанный APK. Подробности и порядок ротации ключа — в [`docs/SIGNING.md`](docs/SIGNING.md).

### Проверки

```bash
bash scripts/check-repo-hygiene.sh
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Те же проверки выполняет CI (`.github/workflows/ci.yml`) на каждый push в `master` и pull request: гигиена репозитория (нет build-артефактов, keystore и секретов в git), компиляция, JVM-тесты и линтер. Инструментальные Compose-тесты лежат в `app/src/androidTest` и запускаются на устройстве или эмуляторе командой `./gradlew :app:connectedDebugAndroidTest`.

## Документация

| Документ | О чём |
|---|---|
| [`docs/SIGNING.md`](docs/SIGNING.md) | подпись релизов, `keystore.properties` и переменные окружения, ротация ключа |
| [`docs/TDLIB_COVERAGE.md`](docs/TDLIB_COVERAGE.md) | 277 используемых методов TDLib из 1001 |
| [`docs/TDLIB_DECISIONS.md`](docs/TDLIB_DECISIONS.md) | решения по областям TDLib |
| [`docs/TDLIB_METHOD_DECISIONS.md`](docs/TDLIB_METHOD_DECISIONS.md) | решение по каждому неиспользуемому методу |
| [`docs/CALLS_FALLBACK.md`](docs/CALLS_FALLBACK.md) | запасной сценарий для звонков |
| [`docs/PORT_PROGRESS.md`](docs/PORT_PROGRESS.md) | статус портирования функций |
| [`docs/AUDIT_FIXES.md`](docs/AUDIT_FIXES.md) | журнал исправлений по аудиту |
| [`ota/README.md`](ota/README.md) | модуль обновлений `:ota` |

## Релизы и OTA

Релизы публикуются в [GitHub Releases](https://github.com/factorydeath/MaterialGram/releases). Стабильные теги имеют вид `vX.Y.Z-r`, бета-версии — `vX.Y.Z-bN`. В ассеты релиза загружается APK; рекомендуется имя `MaterialGram-<tag>.apk`.

Приложение проверяет релизы репозитория `factorydeath/MaterialGram` и устанавливает обновление с более высоким `versionCode`. Если в релизе есть `Update-<tag>.json`, из него берутся процент раскатки и метаданные; иначе используется первый APK из ассетов. Workflow `.github/workflows/ota-publish.yml` дополнительно зеркалирует релиз в Cloudflare R2, если в репозитории настроены соответствующие секреты.

## Покрытие TDLib API

Клиент использует **277 из 1001** метода TDLib. Полный инвентарь и решения по остальным методам ведутся в [`docs/TDLIB_COVERAGE.md`](docs/TDLIB_COVERAGE.md), [`docs/TDLIB_DECISIONS.md`](docs/TDLIB_DECISIONS.md) и [`docs/TDLIB_METHOD_DECISIONS.md`](docs/TDLIB_METHOD_DECISIONS.md) (решение по каждому из неиспользуемых методов).

| Область | Что поддерживается | Статус |
|---|---|---|
| Авторизация и аккаунт | QR-вход, телефон, облачный пароль, e-mail-коды, passkeys, несколько аккаунтов, сессии | поддержано |
| Чаты и сообщения | текст, форматирование, медиа и альбомы, реакции (список поставивших, настройка), ответы, пересылка, правка текста и подписей, закрепление, поиск, папки, архив с настройками, форумы с управлением темами, комментарии, статус «печатает…» | поддержано |
| Секретные чаты | создание, обмен сообщениями, закрытие | поддержано |
| Стикеры, эмодзи, GIF | наборы, архив, популярные, кастомные эмодзи, TGS/WebM | поддержано |
| Истории | публикация, просмотр, реакции, ответы, статистика | поддержано |
| Подарки, NFT, Stars | каталог, маркет, улучшение, передача, продажа, баланс Stars, транзакции | поддержано |
| Звонки 1:1 | аудио и видео через нативный VoIP-движок | поддержано |
| Групповые звонки | создание, вступление, участники, запись | не поддержано (нужен WebRTC group-call движок) |
| Профиль | аватары, имена, bio, эмодзи-статус, музыка профиля, подарки, рейтинг, мои публичные каналы, добавление в контакты | поддержано |
| Цвета профиля | акцентные цвета профиля и имени | поддержано |
| Эффекты сообщений | эффекты отправки | поддержано |
| Платные реакции | отправка платных реакций (звёзды, анонимно) | поддержано |
| Розыгрыши | информация о розыгрыше | поддержано |
| Статистика поста | графики взаимодействий и реакций | поддержано |
| Группа обсуждения канала | привязка и отвязка группы обсуждения | поддержано |
| Редактор фото и видео | поворот, отражение и кадрирование фото; обрезка видео | поддержано |
| Паспорт Telegram | авторизационная форма и элементы | не поддержано |
| Люди рядом | поиск по геолокации | неприменимо (нет API в TDLib 13) |
| Боты и inline | inline-запросы, mini apps, клавиатуры, команды | поддержано |
| OTA | обновления через GitHub Releases и Cloudflare R2 | поддержано |

## Участие

Баги и предложения — в [Issues](https://github.com/factorydeath/MaterialGram/issues), изменения — через pull request в `master`. Перед отправкой прогоните проверки из раздела [Проверки](#проверки): их же выполняет CI.

## Лицензия

Проект распространяется под лицензией **MIT**. Подробности — в файле [LICENSE](LICENSE). Исходный проект [Yougram](https://github.com/julfy-0/Yougram).
