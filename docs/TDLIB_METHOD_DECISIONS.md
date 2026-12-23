# Решения по неиспользуемым методам TDLib

Документ фиксирует решение по каждому методу TDLib 13.0.0, который MaterialGram не вызывает напрямую.
Список получен сравнением `TdlClient` (1001 метод) с вызовами `client.<method>(` в `app/src/main/java`.

Обозначения:

- **реализовано** — метод вызывается в коде MaterialGram.
- **неприменимо** — метод не нужен клиенту; причина указана в группе.
- Любой метод можно вызвать из плагина через raw-мост `tdlib.raw` (`sendCustomRequest`).

Всего методов: 1001; используется: 251; реализовано в этапах 8–14: 11; не используется: 751 (включая 11 реализованных в этапах 8–14).

## неприменимо: Telegram Passport (8)

Telegram Passport требует шифрования и защищённого хранилища документов; в MaterialGram не реализован.

| Метод | Решение |
|---|---|
| `deletePassportElement` | неприменимо: Telegram Passport |
| `getAllPassportElements` | неприменимо: Telegram Passport |
| `getPassportAuthorizationForm` | неприменимо: Telegram Passport |
| `getPassportAuthorizationFormAvailableElements` | неприменимо: Telegram Passport |
| `getPassportElement` | неприменимо: Telegram Passport |
| `sendPassportAuthorizationForm` | неприменимо: Telegram Passport |
| `setPassportElement` | неприменимо: Telegram Passport |
| `setPassportElementErrors` | неприменимо: Telegram Passport |

## неприменимо: бизнес-аккаунты (39)

Функции Telegram Business для аккаунтов с подключённым ботом; в MaterialGram не реализуются.

| Метод | Решение |
|---|---|
| `confirmBusinessConnectedBot` | неприменимо: бизнес-аккаунты |
| `createBusinessChatLink` | неприменимо: бизнес-аккаунты |
| `deleteBusinessChatLink` | неприменимо: бизнес-аккаунты |
| `deleteBusinessConnectedBot` | неприменимо: бизнес-аккаунты |
| `deleteBusinessMessages` | неприменимо: бизнес-аккаунты |
| `deleteBusinessStory` | неприменимо: бизнес-аккаунты |
| `editBusinessChatLink` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageCaption` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageChecklist` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageLiveLocation` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageMedia` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageReplyMarkup` | неприменимо: бизнес-аккаунты |
| `editBusinessMessageText` | неприменимо: бизнес-аккаунты |
| `editBusinessStory` | неприменимо: бизнес-аккаунты |
| `getBusinessAccountStarAmount` | неприменимо: бизнес-аккаунты |
| `getBusinessChatLinkInfo` | неприменимо: бизнес-аккаунты |
| `getBusinessChatLinks` | неприменимо: бизнес-аккаунты |
| `getBusinessConnectedBot` | неприменимо: бизнес-аккаунты |
| `getBusinessConnection` | неприменимо: бизнес-аккаунты |
| `getBusinessFeatures` | неприменимо: бизнес-аккаунты |
| `readBusinessMessage` | неприменимо: бизнес-аккаунты |
| `removeBusinessConnectedBotFromChat` | неприменимо: бизнес-аккаунты |
| `sendBusinessMessage` | неприменимо: бизнес-аккаунты |
| `sendBusinessMessageAlbum` | неприменимо: бизнес-аккаунты |
| `setBusinessAccountBio` | неприменимо: бизнес-аккаунты |
| `setBusinessAccountGiftSettings` | неприменимо: бизнес-аккаунты |
| `setBusinessAccountName` | неприменимо: бизнес-аккаунты |
| `setBusinessAccountProfilePhoto` | неприменимо: бизнес-аккаунты |
| `setBusinessAccountUsername` | неприменимо: бизнес-аккаунты |
| `setBusinessAwayMessageSettings` | неприменимо: бизнес-аккаунты |
| `setBusinessConnectedBot` | неприменимо: бизнес-аккаунты |
| `setBusinessGreetingMessageSettings` | неприменимо: бизнес-аккаунты |
| `setBusinessLocation` | неприменимо: бизнес-аккаунты |
| `setBusinessMessageIsPinned` | неприменимо: бизнес-аккаунты |
| `setBusinessOpeningHours` | неприменимо: бизнес-аккаунты |
| `setBusinessStartPage` | неприменимо: бизнес-аккаунты |
| `stopBusinessPoll` | неприменимо: бизнес-аккаунты |
| `toggleBusinessConnectedBotChatIsPaused` | неприменимо: бизнес-аккаунты |
| `transferBusinessAccountStars` | неприменимо: бизнес-аккаунты |

## неприменимо: бот-платформа (55)

Метод вызывает бот или серверная часть бота; MaterialGram — клиент, а не бот-платформа.

| Метод | Решение |
|---|---|
| `addBotMediaPreview` | неприменимо: бот-платформа |
| `answerCallbackQuery` | неприменимо: бот-платформа |
| `answerChatJoinRequestQuery` | неприменимо: бот-платформа |
| `answerCustomQuery` | неприменимо: бот-платформа |
| `answerGuestQuery` | неприменимо: бот-платформа |
| `answerInlineQuery` | неприменимо: бот-платформа |
| `answerPreCheckoutQuery` | неприменимо: бот-платформа |
| `answerShippingQuery` | неприменимо: бот-платформа |
| `answerWebAppQuery` | неприменимо: бот-платформа |
| `checkAuthenticationBotToken` | неприменимо: бот-платформа |
| `checkBotUsername` | неприменимо: бот-платформа |
| `createBot` | неприменимо: бот-платформа |
| `deleteBotMediaPreviews` | неприменимо: бот-платформа |
| `editBotMediaPreview` | неприменимо: бот-платформа |
| `getAttachmentMenuBot` | неприменимо: бот-платформа |
| `getBotInfoDescription` | неприменимо: бот-платформа |
| `getBotInfoShortDescription` | неприменимо: бот-платформа |
| `getBotMediaPreviewInfo` | неприменимо: бот-платформа |
| `getBotMediaPreviews` | неприменимо: бот-платформа |
| `getBotName` | неприменимо: бот-платформа |
| `getBotSimilarBotCount` | неприменимо: бот-платформа |
| `getBotSimilarBots` | неприменимо: бот-платформа |
| `getCallbackQueryMessage` | неприменимо: бот-платформа |
| `getGameHighScores` | неприменимо: бот-платформа |
| `getGrossingWebAppBots` | неприменимо: бот-платформа |
| `getInlineGameHighScores` | неприменимо: бот-платформа |
| `getManagedBotAccessSettings` | неприменимо: бот-платформа |
| `getManagedBotToken` | неприменимо: бот-платформа |
| `getOwnedBots` | неприменимо: бот-платформа |
| `getPreparedInlineMessage` | неприменимо: бот-платформа |
| `getPreparedKeyboardButton` | неприменимо: бот-платформа |
| `getRecentInlineBots` | неприменимо: бот-платформа |
| `getWebAppPlaceholder` | неприменимо: бот-платформа |
| `getWebAppUrl` | неприменимо: бот-платформа |
| `openBotSimilarBot` | неприменимо: бот-платформа |
| `removeMessageSenderBotVerification` | неприменимо: бот-платформа |
| `reorderBotActiveUsernames` | неприменимо: бот-платформа |
| `reorderBotMediaPreviews` | неприменимо: бот-платформа |
| `savePreparedInlineMessage` | неприменимо: бот-платформа |
| `savePreparedKeyboardButton` | неприменимо: бот-платформа |
| `searchWebApp` | неприменимо: бот-платформа |
| `setBotInfoDescription` | неприменимо: бот-платформа |
| `setBotInfoShortDescription` | неприменимо: бот-платформа |
| `setBotName` | неприменимо: бот-платформа |
| `setBotProfilePhoto` | неприменимо: бот-платформа |
| `setBotUpdatesStatus` | неприменимо: бот-платформа |
| `setGameScore` | неприменимо: бот-платформа |
| `setInlineGameScore` | неприменимо: бот-платформа |
| `setManagedBotAccessSettings` | неприменимо: бот-платформа |
| `setMessageSenderBotVerification` | неприменимо: бот-платформа |
| `shareChatWithBot` | неприменимо: бот-платформа |
| `shareUsersWithBot` | неприменимо: бот-платформа |
| `toggleBotCanManageEmojiStatus` | неприменимо: бот-платформа |
| `toggleBotIsAddedToAttachmentMenu` | неприменимо: бот-платформа |
| `toggleBotUsernameIsActive` | неприменимо: бот-платформа |

## неприменимо: групповые звонки (31)

Групповые звонки требуют WebRTC-движка (tgvoip поддерживает только 1:1); в MaterialGram не реализованы.

| Метод | Решение |
|---|---|
| `banGroupCallParticipants` | неприменимо: групповые звонки |
| `createGroupCall` | неприменимо: групповые звонки |
| `declineGroupCallInvitation` | неприменимо: групповые звонки |
| `decryptGroupCallData` | неприменимо: групповые звонки |
| `deleteGroupCallMessages` | неприменимо: групповые звонки |
| `deleteGroupCallMessagesBySender` | неприменимо: групповые звонки |
| `encryptGroupCallData` | неприменимо: групповые звонки |
| `endGroupCall` | неприменимо: групповые звонки |
| `endGroupCallRecording` | неприменимо: групповые звонки |
| `endGroupCallScreenSharing` | неприменимо: групповые звонки |
| `getGroupCall` | неприменимо: групповые звонки |
| `getGroupCallParticipants` | неприменимо: групповые звонки |
| `getGroupCallStreamSegment` | неприменимо: групповые звонки |
| `getGroupCallStreams` | неприменимо: групповые звонки |
| `inviteGroupCallParticipant` | неприменимо: групповые звонки |
| `joinGroupCall` | неприменимо: групповые звонки |
| `leaveGroupCall` | неприменимо: групповые звонки |
| `loadGroupCallParticipants` | неприменимо: групповые звонки |
| `revokeGroupCallInviteLink` | неприменимо: групповые звонки |
| `sendGroupCallMessage` | неприменимо: групповые звонки |
| `setGroupCallPaidMessageStarCount` | неприменимо: групповые звонки |
| `setGroupCallParticipantIsSpeaking` | неприменимо: групповые звонки |
| `setGroupCallParticipantVolumeLevel` | неприменимо: групповые звонки |
| `startGroupCallRecording` | неприменимо: групповые звонки |
| `startGroupCallScreenSharing` | неприменимо: групповые звонки |
| `toggleGroupCallAreMessagesAllowed` | неприменимо: групповые звонки |
| `toggleGroupCallIsMyVideoEnabled` | неприменимо: групповые звонки |
| `toggleGroupCallIsMyVideoPaused` | неприменимо: групповые звонки |
| `toggleGroupCallParticipantIsHandRaised` | неприменимо: групповые звонки |
| `toggleGroupCallParticipantIsMuted` | неприменимо: групповые звонки |
| `toggleGroupCallScreenSharingIsPaused` | неприменимо: групповые звонки |

## неприменимо: не поддерживается в MaterialGram (408)

Функция не входит в сценарии MaterialGram; при необходимости вызывается через raw-мост tdlib.raw.

| Метод | Решение |
|---|---|
| `acceptOauthRequest` | неприменимо: не поддерживается в MaterialGram |
| `acceptTermsOfService` | неприменимо: не поддерживается в MaterialGram |
| `activateStoryStealthMode` | неприменимо: не поддерживается в MaterialGram |
| `addChecklistTasks` | неприменимо: не поддерживается в MaterialGram |
| `addContact` | неприменимо: не поддерживается в MaterialGram |
| `addFavoriteSticker` | неприменимо: не поддерживается в MaterialGram |
| `addFileToDownloads` | неприменимо: не поддерживается в MaterialGram |
| `addGiftCollectionGifts` | неприменимо: не поддерживается в MaterialGram |
| `addLocalMessage` | неприменимо: не поддерживается в MaterialGram |
| `addNetworkStatistics` | неприменимо: не поддерживается в MaterialGram |
| `addOffer` | неприменимо: не поддерживается в MaterialGram |
| `addPendingLiveStoryReaction` | неприменимо: не поддерживается в MaterialGram |
| `addPollOption` | неприменимо: не поддерживается в MaterialGram |
| `addQuickReplyShortcutInlineQueryResultMessage` | неприменимо: не поддерживается в MaterialGram |
| `addQuickReplyShortcutMessage` | неприменимо: не поддерживается в MaterialGram |
| `addQuickReplyShortcutMessageAlbum` | неприменимо: не поддерживается в MaterialGram |
| `addStoryAlbumStories` | неприменимо: не поддерживается в MaterialGram |
| `addTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `addWebBrowserSettingsException` | неприменимо: не поддерживается в MaterialGram |
| `allowUnpaidMessagesFromUser` | неприменимо: не поддерживается в MaterialGram |
| `approveSuggestedPost` | неприменимо: не поддерживается в MaterialGram |
| `assignStoreTransaction` | неприменимо: не поддерживается в MaterialGram |
| `blockMessageSenderFromReplies` | неприменимо: не поддерживается в MaterialGram |
| `boostChat` | неприменимо: не поддерживается в MaterialGram |
| `buyGiftUpgrade` | неприменимо: не поддерживается в MaterialGram |
| `canBotSendMessages` | неприменимо: не поддерживается в MaterialGram |
| `canPostStory` | неприменимо: не поддерживается в MaterialGram |
| `canPurchaseFromStore` | неприменимо: не поддерживается в MaterialGram |
| `canSendGift` | неприменимо: не поддерживается в MaterialGram |
| `canSendMessageToUser` | неприменимо: не поддерживается в MaterialGram |
| `cancelPasswordReset` | неприменимо: не поддерживается в MaterialGram |
| `cancelPreliminaryUploadFile` | неприменимо: не поддерживается в MaterialGram |
| `cancelRecoveryEmailAddressVerification` | неприменимо: не поддерживается в MaterialGram |
| `changeImportedContacts` | неприменимо: не поддерживается в MaterialGram |
| `changeWebBrowserSettings` | неприменимо: не поддерживается в MaterialGram |
| `checkAuthenticationEmailCode` | неприменимо: не поддерживается в MaterialGram |
| `checkAuthenticationPasskey` | неприменимо: не поддерживается в MaterialGram |
| `checkAuthenticationPasswordRecoveryCode` | неприменимо: не поддерживается в MaterialGram |
| `checkAuthenticationPremiumPurchase` | неприменимо: не поддерживается в MaterialGram |
| `checkAuthenticationWebToken` | неприменимо: не поддерживается в MaterialGram |
| `checkCreatedPublicChatsLimit` | неприменимо: не поддерживается в MaterialGram |
| `checkEmailAddressVerificationCode` | неприменимо: не поддерживается в MaterialGram |
| `checkOauthRequestMatchCode` | неприменимо: не поддерживается в MaterialGram |
| `checkPasswordRecoveryCode` | неприменимо: не поддерживается в MaterialGram |
| `checkQuickReplyShortcutName` | неприменимо: не поддерживается в MaterialGram |
| `checkRecoveryEmailAddressCode` | неприменимо: не поддерживается в MaterialGram |
| `checkWebAppFileDownload` | неприменимо: не поддерживается в MaterialGram |
| `cleanFileName` | неприменимо: не поддерживается в MaterialGram |
| `clearAutosaveSettingsExceptions` | неприменимо: не поддерживается в MaterialGram |
| `clearSearchedForTags` | неприменимо: не поддерживается в MaterialGram |
| `clickAnimatedEmojiMessage` | неприменимо: не поддерживается в MaterialGram |
| `clickChatSponsoredMessage` | неприменимо: не поддерживается в MaterialGram |
| `clickVideoMessageAdvertisement` | неприменимо: не поддерживается в MaterialGram |
| `closeGiftAuction` | неприменимо: не поддерживается в MaterialGram |
| `closeSecretChat` | неприменимо: не поддерживается в MaterialGram |
| `commitPendingLiveStoryReactions` | неприменимо: не поддерживается в MaterialGram |
| `composeTextWithAi` | неприменимо: не поддерживается в MaterialGram |
| `confirmSession` | неприменимо: не поддерживается в MaterialGram |
| `connectAffiliateProgram` | неприменимо: не поддерживается в MaterialGram |
| `craftGift` | неприменимо: не поддерживается в MaterialGram |
| `createBasicGroupChat` | неприменимо: не поддерживается в MaterialGram |
| `createForumTopic` | неприменимо: не поддерживается в MaterialGram |
| `createGiftCollection` | неприменимо: не поддерживается в MaterialGram |
| `createInvoiceLink` | неприменимо: не поддерживается в MaterialGram |
| `createSecretChat` | неприменимо: не поддерживается в MaterialGram |
| `createStoryAlbum` | неприменимо: не поддерживается в MaterialGram |
| `createSupergroupChat` | неприменимо: не поддерживается в MaterialGram |
| `createTemporaryPassword` | неприменимо: не поддерживается в MaterialGram |
| `createTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `createVideoChat` | неприменимо: не поддерживается в MaterialGram |
| `declineOauthRequest` | неприменимо: не поддерживается в MaterialGram |
| `declineSuggestedPost` | неприменимо: не поддерживается в MaterialGram |
| `deleteAccount` | неприменимо: не поддерживается в MaterialGram |
| `deleteAllCallMessages` | неприменимо: не поддерживается в MaterialGram |
| `deleteAllRecentMessageReactionsFromSender` | неприменимо: не поддерживается в MaterialGram |
| `deleteChatBackground` | неприменимо: не поддерживается в MaterialGram |
| `deleteChatMessagesByDate` | неприменимо: не поддерживается в MaterialGram |
| `deleteChatMessagesBySender` | неприменимо: не поддерживается в MaterialGram |
| `deleteCommands` | неприменимо: не поддерживается в MaterialGram |
| `deleteDirectMessagesChatTopicHistory` | неприменимо: не поддерживается в MaterialGram |
| `deleteDirectMessagesChatTopicMessagesByDate` | неприменимо: не поддерживается в MaterialGram |
| `deleteFile` | неприменимо: не поддерживается в MaterialGram |
| `deleteForumTopic` | неприменимо: не поддерживается в MaterialGram |
| `deleteGiftCollection` | неприменимо: не поддерживается в MaterialGram |
| `deleteMessageReactionsFromSender` | неприменимо: не поддерживается в MaterialGram |
| `deletePollOption` | неприменимо: не поддерживается в MaterialGram |
| `deleteQuickReplyShortcut` | неприменимо: не поддерживается в MaterialGram |
| `deleteQuickReplyShortcutMessages` | неприменимо: не поддерживается в MaterialGram |
| `deleteSavedMessagesTopicHistory` | неприменимо: не поддерживается в MaterialGram |
| `deleteSavedMessagesTopicMessagesByDate` | неприменимо: не поддерживается в MaterialGram |
| `deleteStoryAlbum` | неприменимо: не поддерживается в MaterialGram |
| `deleteTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `destroy` | неприменимо: не поддерживается в MaterialGram |
| `disableAllSupergroupUsernames` | неприменимо: не поддерживается в MaterialGram |
| `disconnectAffiliateProgram` | неприменимо: не поддерживается в MaterialGram |
| `dropGiftOriginalDetails` | неприменимо: не поддерживается в MaterialGram |
| `editChatInviteLink` | неприменимо: не поддерживается в MaterialGram |
| `editForumTopic` | неприменимо: не поддерживается в MaterialGram |
| `editInlineMessageCaption` | неприменимо: не поддерживается в MaterialGram |
| `editInlineMessageLiveLocation` | неприменимо: не поддерживается в MaterialGram |
| `editInlineMessageMedia` | неприменимо: не поддерживается в MaterialGram |
| `editInlineMessageReplyMarkup` | неприменимо: не поддерживается в MaterialGram |
| `editInlineMessageText` | неприменимо: не поддерживается в MaterialGram |
| `editMessageCaption` | неприменимо: не поддерживается в MaterialGram |
| `editMessageChecklist` | неприменимо: не поддерживается в MaterialGram |
| `editMessageMedia` | неприменимо: не поддерживается в MaterialGram |
| `editMessageReplyMarkup` | неприменимо: не поддерживается в MaterialGram |
| `editProxy` | неприменимо: не поддерживается в MaterialGram |
| `editQuickReplyMessage` | неприменимо: не поддерживается в MaterialGram |
| `editStory` | неприменимо: не поддерживается в MaterialGram |
| `editStoryCover` | неприменимо: не поддерживается в MaterialGram |
| `editTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `enableProxy` | неприменимо: не поддерживается в MaterialGram |
| `finishFileGeneration` | неприменимо: не поддерживается в MaterialGram |
| `fixTextWithAi` | неприменимо: не поддерживается в MaterialGram |
| `getAllStickerEmojis` | неприменимо: не поддерживается в MaterialGram |
| `getArchiveChatListSettings` | неприменимо: не поддерживается в MaterialGram |
| `getAuthenticationPasskeyParameters` | неприменимо: не поддерживается в MaterialGram |
| `getAutoDownloadSettingsPresets` | неприменимо: не поддерживается в MaterialGram |
| `getAutosaveSettings` | неприменимо: не поддерживается в MaterialGram |
| `getBackgroundUrl` | неприменимо: не поддерживается в MaterialGram |
| `getChatAdministrators` | неприменимо: не поддерживается в MaterialGram |
| `getChatSponsoredMessages` | неприменимо: не поддерживается в MaterialGram |
| `getChats` | неприменимо: не поддерживается в MaterialGram |
| `getChatsToPostStories` | неприменимо: не поддерживается в MaterialGram |
| `getCloseFriends` | неприменимо: не поддерживается в MaterialGram |
| `getCommands` | неприменимо: не поддерживается в MaterialGram |
| `getConnectedAffiliateProgram` | неприменимо: не поддерживается в MaterialGram |
| `getConnectedAffiliatePrograms` | неприменимо: не поддерживается в MaterialGram |
| `getCurrentWeather` | неприменимо: не поддерживается в MaterialGram |
| `getDirectMessagesChatTopic` | неприменимо: не поддерживается в MaterialGram |
| `getDirectMessagesChatTopicHistory` | неприменимо: не поддерживается в MaterialGram |
| `getDirectMessagesChatTopicMessageByDate` | неприменимо: не поддерживается в MaterialGram |
| `getDirectMessagesChatTopicRevenue` | неприменимо: не поддерживается в MaterialGram |
| `getForumTopicDefaultIcons` | неприменимо: не поддерживается в MaterialGram |
| `getForumTopicLink` | неприменимо: не поддерживается в MaterialGram |
| `getFullRichMessage` | неприменимо: не поддерживается в MaterialGram |
| `getGiftAuctionAcquiredGifts` | неприменимо: не поддерживается в MaterialGram |
| `getGiftChatThemes` | неприменимо: не поддерживается в MaterialGram |
| `getGiftUpgradePreview` | неприменимо: не поддерживается в MaterialGram |
| `getGiftsForCrafting` | неприменимо: не поддерживается в MaterialGram |
| `getImportedContactCount` | неприменимо: не поддерживается в MaterialGram |
| `getInactiveSupergroupChats` | неприменимо: не поддерживается в MaterialGram |
| `getInstalledBackgrounds` | неприменимо: не поддерживается в MaterialGram |
| `getLinkPreview` | неприменимо: не поддерживается в MaterialGram |
| `getLinkWebBrowserType` | неприменимо: не поддерживается в MaterialGram |
| `getLiveStoryAvailableMessageSenders` | неприменимо: не поддерживается в MaterialGram |
| `getLiveStoryRtmpUrl` | неприменимо: не поддерживается в MaterialGram |
| `getLiveStoryStreamer` | неприменимо: не поддерживается в MaterialGram |
| `getLiveStoryTopDonors` | неприменимо: не поддерживается в MaterialGram |
| `getMarkdownText` | неприменимо: не поддерживается в MaterialGram |
| `getMenuButton` | неприменимо: не поддерживается в MaterialGram |
| `getMessageAddedReactions` | неприменимо: не поддерживается в MaterialGram |
| `getMessageAuthor` | неприменимо: не поддерживается в MaterialGram |
| `getMessageEmbeddingCode` | неприменимо: не поддерживается в MaterialGram |
| `getMessageFileType` | неприменимо: не поддерживается в MaterialGram |
| `getMessageImportConfirmationText` | неприменимо: не поддерживается в MaterialGram |
| `getMessageLocally` | неприменимо: не поддерживается в MaterialGram |
| `getMessages` | неприменимо: не поддерживается в MaterialGram |
| `getNewChatPrivacySettings` | неприменимо: не поддерживается в MaterialGram |
| `getPersonalChatHistory` | неприменимо: не поддерживается в MaterialGram |
| `getPollOptionProperties` | неприменимо: не поддерживается в MaterialGram |
| `getPollVoteStatistics` | неприменимо: не поддерживается в MaterialGram |
| `getPublicPostSearchLimits` | неприменимо: не поддерживается в MaterialGram |
| `getPushReceiverId` | неприменимо: не поддерживается в MaterialGram |
| `getReadDatePrivacySettings` | неприменимо: не поддерживается в MaterialGram |
| `getReceivedGift` | неприменимо: не поддерживается в MaterialGram |
| `getRecoveryEmailAddress` | неприменимо: не поддерживается в MaterialGram |
| `getRepliedMessage` | неприменимо: не поддерживается в MaterialGram |
| `getSavedMessagesTopicMessageByDate` | неприменимо: не поддерживается в MaterialGram |
| `getSearchSponsoredChats` | неприменимо: не поддерживается в MaterialGram |
| `getSecretChat` | неприменимо: не поддерживается в MaterialGram |
| `getStakeDiceState` | неприменимо: не поддерживается в MaterialGram |
| `getStatisticalGraph` | неприменимо: не поддерживается в MaterialGram |
| `getStoryAlbumStories` | неприменимо: не поддерживается в MaterialGram |
| `getStoryAvailableReactions` | неприменимо: не поддерживается в MaterialGram |
| `getStoryNotificationSettingsExceptions` | неприменимо: не поддерживается в MaterialGram |
| `getStoryPublicForwards` | неприменимо: не поддерживается в MaterialGram |
| `getStoryStatistics` | неприменимо: не поддерживается в MaterialGram |
| `getTemporaryPasswordState` | неприменимо: не поддерживается в MaterialGram |
| `getTextCompositionStyleExample` | неприменимо: не поддерживается в MaterialGram |
| `getTextEntities` | неприменимо: не поддерживается в MaterialGram |
| `getUpgradedGiftVariants` | неприменимо: не поддерживается в MaterialGram |
| `getUpgradedGiftWithdrawalUrl` | неприменимо: не поддерживается в MaterialGram |
| `getUpgradedGiftsPromotionalAnimation` | неприменимо: не поддерживается в MaterialGram |
| `getUserLink` | неприменимо: не поддерживается в MaterialGram |
| `getUserSupportInfo` | неприменимо: не поддерживается в MaterialGram |
| `getVideoChatAvailableParticipants` | неприменимо: не поддерживается в MaterialGram |
| `getVideoChatInviteLink` | неприменимо: не поддерживается в MaterialGram |
| `getVideoChatRtmpUrl` | неприменимо: не поддерживается в MaterialGram |
| `getVideoMessageAdvertisements` | неприменимо: не поддерживается в MaterialGram |
| `hideContactCloseBirthdays` | неприменимо: не поддерживается в MaterialGram |
| `hideSuggestedAction` | неприменимо: не поддерживается в MaterialGram |
| `importMessages` | неприменимо: не поддерживается в MaterialGram |
| `increaseGiftAuctionBid` | неприменимо: не поддерживается в MaterialGram |
| `inviteVideoChatParticipants` | неприменимо: не поддерживается в MaterialGram |
| `isLoginEmailAddressRequired` | неприменимо: не поддерживается в MaterialGram |
| `isProfileAudio` | неприменимо: не поддерживается в MaterialGram |
| `joinChatByInviteLink` | неприменимо: не поддерживается в MaterialGram |
| `joinLiveStory` | неприменимо: не поддерживается в MaterialGram |
| `joinVideoChat` | неприменимо: не поддерживается в MaterialGram |
| `listenToAudio` | неприменимо: не поддерживается в MaterialGram |
| `loadDirectMessagesChatTopics` | неприменимо: не поддерживается в MaterialGram |
| `loadQuickReplyShortcutMessages` | неприменимо: не поддерживается в MaterialGram |
| `loadQuickReplyShortcuts` | неприменимо: не поддерживается в MaterialGram |
| `markChecklistTasksAsDone` | неприменимо: не поддерживается в MaterialGram |
| `openGiftAuction` | неприменимо: не поддерживается в MaterialGram |
| `openMessageContent` | неприменимо: не поддерживается в MaterialGram |
| `openSponsoredChat` | неприменимо: не поддерживается в MaterialGram |
| `parseMarkdown` | неприменимо: не поддерживается в MaterialGram |
| `parseTextEntities` | неприменимо: не поддерживается в MaterialGram |
| `pingProxy` | неприменимо: не поддерживается в MaterialGram |
| `preliminaryUploadFile` | неприменимо: не поддерживается в MaterialGram |
| `processChatHasProtectedContentDisableRequest` | неприменимо: не поддерживается в MaterialGram |
| `processChatJoinRequests` | неприменимо: не поддерживается в MaterialGram |
| `processGiftPurchaseOffer` | неприменимо: не поддерживается в MaterialGram |
| `processPushNotification` | неприменимо: не поддерживается в MaterialGram |
| `rateSpeechRecognition` | неприменимо: не поддерживается в MaterialGram |
| `readAllChatMentions` | неприменимо: не поддерживается в MaterialGram |
| `readAllChatPollVotes` | неприменимо: не поддерживается в MaterialGram |
| `readAllChatReactions` | неприменимо: не поддерживается в MaterialGram |
| `readAllDirectMessagesChatTopicReactions` | неприменимо: не поддерживается в MaterialGram |
| `readAllForumTopicMentions` | неприменимо: не поддерживается в MaterialGram |
| `readAllForumTopicPollVotes` | неприменимо: не поддерживается в MaterialGram |
| `readAllForumTopicReactions` | неприменимо: не поддерживается в MaterialGram |
| `readChatList` | неприменимо: не поддерживается в MaterialGram |
| `readFilePart` | неприменимо: не поддерживается в MaterialGram |
| `readdQuickReplyShortcutMessages` | неприменимо: не поддерживается в MaterialGram |
| `recognizeSpeech` | неприменимо: не поддерживается в MaterialGram |
| `recoverAuthenticationPassword` | неприменимо: не поддерживается в MaterialGram |
| `recoverPassword` | неприменимо: не поддерживается в MaterialGram |
| `registerDevice` | неприменимо: не поддерживается в MaterialGram |
| `registerUser` | неприменимо: не поддерживается в MaterialGram |
| `removeAllFilesFromDownloads` | неприменимо: не поддерживается в MaterialGram |
| `removeAllWebBrowserSettingsExceptions` | неприменимо: не поддерживается в MaterialGram |
| `removeChatActionBar` | неприменимо: не поддерживается в MaterialGram |
| `removeContacts` | неприменимо: не поддерживается в MaterialGram |
| `removeFavoriteSticker` | неприменимо: не поддерживается в MaterialGram |
| `removeFileFromDownloads` | неприменимо: не поддерживается в MaterialGram |
| `removeGiftCollectionGifts` | неприменимо: не поддерживается в MaterialGram |
| `removeInstalledBackground` | неприменимо: не поддерживается в MaterialGram |
| `removeNotification` | неприменимо: не поддерживается в MaterialGram |
| `removePendingLiveStoryReactions` | неприменимо: не поддерживается в MaterialGram |
| `removePendingPaidMessageReactions` | неприменимо: не поддерживается в MaterialGram |
| `removeStoryAlbumStories` | неприменимо: не поддерживается в MaterialGram |
| `removeTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `removeWebBrowserSettingsException` | неприменимо: не поддерживается в MaterialGram |
| `reorderChatFolders` | неприменимо: не поддерживается в MaterialGram |
| `reorderGiftCollectionGifts` | неприменимо: не поддерживается в MaterialGram |
| `reorderGiftCollections` | неприменимо: не поддерживается в MaterialGram |
| `reorderQuickReplyShortcuts` | неприменимо: не поддерживается в MaterialGram |
| `reorderStoryAlbumStories` | неприменимо: не поддерживается в MaterialGram |
| `reorderStoryAlbums` | неприменимо: не поддерживается в MaterialGram |
| `reorderSupergroupActiveUsernames` | неприменимо: не поддерживается в MaterialGram |
| `replaceLiveStoryRtmpUrl` | неприменимо: не поддерживается в MaterialGram |
| `replaceVideoChatRtmpUrl` | неприменимо: не поддерживается в MaterialGram |
| `reportAuthenticationCodeMissing` | неприменимо: не поддерживается в MaterialGram |
| `reportChatPhoto` | неприменимо: не поддерживается в MaterialGram |
| `reportChatSponsoredMessage` | неприменимо: не поддерживается в MaterialGram |
| `reportMessageReactions` | неприменимо: не поддерживается в MaterialGram |
| `reportPhoneNumberCodeMissing` | неприменимо: не поддерживается в MaterialGram |
| `reportSponsoredChat` | неприменимо: не поддерживается в MaterialGram |
| `reportStory` | неприменимо: не поддерживается в MaterialGram |
| `reportSupergroupAntiSpamFalsePositive` | неприменимо: не поддерживается в MaterialGram |
| `reportSupergroupSpam` | неприменимо: не поддерживается в MaterialGram |
| `reportVideoMessageAdvertisement` | неприменимо: не поддерживается в MaterialGram |
| `requestAuthenticationPasswordRecovery` | неприменимо: не поддерживается в MaterialGram |
| `requestPasswordRecovery` | неприменимо: не поддерживается в MaterialGram |
| `resendEmailAddressVerificationCode` | неприменимо: не поддерживается в MaterialGram |
| `resendLoginEmailAddressCode` | неприменимо: не поддерживается в MaterialGram |
| `resendPhoneNumberCode` | неприменимо: не поддерживается в MaterialGram |
| `resendRecoveryEmailAddressCode` | неприменимо: не поддерживается в MaterialGram |
| `resetAllNotificationSettings` | неприменимо: не поддерживается в MaterialGram |
| `resetAuthenticationEmailAddress` | неприменимо: не поддерживается в MaterialGram |
| `resetInstalledBackgrounds` | неприменимо: не поддерживается в MaterialGram |
| `resetPassword` | неприменимо: не поддерживается в MaterialGram |
| `searchAffiliatePrograms` | неприменимо: не поддерживается в MaterialGram |
| `searchBackground` | неприменимо: не поддерживается в MaterialGram |
| `searchChatAffiliateProgram` | неприменимо: не поддерживается в MaterialGram |
| `searchChatRecentLocationMessages` | неприменимо: не поддерживается в MaterialGram |
| `searchFileDownloads` | неприменимо: не поддерживается в MaterialGram |
| `searchInstalledStickerSets` | неприменимо: не поддерживается в MaterialGram |
| `searchOutgoingDocumentMessages` | неприменимо: не поддерживается в MaterialGram |
| `searchPublicMessagesByTag` | неприменимо: не поддерживается в MaterialGram |
| `searchPublicPosts` | неприменимо: не поддерживается в MaterialGram |
| `searchPublicStoriesByLocation` | неприменимо: не поддерживается в MaterialGram |
| `searchPublicStoriesByTag` | неприменимо: не поддерживается в MaterialGram |
| `searchPublicStoriesByVenue` | неприменимо: не поддерживается в MaterialGram |
| `searchQuote` | неприменимо: не поддерживается в MaterialGram |
| `searchSecretMessages` | неприменимо: не поддерживается в MaterialGram |
| `searchStringsByPrefix` | неприменимо: не поддерживается в MaterialGram |
| `searchTextCompositionStyle` | неприменимо: не поддерживается в MaterialGram |
| `searchUserByToken` | неприменимо: не поддерживается в MaterialGram |
| `sendAuthenticationFirebaseSms` | неприменимо: не поддерживается в MaterialGram |
| `sendCallDebugInformation` | неприменимо: не поддерживается в MaterialGram |
| `sendCallLog` | неприменимо: не поддерживается в MaterialGram |
| `sendCallRating` | неприменимо: не поддерживается в MaterialGram |
| `sendChatAction` | неприменимо: не поддерживается в MaterialGram |
| `sendCustomRequest` | неприменимо: не поддерживается в MaterialGram |
| `sendEmailAddressVerificationCode` | неприменимо: не поддерживается в MaterialGram |
| `sendGiftPurchaseOffer` | неприменимо: не поддерживается в MaterialGram |
| `sendMessageViewMetrics` | неприменимо: не поддерживается в MaterialGram |
| `sendPhoneNumberFirebaseSms` | неприменимо: не поддерживается в MaterialGram |
| `sendQuickReplyShortcutMessages` | неприменимо: не поддерживается в MaterialGram |
| `sendRichMessageDraft` | неприменимо: не поддерживается в MaterialGram |
| `sendTextMessageDraft` | неприменимо: не поддерживается в MaterialGram |
| `setAlarm` | неприменимо: не поддерживается в MaterialGram |
| `setApplicationVerificationToken` | неприменимо: не поддерживается в MaterialGram |
| `setArchiveChatListSettings` | неприменимо: не поддерживается в MaterialGram |
| `setAuthenticationEmailAddress` | неприменимо: не поддерживается в MaterialGram |
| `setAuthenticationPremiumPurchaseTransaction` | неприменимо: не поддерживается в MaterialGram |
| `setAutoDownloadSettings` | неприменимо: не поддерживается в MaterialGram |
| `setAutosaveSettings` | неприменимо: не поддерживается в MaterialGram |
| `setChatAccentColor` | неприменимо: не поддерживается в MaterialGram |
| `setChatActiveStoriesList` | неприменимо: не поддерживается в MaterialGram |
| `setChatAffiliateProgram` | неприменимо: не поддерживается в MaterialGram |
| `setChatAvailableReactions` | неприменимо: не поддерживается в MaterialGram |
| `setChatBackground` | неприменимо: не поддерживается в MaterialGram |
| `setChatClientData` | неприменимо: не поддерживается в MaterialGram |
| `setChatDirectMessagesGroup` | неприменимо: не поддерживается в MaterialGram |
| `setChatEmojiStatus` | неприменимо: не поддерживается в MaterialGram |
| `setChatLocation` | неприменимо: не поддерживается в MaterialGram |
| `setChatMemberTag` | неприменимо: не поддерживается в MaterialGram |
| `setChatMessageSender` | неприменимо: не поддерживается в MaterialGram |
| `setChatPaidMessageStarCount` | неприменимо: не поддерживается в MaterialGram |
| `setChatPinnedStories` | неприменимо: не поддерживается в MaterialGram |
| `setChatTheme` | неприменимо: не поддерживается в MaterialGram |
| `setCloseFriends` | неприменимо: не поддерживается в MaterialGram |
| `setCommands` | неприменимо: не поддерживается в MaterialGram |
| `setCustomEmojiStickerSetThumbnail` | неприменимо: не поддерживается в MaterialGram |
| `setDefaultChannelAdministratorRights` | неприменимо: не поддерживается в MaterialGram |
| `setDefaultGroupAdministratorRights` | неприменимо: не поддерживается в MaterialGram |
| `setDirectMessagesChatTopicIsMarkedAsUnread` | неприменимо: не поддерживается в MaterialGram |
| `setFileGenerationProgress` | неприменимо: не поддерживается в MaterialGram |
| `setForumTopicNotificationSettings` | неприменимо: не поддерживается в MaterialGram |
| `setGiftCollectionName` | неприменимо: не поддерживается в MaterialGram |
| `setInactiveSessionTtl` | неприменимо: не поддерживается в MaterialGram |
| `setLiveStoryMessageSender` | неприменимо: не поддерживается в MaterialGram |
| `setMainProfileTab` | неприменимо: не поддерживается в MaterialGram |
| `setMenuButton` | неприменимо: не поддерживается в MaterialGram |
| `setMessageFactCheck` | неприменимо: не поддерживается в MaterialGram |
| `setMessageReactions` | неприменимо: не поддерживается в MaterialGram |
| `setNewChatPrivacySettings` | неприменимо: не поддерживается в MaterialGram |
| `setPaidMessageReactionType` | неприменимо: не поддерживается в MaterialGram |
| `setPinnedChats` | неприменимо: не поддерживается в MaterialGram |
| `setPinnedForumTopics` | неприменимо: не поддерживается в MaterialGram |
| `setPinnedSavedMessagesTopics` | неприменимо: не поддерживается в MaterialGram |
| `setProfileAudioPosition` | неприменимо: не поддерживается в MaterialGram |
| `setQuickReplyShortcutName` | неприменимо: не поддерживается в MaterialGram |
| `setReactionNotificationSettings` | неприменимо: не поддерживается в MaterialGram |
| `setReadDatePrivacySettings` | неприменимо: не поддерживается в MaterialGram |
| `setRecoveryEmailAddress` | неприменимо: не поддерживается в MaterialGram |
| `setSavedMessagesTagLabel` | неприменимо: не поддерживается в MaterialGram |
| `setStoryAlbumName` | неприменимо: не поддерживается в MaterialGram |
| `setStoryPrivacySettings` | неприменимо: не поддерживается в MaterialGram |
| `setSupergroupCustomEmojiStickerSet` | неприменимо: не поддерживается в MaterialGram |
| `setSupergroupMainProfileTab` | неприменимо: не поддерживается в MaterialGram |
| `setSupergroupStickerSet` | неприменимо: не поддерживается в MaterialGram |
| `setSupergroupUnrestrictBoostCount` | неприменимо: не поддерживается в MaterialGram |
| `setUserEmojiStatus` | неприменимо: не поддерживается в MaterialGram |
| `setUserNote` | неприменимо: не поддерживается в MaterialGram |
| `setUserPersonalProfilePhoto` | неприменимо: не поддерживается в MaterialGram |
| `setUserSupportInfo` | неприменимо: не поддерживается в MaterialGram |
| `setVideoChatDefaultParticipant` | неприменимо: не поддерживается в MaterialGram |
| `setVideoChatTitle` | неприменимо: не поддерживается в MaterialGram |
| `sharePhoneNumber` | неприменимо: не поддерживается в MaterialGram |
| `startLiveStory` | неприменимо: не поддерживается в MaterialGram |
| `startScheduledVideoChat` | неприменимо: не поддерживается в MaterialGram |
| `suggestUserBirthdate` | неприменимо: не поддерживается в MaterialGram |
| `suggestUserProfilePhoto` | неприменимо: не поддерживается в MaterialGram |
| `summarizeMessage` | неприменимо: не поддерживается в MaterialGram |
| `toggleAllDownloadsArePaused` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatDefaultDisableNotification` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatFolderTags` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatGiftNotifications` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatHasProtectedContent` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatIsTranslatable` | неприменимо: не поддерживается в MaterialGram |
| `toggleChatViewAsTopics` | неприменимо: не поддерживается в MaterialGram |
| `toggleDirectMessagesChatTopicCanSendUnpaidMessages` | неприменимо: не поддерживается в MaterialGram |
| `toggleDownloadIsPaused` | неприменимо: не поддерживается в MaterialGram |
| `toggleForumTopicIsClosed` | неприменимо: не поддерживается в MaterialGram |
| `toggleForumTopicIsPinned` | неприменимо: не поддерживается в MaterialGram |
| `toggleGeneralForumTopicIsHidden` | неприменимо: не поддерживается в MaterialGram |
| `toggleHasSponsoredMessagesEnabled` | неприменимо: не поддерживается в MaterialGram |
| `toggleSessionCanAcceptCalls` | неприменимо: не поддерживается в MaterialGram |
| `toggleSessionCanAcceptSecretChats` | неприменимо: не поддерживается в MaterialGram |
| `toggleStoryIsPostedToChatPage` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupCanHaveSponsoredMessages` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupHasAggressiveAntiSpamEnabled` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupHasAutomaticTranslation` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupHasHiddenMembers` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupIsAllHistoryAvailable` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupIsBroadcastGroup` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupIsForum` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupJoinByRequest` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupJoinToSendMessages` | неприменимо: не поддерживается в MaterialGram |
| `toggleSupergroupSignMessages` | неприменимо: не поддерживается в MaterialGram |
| `toggleVideoChatEnabledStartNotification` | неприменимо: не поддерживается в MaterialGram |
| `toggleVideoChatMuteNewParticipants` | неприменимо: не поддерживается в MaterialGram |
| `transferChatOwnership` | неприменимо: не поддерживается в MaterialGram |
| `translateMessageText` | неприменимо: не поддерживается в MaterialGram |
| `unpinAllDirectMessagesChatTopicMessages` | неприменимо: не поддерживается в MaterialGram |
| `unpinAllForumTopicMessages` | неприменимо: не поддерживается в MaterialGram |
| `upgradeBasicGroupChatToSupergroupChat` | неприменимо: не поддерживается в MaterialGram |
| `viewSponsoredChat` | неприменимо: не поддерживается в MaterialGram |
| `viewTrendingStickerSets` | неприменимо: не поддерживается в MaterialGram |
| `viewVideoMessageAdvertisement` | неприменимо: не поддерживается в MaterialGram |
| `writeGeneratedFilePart` | неприменимо: не поддерживается в MaterialGram |

## неприменимо: платёжный провайдер (36)

Метод платёжного провайдера, магазина приложений или управления Premium/Stars-подписками; клиент оплату не проводит.

| Метод | Решение |
|---|---|
| `applyPremiumGiftCode` | неприменимо: платёжный провайдер |
| `checkPremiumGiftCode` | неприменимо: платёжный провайдер |
| `clickPremiumSubscriptionButton` | неприменимо: платёжный провайдер |
| `editStarSubscription` | неприменимо: платёжный провайдер |
| `editUserStarSubscription` | неприменимо: платёжный провайдер |
| `getBankCardInfo` | неприменимо: платёжный провайдер |
| `getChatRevenueStatistics` | неприменимо: платёжный провайдер |
| `getChatRevenueTransactions` | неприменимо: платёжный провайдер |
| `getChatRevenueWithdrawalUrl` | неприменимо: платёжный провайдер |
| `getPaidMessageRevenue` | неприменимо: платёжный провайдер |
| `getPaymentReceipt` | неприменимо: платёжный провайдер |
| `getPremiumFeatures` | неприменимо: платёжный провайдер |
| `getPremiumGiftPaymentOptions` | неприменимо: платёжный провайдер |
| `getPremiumGiveawayPaymentOptions` | неприменимо: платёжный провайдер |
| `getPremiumInfoSticker` | неприменимо: платёжный провайдер |
| `getPremiumLimit` | неприменимо: платёжный провайдер |
| `getPremiumState` | неприменимо: платёжный провайдер |
| `getPremiumStickerExamples` | неприменимо: платёжный провайдер |
| `getPremiumStickers` | неприменимо: платёжный провайдер |
| `getSavedOrderInfo` | неприменимо: платёжный провайдер |
| `getStarAdAccountUrl` | неприменимо: платёжный провайдер |
| `getStarGiftPaymentOptions` | неприменимо: платёжный провайдер |
| `getStarGiveawayPaymentOptions` | неприменимо: платёжный провайдер |
| `getStarPaymentOptions` | неприменимо: платёжный провайдер |
| `getStarRevenueStatistics` | неприменимо: платёжный провайдер |
| `getStarSubscriptions` | неприменимо: платёжный провайдер |
| `getStarWithdrawalUrl` | неприменимо: платёжный провайдер |
| `getTonRevenueStatistics` | неприменимо: платёжный провайдер |
| `getTonTransactions` | неприменимо: платёжный провайдер |
| `getTonWithdrawalUrl` | неприменимо: платёжный провайдер |
| `giftPremiumWithStars` | неприменимо: платёжный провайдер |
| `launchPrepaidGiveaway` | неприменимо: платёжный провайдер |
| `refundStarPayment` | неприменимо: платёжный провайдер |
| `reuseStarSubscription` | неприменимо: платёжный провайдер |
| `validateOrderInfo` | неприменимо: платёжный провайдер |
| `viewPremiumFeature` | неприменимо: платёжный провайдер |

## неприменимо: служебное и тестовое (163)

Служебный/тестовый метод TDLib, работа с языковыми пакетами, стикер-сетами и файлами на низком уровне; пользовательских сценариев в MaterialGram нет.

| Метод | Решение |
|---|---|
| `addChatFolderByInviteLink` | неприменимо: служебное и тестовое |
| `addCustomServerLanguagePack` | неприменимо: служебное и тестовое |
| `addLogMessage` | неприменимо: служебное и тестовое |
| `addRecentSticker` | неприменимо: служебное и тестовое |
| `addRecentlyFoundChat` | неприменимо: служебное и тестовое |
| `addSavedAnimation` | неприменимо: служебное и тестовое |
| `addSavedNotificationSound` | неприменимо: служебное и тестовое |
| `addStickerToSet` | неприменимо: служебное и тестовое |
| `checkChatFolderInviteLink` | неприменимо: служебное и тестовое |
| `checkStickerSetName` | неприменимо: служебное и тестовое |
| `clearRecentEmojiStatuses` | неприменимо: служебное и тестовое |
| `clearRecentReactions` | неприменимо: служебное и тестовое |
| `clearRecentStickers` | неприменимо: служебное и тестовое |
| `clearRecentlyFoundChats` | неприменимо: служебное и тестовое |
| `createChatFolderInviteLink` | неприменимо: служебное и тестовое |
| `createChatSubscriptionInviteLink` | неприменимо: служебное и тестовое |
| `createNewStickerSet` | неприменимо: служебное и тестовое |
| `deleteAllRevokedChatInviteLinks` | неприменимо: служебное и тестовое |
| `deleteChatFolderInviteLink` | неприменимо: служебное и тестовое |
| `deleteLanguagePack` | неприменимо: служебное и тестовое |
| `deleteStickerSet` | неприменимо: служебное и тестовое |
| `editChatFolderInviteLink` | неприменимо: служебное и тестовое |
| `editChatSubscriptionInviteLink` | неприменимо: служебное и тестовое |
| `editCustomLanguagePackInfo` | неприменимо: служебное и тестовое |
| `getAnimatedEmoji` | неприменимо: служебное и тестовое |
| `getApplicationConfig` | неприменимо: служебное и тестовое |
| `getApplicationDownloadLink` | неприменимо: служебное и тестовое |
| `getAttachedStickerSets` | неприменимо: служебное и тестовое |
| `getAvailableChatBoostSlots` | неприменимо: служебное и тестовое |
| `getChatArchivedStories` | неприменимо: служебное и тестовое |
| `getChatAvailableMessageSenders` | неприменимо: служебное и тестовое |
| `getChatAvailablePaidMessageReactionSenders` | неприменимо: служебное и тестовое |
| `getChatBoostFeatures` | неприменимо: служебное и тестовое |
| `getChatBoostLevelFeatures` | неприменимо: служебное и тестовое |
| `getChatBoostLink` | неприменимо: служебное и тестовое |
| `getChatBoostLinkInfo` | неприменимо: служебное и тестовое |
| `getChatFolderChatCount` | неприменимо: служебное и тестовое |
| `getChatFolderChatsToLeave` | неприменимо: служебное и тестовое |
| `getChatFolderDefaultIconName` | неприменимо: служебное и тестовое |
| `getChatFolderInviteLinks` | неприменимо: служебное и тестовое |
| `getChatFolderNewChats` | неприменимо: служебное и тестовое |
| `getChatInviteLink` | неприменимо: служебное и тестовое |
| `getChatListsToAddChat` | неприменимо: служебное и тестовое |
| `getChatMessageByDate` | неприменимо: служебное и тестовое |
| `getChatMessageCalendar` | неприменимо: служебное и тестовое |
| `getChatMessageCount` | неприменимо: служебное и тестовое |
| `getChatMessagePosition` | неприменимо: служебное и тестовое |
| `getChatOwnerAfterLeaving` | неприменимо: служебное и тестовое |
| `getChatPinnedMessage` | неприменимо: служебное и тестовое |
| `getChatPostedToChatPageStories` | неприменимо: служебное и тестовое |
| `getChatSimilarChatCount` | неприменимо: служебное и тестовое |
| `getChatSparseMessagePositions` | неприменимо: служебное и тестовое |
| `getChatStoryAlbums` | неприменимо: служебное и тестовое |
| `getChatStoryInteractions` | неприменимо: служебное и тестовое |
| `getChatsForChatFolderInviteLink` | неприменимо: служебное и тестовое |
| `getCountries` | неприменимо: служебное и тестовое |
| `getCountry` | неприменимо: служебное и тестовое |
| `getCountryCode` | неприменимо: служебное и тестовое |
| `getCountryFlagEmoji` | неприменимо: служебное и тестовое |
| `getCurrentState` | неприменимо: служебное и тестовое |
| `getCustomEmojiReactionAnimations` | неприменимо: служебное и тестовое |
| `getDatabaseStatistics` | неприменимо: служебное и тестовое |
| `getDeepLinkInfo` | неприменимо: служебное и тестовое |
| `getDefaultBackgroundCustomEmojiStickers` | неприменимо: служебное и тестовое |
| `getDefaultChatEmojiStatuses` | неприменимо: служебное и тестовое |
| `getDefaultChatPhotoCustomEmojiStickers` | неприменимо: служебное и тестовое |
| `getDefaultEmojiStatuses` | неприменимо: служебное и тестовое |
| `getDefaultProfilePhotoCustomEmojiStickers` | неприменимо: служебное и тестовое |
| `getDisallowedChatEmojiStatuses` | неприменимо: служебное и тестовое |
| `getEmojiCategories` | неприменимо: служебное и тестовое |
| `getEmojiReaction` | неприменимо: служебное и тестовое |
| `getEmojiSuggestionsUrl` | неприменимо: служебное и тестовое |
| `getExternalLink` | неприменимо: служебное и тестовое |
| `getExternalLinkInfo` | неприменимо: служебное и тестовое |
| `getFile` | неприменимо: служебное и тестовое |
| `getFileDownloadedPrefixSize` | неприменимо: служебное и тестовое |
| `getFileExtension` | неприменимо: служебное и тестовое |
| `getFileMimeType` | неприменимо: служебное и тестовое |
| `getGreetingStickers` | неприменимо: служебное и тестовое |
| `getInternalLink` | неприменимо: служебное и тестовое |
| `getJsonString` | неприменимо: служебное и тестовое |
| `getJsonValue` | неприменимо: служебное и тестовое |
| `getKeywordEmojis` | неприменимо: служебное и тестовое |
| `getLanguagePackInfo` | неприменимо: служебное и тестовое |
| `getLanguagePackString` | неприменимо: служебное и тестовое |
| `getLanguagePackStrings` | неприменимо: служебное и тестовое |
| `getLocalizationTargetInfo` | неприменимо: служебное и тестовое |
| `getLogStream` | неприменимо: служебное и тестовое |
| `getLogTagVerbosityLevel` | неприменимо: служебное и тестовое |
| `getLogTags` | неприменимо: служебное и тестовое |
| `getLogVerbosityLevel` | неприменимо: служебное и тестовое |
| `getLoginUrl` | неприменимо: служебное и тестовое |
| `getLoginUrlInfo` | неприменимо: служебное и тестовое |
| `getMapThumbnailFile` | неприменимо: служебное и тестовое |
| `getOauthLinkInfo` | неприменимо: служебное и тестовое |
| `getOwnedStickerSets` | неприменимо: служебное и тестовое |
| `getPhoneNumberInfoSync` | неприменимо: служебное и тестовое |
| `getPreferredCountryLanguage` | неприменимо: служебное и тестовое |
| `getRecentEmojiStatuses` | неприменимо: служебное и тестовое |
| `getRecentlyOpenedChats` | неприменимо: служебное и тестовое |
| `getRecentlyVisitedTMeUrls` | неприменимо: служебное и тестовое |
| `getRecommendedChatFolders` | неприменимо: служебное и тестовое |
| `getRecommendedChats` | неприменимо: служебное и тестовое |
| `getRemoteFile` | неприменимо: служебное и тестовое |
| `getSavedNotificationSound` | неприменимо: служебное и тестовое |
| `getSavedNotificationSounds` | неприменимо: служебное и тестовое |
| `getSearchedForTags` | неприменимо: служебное и тестовое |
| `getStickerEmojis` | неприменимо: служебное и тестовое |
| `getStickerOutline` | неприменимо: служебное и тестовое |
| `getStickerOutlineSvgPath` | неприменимо: служебное и тестовое |
| `getStickerSetName` | неприменимо: служебное и тестовое |
| `getSuggestedFileName` | неприменимо: служебное и тестовое |
| `getSuggestedStickerSetName` | неприменимо: служебное и тестовое |
| `getSupportName` | неприменимо: служебное и тестовое |
| `getThemeParametersJsonString` | неприменимо: служебное и тестовое |
| `getThemedChatEmojiStatuses` | неприменимо: служебное и тестовое |
| `getThemedEmojiStatuses` | неприменимо: служебное и тестовое |
| `getTimeZones` | неприменимо: служебное и тестовое |
| `getTopChats` | неприменимо: служебное и тестовое |
| `getUpgradedGiftEmojiStatuses` | неприменимо: служебное и тестовое |
| `getUserChatBoosts` | неприменимо: служебное и тестовое |
| `openChatSimilarChat` | неприменимо: служебное и тестовое |
| `processChatFolderNewChats` | неприменимо: служебное и тестовое |
| `removeRecentSticker` | неприменимо: служебное и тестовое |
| `removeRecentlyFoundChat` | неприменимо: служебное и тестовое |
| `removeSavedAnimation` | неприменимо: служебное и тестовое |
| `removeSavedNotificationSound` | неприменимо: служебное и тестовое |
| `removeSearchedForTag` | неприменимо: служебное и тестовое |
| `removeStickerFromSet` | неприменимо: служебное и тестовое |
| `removeTopChat` | неприменимо: служебное и тестовое |
| `replaceStickerInSet` | неприменимо: служебное и тестовое |
| `saveApplicationLogEvent` | неприменимо: служебное и тестовое |
| `searchEmojis` | неприменимо: служебное и тестовое |
| `searchRecentlyFoundChats` | неприменимо: служебное и тестовое |
| `searchStickerSet` | неприменимо: служебное и тестовое |
| `searchStickerSets` | неприменимо: служебное и тестовое |
| `searchStickers` | неприменимо: служебное и тестовое |
| `setCustomLanguagePack` | неприменимо: служебное и тестовое |
| `setCustomLanguagePackString` | неприменимо: служебное и тестовое |
| `setLogStream` | неприменимо: служебное и тестовое |
| `setLogTagVerbosityLevel` | неприменимо: служебное и тестовое |
| `setLogVerbosityLevel` | неприменимо: служебное и тестовое |
| `setStickerEmojis` | неприменимо: служебное и тестовое |
| `setStickerKeywords` | неприменимо: служебное и тестовое |
| `setStickerMaskPosition` | неприменимо: служебное и тестовое |
| `setStickerPositionInSet` | неприменимо: служебное и тестовое |
| `setStickerSetThumbnail` | неприменимо: служебное и тестовое |
| `setStickerSetTitle` | неприменимо: служебное и тестовое |
| `synchronizeLanguagePack` | неприменимо: служебное и тестовое |
| `testCallBytes` | неприменимо: служебное и тестовое |
| `testCallEmpty` | неприменимо: служебное и тестовое |
| `testCallString` | неприменимо: служебное и тестовое |
| `testCallVectorInt` | неприменимо: служебное и тестовое |
| `testCallVectorIntObject` | неприменимо: служебное и тестовое |
| `testCallVectorString` | неприменимо: служебное и тестовое |
| `testCallVectorStringObject` | неприменимо: служебное и тестовое |
| `testGetDifference` | неприменимо: служебное и тестовое |
| `testNetwork` | неприменимо: служебное и тестовое |
| `testProxy` | неприменимо: служебное и тестовое |
| `testReturnError` | неприменимо: служебное и тестовое |
| `testSquareInt` | неприменимо: служебное и тестовое |
| `testUseUpdate` | неприменимо: служебное и тестовое |
| `uploadStickerFile` | неприменимо: служебное и тестовое |

## реализовано (11)

Метод реализован в MaterialGram (этапы 8–14).

| Метод | Решение |
|---|---|
| `addPendingPaidMessageReaction` | реализовано |
| `commitPendingPaidMessageReactions` | реализовано |
| `getCreatedPublicChats` | реализовано |
| `getGiveawayInfo` | реализовано |
| `getMessageEffect` | реализовано |
| `getMessageStatistics` | реализовано |
| `getSuitableDiscussionChats` | реализовано |
| `setAccentColor` | реализовано |
| `setChatDiscussionGroup` | реализовано |
| `setChatProfileAccentColor` | реализовано |
| `setProfileAccentColor` | реализовано |

