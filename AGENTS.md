# AGENTS.md — правила проекта Baicodex

Этот файл — краткая инструкция для ИИ-агентов и разработчиков, работающих с
репозиторием. Он не дублирует README: назначение продукта, скриншоты и лицензия
описаны там.

## Что это за проект

Baicodex — Android-приложение (ИИ-агент): Kotlin/Compose UI, C++/Rust-ядро,
локальный запуск моделей, Linux-песочница, MCP, работа через Shizuku/Root,
автоматизация экрана. Лицензия — AGPL-3.0 (см. `LICENSE`).

## Структура

| Путь | Что внутри |
|---|---|
| `app/src/main/kotlin/b/ai/` | Kotlin: `agent` (цикл агента, инструменты, промпты), `core` (конфиг, БД, сеть, устройства), `ui` (Compose-экраны, тема), `device` (Root/Shizuku, Accessibility, Linux) |
| `app/src/main/res/` | Ресурсы Android; строки — `values/` (база, смесь zh/en) и `values-<locale>/strings.xml` |
| `app/src/main/assets/` | Linux rootfs, skills, шрифты, KaTeX, лицензии |
| `app/src/main/cpp/` | C++/CMake-слой |
| `app/src/main/rust/` | Rust-ядро, отдельный Cargo-проект |
| `windows/` | Desktop-клиент (Kotlin/Compose, WebView2) |
| `installer/`, `tools/` | Установщик и служебные Python-скрипты (i18n, релизы) |
| `gradle/` | Version catalog, seeds; `prompt.gradle.kts` и `local.properties` локальные и в git не входят |

## Сборка и запуск

Требования: JDK 21+, Android SDK 37 (minor 2), NDK 28.2, CMake; для ядра — Rust.

```bash
cp local.properties.todo local.properties   # заполнить sdk.dir и секреты
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease              # нужен ключ подписи
```

Без `local.properties` сборка тоже возможна: ключи заменяются placeholder-ами,
но часть функций (провайдеры, Mi Home, резервные копии) работать не будет.

Ядро и тесты:

```bash
cd app/src/main/rust
cargo build --bin baicodex
cargo test --release
```

Windows-клиент собирается отдельно из `windows/` (см. `windows/README.md`).

## Секреты и генерируемые файлы

- `local.properties` и `gradle/prompt.gradle.kts` — локальные файлы, в git не
  входят; не коммитить.
- `gradle/seeds.gradle.kts` и `app/obfuscation_dict.txt` — отслеживаемые файлы
  сборки; не переписывать без явной задачи.
- Таблицы промптов генерируются в `app/build/generated/promptTables/`; исходник —
  `gradle/prompt.gradle.kts` (вне git). Не редактировать сгенерированный Kotlin.
- `build/`, `.gradle/`, `.tmp/`, `.work/`, `*.apk`, `*.aab` — артефакты, в PR не
  попадают.

## Локализация

- Базовая локаль `values/` — исторически смесь китайского и английского; это
  источник истины для ключей.
- Переводы: `values-en`, `values-ja`, `values-fr`, `values-zh-rTW`, `values-ru`
  (по одному `strings.xml` на локаль; ключи, которых нет в переводе, падают в
  базовую локаль).
- При добавлении языка обязательно:
  1. `localeFilters` в `app/build.gradle.kts`;
  2. `Lang.options` и `Lang.systemTag()` в `core/cfg/app/Lang.kt`;
  3. при необходимости — `PromptI18n.tag()` (таблицы промптов есть только для
     zh/en/ja/fr/zh-TW; для нового языка разумно откатываться на `en`);
  4. `tools/check_placeholders.py` — добавить локаль в список проверки.
- Правила перевода: не переводить ключи, бренды, код, команды, пути и URL;
  сохранять плейсхолдеры (`%1$s`, `%d`, `%%`) и escape-последовательности
  (`\n`, `\'`, `\"`), число абзацев и смысл. Тон — нейтральный технический
  русский, «вы» со строчной, без канцелярита.
- Проверки перед PR:

```bash
cd app/src/main/res
python3 ../../../../tools/check_placeholders.py

# синтаксис ресурсов (путь к aapt2 зависит от SDK)
aapt2 compile --dir values-ru -o /tmp/values-ru.zip
```

## Правила правок

- Меняй минимально необходимое; не переформатируй чужие файлы и не трогай
  несвязанный код.
- Сохраняй SPDX/AGPL-заголовки в Kotlin-файлах и лицензионные тексты.
- Коммиты — осмысленные, на русском или английском, без смешивания задач.
- `push --force`, `reset --hard`, `clean -fdx` и правки `main` — только с
  явного разрешения владельца.
- Перед PR: `git diff --check`, проверка ресурсов, отсутствие секретов и
  сгенерированных файлов в диффе.

## Полезные ссылки

- Репозиторий: <https://github.com/mubai0122/baicodex>
- Сайт: <https://agent.ai.baiccb.cn>
- Лицензия: `LICENSE` (AGPL-3.0)
