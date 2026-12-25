# millenium-core (Millenium Core v0.8.0)

Личное приложение-оболочка для Telegram-бота: запуск в фоне, панель управления, терминал и настройки.
Код бота в APK не входит — его загружают из архива (.tar.gz / .zip) или из папки.

## Возможности

- запуск, остановка и состояние бота; панель быстрых команд; терминал с вводом команд и статусом как в Termux;
- загрузка и обновление бота из архива или папки, откат, копии данных, зашифрованное хранилище ключей;
- версия бота (файл VERSION или имя архива) и история изменений (CHANGELOG.md);
- светлая/тёмная тема, цвета из обоев или свой цвет, русский и английский, варианты значка, заставка с логотипом.

## Сборка без ПК (GitHub Actions)

1. Создайте на github.com репозиторий `millenium-core` (публичный — для бесплатных Actions).
2. В Termux:
   ```
   pkg install git unzip
   cd ~ && unzip -o /sdcard/Download/millenium-core.zip && cd millenium-core
   git init -b main && git add . && git commit -m "Millenium Core"
   git remote add origin https://github.com/ВАШ_ЛОГИН/millenium-core.git
   git push -u origin main      # пароль — персональный токен GitHub (scopes: repo, workflow)
   ```
3. Вкладка Actions → «Build millenium-core» (запустится сам). Через несколько минут APK появится в **Releases** → `millenium-core.apk`.
4. Скачайте и установите. Обновления собираются тем же способом и ставятся поверх (ключ подписи одинаковый).

## Ключ подписи (репозиторий публичный)

В репозитории лежит только ЗАШИФРОВАННЫЙ ключ `millenium-signing.p12.enc`; пароль от него хранится
в секрете GitHub `KEYSTORE_PASS`. Создание (Termux):

```
cd ~
openssl req -x509 -newkey rsa:2048 -nodes -keyout k.pem -out c.pem -days 36500 -subj "/CN=Millenium Core"
openssl pkcs12 -export -inkey k.pem -in c.pem -out millenium.p12 -name millenium -passout pass:millenium
openssl rand -base64 24 > millenium.pass
openssl enc -aes-256-cbc -pbkdf2 -in millenium.p12 -out millenium-signing.p12.enc -pass file:millenium.pass
cat millenium.pass
cp millenium-signing.p12.enc ~/millenium-core/
```
Значение из `cat millenium.pass` вставьте на сайте: репозиторий → Settings → Secrets and variables → Actions →
New repository secret, имя `KEYSTORE_PASS`. Файлы `millenium.p12` и `millenium.pass` сохраните в надёжном месте:
с потерей ключа новую версию придётся ставить, удалив старую.

## Первый запуск

Главная → «Загрузить архив» (ваш архив бота) или «Выбрать папку». Токен и ключи из `.env`
переносятся в зашифрованное хранилище; настройки в «Ключи и файлы» строятся из того, что реально читает код бота.

## Что где лежит в приложении

- `files/bot/` — код бота и его данные (база, persona.txt);
- `files/backups/code|data/` — снимки кода (откат) и копии данных;
- `files/secrets.json` — ключи, зашифрованы AES-GCM (ключ в Android Keystore);
- `files/run/` — состояние, статус и консольный лог.

## Новые Python-библиотеки

Если новая версия бота потребует пакет, которого нет в `app/build.gradle.kts` (блок `chaquopy → pip`),
добавьте `install("пакет")` и пересоберите APK. Сейчас: requests, aiosqlite, pillow.

## Авторы

- [@wearjoke](https://github.com/wearjoke) — автор проекта
- Claude (Anthropic) — соавтор кода приложения
