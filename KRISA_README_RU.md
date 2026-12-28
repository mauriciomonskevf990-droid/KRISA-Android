# KRISA Android — Floating Trading Signals

## Структура
- `settings.gradle`, `build.gradle`, `gradle.properties` — настройки Gradle.
- `app/build.gradle` — настройки Android-приложения.
- `app/src/main/AndroidManifest.xml` — разрешения и регистрация Activity/Service.
- `app/src/main/java/com/galaxy/liveoverlay/MainActivity.java` — экран запуска и разрешение overlay.
- `app/src/main/java/com/galaxy/liveoverlay/OverlayService.java` — плавающее окно и опрос локального API.
- `app/src/main/res/values/styles.xml` — тема.
- `.github/workflows/build-apk.yml` — автоматическая сборка APK в GitHub Actions.

## Сборка
GitHub Actions запускается после push в `main` или вручную через Actions → Build KRISA Android APK → Run workflow.
Собранный APK находится в разделе Artifacts запуска workflow.

## Подключение к GALAXY
Приложение опрашивает `http://127.0.0.1:8768/api/sync` каждые 5 секунд.
Ожидается JSON-ответ с массивом `signals` или `data`; элементы могут содержать `symbol`, `side`, `timeframe`.
Если API GALAXY использует другую структуру JSON, адаптируйте `formatSignals()` в `OverlayService.java`.

## Установка
Установите APK, откройте приложение, разрешите «Показывать поверх других приложений» и запустите окно.
Сервер GALAXY должен быть запущен в Termux на том же телефоне.
