# Решения по покрытию TDLib

Документ фиксирует, как в MaterialGram выбираются и реализуются методы TDLib. Это не каталог
методов и не чек-лист «вызвать всё»: в приложение попадают только функции, которые нужны
пользователю, с реальным экраном, состояниями загрузки/ошибки и проверкой на устройстве.

## Принципы

1. **Сначала пользовательский сценарий.** Метод добавляется, когда есть экран или действие,
   где он решает конкретную задачу. «Метод существует в TDLib» — не причина его вызывать.
2. **Никаких заглушек.** Если метод реализован, у него есть слой данных, состояние UI,
   обработка ошибок TDLib и ручная проверка. Кнопки-обманки и `TODO` не допускаются.
3. **Один метод — один владелец.** Вызовы TDLib живут в репозиториях
   (`ChatRepository`, `GroupAdminRepository`, `StoriesRepository` и т.д.), UI не знает
   про generated-классы.
4. **Проверка после каждого блока.** `:app:compileDebugKotlin`, unit-тесты, линтер,
   ручное код-ревью; для UI — прогон на устройстве, когда оно доступно.
5. **Каталог методов в приложение не добавляется.** Приоритеты и обоснования ведутся здесь,
   а не отдельным экраном-обозревателем.

## Как считается покрытие

`docs/TDLIB_COVERAGE.md` — устаревший снимок инвентаря. Он полезен только как список имён:
часть «неиспользуемых» методов на самом деле вызывается (`getStickerSet`, `getFavoriteStickers`,
`getRecentStickers`, `getTrendingStickerSets`, `getMessageAvailableReactions`). Актуальное
покрытие считается по grep по `client.<method>(` в `app/src/main/java`, а не по этому файлу.

## Приоритеты

Порядок отражает пользу для повседневного мессенджера, а не алфавит или размер метода.

### P0 — уже реализовано

- Управление участниками: `getSupergroupMembers`, `searchChatMembers`, `getChatMember`,
  `addChatMember`, `addChatMembers`, `banChatMember`, `setChatMemberStatus`.
- Базовые сообщения, медиа, стикеры, реакции, опросы, истории, звонки, папки, поиск,
  настройки приватности, прокси, сессии.

### P1 — в работе

1. Inline-боты: `getInlineQueryResults`, `sendInlineQueryResultMessage`, `sendBotStartMessage` — реализовано.
2. Действия с сообщениями: `resendMessages`, `getPollVoters`, `getMessagePublicForwards` — реализовано.
3. Ссылки и профили: `getChatInviteLinkCounts` и `getChatInviteLinkMembers` — реализовано; рейтинг берётся из
   `UserFullInfo.rating`, похожие чаты — из `getChatSimilarChats`, ссылка на свой профиль — из
   `getUserLink` (кнопка «Ссылка» в собственном профиле). `getUserRating` в текущей версии
   TDLib отсутствует, `getUserSupportInfo` предназначен только для официального клиента
   поддержки, `getProxyLink` в tdl-coroutines 13.0.0 отсутствует.

4. Сообщения: правка подписей медиа через `editMessageCaption` и исходящий статус «печатает…»
   через `sendChatAction` (debounce 3 секунды, отмена при очистке/отправке) — реализовано.
5. Администрирование: переключатели супергруппы/канала в `GroupAdminScreen` — `toggleSupergroupJoinByRequest`,
   `toggleSupergroupJoinToSendMessages`, `toggleSupergroupIsAllHistoryAvailable`,
   `toggleSupergroupHasHiddenMembers`, `toggleSupergroupHasAggressiveAntiSpamEnabled`,
   `toggleSupergroupSignMessages`, `toggleSupergroupHasAutomaticTranslation`,
   `toggleSupergroupIsForum` — реализовано с правами, оптимистичным обновлением и откатом при ошибке.
   Набор реакций чата — `setChatAvailableReactions`; контакты — `removeContacts`;
   сброс уведомлений — `resetAllNotificationSettings`.

### P2 — крупные блоки

- Групповые звонки (`groupCall*`): создание, вступление, участники, запись.
- Темы и обои: `getForumTopics`, `setChatWallpaper`, `searchChatThemes`.
- Premium: `getPremiumFeatures`, `getPremiumStickerExamples`, подарки и бусты.
- Автосохранение медиа, ссылки папок, похожие чаты, альбомы историй.
- Платежи и языковые пакеты.

### P3 — по необходимости

Остальные методы добавляются только под новый сценарий. Методы для ботов
(`answerInlineQuery`, `answerWebAppQuery`, `setBotUpdatesStatus`) клиенту не нужны:
MaterialGram — клиент, а не бот-платформа.

## Реализованные решения

### Управление участниками

- **Тип чата определяет доступность.** `ManagedChatKind`: basic group, supergroup, channel,
  other. Для basic group администратор получает все применимые права, фильтры `BANNED` и
  `RESTRICTED` скрыты (их нет в `BasicGroupFullInfo.members`), мут скрыт. Для канала скрыт мут
  и фильтры ограничений; для супергруппы доступны все действия.
- **Список.** Basic group: `getBasicGroupFullInfo(...).members` с локальной фильтрацией,
  сортировкой и пагинацией. Supergroup/channel: `getSupergroupMembers` с
  `SupergroupMembersFilter`; при поиске — `searchChatMembers` (TDLib не поддерживает offset
  у поиска, поэтому страница одна).
- **Права.** `AdminRightsState` повторяет 17 полей `ChatAdministratorRights`, но перед
  отправкой маскируется под тип чата: TDLib отвергает channel-only права в супергруппе и
  наоборот. `canManageChat` выставляется, если есть любое другое право (TDLib считает его
  производным).
- **Бан.** В супергруппе — `banChatMember` с `bannedUntilDate` (0 — навсегда) и
  `revokeMessages`. В basic group — тот же вызов, но без выбора срока: участник удаляется.
  Разбан — `setChatMemberStatus(ChatMemberStatusLeft)`.
- **Мут.** Только супергруппа: `ChatMemberStatusRestricted(isMember = true, permissions =
  все false)`. Снятие — `ChatMemberStatusMember`.
- **Добавление.** Сначала контакты, затем поиск по контактам, чатам и публичным чатам.
  Кандидаты, которые уже в чате, отфильтровываются через `getChatMember`; если статус
  недоступен (скрытые участники), кандидат остаётся — окончательно решает сервер.
  Для нескольких пользователей в супергруппе/канале — `addChatMembers`, иначе
  `addChatMember`; ошибки `FailedToAddMember` показываются по каждому пользователю.
- **Ограничения UI.** Скрытый список (`canGetMembers = false`) показывает объяснение, а не
  пустой экран. Действия над владельцем и собой не показываются.

### Inline-боты

- Запрос распознаётся по `@username` в начале черновика. Username резолвится через
  `searchPublicChat`, проверяется `UserTypeBot`; результат кэшируется в ViewModel.
- `getInlineQueryResults` вызывается с задержкой 300 мс, поддерживает `nextOffset` для
  «Показать ещё». Результаты показываются каруселью над композером; превью — через
  `ChatRepository.fileState`, без отдельного загрузчика.
- Отправка — `sendInlineQueryResultMessage` с текущей темой/веткой и reply; после успеха
  черновик очищается. Ошибка оставляет черновик и показывает сообщение.
- Кнопка результатов: `InlineQueryResultsButtonTypeStartBot` → `sendBotStartMessage` в
  личном чате бота (с переходом, если экран умеет открывать чат),
  `InlineQueryResultsButtonTypeWebApp` → существующий mini-app экран.

### Действия с сообщениями

- **Повторная отправка.** `MessageSendingStateFailed` даёт `canRetry` и `error.message`;
  пузырь показывает красную иконку и пункт «Отправить ещё раз», который вызывает
  `resendMessages`. Если `canRetry = false`, кнопка не показывается — повтор всё равно
  будет отклонён сервером.
- **Участники опроса.** `getPollVoters` с `offset`/`limit`; вкладка варианта — фильтр,
  список листается страницами. Для викторины правильный вариант помечается отдельно.
- **Публикации сообщения.** `getMessagePublicForwards` доступен только при
  `MessageProperties.canGetStatistics` (проверяется через `getMessageProperties`).
  Пункт «Публикации» показывается только у постов канала; шторка листает `nextOffset`,
  различает посты и истории.

### Ссылки, рейтинг и похожие чаты

- **Ссылки администраторов.** `getChatInviteLinkCounts` доступен только владельцу чата;
  при ошибке секция просто не показывается, а не ломает вкладку «Ссылки». Имена и
  аватарки владельцев подтягиваются параллельно через `getUser`.
- **Участники ссылки.** Тап по ссылке открывает `getChatInviteLinkMembers`: список
  листается по `offsetMember` (передаётся последний элемент страницы), для каждого
  участника показываются дата вступления, признак ссылки из папки и имя одобрившего
  заявку. Метод работает и для отозванных ссылок; для чужих ссылок TDLib требует права
  владельца, поэтому ошибка показывается внутри шторки и не ломает вкладку.
- **Рейтинг.** Отдельного `getUserRating` в TDLib нет: уровень и очки берутся из
  `UserFullInfo.rating` (`UserRating`), строка показывается в профиле вместе со званием.
- **Похожие чаты.** `getChatSimilarChats` возвращает `Chats` (`totalCount`, `chatIds`);
  для каждого id — `getChat` и `getSupergroup` для username. Карусель показывается в
  профиле, только если список непустой.

### Редактирование подписей и набор текста

- **Подписи к медиа.** Пункт «Изменить» для исходящих фото, видео, GIF, файлов, аудио и голосовых
  отправляет `editMessageCaption` с премиум-эмодзи и форматированием; стикеры и кружки исключены,
  потому что у них нет редактируемой подписи. Повтор при временном `message_not_found` общий с
  `editMessageText`.
- **«Печатает…».** При вводе в композер уходит `sendChatAction(ChatActionTyping)` не чаще раза в
  3 секунды; при очистке поля или успешной отправке отправляется `ChatActionCancel`. Ошибки
  индикатора не показываются пользователю.

### Настройки супергрупп и каналов

- Вкладка «Настройки» в `GroupAdminScreen` показывает переключатели, доступные по типу чата и правам:
  заявки на вступление, вступление перед отправкой, открытая история, скрытые участники,
  агрессивный антиспам, подписи сообщений и автоперевод для каналов, режим форума (только владелец,
  с подтверждением). Состояние меняется оптимистично, при ошибке откатывается и показывается причина.

### Реакции чата, контакты и уведомления

- **Реакции чата.** В редактировании группы/канала доступен выбор режима реакций
  (`setChatAvailableReactions`): все, выбранные эмодзи или отключены. Список эмодзи берётся из
  `getMessageAvailableReactions` с базовым резервным набором; кастомные и платные реакции
  сохраняются при редактировании выбранного набора.
- **Удаление контактов.** Долгое нажатие на контакт открывает подтверждение и вызывает
  `removeContacts`; список обновляется из TDLib, ошибка показывается общим диалогом.
- **Сброс уведомлений.** Кнопка сброса в настройках уведомлений вызывает
  `resetAllNotificationSettings` (сбрасываются особые настройки чатов и области на сервере),
  затем обновляет локальные настройки и повторно читает `getScopeNotificationSettings`. При ошибке
  локальные значения не меняются.

### Непрочитанные упоминания, реакции и опросы

- `ChatItem`/`ChatItem`-счётчики `unreadMentionCount`, `unreadReactionCount`, `unreadPollVoteCount`
  синхронизируются из `getChat` и обновлений `chatUnreadMentionCountUpdates`,
  `chatUnreadReactionCountUpdates`, `chatUnreadPollVoteCountUpdates` (включая буферизацию до
  прихода `updateNewChat`).
- В списке чатов рядом с бейджем непрочитанных показываются компактные бейджи упоминаний,
  реакций и голосов в опросах.
- В меню чата при наличии соответствующих счётчиков доступны действия
  `readAllChatMentions`, `readAllChatReactions`, `readAllChatPollVotes`; локальный счётчик
  сбрасывается сразу после успешного ответа TDLib.

### Статистика и бусты

- **Данные чата.** `getChatStatistics` даёт числовые карточки (подписчики, просмотры,
  репосты, участники); графики на асинхронных токенах TDLib пока не переносились.
- **Бусты.** `getChatBoostStatus` даёт уровень, прогресс и ссылку; `getChatBoosts`
  листает список бустеров по `nextOffset`. Метод требует прав администратора, поэтому
  при ошибке секция просто скрывается. Для розыгрышей с неполученным призом
  показывается «Розыгрыш · приз не получен», для остальных — имя, источник и срок.

### Музыка

- Плеер собран на Media3 ExoPlayer и работает с двумя источниками: аудио из профиля и
  «Избранного» Telegram (`telegramMusic`) и файлы устройства. Магазин музыки из
  upstream не переносился: каталог был сторонним worker-сервисом, а не Telegram.
- Треки Telegram читаются из `getUserProfileAudios` и истории «Избранного»; при сбое
  загрузки уже полученный список сохраняется, пустой ответ не стирает библиотеку.
- Плейлисты, избранное и история хранятся локально; ключ трека Telegram не зависит от
  `fileId` (название + длительность + размер), потому что `fileId` может измениться
  после перезапуска.

### Подарки, NFT и кружки

- **Все полученные подарки.** `getReceivedGifts` отдаёт страницы по `nextOffset`; профиль
  листает их до конца (защита от повторов offset и лимит 50 страниц), поэтому NFT больше
  не пропадают после первых 100 подарков. Дубликаты по `receivedGiftId` отбрасываются.
- **Карточки.** В сетке профиля фон берётся из `GiftBackdropColors`, снизу добавлен скрим
  для читаемого номера, у улучшенных подарков — метка `NFT`, закреплённые помечаются
  булавкой. Фильтр «Только NFT» работает по уже загруженному списку, без повторного
  запроса в TDLib.
- **Лоты маркета.** `giftForResale.receivedGiftId` заполняется только для подарков,
  которыми владеет текущий пользователь; у чужих лотов он пустой. Поэтому ключ сетки и
  дедупликация страниц используют `receivedGiftId.ifBlank { "gift-<upgradedGift.id>" }` —
  иначе несколько лотов с ключом `""` роняли `LazyVerticalGrid`.
- **Кружки.** Видеосообщение рисуется кругом без пузыря-подложки: фон остаётся только
  внутри круга, время сообщения показывается поверх видео, длительность — в нижнем левом
  углу. Если у сообщения есть подпись, реплай, имя автора или реакции, обычный пузырь
  сохраняется — иначе текст и служебные элементы повисли бы на фоне чата.

### Звонки

- Экран звонка сворачивается в плавающую панель (аватар, имя, таймер, микрофон,
  завершение, разворачивание). `CallManager` живёт в `AppContainer`, поэтому звук не
  зависит от навигации: можно уйти в другой чат и продолжать переписку.
- Системная кнопка «Назад» на полноэкранном звонке сворачивает его, а не закрывает.
  Входящий звонок в свёрнутой панели можно принять или отклонить.
- В PiP приложение уходит только из полноэкранного видеозвонка: свёрнутая панель не
  превращается в PiP-окно с мини-баром.

### Этапы 8–14: обсуждение, цвета, эффекты, платные реакции, розыгрыши, статистика

- **Группа обсуждения.** `SupergroupFullInfo.linkedChatId` даёт текущую привязку,
  `getSuitableDiscussionChats` — доступные группы, `setChatDiscussionGroup(chatId, 0)`
  отвязывает. Список грузится только при открытии диалога; при ошибке сохраняется
  прежняя привязка и показывается сообщение.
- **Мои публичные каналы.** `getCreatedPublicChats(PublicChatTypeHasUsername)` возвращает
  `chatIds`; для каждого — `getChat` и краткая карточка `ChatBrief`.
- **Цвета профиля.** `accentColorsUpdates` / `profileAccentColorsUpdates` наполняют
  палитры; `setProfileAccentColor` меняет цвет своего профиля, `setAccentColor` — имени
  и фона во всех чатах, `setChatProfileAccentColor` — в конкретном чате. Фон-эмодзи
  передаётся нулём.
- **Эффекты сообщений.** `availableMessageEffectsUpdates` даёт id эффектов,
  `getMessageEffect(id)` — эмодзи и признак Premium; выбранный `effectId` уходит в
  `sendMessage` (InputMessageText/InputMessagePhoto и т.д. через `sendText`).
- **Платные реакции.** `addPendingPaidMessageReaction` + `commitPendingPaidMessageReactions`
  отправляют реакцию звёздами; тип — `PaidReactionTypeRegular` или
  `PaidReactionTypeAnonymous`. В секретных чатах пункт скрыт.
- **Розыгрыши.** `MessageGiveaway` / `MessageGiveawayWinners` / `MessageGiveawayCompleted`
  разбираются в текст и помечаются `MessageItem.isGiveaway`; `getGiveawayInfo` возвращает
  `GiveawayInfoOngoing` (статус участия) или `GiveawayInfoCompleted` (победители,
  активации, возврат, выигрыш, код подарка).
- **Статистика поста.** `getMessageStatistics(chatId, messageId, false)` даёт
  `StatisticalGraphData.jsonData`; JSON разбирается по схеме Telegram (`columns` со
  столбцом `x`, `names`), строится столбчатая диаграмма. Асинхронные графики
  (`StatisticalGraphAsync`) и ошибки пропускаются.
- **Редактор фото и видео.** Фото: поворот, отражение, кадрирование (Bitmap + Matrix).
  Видео: обрезка без перекодирования через MediaExtractor/MediaMuxer по ближайшему
  ключевому кадру; при ошибке отправляется исходный файл.
- **Групповые звонки и Telegram Passport** не реализованы: первым нужен WebRTC-движок
  (tgvoip — только 1:1), второму — шифрование и защищённое хранилище документов.
  Методы отмечены в `docs/TDLIB_METHOD_DECISIONS.md` как неприменимые.

### Дополнительно: правка подписей, темы форума, набор, теги, реакции, контакты

- **Правка подписей.** `editMessageCaption(chatId, messageId, replyMarkup = null, caption, showCaptionAboveMedia = false)`
  с тем же повтором на временную `message_not_found`, что и `editMessageText`. Пустая подпись
  допустима и удаляет её; для альбомов и платных медиа пункт скрыт.
- **Темы форума.** `createForumTopic(chatId, name, isNameImplicit = false, ForumTopicIcon(color, 0))`
  (цвета 0x6FB9F0, 0xFFD67E, 0xCB86DB, 0x8EEE98, 0xFF93B2, 0xFB6F5F), `editForumTopic`,
  `deleteForumTopic`, `toggleForumTopicIsClosed`, `toggleForumTopicIsPinned`. Для General
  доступно только переименование. Право на создание — `Chat.permissions.canCreateTopics`.
- **Статус набора.** `sendChatAction(chatId, topicId = topicParam(chatId), businessConnectionId = "",
  ChatActionTyping())`; троттлинг 4 секунды, ошибки игнорируются.
- **Теги «Избранного».** `setSavedMessagesTagLabel(ReactionTypeEmoji(emoji), label)` по долгому
  нажатию на чип тега; пустая подпись сбрасывает название.
- **Реакции чата.** `Chat.availableReactions` читается как `ChatAvailableReactionsAll` или
  `ChatAvailableReactionsSome`; `setChatAvailableReactions` принимает те же типы. В TDLib 13
  нет отдельного «выключить реакции», поэтому вариант «только выбранные» требует хотя бы одного
  эмодзи.
- **Контакты.** `addContact(userId, ImportedContact("", firstName, lastName, FormattedText("", [])),
  sharePhoneNumber = false)`; имя и фамилия берутся из `getUser`, номер не передаётся.
  Признак «уже в контактах» — `User.isContact`.

### Дополнительно: список реакций, платные сообщения, форум, архив

- **Список поставивших реакцию.** `getMessageAddedReactions(chatId, messageId, reactionType, offset, limit)`
  с `ReactionTypeEmoji` / `ReactionTypeCustomEmoji` / `ReactionTypePaid`; страницы по 50,
  догрузка по `nextOffset`. Имена и аватары берутся через `sender(key)`.
- **Платные сообщения.** Цена читается из `Supergroup.paidMessageStarCount`, право менять —
  `SupergroupFullInfo.canEnablePaidMessages`; запись — `setChatPaidMessageStarCount(chatId, stars)`,
  0 выключает. Максимум по умолчанию — 10000 (`paid_message_star_count_max`).
- **Форум.** `Supergroup.isForum`; переключение — `toggleSupergroupIsForum(supergroupId, isForum,
  hasForumTabs)` (в tdl-coroutines 13.0.0 три аргумента), `hasForumTabs = isForum`.
- **Настройки архива.** `getArchiveChatListSettings` / `setArchiveChatListSettings` с тремя
  флагами: `keepUnmutedChatsArchived`, `keepChatsFromFoldersArchived`,
  `archiveAndMuteNewChatsFromUnknownUsers`. DTO не имеет `copy`, поэтому создаётся заново.

## Порядок добавления метода

1. Найти сигнатуру в `td_api.tl` и проверить DTO в `tdl-coroutines-api`.
2. Определить сценарий и точку входа в UI; продумать `loading`, `error`, `empty`, `success`.
3. Добавить вызов в репозиторий, типы — без DTO в UI.
4. Добавить состояние и debounce/отмену гонок в ViewModel.
5. Собрать, прогнать тесты и линтер, проверить вручную; обновить этот документ.
