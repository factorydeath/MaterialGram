# Журнал переноса функций Telegram → MaterialGram
Обновлён: 2026-12-23 (этапы 8–14, чистый интерфейс Material You)

## Статус

| № | Этап | Статус | Дата |
|---|------|--------|------|
| 1 | Использование сети | сделано | — |
| 2 | Стикеры и реакции | сделано | — |
| 3 | Исключения уведомлений | сделано | — |
| — | Анимации открытия/закрытия | сделано | — |
| 4 | Saved Messages по темам | сделано (без скрытия ввода в темах-источниках) | 2026-11-07 |
| 5 | Хэштеги | сделано | 2026-11-07 |
| 6 | Instant View | сделано | 2026-11-07 |
| 7 | Геолокация | сделано | 2026-11-07 |
| 8 | Группа обсуждения, мои публичные каналы | сделано | 2026-12-23 |
| 9 | Статусы эмодзи и цвета профиля | сделано | 2026-12-23 |
| 10 | Эффекты сообщений, платные реакции | сделано | 2026-12-23 |
| 11 | Бусты, розыгрыши, статистика | сделано | 2026-12-23 |
| 12 | Групповые звонки | не поддержано (нужен WebRTC-движок) | 2026-12-23 |
| 13 | Редактор фото и видео | сделано (фото и обрезка видео) | 2026-12-23 |
| 14 | Паспорт, люди рядом | не поддержано / неприменимо | 2026-12-23 |

## Записи (выполнено)

### Этап 1 — Использование сети
- Новые: `feature/settings/general/NetworkUsageScreen.kt`
- Изменены: `feature/settings/SettingsHomeScreen.kt` (SettingsPage.NetworkUsage), `feature/settings/SettingsPages.kt`, `feature/settings/hub/SystemHubScreen.kt`
- Что делает: трафик по Wi-Fi, мобильной сети, роумингу, звонкам; переключатель «только с запуска»; сброс статистики.
- Риски: имена полей TDLib (getNetworkStatistics, NetworkStatisticsEntryFile/Call, resetNetworkStatistics) взяты из документации, не из tdl-coroutines 13.0.0.

### Этап 2 — Стикеры и реакции
- Новые: `feature/settings/general/StickersScreen.kt`
- Изменены: `SettingsHomeScreen.kt` (SettingsPage.Stickers), `SettingsPages.kt`, `hub/SystemHubScreen.kt` (раздел «Контент»)
- Что делает: вкладки «Мои / Архив / Популярные», перестановка, архивация, удаление, добавление; быстрая реакция (setDefaultReactionType).
- Риски: текущая реакция читается из option `default_reaction` и `defaultReactionTypeUpdates`; список быстрых реакций фильтруется через `getEmojiReaction` (неактивные реакции не предлагаются).

### Этап 3 — Исключения уведомлений
- Новые: `feature/settings/general/NotificationExceptionsScreen.kt`
- Изменены: `SettingsHomeScreen.kt` (SettingsPage.NotificationExceptions, parent = Notifications), `SettingsPages.kt`, `general/NotificationsScreen.kt` (параметр onNavigate с значением по умолчанию)
- Что делает: чаты с особыми настройками по типам (личные / группы / каналы), переход в чат, включение и выключение уведомлений.
- Допущение: вместо полного сброса исключения — переключатель звука (через ChatRepository.setMuted).

### Анимации
- Изменены: `feature/main/ui/MainScreen.kt` (направление по глубине страницы: открытие справа налево, закрытие слева направо, закрываемый экран уезжает поверх), `navigation/MaterialGramNavHost.kt` (истории), `core/ui/adaptive/TwoPane.kt` (правая панель на планшете).

### Этап 4 — Saved Messages по темам — 2026-11-07 (частично)
- Файлы (новые): `core/settings/SavedViewPrefs.kt`, `feature/chat/ui/SavedTopicsScreen.kt`
- Файлы (изменены): `feature/chat/data/ChatRepository.kt`, `feature/chat/ui/ChatViewModel.kt`, `feature/chat/ui/ForumTopicsScreen.kt` (ChatOrTopics), `feature/settings/general/ChatSettingsScreen.kt`
- Что делает: переключатель «Избранное по темам» (Настройки → Чаты → Прочие настройки, по умолчанию выключен). При включении «Избранное» открывается списком: «Все сообщения», «Мои заметки», «Скрытый автор» и чаты-источники пересылки; нажатие открывает чат только с сообщениями этой темы. Открытие справа налево, закрытие слева направо; системная «Назад» из темы возвращает к списку.
- Допущения: экран тем без нового маршрута навигации (состояние выбранной темы внутри SavedMessagesHost), т.к. id темы — Long, а маршрут чата хранит Int. Отправка из экрана темы идёт в общие заметки (в тему-источник писать нельзя).
- Риски / не проверено компилятором: loadSavedMessagesTopics, getSavedMessagesTopicHistory, client.savedMessagesTopicUpdates, SavedMessagesTopic (id, type, isPinned, order, lastMessage), SavedMessagesTopicTypeMyNotes / AuthorHidden / SavedFromChat(chatId), MessageTopicSavedMessages.savedMessagesTopicId, message.topicId для сообщений «Избранного». Если в tdl-coroutines 13.0.0 имена иные — пришлите ошибки `e:`.
- Осталось: теги сохранённых сообщений (getSavedMessagesTags, фильтр по тегу), скрытие поля ввода в темах-источниках, закрепление тем (toggleSavedMessagesTopicIsPinned).

### Этап 4, часть 2 — теги и закрепление тем — 2026-11-07
- Файлы (изменены): `feature/chat/data/ChatRepository.kt`, `feature/chat/ui/ChatViewModel.kt`, `feature/chat/ui/SavedTopicsScreen.kt`
- Что делает: над списком тем — чипы тегов (эмодзи-теги, подпись или число); нажатие открывает «Избранное», отфильтрованное по тегу. Долгое нажатие на тему закрепляет или открепляет её.
- Допущения: премиум-эмодзи теги пропускаются; при фильтре по тегу новые входящие в ленту не подмешиваются.
- Риски / не проверено компилятором: getSavedMessagesTags(savedMessagesTopicId), SavedMessagesTag (tag, label, count), searchSavedMessages(savedMessagesTopicId, tag, query, fromMessageId, offset, limit), toggleSavedMessagesTopicIsPinned(savedMessagesTopicId, isPinned). Сигнатура searchSavedMessages — самая сомнительная.
- Осталось: скрытие поля ввода в темах-источниках; переименование тегов (setSavedMessagesTagLabel).

### Этап 5 — Хэштеги — 2026-11-07
- Файлы (новые): `feature/chat/search/ui/HashtagSearchScreen.kt`
- Файлы (изменены): `core/ui/component/Links.kt` (токен #тега, LocalOpenHashtag, параметр onHashtag), `navigation/MaterialGramNavHost.kt` (маршрут hashtag/{tag}, LocalOpenHashtag), `feature/chat/ui/ChatScreen.kt` (подсказки над полем ввода), `feature/chat/data/ChatRepository.kt` (searchHashtags, removeRecentHashtag)
- Что делает: #теги в тексте сообщений подсвечены и кликабельны; нажатие открывает экран результатов поиска сообщений по тегу (на базе глобального поиска). При наборе «#…» в конце черновика над полем появляются подсказки (недавние при пустом префиксе); нажатие подставляет тег, долгое нажатие убирает его из недавних.
- Допущения: подсказки считаются по хвосту черновика (курсор считается стоящим в конце); числовые «#1» тегами не считаются; в планшетном режиме экран тега закрывается при открытии найденного сообщения.
- Риски / не проверено компилятором: client.searchHashtags(prefix, limit) и поле hashtags у результата, client.removeRecentHashtag(hashtag). Нажатие на тег в сообщении полагается на то, что LinkAnnotation.Clickable срабатывает внутри ClickableText (как у @упоминаний).
- Осталось: нажатие на #тег в подписях к медиа и в других местах, где текст не проходит через rememberLinkified; запись набранного тега в недавние делает сам TDLib при отправке.

### Этап 6 — Instant View — 2026-11-07
- Файлы (новые): `feature/browser/instantview/InstantViewModel.kt`, `InstantViewMapper.kt`, `InstantViewScreen.kt`
- Файлы (изменены): `feature/chat/data/ChatRepository.kt` (loadInstantView, cachedInstantView), `navigation/MaterialGramNavHost.kt` (маршрут iv/{url}, проверка Instant View в openLink)
- Что делает: при нажатии на веб-ссылку сначала проверяется Instant View (telegra.ph, graph.org — из сети; остальные сайты — если страница уже в кэше TDLib после превью в чате). Если есть — открывается нативная статья (заголовки, текст со стилями и ссылками, фото, списки, цитаты, таблицы, раскрывающиеся блоки, похожие статьи); иначе ссылка открывается как раньше. Кнопка «В браузере» открывает исходную страницу.
- Допущения: видео, анимации, аудио, встраивания и карты показываются заглушкой с переходом в браузер; якоря внутри статьи не поддерживаются; настройки отключения Instant View нет.
- Риски / не проверено компилятором: client.getWebPageInstantView(url, onlyLocal), WebPageInstantView.pageBlocks, все PageBlock* и RichText* DTO и их поля (title, text, credit, caption, items, pageBlocks, cells, articles и др.), Photo.sizes / PhotoSize.photo.id. Все обращения к DTO собраны в InstantViewMapper.kt. В этой версии TDLib pageBlocks переименован в blocks; у PageBlockBlockQuote вместо text — вложенные blocks.
- Осталось: якоря и сноски, видео и встраивания, галереи с листанием, отдельный переключатель в настройках.

### Этап 7 — Геолокация — 2026-11-07
- Файлы (новые): `feature/chat/location/LocationModels.kt`, `LocationDialog.kt`, `LocationMessage.kt`, `MapPreview.kt`, `LiveLocationSharer.kt`
- Файлы (изменены): `feature/chat/data/ChatRepository.kt` (MessageItem.location, ContentEvent.location, sendLocation с livePeriod, stopLiveLocation, updateLiveLocations), `feature/chat/ui/ChatViewModel.kt`, `feature/chat/ui/ChatScreen.kt`
- Что делает: кнопка «Геопозиция» в меню вложений открывает окно: карта с текущим положением, «Отправить моё местоположение» и трансляция на 15 минут / 1 час / 8 часов (запрос разрешения встроен). В чате геопозиции, места и трансляции показываются карточкой с картой (плитки OpenStreetMap), названием и адресом; нажатие открывает приложение карт (geo:), для трансляции — остаток времени и кнопка «Остановить трансляцию» у своих. Координаты своих трансляций обновляются каждые ~10 секунд (getActiveLiveLocationMessages + editMessageLiveLocation).
- Допущения: обновление трансляции работает, пока приложение открыто (фоновой службы нет); выбор произвольной точки на карте и поиск мест (Venue) не сделаны; карта рисуется без SDK из 2×2 плиток zoom 15 с подписью © OpenStreetMap.
- Риски / не проверено компилятором: в этой версии TDLib трансляция — отдельные типы (InputMessageLiveLocation, MessageLiveLocation, LiveLocation); editMessageLiveLocation(chatId, messageId, replyMarkup, location: LiveLocation?) — null останавливает. Метода getActiveLiveLocationMessages нет: свои активные трансляции отслеживает LiveLocationSharer.track при разборе сообщений (после перезапуска приложения подхватываются, когда сообщение снова попадёт в чат).
- Осталось: фоновая трансляция (служба с типом location), выбор точки на карте, места рядом, оповещение о приближении (proximityAlertRadius).

### Этап 8 — Группа обсуждения, мои публичные каналы — 2026-12-23
- Файлы (изменены): `feature/groupadmin/data/GroupAdminRepository.kt` (linkedDiscussionChatId, chatBrief, suitableDiscussionChats, setDiscussionGroup), `feature/groupadmin/ui/GroupAdminViewModel.kt`, `feature/groupadmin/ui/GroupAdminScreen.kt`, `feature/profile/ui/ProfileViewModel.kt` (publicChats, loadPublicChats), `feature/profile/ui/ProfileScreen.kt`, `feature/chat/data/ChatRepository.kt` (createdPublicChats), `feature/chat/data/ChatModels.kt` (ChatBrief).
- Что делает: в управлении каналом (вкладка «Режим») появилась карточка «Группа обсуждения»: текущая привязанная группа, выбор из подходящих чатов (getSuitableDiscussionChats) и отвязка. В своём профиле — пункт «Мои каналы» со списком созданных публичных каналов и групп (getCreatedPublicChats с PublicChatTypeHasUsername).
- Допущения: список подходящих чатов загружается только при открытии диалога; при ошибке показывается сообщение и прежняя привязка сохраняется.
- Риски / не проверено на устройстве: getSuitableDiscussionChats, setChatDiscussionGroup, getCreatedPublicChats, SupergroupFullInfo.linkedChatId — компилируются, но не проверены на живом TDLib.

### Этап 9 — Статусы эмодзи и цвета профиля — 2026-12-23
- Файлы (изменены): `feature/chat/data/ChatRepository.kt` (setProfileAccentColor, setAccentColor, setChatProfileAccentColor, коллекторы accentColorsUpdates/profileAccentColorsUpdates), `feature/chat/data/ChatModels.kt` (ProfileDetails: accentColorId, profileAccentColorId, backgroundCustomEmojiId, profileBackgroundCustomEmojiId), `feature/profile/ui/ProfileViewModel.kt`, `feature/profile/ui/ProfileScreen.kt`.
- Что делает: эмодзи-статус уже был в профиле; добавлен выбор акцентного цвета профиля (палитра из profileAccentColors, «Сбросить» → 0) для себя. Поля акцентных цветов читаются из Chat и доступны в ProfileDetails.
- Допущения: цвета показываются палитрой из тёмной темы (darkThemeColors.paletteColors); фон-эмодзи не выбирается (0).
- Риски / не проверено на устройстве: имена полей AccentColor/ProfileAccentColor и методы set*AccentColor взяты из tdl-coroutines 13.0.0 и компилируются; поведение на сервере не проверялось.

### Этап 10 — Эффекты сообщений, платные реакции — 2026-12-23
- Файлы (новые): `feature/chat/ui/PaidReactionDialog.kt`
- Файлы (изменены): `feature/chat/data/ChatRepository.kt` (loadMessageEffect, sendPaidReaction, коллектор availableMessageEffectsUpdates), `feature/chat/ui/ChatViewModel.kt` (loadMessageEffects, sendPaidReaction, effectId в send/sendAwait), `feature/chat/ui/ChatUiState.kt` (MessageEffectInfo), `feature/chat/ui/ChatComposer.kt`, `feature/chat/ui/ChatScreen.kt`, `feature/chat/ui/MessageMenu.kt`.
- Что делает: в меню отправки (долгое нажатие на кнопку) — «Эффект сообщения»: диалог с доступными эмодзи-эффектами (getMessageEffect), выбранный эффект показывается чипом над полем ввода и передаётся в sendText. В меню сообщения — «Платная реакция»: количество звёзд (1–10000) и анонимность, отправка через addPendingPaidMessageReaction + commitPendingPaidMessageReactions.
- Допущения: загружаются первые 40 id эффектов; в секретных чатах платная реакция скрыта; эффект сбрасывается после успешной отправки.
- Риски / не проверено на устройстве: MessageEffect.isPremium, PaidReactionTypeRegular/Anonymous, лимит звёзд 10000 — компилируются, но не проверены на живом TDLib.

### Этап 11 — Бусты, розыгрыши, статистика — 2026-12-23
- Файлы (новые): `feature/chat/ui/GiveawayInfoDialog.kt`, `feature/chat/ui/MessageStatsDialog.kt`
- Файлы (изменены): `feature/chat/data/ChatRepository.kt` (giveawayInfo, messageStatistics, разбор MessageGiveaway/MessageGiveawayWinners/MessageGiveawayCompleted), `feature/chat/data/ChatModels.kt` (MessageItem.isGiveaway), `feature/chat/ui/ChatUiState.kt` (GiveawayInfoUi, MessageStatsUi, GraphSeries), `feature/chat/ui/ChatViewModel.kt` (openGiveawayInfo, openMessageStatistics), `feature/chat/ui/MessageMenu.kt`, `feature/chat/ui/ChatScreen.kt`.
- Что делает: бусты уже были во вкладке «Данные» управления чатом; добавлены «Информация о розыгрыше» в меню сообщения-розыгрыша (статус участия или итоги завершённого: победители, активации, возврат, выигрыш, код подарка) и «Статистика» у поста канала (графики взаимодействий и реакций из JSON getMessageStatistics, столбчатая диаграмма).
- Допущения: асинхронные графики (StatisticalGraphAsync) и ошибки (StatisticalGraphError) пропускаются; значения форматируются как K/M.
- Риски / не проверено на устройстве: GiveawayInfoOngoing/Completed, GiveawayParticipantStatus*, MessageStatistics.messageInteractionGraph/messageReactionGraph — компилируются, не проверены на живом TDLib.

### Этап 12 — Групповые звонки — 2026-12-23
- Не реализовано: групповые звонки требуют WebRTC-движка и SFU-протокола; встроенный tgvoip поддерживает только 1:1. Методы TDLib отмечены в `docs/TDLIB_METHOD_DECISIONS.md` как «неприменимо: групповые звонки».

### Этап 13 — Редактор фото и видео — 2026-12-23
- Файлы (новые): `feature/chat/ui/VideoTrim.kt`
- Файлы (изменены): `feature/chat/ui/MediaComposer.kt`.
- Что делает: для фото — поворот, отражение по горизонтали и вертикали, кадрирование с фиксированными пропорциями (уже было поворот+кадрирование, добавлено отражение); для видео — обрезка диапазона (RangeSlider) без перекодирования через MediaExtractor + MediaMuxer по ключевому кадру, с сохранением ориентации; при ошибке отправляется исходный файл.
- Допущения: обрезка видео начинается с ближайшего ключевого кадра; аудио и видео копируются без перекодирования; при неудаче — исходник.
- Риски / не проверено на устройстве: trimVideo не запускался на реальных файлах (нет устройства/эмулятора).

### Этап 14 — Паспорт, люди рядом — 2026-12-23
- Паспорт Telegram не реализован: требует шифрования и защищённого хранилища документов (методы отмечены в `docs/TDLIB_METHOD_DECISIONS.md` как «неприменимо: Telegram Passport»).
- Люди рядом: в TDLib 13 нет API поиска по геолокации — неприменимо.

### Дополнительно — 2026-12-23 (правка подписей, темы форума, набор, теги, реакции, контакты)
- Файлы (изменены): `feature/chat/data/ChatRepository.kt`, `feature/chat/ui/ChatViewModel.kt`, `feature/chat/ui/ChatScreen.kt`, `feature/chat/ui/ForumTopicsScreen.kt`, `feature/chat/ui/SavedTopicsScreen.kt`, `feature/groupadmin/data/GroupAdminRepository.kt`, `feature/groupadmin/ui/GroupAdminViewModel.kt`, `feature/groupadmin/ui/GroupAdminScreen.kt`, `feature/profile/ui/ProfileViewModel.kt`, `feature/profile/ui/ProfileScreen.kt`, `feature/chat/data/ChatModels.kt`.
- Что делает:
  - правка подписей к медиа (editMessageCaption) для своих фото, видео, GIF, документов, аудио и голосовых; пустая подпись удаляет её;
  - управление темами форума: создание с выбором цвета значка (createForumTopic), переименование (editForumTopic), закрытие/открытие (toggleForumTopicIsClosed), закрепление (toggleForumTopicIsPinned), удаление (deleteForumTopic) по долгому нажатию на тему;
  - статус «печатает…» (sendChatAction) при вводе текста, не чаще раза в 4 секунды;
  - переименование тега «Избранного» по долгому нажатию на чип (setSavedMessagesTagLabel);
  - настройка реакций чата в управлении (вкладка «Режим»): все реакции или только выбранные эмодзи (setChatAvailableReactions);
  - «Добавить в контакты» в профиле пользователя (addContact, без обмена номером).
- Допущения: в режиме правки отключены отложенная отправка и эффекты; для медиа-альбомов и платных медиа правка подписи скрыта; «Все реакции» использует текущий maxReactionCount чата (1–11).
- Риски / не проверено на устройстве: новые методы компилируются, но не проверены на живом TDLib; sendChatAction вызывается без ограничения по настройкам приватности (TDLib сам учитывает права).

### Дополнительно — 2026-12-23 (список реакций, платные сообщения, форум, архив)
- Файлы (новые): `feature/chat/ui/ReactionPeopleDialog.kt`
- Файлы (изменены): `feature/chat/data/ChatModels.kt` (ReactionPerson, ReactionPeoplePage), `feature/chat/data/ChatRepository.kt` (addedReactions, archiveSettings, setArchiveSettings), `feature/chat/ui/ChatUiState.kt` (ReactionPeopleUi), `feature/chat/ui/ChatViewModel.kt`, `feature/chat/ui/ChatMessageRow.kt`, `feature/chat/ui/ChatScreen.kt`, `feature/groupadmin/data/GroupAdminRepository.kt` (paidMessagePrice, setPaidMessagePrice, forumState, setForum), `feature/groupadmin/ui/GroupAdminViewModel.kt`, `feature/groupadmin/ui/GroupAdminScreen.kt`, `feature/settings/general/ArchiveScreen.kt`.
- Что делает:
  - долгое нажатие на реакцию открывает полный список поставивших её (getMessageAddedReactions) с аватарами, именами и догрузкой страниц по nextOffset; поддерживаются обычные и кастомные реакции, а для платных показывается пояснение об анонимности;
  - в управлении чатом (вкладка «Режим») — карточка «Платные сообщения»: текущая цена и изменение через setChatPaidMessageStarCount (0–10000, 0 — выключить), если SupergroupFullInfo.canEnablePaidMessages;
  - там же — переключатель «Режим форума» для супергрупп (toggleSupergroupIsForum, с вкладками тем);
  - в настройках архива — три переключателя ArchiveChatListSettings (оставлять архивными чаты с уведомлениями, чаты из папок, архивировать неизвестные чаты).
- Допущения: список реакций грузится страницами по 50; для кастомных реакций используется ReactionTypeCustomEmoji, платные реакции не запрашиваются через getMessageAddedReactions; при смене режима форума hasForumTabs = isForum.
- Риски / не проверено на устройстве: новые методы компилируются, но не проверены на живом TDLib.

### Дополнительно — 2026-12-23 (единые диалоги и плавные анимации)
- Новые: `core/ui/component/AppDialog.kt` (`AppDialog`, `DialogActionButton`, `LocalAppDialogDismiss`, `Modifier.dialogFadeIn`), `core/ui/ScrollAppear.kt` (`LazyItemScope.animateItemSmooth`).
- Изменены: все вызовы `AlertDialog` (46 файлов) переведены на `AppDialog`; основные действия диалогов — на `DialogActionButton` (заполненная основная кнопка, текстовая второстепенная, красная для опасных действий); системное окно мини-приложения (`MiniAppScreen`) — на `AppDialog`; полноэкранные диалоги (`WallpaperDialog`, `QrScannerDialog`, `EditChatDialog`, `PollDialog`, `MediaPlayers`, `PhotoViewer`, `MediaComposer`, `SecurityScreen`, PIN-диалог) получили плавное появление; `PhotoViewer` и `StoriesScreen` — пружинный возврат при смахивании и плавный зум по двойному тапу; списки форума, тегов, участников/админов/ссылок/бустов, историй, подарков, поиска, комментариев, отложенных сообщений, пересылок, аккаунтов, акцентов, премиум-подарков, опросов и Instant View — `animateItemSmooth()`.
- Что делает: диалоги — крупная скруглённая карточка 28 dp на `surfaceContainerHigh` с тонкой обводкой, иконка в цветном круге, пружинное появление (масштаб 0.86→1, сдвиг 28 dp, затемнение фона), плавное закрытие по кнопке/фону/«Назад» с возвратом карточки, если родитель запретил закрытие (например, идёт загрузка); кнопки действий переносятся на новую строку при нехватке ширины; анимации уважают `rememberReduceMotion()` и слабые устройства.
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (68 тестов), `:app:lintDebug` (0 ошибок, 0 предупреждений), `:app:compileDebugAndroidTestKotlin` — успешно.
- Риски / не проверено на устройстве: анимации и внешний вид диалогов не проверены на реальном устройстве/эмуляторе (нет устройства).

### Дополнительно — 2026-12-23 (чистый интерфейс в духе Material You)
- Изменены (основное): `core/ui/component/{ExpressiveButtons,AppDialog,Avatar,FileAvatar,ExpressiveCheckbox,ExpressiveProgress,ChatBarKit}.kt`, `core/ui/ScrollAppear.kt`, `feature/chat/ui/{VideoNoteRecorder,ChatComposer,ChatChrome,ChatScreen,AttachPanel,GlassPickerPanel,VoiceAndRound,ReplyKeyboard,InlineKeyboard}.kt`, `feature/chat/comments/ui/CommentsScreen.kt`, `feature/chatlist/ui/ChatListScreen.kt`, `feature/main/ui/MainScreen.kt`, `feature/profile/ui/{ProfileScreen,EditChatDialog}.kt`, `feature/calls/ui/{CallOverlay,CallActionButton,CallsScreen}.kt`, `feature/auth/ui/{AuthBackground,AuthLogo,AuthGlassCard,AuthNotice,AuthInputStep,AuthScreen}.kt`, `feature/security/ui/{LockScreen,LockInputs}.kt`, `feature/stories/ui/StoriesScreen.kt`, `feature/settings/**` (включая `AccountManagerSheet`, `SettingsComponents`, `SettingsHomeScreen`, `SettingsDetailPane`, `SettingsSearch`, `ChatSettingsScreen`, `AppIconSection`, `ThemeSection`, `MusicEmpty`, плеер `MusicScreen`/`MusicUiKit`/`MusicPlayerFullContent`), `navigation/MaterialGramNavHost.kt`; удалены неиспользуемые импорты в ряде файлов.
- Удалён мёртвый декор: `core/ui/component/ShapeLoader.kt`, `core/ui/shapes/{AvatarShape,ShapeBag,RandomShapes}.kt`, `feature/calls/ui/ExpressiveCallComponents.kt`, `WavyCircleRing` из `ExpressiveProgress.kt`; убраны провайдеры `ShapeBag` в `MainScreen` и `SettingsDetailPane`.
- Что делает (сохранён характер Material 3 / Material You — тональные поверхности, крупные скругления, акцентные контейнеры, выразительная типографика, плавные переходы):
  - запись: кружок — спокойный тёмный экран камеры с тонким кольцом прогресса, таймером и тремя простыми кнопками; голосовое — точка, таймер, ровная волна, одна подсказка и тональные кнопки без пульсации, градиентов и «чипов»; кнопка отправки — обычный круг без морфинга;
  - общие компоненты: кнопки — статичные «таблетки» с минимальной высотой 48 dp (без сжатия и морфинга формы); диалоги — тональная карточка 28 dp на `surfaceContainerHigh` без рамки и цветного круга вокруг иконки; аватары и чекбоксы без пружинного масштаба; появление элементов списков — мягкий сдвиг с затуханием без отскока и scale; reply/inline-клавиатуры, акцентные образцы и переключатели — статичные скругления;
  - чаты и главный экран: баннер поддержки — тональная карточка `secondaryContainer`, время в списке — обычный текст, пустые состояния — тональные круги; убраны размытие заголовка и анимация скругления строк/чипов папок; кнопка обоев убрана из шапки (обои доступны в «Настройки → Оформление → Обои»); видеозвонок перенесён из шапки в меню «Ещё»; вложения — ровные тональные плитки, у панели эмодзи убрана декоративная «ручка»; у голосовых убрана пульсация волны, кнопка воспроизведения — круг; кольцо непросмотренных историй — сплошное `primary`;
  - профиль и звонки: убраны параллакс шапки, каскадное появление и «выпрыгивание» аватара, радужные круги коллекционных активов заменены тональными; действия профиля — ровные тональные плитки; экран звонка — сплошной `surfaceContainerLowest`, без градиентной ауры и пульсирующих колец/«дыхания», аватар — обычный круг, кнопки звонка статичные (круг/сегменты/капсула);
  - вход: сплошной `surface`-фон без вращающихся фигур и хэллоуинского фона, статичный логотип без пульсации и тяжёлой тени, карточка входа — тональный `Surface` 28 dp без стеклянных полос;
  - настройки, музыка и блокировка: значение ползунка — обычный текст, превью чата без эмодзи, карточки тем и чипы категорий без морфинга и раскрывающейся галочки; обложки треков — скруглённые квадраты без вращения и «печенья», плейлисты — единые скругления 20 dp, кнопки плеера — статичные круги без «проседания» и смены формы; в блокировке — круглые точки и клавиши, круглый значок и текст-подсказка без плашки.
- Что сохранено: тональные поверхности и контейнеры Material You, скруглённые карточки и диалоги, акцентный цвет, выразительная типографика, стеклянные верхняя/нижняя панели и навбар, плавные открытия/закрытия/переходы списков, пузыри чата, реакции, истории, подарки, премиум, обои и сезонные материалы (Halloween/CodeBanners).
- i18n: удалена неиспользуемая строка «Нажмите, чтобы записать кружок» из всех 14 файлов `assets/i18n/*.json` (в `en.json` 2335 ключей, остальные локали полны).
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (68 тестов), `:app:lintDebug` (0 ошибок, 0 предупреждений, 18 подсказок), `:app:compileDebugAndroidTestKotlin` — успешно; `scripts/check-repo-hygiene.sh` — OK; проверка JSON и полноты 14 локалей — OK.
- Риски / не проверено на устройстве: внешний вид и анимации не проверены на реальном устройстве/эмуляторе (нет устройства).

### Дополнительно — 2026-12-23 (стабилизация: движок расширений, запись, ошибки, стикеры, реакции, снег)
- Удалён встроенный движок нативных расширений и все его следы: отдельный модуль хоста, пакет интеграции, экран магазина и менеджера, пункты настроек и поиска, хуки в `ChatRepository`, `AppContainer` и `MainActivity`, правила JNI и ProGuard, встроенные примеры и связанные i18n-строки. В интерфейсе и документации больше нет упоминаний движка расширений.
- Запись кружка переделана в компактную нижнюю панель поверх затемнённого чата: круглое превью 40% ширины (112–164 dp), таймер, компактные кнопки, сворачиваемый блок зума и кнопка «Голосовое» для мгновенного перехода к голосовому с кнопками отправки/отмены. В композере появилась отдельная маленькая кнопка переключения «голосовое ↔ кружок», а тап по микрофону теперь запускает голосовое с кнопками, не открывая кружок.
- Ошибки:
  - `StickersScreen` больше не показывает сырые TDLib-ошибки тостами: загрузка списка и реакций — с `InlineErrorCard` и повтором, изменения — через общий диалог `UiErrorReporter` с подробностями и повтором; состояние откатывается при ошибке.
  - быстрая реакция по умолчанию выбирается только из активных эмодзи (`getEmojiReaction().isActive`), поэтому TDLib больше не отвечает `Can't set inactive reaction as default`; текущая реакция подтягивается из `default_reaction` и обновлений TDLib.
  - в наборах стикеров вместо стандартной иконки строки показывается обложка/превью первого стикера (`StickerSetInfo.thumbnail` / `covers`, запасной запрос `getStickerSet`); в чате обложка также подхватывается из `thumbnail`, если `covers` пуст.
  - платные реакции в каналах больше не вызывают `getMessageAddedReactions` (TDLib отклоняет его для `ReactionTypePaid`): долгое нажатие и тап открывают понятное пояснение об анонимности с количеством и суммой звёзд; ошибки списка реакций показываются человеческим текстом с кнопкой «Повторить»; `loadMore` не может перезаписать открытый другой список.
  - часть сырых ошибок из тостов переведена на общий диалог ошибок (подарки, опросы, темы форума, стикер-пак, чаты, настройки уведомлений и др.).
- Снег и падающие частицы: `HalloweenEvent` теперь выбирает стиль частиц по календарю — тыквы/паутинки в хэллоуинский период и снежинки в остальное время (включая декабрь), а переключатель «Снег и падающие эффекты» больше не зависит от хэллоуинского оформления. Снег рисуется в верхней панели и на фоне экрана входа.
- Исправлены состояния переключения кружок/голосовое (`roundMode` синхронизируется при открытии кружка, выборе голосового из вложений и в оверлее), гонки загрузки списка наборов при смене вкладок и диалога реакций.
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (67 тестов), `:app:lintDebug`, `:app:compileDebugAndroidTestKotlin` — успешно; `scripts/check-repo-hygiene.sh` — OK; 14 локалей JSON валидны и полны.
- Риски / не проверено на устройстве: визуальный вид компактной панели записи, жесты переключения и снег не проверены на реальном устройстве/эмуляторе (нет устройства).

### Дополнительно — 2026-12-23 (запись голосовых и кружков как в Telegram)
- Новые: `feature/chat/ui/RecordingState.kt` (чистая логика жеста записи и форматирование таймера), `feature/chat/ui/RecordUi.kt` (`RecordPanel`, `RecordCircleOverlay`, волны/замок/подсказка), `test/.../RecordingStateTest.kt` (6 тестов порогов и отмены).
- Изменены: `feature/chat/ui/ChatComposer.kt`, `feature/chat/ui/ChatScreen.kt`, `feature/chat/ui/VideoNoteRecorder.kt`, `feature/chat/ui/VoiceRecorder.kt`, `feature/chat/data/ChatRepository.kt`, `feature/chat/ui/ChatViewModel.kt`, все 14 файлов `assets/i18n/*.json`.
- Что делает:
  - кнопка справа ведёт себя как в Telegram: короткий тап переключает голосовое/кружок, удержание (150 мс) начинает запись, свайп вверх на 57 dp закрепляет, свайп влево «взводит» отмену (45% дистанции, не больше 140 dp) и отменяет на полной дистанции, отпускание отправляет; отдельная маленькая кнопка переключения режима убрана;
  - во время записи поле ввода заменяется панелью с красной точкой, таймером и подсказкой «Сдвиньте для отмены» / «Отмена» / «Отпустите, чтобы отменить»; круглая кнопка записи вынесена поверх нижней панели, показывает волны, замок с подсказкой «Вверх — закрепить», иконку отправки при закрепе и краснеет при отмене;
  - кружок пишется в полноэкранном слое как в Telegram: круглое превью по центру с кольцом прогресса, переворот камеры и вспышка слева внизу, индикатор выключенного микрофона, вертикальный зум справа; нижняя панель с таймером и кнопкой записи остаётся поверх;
  - запись кружка через CameraX с сегментами при перевороте камеры и склейкой Media3 Transformer; сессии получили отдельные токены, поэтому поздний `Finalize` от прошлой записи не попадает в новую; после выдачи разрешения или запуска из панели вложений запись стартует сразу закреплённой;
  - голосовое пишется в OGG/Opus, минимум 1 секунда, максимум 60 секунд с автоотправкой; голосовые и кружки теперь уходят ответом на выбранное сообщение (replyToId), а режим ответа очищается только после фактической отправки;
  - экран не гаснет во время записи, «Назад» отменяет запись; убраны старые конфликтующие состояния `roundOpen`/`roundHold`/`roundAuto`/`voiceHold`/`voiceTapMode` и отдельная панель `VoiceRecordingBar`.
- i18n: добавлены 5 строк («Сдвиньте для отмены», «Вверх — закрепить», «Закрепить запись», «Включить вспышку», «Выключить вспышку») во все 14 локалей (по 2229 ключей).
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (73 теста, из них 6 новых), `:app:lintDebug` (0 ошибок, 0 предупреждений, 10 подсказок), `:app:compileDebugAndroidTestKotlin` — успешно; `scripts/check-repo-hygiene.sh` — OK; JSON всех 14 локалей валиден и полон.
- Риски / не проверено на устройстве: жесты удержания/свайпов, запись камеры и микрофона, полноэкранное превью и внешний вид волн не проверены на реальном устройстве/эмуляторе (нет устройства).

### Дополнительно — 2026-12-23 (анимации записи, звёзды Telegram, «Мой профиль», фоновые Java-процессы)
- Новые: `core/ui/component/TelegramStar.kt` (`TelegramStar`, `TelegramStarText`, inline-карта звёзд), `core/ui/component/TelegramStarRanges.kt` (поиск диапазонов ⭐/★), `res/drawable/ic_telegram_star.xml`, `res/drawable/ic_telegram_star_reaction.xml` (оригинальные звёзды из Exteragram), `res/raw/voice_and_video.json` (Lottie-анимация переключения голосовое/кружок из Exteragram), `test/.../TelegramStarRangesTest.kt` (3 теста).
- Изменены (анимации записи): `feature/chat/ui/RecordUi.kt`, `feature/chat/ui/ChatComposer.kt`, `feature/chat/ui/VideoNoteRecorder.kt`.
- Изменены (звёзды): `core/ui/component/{FormattedTextContent,ErrorComponents}.kt`, `feature/chat/ui/{ChatMessageRow,MessageMenu,ReactionPeopleDialog,PaidReactionDialog,MessageMedia,ChatComposer,GiveawayInfoDialog,ChatChrome,ScheduledMessagesSheet,PublicForwardsSheet}.kt`, `feature/chat/search/ui/GlobalSearchScreen.kt`, `feature/chatlist/ui/ChatListScreen.kt`, `feature/groupadmin/ui/GroupAdminScreen.kt`, `feature/gift/ui/{GiftVisuals,SendGiftSheet,GiftDetailsSheet,GiftMarketplaceSheet,GiftUi}.kt`, `feature/settings/telegram/{PremiumScreens,TelegramHubScreen,TelegramSettingsEntry}.kt`, `feature/settings/component/SettingsComponents.kt`.
- Изменены («Мой профиль» и аккаунты): `feature/main/ui/MainScreen.kt`, `feature/profile/ui/ProfileScreen.kt`, `feature/settings/AccountManagerSheet.kt`, `navigation/MaterialGramNavHost.kt`, `feature/chat/data/ChatRepository.kt` (`loadProfile` обновляет `ownUserId`), все 14 файлов `assets/i18n/*.json` (добавлена строка «Мой профиль», по 2230 ключей).
- Изменены (фоновые Java-процессы): `gradle.properties` — `org.gradle.jvmargs=-Xmx3g`, `org.gradle.daemon.idletimeout=60000`, `kotlin.compiler.execution.strategy=in-process`; старые Gradle/Kotlin daemon'ы остановлены.
- Что делает:
  - переключение «голосовое ↔ кружок» анимируется Lottie `voice_and_video` (500 мс, прогресс 0.5→1.0 и 0.0→0.5) с окраской в `onPrimary`; поле ввода и панель записи сменяются слайдом с затуханием (150 мс), точка/таймер/подсказка въезжают, круглая кнопка и волны появляются за 300/400 мс, замок и контролы — за 300 мс, иконка внутри круга меняется scale/fade; превью кружка въезжает снизу с масштабом 0.1→1 и альфой;
  - все видимые звёзды Telegram (чат-лист, сообщения, реакции, платные медиа/сообщения, подарки, Premium/Stars, настройки, розыгрыши, поиск, закреплённые/отложенные/публикации) рисуются оригинальной иконкой Telegram через `TelegramStar`/`TelegramStarText`/inline-контент; обычный эмодзи ⭐ остался только в пикере эмодзи и как fallback кастомного эмодзи;
  - в верхней панели главных вкладок появилась кнопка «Мой профиль», открывающая собственный профиль; в своём профиле под шапкой — карточка «Аккаунты (N)» с активным аккаунтом, открывающая нижнюю панель со списком аккаунтов, переключением, добавлением и удалением;
  - Gradle daemon ограничен 3 ГБ и завершается через 60 секунд простоя, Kotlin компилируется в процессе Gradle (без отдельного Kotlin daemon); после сборок Java-процессы не остаются.
- Проверка: `:app:compileDebugKotlin`, `:app:testDebugUnitTest` (76 тестов, 0 ошибок), `:app:lintDebug` (0 ошибок, 0 предупреждений, 10 подсказок), `:app:compileDebugAndroidTestKotlin` — успешно; `scripts/check-repo-hygiene.sh` — OK; JSON всех 14 локалей валиден и полон; после сборки `ps` не показывает Java/Gradle/Kotlin процессов.
- Риски / не проверено на устройстве: Lottie-анимация и её окраска, inline-звёзды в тексте, кнопка «Мой профиль» и нижняя панель аккаунтов не проверены на реальном устройстве/эмуляторе (нет устройства); in-process Kotlin может замедлять сборку, зато снижает фоновое потребление памяти.
