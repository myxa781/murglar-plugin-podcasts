# Murglar Podcast Plugin

Плагин для [Murglar](https://github.com/badmannersteam/murglar-plugins), добавляющий поддержку подкастов через **Apple Podcasts / iTunes Search API** и стандартные **RSS-фиды**.

Авторизация не требуется — весь контент публично доступен.

---

## Возможности

- 🌍 **Топ глобальный** — топ-25 подкастов США
- 🗺️ **По странам** — топ подкастов по 20 странам (US, RU, UA, GB, DE, FR и др.)
- 🗂️ **Категории** — 20 жанров (Новости, Технологии, Музыка, История и др.)
- 🔍 **Поиск** — поиск по названию через iTunes Search API
- 📻 Воспроизведение эпизодов напрямую из RSS-фида (MP3)

---

## Структура проекта

```
podcast-plugin/
├── podcast-core/          # Платформо-независимая логика
│   └── src/main/kotlin/
│       └── com/badmanners/murglar/lib/podcast/
│           ├── PodcastMurglar.kt         # Точка входа
│           ├── localization/             # Строки (EN / RU)
│           ├── login/                    # LoginResolver (no-op)
│           ├── model/                    # PodcastShow, PodcastEpisode
│           └── node/                     # API + NodeResolver
├── podcast-android/       # Android-обёртка (APK)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── local.template.properties   # Шаблон для local.properties
└── gradlew / gradlew.bat
```

---

## Сборка

### 1. Клонировать репозиторий

```bash
git clone https://github.com/<your-username>/murglar-plugin-podcast.git
cd murglar-plugin-podcast
```

### 2. Настроить `local.properties`

Скопируйте шаблон и заполните пути:

```bash
cp local.template.properties local.properties
```

Отредактируйте `local.properties`:

```properties
sdk.dir=/home/user/Android/Sdk          # путь к Android SDK

storeFile=keystore.jks                  # путь к keystore
keyAlias=key
storePassword=changeme
keyPassword=changeme
```

### 3. Создать keystore (если нет)

```bash
keytool -genkey -v -keystore keystore.jks -alias key \
        -keyalg RSA -keysize 2048 -validity 10000
```

### 4. Собрать APK

```bash
./gradlew :podcast-android:assembleRelease
```

APK появится в `podcast-android/build/outputs/apk/release/`.

---

## Установка в Murglar

1. Скопируйте APK на устройство.
2. В Murglar: **Настройки → Плагины → Добавить плагин** → выберите APK.
3. Плагин появится в разделе **Подкасты**.

---

## Как работает

| Источник данных | Назначение |
|---|---|
| `itunes.apple.com/search` | Поиск подкастов по запросу |
| `rss.applemarketingtools.com` | Топ подкастов по стране |
| `itunes.apple.com/lookup` | Получение `feedUrl` по ID |
| RSS-фид подкаста | Список эпизодов и ссылки на MP3 |

Авторизация не требуется. Все API публичные и бесплатные.

---

## Требования

- Android Studio Iguana+ / JDK 17+
- Android SDK (compileSdk 35)
- Murglar 7.0+
- Gradle 8.6
- Kotlin 2.2.0
