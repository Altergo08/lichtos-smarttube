# SmartTube для LichtOS

Изменённая сборка [SmartTube](https://github.com/yuliskov/SmartTube) 32.99 для приставок с LichtOS (Android 10). Здесь лежат полные исходники программы. Готовая программа — в [выпусках LichtOS](https://github.com/Altergo08/lichtos-releases/releases).

Приложение не связано с YouTube, Google и автором SmartTube и не одобрено ими. С вопросами об этой сборке к автору SmartTube не обращайтесь.

## Что изменено
Изменения внесены в декабре 2026 года, все они видны в коммитах после первого. Главное:
- оформление под LichtOS: боковая рейка, поиск, карточки, меню, плеер, анимации;
- прошлая лента видна сразу, пока грузится свежая, ролики начинаются быстрее;
- код на экране, чтобы досмотреть ролик на телефоне;
- ключи к видео считает системный WebView, библиотека `j2v8` убрана;
- убрана неиспользуемая `com.github.florianingerl.util:regex`;
- отчёты о вылетах не отправляются автору SmartTube.

Из исходного хранилища не взяты: `j2v8`, картинки, описания для магазинов, `google-services.json`, запись ответов YouTube для тестов `youtubeapi/src/test`.

## Сборка
Нужны JDK 17 и Android SDK 36 (путь к нему — в `local.properties`, строка `sdk.dir=`).

```
./gradlew :smarttubetv:assembleStstableRelease -x lint -x lintVitalStstableRelease -Pabi=armeabi-v7a
```

Готовый файл появится в `smarttubetv/build/outputs`, он без подписи: подпишите его своим ключом через `apksigner`. Номер версии задаёт `-Pnumber=`. Если сборка падает на `aapt2`, добавьте `-Pandroid.aapt2FromMavenOverride=` с путём к `aapt2` из `build-tools/36.0.0`.

Системный WebView нужен не слишком старый: проверено на Chromium 108, на 74 решатель ключей без переделки не работает.

## Лицензия
Программа целиком — GPL 3, текст в [LICENSE](LICENSE): в ней есть код, основанный на NewPipe и bgutil-ytdlp-pot-provider. Сам SmartTube — MIT, © yuliskov, текст в [LICENSE-SmartTube.txt](LICENSE-SmartTube.txt). Остальные части перечислены в [NOTICES.txt](NOTICES.txt). Гарантий нет.

---

**In English.** Modified build of SmartTube 32.99 for LichtOS TV boxes, changed in December 2026. Complete source code, GPL-3.0 as a whole; SmartTube itself is MIT © yuliskov. Not affiliated with YouTube, Google or the SmartTube author. No warranty.
