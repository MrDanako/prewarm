<div align="center">

<img src="icon.png" width="150" alt="Логотип Prewarm">

# Prewarm

**Фоновый прогрев классов рендереров сущностей и текстур — ещё до того, как первое существо появится на экране.**

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-2EE6C8?style=flat-square)](https://www.minecraft.net/)
[![Loader](https://img.shields.io/badge/Loader-Fabric-4DA3FF?style=flat-square)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-25-E76F00?style=flat-square)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-CC0_1.0-A06BFF?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.0--alpha-4DA3FF?style=flat-square)](https://github.com/MrDanako/prewarm/releases/tag/v1.0.0-alpha)
[![Status](https://img.shields.io/badge/Status-Alpha-F2C94C?style=flat-square)](Prewarm-source/Prewarm-1.0.0-alpha-source)
[![Environment](https://img.shields.io/badge/Environment--client--only-2EE6C8?style=flat-square)](#установка)

[English](README.md) · [Русский](#readme)

</div>

---

## 📖 Описание

**Prewarm** — клиентский мод для Fabric, который переносит разовую подготовку *с* момента первого показа сущности:

1. **Сканирование** — при старте игры изучает метаданные зарегистрированных рендереров сущностей.
2. **Подготовка** — парсит и линкует найденные классы **без запуска статических инициализаторов**.
3. **Предзагрузка** — читает связанные текстуры сущностей на **ограниченном фоновом воркере** с бюджетом, чтобы не конкурировать с игрой.

Цель: уменьшить одноразовый фриз, когда впервые появляется новый тип сущности.

> ⚠️ **Честное предупреждение**
> Эффект **не подтверждён независимо** на разных компьютерах и модпаках.
> Прирост FPS или исчезновение подтормаживаний **не гарантированы**.
> Декодирование текстур и загрузка в GPU по-прежнему происходят при рендере.

## ✨ Возможности

- 🔍 Сканирование метаданных рендереров сущностей при запуске
- 🧠 Подготовка классов без срабатывания статических инициализаторов
- 🎞 Заранее читает текстуры сущностей на ограниченном фоновом воркере
- ⏱ С бюджетом и троттлингом — уступает игре, а не конкурирует с ней
- 🧪 В комплекте — детерминированные юнит-тесты и синтетический benchmark с задержкой I/O
- 🖥 Только клиент — на сервер ставить не нужно

## 📋 Требования

| Компонент | Версия |
| --- | --- |
| Minecraft | Java Edition **26.3** |
| Fabric Loader | **0.20.1** и новее |
| Fabric API | обязателен |
| Java | **25** и новее |
| Сторона | **Только клиент** |

## ⬇️ Установка

1. Скачай [`Prewarm-1.0.0-alpha-Danako456.jar`](https://github.com/MrDanako/prewarm/releases/download/v1.0.0-alpha/Prewarm-1.0.0-alpha-Danako456.jar)
   со страницы [**Releases**](https://github.com/MrDanako/prewarm/releases)
   (или возьми из [`release/`](Prewarm-source/Prewarm-1.0.0-alpha-source/release) в репозитории)
2. Положи его в папку `mods` клиента.
3. Запусти игру — всё.

На сервер мод ставить **не нужно**.

## 🔨 Сборка из исходников

Требования: **JDK 25** и доступ в интернет (Gradle скачивает зависимости Minecraft).

```bash
./gradlew test build --no-daemon
```

Готовый JAR появится в `build/libs/`.

## 🧪 Тестирование

В проекте есть детерминированные юнит-тесты и синтетический benchmark с задержкой I/O:

```bash
./gradlew test
```

> Синтетический benchmark — **не** внутриигровой FPS-бenchmark и не доказательство реального уменьшения подтормаживаний.

## 🗂 Структура проекта

```text
dds/
├── README.md · LICENSE · icon.png
└── Prewarm-source/
    └── Prewarm-1.0.0-alpha-source/
        ├── src/
        │   ├── main/java/dev/prewarm/      # ядро: парсер классов, очередь прогрева,
        │   │                               # сканер ассетов, бюджет и лимиты
        │   ├── client/java/dev/prewarm/    # клиентская точка входа, контроллер,
        │   │                               # миксины (рендереры, менеджер текстур)
        │   └── test/java/dev/prewarm/      # юнит-тесты + синтетический benchmark
        ├── release/                        # готовый к установке JAR
        ├── build.gradle · settings.gradle · gradle.properties
        └── README.md · LICENSE
```

<details>
<summary><b>Ключевые файлы</b></summary>

| Файл | Роль |
| --- | --- |
| `ClassFileParser` | Парсит классы для подготовки без статического init |
| `ClassWarmup` | Линкует/подготавливает найденные классы |
| `EntityAssetScanner` | Находит текстуры сущностей, связанные с метаданными рендереров |
| `WarmupQueue` / `WarmupBudget` / `WarmupLimits` | Ограниченная фоновая работа с бюджетом |
| `PrewarmController` | Оркестрирует весь процесс прогрева |
| `EntityRenderersMixin` / `TextureManagerMixin` | Хуки в Minecraft |

</details>

## 📄 Лицензия

Проект распространяется под **[CC0 1.0 Universal](LICENSE)** (отказ от авторских прав / общественное достояние).

**Автор:** [Danako456](https://github.com/MrDanako)
