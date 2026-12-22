# Tether Mobile

Android-приложение для ведения дневника питания и подсчёта КБЖУ, контроля воды, веса, шагов, тренировок с картой мышц, GPX-трекинга маршрутов, чтения базы знаний и аналитики. Синхронизируется с бэкендом **Tether** (`Auth :8001`, `Diary :8002`, `KB :8003`).

Написано на **Kotlin** + **Jetpack Compose** (Material Design 3), поддерживает светлую, тёмную и системную темы в палитре Tether (`#F7FBF2`, `#CAE99E`, `#34461F`, `#D7891D`, `#EEBA80` и тёмно-шалфейной схеме).

## Экраны

Навигация построена вокруг выдвижной шторки (`ModalNavigationDrawer`):

- **Главная** — баланс калорий и БЖУ, плитки воды, шагов, активности и веса, недельная сводка.
- **Дневник питания** — приёмы пищи, выбор даты, редактирование и удаление записей, пересчёт итогов.
- **Продукты** — каталог с поиском, 16 категорий, избранное, создание/редактирование/удаление своих продуктов.
- **Вода** — пресеты и ручной ввод в мл, почасовой ритм, история записей за день.
- **Вес** — текущий вес, график динамики за период и история замеров.
- **Тренировки** — готовые и свои программы, активная сессия, каталог упражнений с картой мышц (`GymBodyMap`), история и рекорды.
- **Трекинг** — загрузка и просмотр GPX-маршрутов (`GpxParser`), дистанция и набор высоты.
- **Советы** — недельная аналитика калорий, БЖУ, воды, шагов и рекомендации (локальные + `/advice`).
- **База знаний** — статьи из `KB Service` с поиском, фильтрами по категориям/темам и пагинацией.
- **Аккаунт** — вход и регистрация, параметры тела и нормы, синхронизация с сервером.
- **Настройки** — выбор темы (системная / светлая / тёмная) и динамических цветов Android.

## Скриншоты

Сняты на физическом устройстве (светлая и тёмная темы):

| Главная | Дневник | Продукты | Вода |
| --- | --- | --- | --- |
| ![Главная](screenshots/01_home.png) | ![Дневник](screenshots/02_diary.png) | ![Продукты](screenshots/03_products.png) | ![Вода](screenshots/04_water.png) |

| Вес | Тренировки | Карта мышц | Трекинг |
| --- | --- | --- | --- |
| ![Вес](screenshots/05_weight.png) | ![Тренировки](screenshots/06_workouts.png) | ![Карта мышц](screenshots/07_workouts_catalog.png) | ![Трекинг](screenshots/08_tracking.png) |

| Советы | База знаний | Аккаунт | Настройки |
| --- | --- | --- | --- |
| ![Советы](screenshots/09_advice.png) | ![База знаний](screenshots/10_kb.png) | ![Аккаунт](screenshots/11_account.png) | ![Настройки](screenshots/12_settings.png) |

| Меню | Главная (тёмная) | Карта мышц (тёмная) | Аккаунт (тёмная) |
| --- | --- | --- | --- |
| ![Меню](screenshots/13_drawer.png) | ![Главная тёмная](screenshots/15_home_dark.png) | ![Карта мышц тёмная](screenshots/16_workouts_catalog_dark.png) | ![Аккаунт тёмная](screenshots/18_account_dark.png) |

Дополнительно: [Меню (тёмная)](screenshots/17_drawer_dark.png).

## Стек

- Kotlin, Jetpack Compose, Material Design 3, MVVM / `StateFlow`
- Room Database v7, SharedPreferences + Android KeyStore AES-256-GCM (`SecureTokenStorage`)
- Retrofit 2, OkHttp 4, Moshi
- JUnit 4, Robolectric, Roborazzi, Compose UI Test

## Структура

```text
app/src/main/java/com/example/
  data/api/tether/   # API-клиент, DTO, SecureTokenStorage, TetherSyncManager
  data/db/           # AppDatabase (v7), Entities, FoodDao
  data/health/       # StepSensorManager, StepTrackingService, BootReceiver
  data/model/        # Модели питания, тренировок, треков, аналитики
  data/repository/   # NutritionRepository, AccountRepository, WorkoutRepository, TrackRepository, ThemeRepository
  ui/components/     # Диалоги, карточки, GymBodyMap
  ui/screens/        # Экраны приложения
  ui/theme/          # Color.kt, Type.kt, Theme.kt
  ui/viewmodel/      # NutritionViewModel
  util/              # GpxParser
app/src/test/java/com/example/   # 63 юнит- и Robolectric-теста в 12 классах
.github/workflows/               # android-ci.yml, release.yml
```

## Сборка и тестирование

Требования: JDK 17, Android SDK (compileSdk 36, minSdk 26).

```bash
# Сборка debug APK
./gradlew assembleDebug

# Юнит-тесты (63 теста)
./gradlew testDebugUnitTest

# Android Lint
./gradlew lintDebug

# Release APK (с подписью из env-переменных или fallback на debug keystore)
./gradlew assembleRelease
```

При запуске на эмуляторе `TetherApiClient` использует `10.0.2.2`, на физическом устройстве — `127.0.0.1` (для локального бэкенда пробросьте порты через `adb reverse`):

```bash
adb reverse tcp:8001 tcp:8001
adb reverse tcp:8002 tcp:8002
adb reverse tcp:8003 tcp:8003
```

## Безопасность

- JWT-токен шифруется ключом Android KeyStore (AES-256-GCM) в `SecureTokenStorage`.
- `usesCleartextTraffic="false"` по умолчанию; HTTP разрешён только для `10.0.2.2`, `localhost`, `127.0.0.1`.
- Логирование HTTP (`BASIC`) включено только в debug-сборках; `Authorization` и `X-Admin-Key` скрываются.
- `android:allowBackup="false"`, экранирование `LIKE` (`ESCAPE '\'`) в `FoodDao`.
- `GpxParser` ограничивает размер файла (5 МБ), число точек (25 000) и отключает `FEATURE_PROCESS_DOCDECL`.

## CI/CD и релизы

- `.github/workflows/android-ci.yml` — на push/PR запускает `lintDebug`, `testDebugUnitTest`, `assembleDebug`, публикует отчёты и debug APK как артефакты.
- `.github/workflows/release.yml` — на теги `v*` и ручной запуск (`workflow_dispatch`) прогоняет тесты, собирает `assembleRelease`, загружает APK и публикует GitHub Release (при отсутствии секретов `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_PASSWORD` автоматически используется debug-подпись).
