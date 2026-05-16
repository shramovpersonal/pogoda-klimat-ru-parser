# pogodaiklimat.ru PARSER

Настольное JavaFX-приложение для работы с данными сайта https://www.pogodaiklimat.ru.

## Разделы

Меню повторяет основные разделы сайта:

- Метеоновости;
- Погода сегодня;
- Прогнозы погоды;
- Климатический монитор;
- Климат мира;
- Архивы погоды;
- Летопись погоды;
- Погода в мире;
- Метеокарты.

Сейчас реализован раздел "Летопись погоды": поиск метеостанций по названию города,
загрузка таблицы средних месячных и годовых температур за весь доступный период и
сохранение результата в `.xlsx`. Остальные разделы показывают уведомление
"Будет реализовано позже".

## Запуск

```bash
./gradlew run
```

## Windows EXE

Windows-сборку нужно выполнять на Windows x64, потому что `jpackage` собирает
нативный пакет под текущую ОС. Java на компьютере пользователя не потребуется:
в сборку будет включен свой runtime.

Самый простой вариант:

```bat
build-windows-exe.bat
```

Скрипт создаст portable-сборку:

- `build\jpackage\pogodaiklimatruPARSER\pogodaiklimatruPARSER.exe`;
- `build\distributions\pogodaiklimatruPARSER-1.0.0-windows-x64-portable.zip`.

Для portable-варианта переносите весь каталог `pogodaiklimatruPARSER` или ZIP,
а не один `.exe`: рядом с `.exe` лежит встроенная Java runtime-среда.

Если на Windows установлен WiX Toolset 3.x и `candle.exe`/`light.exe` доступны
в `PATH`, тот же скрипт дополнительно соберет installer `.exe` через `jpackage`.

## Проверка

```bash
./gradlew test
```

## Расширение

Основная логика разделена по классам:

- `PogodaKlimatClient` - запросы к сайту и парсинг HTML;
- `MainController` - JavaFX UI и действия пользователя;
- `ExcelExporter` - сохранение таблицы в Excel;
- `ChronicleTable` и `StationOption` - модели данных.

Чтобы добавить новый раздел меню, удобно создать новый метод загрузки данных в
`PogodaKlimatClient`, отдельную модель при необходимости и подключить обработчик
кнопки в `main-view.fxml`.
