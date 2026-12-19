# Kei Panel

Личное приложение-оболочка для Telegram-бота: запуск в фоне, панель управления, терминал и настройки.
Код бота в APK не входит — его загружают из архива (.tar.gz / .zip) или из папки.

## Сборка без ПК (GitHub Actions)

1. Создайте на github.com **приватный** репозиторий `kei-panel` (в репозитории лежит ключ подписи).
2. В Termux:
   ```
   pkg install git unzip
   cd ~ && unzip /sdcard/Download/KeiPanel_project.zip && cd kei_panel
   git init -b main && git add . && git commit -m "Kei Panel"
   git remote add origin https://github.com/ВАШ_ЛОГИН/kei-panel.git
   git push -u origin main      # пароль — персональный токен GitHub (scope: repo)
   ```
3. Вкладка Actions → «Build APK» (запустится сам). Через несколько минут APK появится в **Releases** → `KeiPanel.apk`.
4. Скачайте и установите. Обновления собираются тем же способом и ставятся поверх (ключ подписи одинаковый).

## Первый запуск

Главная → «Загрузить архив» (ваш `kei_bot_*.tar.gz`) или «Выбрать папку». Токен и ключи из `.env`
переносятся в зашифрованное хранилище; настройки в «Управление» строятся из того, что реально читает код бота.

## Что где лежит в приложении

- `files/bot/` — код бота и его данные (база, persona.txt);
- `files/backups/code|data/` — снимки кода (откат) и копии данных;
- `files/secrets.json` — ключи, зашифрованы AES-GCM (ключ в Android Keystore);
- `files/run/` — состояние, статус и консольный лог.

## Новые Python-библиотеки

Если новая версия бота потребует пакет, которого нет в `app/build.gradle.kts` (блок `chaquopy → pip`),
добавьте `install("пакет")` и пересоберите APK. Сейчас: requests, aiosqlite, pillow.
