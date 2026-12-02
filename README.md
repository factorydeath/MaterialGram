<div align="center">

# Yougram

**Современный Android-клиент Telegram на Kotlin + Jetpack Compose (Material 3 Expressive) и TDLib**

[![Version](https://img.shields.io/badge/version-v1.5.1--r-6750A4?style=for-the-badge)](https://github.com/factorydeath/Yougram/releases/tag/v1.5.1-r)
[![License: MIT](https://img.shields.io/badge/License-MIT-2ea44f?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/factorydeath/Yougram/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#технологии)
[![TDLib](https://img.shields.io/badge/TDLib-1.8.65-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](#архитектура)

[Скачать APK (GitHub Releases)](https://github.com/factorydeath/Yougram/releases/latest) •
[Возможности](#-возможности) •
[Архитектура](#-архитектура) •
[Сборка](#-быстрая-сборка) •
[Лицензия](#-лицензия)

</div>

---

## О проекте

**Yougram** — самостоятельный Android-клиент Telegram с интерфейсом **Material 3 Expressive**, стеклянным эффектом панелей (Blur / Liquid Glass), полноценной поддержкой **Telegram Gifts & NFT**, **Маркета перепродаж**, **Telegram Stars**, **коллекционных имён Fragment и анонимных номеров `+888`**, а также фирменными инструментами приватности и кастомизации.

---

## Возможности

### Мессенджер и чаты
- **Форматирование текста и цитаты:** жирный, курсив, подчёркнутый, зачёркнутый, моноширинный, скрытый текст (спойлер), вложенные стили и цитаты, доступные прямо из системного меню выделения текста (`Жирный`, `Курсив`, `Моно`, `Спойлер`, `Цитата`).
- **Боты и автоматизация:** аккуратные inline- и reply-клавиатуры без зазоров, команды `/`, меню мини-приложений (Mini Apps / WebApp) и плавная автопрокрутка при отправке команд и ответе бота.
- **Медиа и коммуникации:** альбомы фото/документов, голосовые сообщения, видеокружки (CameraX), анимированные стикеры TGS/WebM, кастомные эмодзи, опросы, геопозиция и Live-трансляции геопозиции, отложенные и бесшумные сообщения, платные сообщения (`Paid Messages`).
- **Списки и навигация:** папки чатов, архив, темы форумов, комментарии к постам каналов, «Избранное» с тегами, Stories и внутреннее открытие любых ссылок `t.me` / `tg://` / `t.me/nft/...`.

### Подарки, NFT-маркет и коллекционные активы
- **Подарки в профилях и чатах:** просмотр обычных и улучшенных коллекционных NFT-подарков с оригинальными градиентными фонами, моделью, узором, фоном и процентами редкости.
- **Маркет перепродаж и аукционы:** каталог подарков с живым балансом Telegram Stars (`⭐`), фильтры по **модели / узору / фону**, сортировка по цене и номеру, покупка NFT-лотов себе или в подарок прямо с маркета.
- **Управление своими NFT:** улучшение обычных подарков в NFT, обмен на звёзды, выставление на маркет (и снятие с продажи), передача другим пользователям или каналам, закрепление/скрытие в профиле, установка NFT как эмодзи-статуса и оформление цветов профиля.
- **Коллекционные `@username` и `+888` номера:** детальные карточки Fragment (дата покупки, цена в TON и USD, ссылка), управление активными/отключёнными/NFT юзернеймами и смена их порядка.
- **Кошелёк Stars:** актуальный баланс звёзд и история транзакций с фильтрацией (все, пополнения, списания).

### Приватность, звонки и расширения
- **Режимы приватности Yougram:** режим призрака (не отправлять статус «прочитано»/«печатает»), архив удалённых сообщений и истории редактирований, скрытие собственных контактов, теневой бан, локальные заметки, автоответчик и фильтры сообщений.
- **Аудио- и видеозвонки:** нативный VoIP-движок на базе C++/JNI (`:voip` / `tgcalls`) с проверкой ключа эмодзи.
- **Безопасность:** облачный пароль 2FA, активные сеансы и QR-авторизация, PIN / графический ключ / биометрия, защита экрана для секретных чатов, мультиаккаунт.
- **Нативные плагины и OTA:** система плагинов (`:plugin-host`), встроенный браузер + Instant View и проверка обновлений через GitHub Releases (`:ota`).

---

## Технологии

| Слой | Стек |
|---|---|
| **Язык** | Kotlin |
| **UI** | Jetpack Compose, Material 3 Expressive |
| **Telegram Core** | TDLib `1.8.65` (`dev.g000sha256:tdl-coroutines`) |
| **VoIP / Медиа** | C++ / NDK / JNI (`:voip`), Media3, CameraX |
| **Сеть / Контейнеры** | Coroutines, StateFlow, Navigation Compose |
| **Сборка** | Gradle 9 (Kotlin DSL + Version Catalog) |

---

## Архитектура

```text
Yougram
├── :app          # UI, навигация, чаты, профили, NFT-маркет, Stars, настройки, Stories
├── :voip         # Нативная библиотека звонков (C++ / JNI / WebRTC / tgcalls)
├── :navbar       # Нижняя навигационная панель с эффектами
├── :ota          # Проверка и установка обновлений из GitHub Releases
└── :plugin-host  # Поддержка нативных плагинов и команд
```

---

## Быстрая сборка

### 1. Требования
- Android SDK (compileSdk **37**, targetSdk **36**, minSdk **29**) и Android NDK / CMake для `:voip`
- JDK 21+ (для Gradle 9)
- Telegram API ключи (`TG_API_ID`, `TG_API_HASH` — получить на [my.telegram.org](https://my.telegram.org))

### 2. Конфигурация

```bash
git clone https://github.com/factorydeath/Yougram.git
cd Yougram
cp local.properties.example local.properties
```

Заполните в `local.properties`:
- `sdk.dir` и при необходимости `ndk.dir`
- `TG_API_ID` и `TG_API_HASH`
- параметры keystore для release-подписи (опционально)

### 3. Сборка APK

```bash
# Отладочная сборка
./gradlew :app:assembleDebug

# Релизная сборка с R8 и подписью
./gradlew :app:assembleRelease
```

Готовый APK появится в `app/build/outputs�ция

```bash
git clone https://github.com/factorydeath/Yougram.git
cd Yougram
cp local.properties.example local.properties
```

Заполните в `local.properties`:
- `sdk.dir` и при необходимости `ndk.dir`
- `TG_API_ID` и `TG_API_HASH`
- параметры keystore для release-подписи (опционально)

### 3. Сборка APK

```bash
# Отладочная сборка
./gradlew :app:assembleDebug

# Релизная сборка с R8 и подписью
./gradlew :app:assembleRelease
```

Готовый APK появится в `app/build/outputs/apk/release/app-release.apk`.

Релизная сборка **fail-closed**: без `keystore.properties` (или переменных
`KEYSTORE_FILE`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD`) она завершится
ошибкой, а не соберёт неподписанный APK. Формат файла и ротация ключа описаны в
[`docs/SIGNING.md`](docs/SIGNING.md).

---

## Покрытие TDLib API

Клиент использует **225 методов TDLib**; полный инвентарь и решения по
остальным **776 методам** ведутся в
[`docs/TDLIB_COVERAGE.md`](docs/TDLIB_COVERAGE.md) и
[`docs/TDLIB_DECISIONS.md`](docs/TDLIB_DECISIONS.md). Неподдерживаемые методы
доступны плагинам через raw-мост `tdlib.raw` (`sendCustomRequest`), поэтому
отсутствие готового экрана не блокирует сценарии плагинов.

---

## Лицензия

Проект распространяется под лицензией **MIT**. Подробности — в файле [LICENSE](LICENSE).
