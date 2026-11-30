# IzzyWhite (`izzywhite-f`)

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)

**IzzyWhite** — форк [WhiteStore](https://github.com/Rom4ik-12/WhiteStore) от **hereip** с поддержкой нескольких независимых источников приложений: **RuStore**, **IzzyOnDroid**, **F-Droid** и **GitHub Releases**.

Форк использует отдельный идентификатор пакета `com.izzywhite` и может устанавливаться на устройство рядом с оригинальным WhiteStore.

## Возможности

### Источники
- **RuStore** — витрина, поиск, подсказки, рейтинги, приложения разработчиков и загрузка APK с изолированными SSL-сертификатами только для доменов `rustore.ru`.
- **IzzyOnDroid** — индекс репозитория `apt.izzysoft.de` с локальным кэшированием, поиском, скриншотами и прямой загрузкой APK.
- **F-Droid** — поиск через `search.f-droid.org`, проверка версий через `f-droid.org/api/v1` и прямая загрузка APK.
- **GitHub Releases** — добавление нужных репозиториев вручную пользователем (`owner/repo` или ссылка на GitHub), просмотр релизов и скачивание `.apk` напрямую из релизов.
- **Экран «Источники» в настройках** — включение и отключение каждого источника, ручное обновление индекса IzzyOnDroid и управление списком GitHub-репозиториев.
- **Выбор источника при установке** — если приложение найдено сразу в нескольких включённых источниках, на экране приложения доступны переключение источника и выбор источника при нажатии «Скачать» / «Обновить».

### Установка и обновления
- Загрузка APK с поддержкой паузы/докачки (`Range`), отображением скорости и ограничением скорости скачивания.
- Извлечение APK из ZIP-архивов и сохранение APK в папку «Загрузки».
- Проверка обновлений установленных приложений по активным источникам (`RuStore`, `IzzyOnDroid`, `F-Droid`) и пакетное обновление.
- Игнорирование выбранных приложений и фоновая проверка обновлений.

### Интерфейс и персонализация
- Jetpack Compose и Material 3 Expressive.
- Светлая, тёмная, AMOLED и системная темы, динамические цвета Monet (android 12+)
- Настройка разделов главного экрана, стиля каталога (список / сетка), формы и цвета бейджа обновлений, а также иконки приложения на рабочем столе.
- Небольшая пасхалка в настройках (5 нажатий по заголовку «Создатели»).

## Технологии

- Kotlin
- Jetpack Compose & Material 3 Expressive
- MVVM, ViewModel, StateFlow
- OkHttp
- Kotlinx Serialization
- Kotlin Coroutines
- Coil 3

## Сборка

### Требования (для сборки и изменений)
- JDK 17
- Android SDK (API 35)
- Android Build Tools 35.0.0 или новее

### Требования (для использования)
- Android 8.0+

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

Форк распространяется на условиях лицензии [MIT](LICENSE). Уведомления об авторских правах и лицензия оригинального проекта сохранены.

IzzyWhite — неофициальный клиент и не связан с VK, RuStore, F-Droid, IzzyOnDroid или GitHub.

## Авторы и ссылки

### Создатель форка (IzzyWhite)
- GitHub: [hereip](https://github.com/hereip)
- Telegram: [@hereip_chan](https://t.me/hereip_chan) / [@hereprojects](https://t.me/hereprojects)
- Issues форка: [Сообщить о проблеме или предложить идею](https://github.com/hereip/izzywhite-f/issues)

### Автор оригинального WhiteStore
- Оригинальный репозиторий: [Rom4ik-12/WhiteStore](https://github.com/Rom4ik-12/WhiteStore)
- Telegram-канал WhiteStore: [@whitestorefoss](https://t.me/whitestorefoss)
