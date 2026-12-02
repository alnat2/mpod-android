# Verification Gate Rules

## Rule 1: Stop-gate по реальным пользовательским путям перед сдачей и пушем
Любые изменения в runtime-коде (`playback/`, `data/`, `ui/`, `share/`, `app/build.gradle.kts`) считаются незавершёнными, пока не пройдена сквозная проверка по затронутым сценариям из `docs/android-user-scenarios.md`:
- Моковые JVM unit-тесты (`testDebugUnitTest`) **не являются** достаточным доказательством работы БД, сервиса плеера, Media3/ExoPlayer или UI-потоков.
- Если правка затрагивает `PlaybackService`, очередь воспроизведения, Room DAO/миграции, `AudiobooksViewModel` или экраны `Home`/`Audiobooks`, обязателен прогон instrumentation-тестов (`./scripts/run-emulator-tests.sh --baseline` как временный целевой baseline, пока чинятся старые legacy-сьюты, либо `./scripts/run-emulator-tests.sh` для полного прогона; локальный `.githooks/pre-push` через `git config core.hooksPath .githooks` служит защитой от случайного `git push` без штампа `.git/.mpod_e2e_verified`) на подключённом эмуляторе или устройстве.
- Запрещено подменять прогон на эмуляторе/устройстве аргументом «компиляция `compileDebugAndroidTestKotlin` прошла» или «400+ unit-тестов зелёные». Если эмулятор недоступен (например, `ADB_SERVER_SOCKET` не отвечает и устройств нет), агент обязан остановиться, зафиксировать блокер окружения и запросить запуск эмулятора у пользователя (см. `.agents/skills/android-verification/SKILL.md`).

## Rule 2: Реальный SQLite/Room вместо новых `Fake*Dao`
- Запрещено добавлять новые `Fake*Dao` классы с переписанной вручную SQL-логикой для тестирования DAO-запросов, фильтров (`isAvailable = 1`), транзакций или `ON DELETE CASCADE`.
- Интеграционные тесты DAO, репозиториев и миграций пишутся в `androidTest` поверх настоящего `Room.inMemoryDatabaseBuilder` (зависимость `androidx.room:room-testing` уже подключена).
- JVM unit-тесты с моками допустимы только для чистой изолированной логики без зависимостей от SQL/Android-компонентов (парсеры, компараторы, форматирование, чистый state-machine).

## Rule 3: Сквозной регрессионный замок для связок
- Изменения в каталоге аудиокниг (`AudiobookStorageScanner`, `AudiobookDao`, `AudiobooksViewModel`) обязаны проверяться не только на добавление/удаление в библиотеке, но и на старт воспроизведения в `HomeScreen` + `PlaybackService`.
- Изменения в `PlaybackService`, `SlidingWindowResolver` или кнопках плеера обязаны проверяться на переходах «подкаст → аудиокнига», «пустой ExoPlayer при непустой очереди», «устаревший `activeEpisodeId`», смене глав и мини-плеере.

## Rule 4: Обязательства независимого ревью (`review`)
При проверке diff subagent `review` обязан оценивать не только корректность кода, но и адекватность тестового покрытия:
- Если правка затронула SQL/Room, `PlaybackService` или пользовательский UI-поток, а проверена только unit-моками без `androidTest` / реального прогона — это блокирующее замечание до выполнения и фиксации реальной проверки.
