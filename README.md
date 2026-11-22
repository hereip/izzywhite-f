# WhiteStore — IzzyWhite

[![GitHub Release](https://img.shields.io/github/v/release/Rom4ik-12/WhiteStore?style=flat-square&color=007AFF)](https://github.com/Rom4ik-12/WhiteStore/releases/latest)
[![GitHub Downloads](https://img.shields.io/github/downloads/Rom4ik-12/WhiteStore/total?style=flat-square&color=34C759)](https://github.com/Rom4ik-12/WhiteStore/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)

**IzzyWhite** — форк WhiteStore, Android-клиента каталога RuStore. Цель форка — расширить возможности оригинального проекта и добавить поддержку альтернативных источников приложений, включая F-Droid, IzzyOnDroid и GitHub Releases.

Проект сохраняет основу WhiteStore и развивается отдельно от оригинала.

## Возможности

### Каталог и поиск
- Поиск приложений с задержкой ввода (debounce).
- Поисковые подсказки с иконками.
- Страница приложения с описанием, скриншотами, рейтингом, категорией и информацией о версии.

### Установка и обновления
- Загрузка APK, в том числе извлечение APK из ZIP-архивов.
- Передача APK системному установщику Android.
- Настройки автоматической проверки обновлений и сетевого режима.
- Игнорирование выбранных приложений при проверке обновлений.

### Интерфейс и настройки
- Интерфейс на Jetpack Compose и Material 3 Expressive.
- Светлая, тёмная и системная темы.
- Динамические цвета Material You и настройка акцентного цвета.
- Дополнительные параметры отображения списков и обновлений.

### Источники приложений
Планируемое и/или реализуемое направление развития форка — поддержка дополнительных репозиториев и источников:
- RuStore
- F-Droid
- IzzyOnDroid
- GitHub Releases

> Список источников и их доступность могут меняться по мере разработки форка.

## Технологии

- Kotlin
- Jetpack Compose
- Material 3 Expressive
- MVVM, ViewModel, StateFlow
- OkHttp
- Kotlinx Serialization
- Kotlin Coroutines
- Coil

## Сборка

### Требования
- JDK 17
- Android SDK (API 35)
- Android Build Tools 35.0.0 или новее

### Сборка APK

```bash
git clone https://github.com/hereip/izzywhite-f.git
cd izzywhite-f

# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease
```

Готовые APK будут в:

- `app/build/outputs/apk/debug/`
- `app/build/outputs/apk/release/`

## Лицензия и авторство

Форк распространяется на условиях лицензии [MIT](LICENSE). Сохраняйте уведомления об авторских правах и лицензию оригинального проекта.

IzzyWhite — неофициальный форк и не связан с VK, RuStore, F-Droid или IzzyOnDroid.

## Ссылки

### Автор оригинального WhiteStore
- Telegram-канал WhiteStore: [@whitestorefoss](https://t.me/whitestorefoss)
- Оригинальный репозиторий: [Rom4ik-12/WhiteStore](https://github.com/Rom4ik-12/WhiteStore)
- Issues оригинального проекта: [WhiteStore Issues](https://github.com/Rom4ik-12/WhiteStore/issues)

### Разработчик форка
- Telegram: [@hereip_chan](https://t.me/hereip_chan)
- Проекты / Telegram: [@hereprojects](https://t.me/hereprojects)
- GitHub: [hereip](https://github.com/hereip)

### Обратная связь
- Issues форка: [Сообщить о проблеме или предложить идею](https://github.com/hereip/izzywhite-f/issues)
