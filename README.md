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
[ИИ-ассистент](#ии-ассистент) •
[Сборка](#сборка) •
[Лицензия](#лицензия)

</div>

---

## О проекте

MaterialGram — самостоятельный клиент Telegram для Android. Интерфейс построен на Jetpack Compose и Material 3 Expressive, работа с Telegram — через официальную библиотеку TDLib. Приложение не является официальным клиентом Telegram и не связано с Telegram Messenger LLP.

- Идентификатор приложения: `app.materialgram`
- Минимальная версия: Android 10 (API 29)
- Целевая версия: Android 16 (API 36), compileSdk 37
- Исходный код и релизы: [factorydeath/MaterialGram](https://github.com/factorydeath/MaterialGram)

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
- Нативные плагины (`:plugin-host`) с проверкой манифеста и прав.
- Встроенный браузер, Instant View и обновления через GitHub Releases (`:ota`).
- ИИ-ассистент по настройкам приложения на облачной модели NVIDIA Nemotron.

## ИИ-ассистент

В приложении используется одна модель — облачная **NVIDIA Nemotron 3 Ultra 550B** (`nvidia/nemotron-3-ultra-550b-a55b`) через OpenAI-совместимый API. Локальные модели не скачиваются и не используются.

Параметры задаются в `local.properties`:

```properties
AI_CLOUD_BASE_URL=https://integrate.api.nvidia.com/v1
AI_CLOUD_MODEL=nvidia/nemotron-3-ultra-550b-a55b
NVIDIA_API_KEY=
```

`NVIDIA_API_KEY` встраивается в `BuildConfig` на этапе сборки; значение по умолчанию зашито в `app/build.gradle.kts`, `local.properties` и переменная окружения его переопределяют. Ключ находится внутри APK, поэтому для публичных сборок используйте отдельный ключ с ограниченной квотой: полностью скрыть клиентский ключ без собственного прокси-сервера нельзя.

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
├── :app          # UI, навигация, чаты, профили, подарки и NFT, Stars, настройки, Stories, ИИ-ассистент
├── :voip         # Нативный VoIP-движок (C++ / JNI / WebRTC / tgcalls)
├── :navbar       # Нижняя навигационная панель
├── :ota          # Проверка и установка обновлений из GitHub Releases
└── :plugin-host  # Хост нативных плагинов
```

## Сборка

### Требования

- JDK 25 для Gradle (Gradle wrapper умеет скачать его автоматически).
- Android SDK Platform 37 и Build-Tools 37.0.0.
- Android NDK и CMake 3.22.1 для модулей `:voip` и `:plugin-host`.
- Поддерживаемые ABI: `arm64-v8a` и `armeabi-v7a`; `x86_64` для эмулятора не поддерживается (нет `libtgwsproxy.so` под x86_64).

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
- `NVIDIA_API_KEY` — ключ NVIDIA для ИИ-ассистента (необязательно для сборки);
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
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

## Релизы и OTA

Релизы публикуются в [GitHub Releases](https://github.com/factorydeath/MaterialGram/releases). Стабильные теги имеют вид `vX.Y.Z-r`, бета-версии — `vX.Y.Z-bN`. В ассеты релиза загружается APK; рекомендуется имя `MaterialGram-<tag>.apk`.

Приложение проверяет релизы репозитория `factorydeath/MaterialGram` и устанавливает обновление с более высоким `versionCode`. Если в релизе есть `Update-<tag>.json`, из него берутся процент раскатки и метаданные; иначе используется первый APK из ассетов. Workflow `.github/workflows/ota-publish.yml` дополнительно зеркалирует релиз в Cloudflare R2, если в репозитории настроены соответствующие секреты.

## Покрытие TDLib API

Клиент использует **225 из 1001** метода TDLib. Полный инвентарь и решения по остальным методам ведутся в [`docs/TDLIB_COVERAGE.md`](docs/TDLIB_COVERAGE.md) и [`docs/TDLIB_DECISIONS.md`](docs/TDLIB_DECISIONS.md). Плагины могут вызывать любой метод TDLib через raw-мост `tdlib.raw` (`sendCustomRequest`), поэтому отсутствие готового экрана не блокирует сценарии расширений.

## Лицензия

Проект распространяется под лицензией **MIT**. Подробности — в файле [LICENSE](LICENSE).
