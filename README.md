# Киберспортивный клуб

- `python/club.py` — готовая процедурная реализация из аналитического этапа.
- `java/src/main/java/club/` — модели данных, сервис расчёта и консольный запуск. Для сборки используется JDK 21.
- `database/schema.sql` — схема SQLite для учёта состава, тренировок и посещаемости.
- `tests/test_practice.py` — автоматические проверки Python, Java и SQLite.
- [Модель классов](docs/java-model.md) — поля, связи, правила расчёта и план реализации отчётов.

## Запуск

Команды ниже выполняются из корня проекта (`club-project`). Для запуска Python выполните `python3 python/club.py`.

Сборка и запуск Java

```sh
mkdir -p java/out
find java/src/main/java -name '*.java' -print0 \
  | xargs -0 javac --release 21 -encoding UTF-8 -d java/out \
  && java -cp java/out club.app.Main
```

По умолчанию Java и Python выводят одни и те же четыре отчёта. Чтобы выбрать отчёт в Java, передайте ID команды и месяц либо ID цикла.

```sh
java -cp java/out club.app.Main 2 month 2026-09
java -cp java/out club.app.Main 2 cycle 2
```

## База данных

Для просмотра схемы создайте локальную базу из SQL-скрипта. Команду создания нужно выполнить один раз, когда файла `database/club.db` ещё нет.

```sh
sqlite3 -bail database/club.db < database/schema.sql
sqlite3 -readonly database/club.db '.tables'
```

Консольные отчёты используют демонстрационные данные из кода. SQLite проверяется отдельно.

## Тесты этапа 5

Из корня проекта выполните `python3 -B -m unittest discover -s tests -v`.
Нужны Python 3 с модулем SQLite (версия SQLite 3.37 или выше) и JDK 21.
Тесты создают базу в памяти и собирают Java во временной папке.
