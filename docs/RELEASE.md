# Выпуск и обновление NAKS
Версия 0.1.1 содержит проверку GitHub Releases при старте и ручную кнопку. Приложение скачивает APK, проверяет SHA-256 из GitHub, размер, пакет и versionCode, передаёт APK системному установщику; Android дополнительно проверяет подпись. Неофициальные/предварительные релизы не предлагаются. Без интернета тренажёр работает, автопроверка не мешает старту.

## Постоянная подпись
Один раз создать отдельный ключ NAKS локально (JDK keytool), сохранить защищённую резервную копию:
```sh
keytool -genkeypair -v -keystore naks-release.jks -alias naks -keyalg RSA -keysize 3072 -validity 10000
```
Не добавлять JKS, пароли, base64 в Git. В Settings → Secrets and variables → Actions добавить repository secrets: NAKS_KEYSTORE_B64 (base64 файла), NAKS_STORE_PASSWORD, NAKS_KEY_ALIAS, NAKS_KEY_PASSWORD. Вводить напрямую на GitHub; не присылать секреты в чат. Затем Actions → Android debug build → Run workflow → main → publish=true. Workflow сначала тестирует debug, затем собирает и проверяет release APK, публикует GitHub Release. Для будущих релизов увеличивать versionCode и versionName, не переиспользовать тег. Не перезаписывать прежний APK. Первый стабильный APK установить вручную; старая debug-подпись может быть несовместима, при удалении старой версии теряются локальные данные. При последующих обновлениях тем же ключом данные сохраняются. Прямая публикация и настройка секретов из текущего чата недоступны. Не использовать ключи других проектов.
