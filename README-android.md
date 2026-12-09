# NovaVisuals Launcher for Android (v1.0)

Застосунок-лаунчер у ландшафті (бокове меню, як на ПК): кнопка ГРАТИ, бібліотека модів, косметика, друзі, профіль.
Версія 1.21.11 у списку сіра, активна 1.18.2 (Fabric).

## Як запустити гру з візуалом
1. У PojavLauncher / Zalith / FCL встанови Fabric для 1.18.2 і створи профіль із папкою гри `/storage/emulated/0/NovaVisuals/game`.
2. У Nova Visuals: Профіль → «Доступ до файлів» (дай дозвіл), потім на Головній «Підготувати гру»: мод Nova Visuals, Fabric API і налаштування косметики потраплять у папку гри.
3. Натисни «ГРАТИ»: відкриється Java-лаунчер, у ньому вибери профіль і запускай.

## Що він робить, а що ні
- Сам Minecraft Java на Android запускає окрема програма: PojavLauncher, Zalith Launcher або Fold Craft Launcher. Кнопка ГРАТИ відкриває ту, що встановлена.
- Моди й ресурс-паки з бібліотеки встановлюються прямо в папку гри (за замовчуванням `/storage/emulated/0/NovaVisuals/game`). Цю ж папку вкажи в профілі Java-лаунчера як «Game directory».
- Налаштування косметики записуються у `config/novavisuals.json` тієї ж папки.
- Потрібен дозвіл «Доступ до всіх файлів»: Профіль → «Доступ до файлів».

## Як зібрати APK
1. Розпакуй архів у корінь репозиторію (команда у відповіді) і зроби `git push`.
2. GitHub → Actions → **Android APK** (запуститься сам, або Run workflow).
3. Через 5-8 хвилин APK у **Releases** (`android-v1.0`) і в Artifacts запуску.
4. Скачай `NovaVisuals-Launcher-for-Android-1.0.apk` на телефон і встанови (дозволь «Встановлення з невідомих джерел»).

## Локально (потрібні Node 20, JDK 17, Android SDK)
```bash
cd android-app
rm -rf www && mkdir www && cp -r ../server/public/m/. www/
npm install && npx cap add android && python3 patch-android.py && npx cap sync android
cd android && ./gradlew assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
```

## Структура репозиторію
`.github/workflows/android.yml` (збірка), `android-app/` (Capacitor + рідний плагін), `server/public/m/` (інтерфейс, ті самі файли працюють і як сайт для телефону), `fabric/` (мод 1.18.2, який вбудовується в APK).
Графіка інтерфейсу: Neon UI Kit Nova Visuals (`server/public/m/img/ui/`).

## Версія 1.2.0
- Кнопки Головна, Моди, Косметика, Друзі, Профіль працюють завжди (навігація не залежить від інших частин коду; помилки показуються повідомленням).
- Оптимізація замість OptiFine: Sodium, Iris (шейдери), Lithium, FerriteCore, Starlight, Entity Culling. OptiFine не можна вбудувати (ліцензія), кнопка веде на офіційний сайт.
- Мечі: 8 ресурс-паків (Кришталевий, Цукровий, Ялинка, Подарунковий, Льодяний лук, Паличка, Сніговий, Зоряний) ставляться в resourcepacks гри.
- Вхід: нік (локальний профіль) працює без сайту; друзі потребують сайту (`server/`, `render.yaml` для Render.com).
