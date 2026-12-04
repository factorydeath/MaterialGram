# Звонки: путь без self-managed ConnectionService

## Что используется сейчас

MaterialGram не регистрирует `PhoneAccount` и не использует `android.telecom.ConnectionService`.
Звонки идут через TDLib (`callUpdates`) и нативный движок tgcalls, а интерфейс звонка
держится на обычной foreground-службе `CallService` с уведомлением `CallStyle`.

Это осознанный выбор: self-managed `ConnectionService` требует `MANAGE_OWN_CALLS`,
регистрации `PhoneAccount` и интеграции с Telecom, а взамен даёт системный экран
звонка и аудио-маршрутизацию. Для мессенджера без телефонной сети достаточно
уведомления и собственного экрана.

## Типы foreground-службы

`CallService` объявлен с типами `phoneCall|microphone|camera|specialUse` и при старте
пробует их по очереди:

1. `camera|microphone|phoneCall` — видеозвонок с разрешением на камеру;
2. `microphone|phoneCall` — аудиозвонок с разрешением на микрофон;
3. `phoneCall` — если микрофон недоступен (например, приложение в фоне на Android 14+,
   где microphone-FGS запрещён без видимой Activity);
4. `specialUse` — последний резерв: уведомление и удержание процесса, если OEM
   не принимает `phoneCall` (нет `MANAGE_OWN_CALLS` в прошивке, политика производителя).

`phoneCall` требует объявленного `MANAGE_OWN_CALLS` (normal permission) или роли
dialer. Разрешение объявлено в манифесте, поэтому этот путь доступен без
self-managed ConnectionService.

## Ограничения fallback

- При типе `specialUse` система может не дать доступ к микрофону в фоне: звонок
  останется в интерфейсе, но звук может не подняться. Это лучше, чем потерять
  процесс и уведомление.
- Full-screen intent на Android 14+ может быть запрещён. `CallService` проверяет
  `NotificationManager.canUseFullScreenIntent()` и в этом случае показывает
  heads-up уведомление вместо полноэкранного.
- Если `startForegroundService` из фона запрещён системой, звонок продолжает жить
  в уже работающем процессе (например, при активном `ConnectionService`
  с постоянным уведомлением); при следующем открытии приложения экран звонка
  подхватит текущее состояние.

## Что не реализовано

- Нет `PhoneAccount`/`ConnectionService`, поэтому звонки не появляются в системном
  журнале вызовов и не используют системный экран ответа.
- Нет интеграции с `TelecomManager` для аудио-маршрутизации: маршрут переключается
  через `AudioManager` в `CallAudio`.

Если понадобится системный экран звонка, это отдельная задача: `ConnectionService`
с `CAPABILITY_SELF_MANAGED`, регистрация `PhoneAccount`, `addNewIncomingCall`/
`placeCall` и синхронизация состояния с `CallManager`.
