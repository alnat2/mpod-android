# Backlog

## UI / Player

### [OPEN] Убрать дублирование названия и подзаголовка у единичной аудиокниги в `PlayerView`
- **Контекст:** В `AudiobookStorageScanner.kt` для однофайловой аудиокниги (`isSingleFile = true`) `AudiobookEntity.title` и `AudiobookTrackEntity.title` формируются одинаково (имя файла без расширения). В результате в `HomeViewModel.kt` / `HomeScreen.kt` (`HomePlayerCard`) у играющей единичной аудиокниги в `PlayerView` заголовок и подзаголовок (`podcastTitle`) показывают одну и ту же строку (например, `Standalone Story` / `Standalone Story`).
- **Что сделать:**
  - Определить целевое поведение для подзаголовка `PlayerView` при `isSingleFile = true` (например, показывать `audiobook.author`, если он задан и не `"Unknown Author"`, либо скрывать строку подзаголовка при совпадении с `title`).
  - Обновить `HomeViewModel.kt` / `HomeScreen.kt` / `PlayerView.kt` и покрыть кейс тестами в `HomeViewModelTest.kt` и `HomeScreenTest.kt`.
