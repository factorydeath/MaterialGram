# tgwsproxy-native

Локальный MTProto-прокси, встроенный в MaterialGram («Обход блокировок»).

Исходный код взят из https://github.com/amurcanov/tg-ws-proxy-android (лицензия GPL-3.0, см. LICENSE),
который является форком https://github.com/Flowseal/tg-ws-proxy (лицензия MIT).

Изменения относительно оригинала: профиль сборки `panic = "unwind"` (паника в задаче не должна
ронять процесс приложения), выравнивание сегментов 16 КБ, скрипт `build.sh` для Linux.

Сборка: `./build.sh` кладёт `libtgwsproxy.so` в `app/src/main/jniLibs/{arm64-v8a,armeabi-v7a}`.
