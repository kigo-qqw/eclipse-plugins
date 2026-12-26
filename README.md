# Kigo Eclipse Plug-ins

Шесть плагинов для Java Editor и текстового редактора Eclipse. Подсветка и подсказки обновляются при вводе. При копировании и сохранении вы получаете исходный код без оформления.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/overview.png">
  <img src="docs/screenshots/overview.png" alt="В методе greetings видны типы и подписи блоков, цветные скобки и линии отступов. Unicode-записи читаются как «Привет», три пробела после stream() выделены розовым.">
</picture>

<details>
<summary>Показать исходный код со снимка</summary>

```java
package dev.kigo.example;

import java.util.List;

public class Greetings {
    static List<String> greetings(List<String> names) {
        var hello = "\u041F\u0440\u0438\u0432\u0435\u0442";
        var messages = names.stream()
                .map(String::strip)
                .filter(name -> !name.isEmpty())
                .map(name -> hello + ", " + name)
                .toList();

        return messages;
    }
}
```

Скопируйте пример в новый файл `Greetings.java` в пакете `dev.kigo.example`. Добавьте три пробела после `names.stream()` перед переносом строки. Розовая полоса появится между скобкой и подсказкой `Stream<String>`.

</details>

[Установка](#установка) · [Примеры](#оформление-кода) · [Настройка подсказок](#настройка-inlay-hints) · [Если что-то не работает](#если-что-то-не-работает) · [Сборка](#сборка) · [Выпуск](#сборка-и-выпуск) · [Спецификация](SPECIFICATION.md)

| Плагин | Что видно в редакторе | Где работает |
|---|---|---|
| [Java Type Hints](#java-type-hints) | Типы переменных с `var` и результатов вызовов. **Ctrl + ЛКМ** открывает объявление типа | Java Editor |
| [Scope End Hints](#scope-end-hints) | Подписи у закрывающих скобок длинных блоков | Java Editor |
| [Rainbow Brackets](#rainbow-brackets) | Парные скобки одного цвета на каждом уровне вложенности | Java Editor |
| [Indent Guides](#indent-guides) | Вертикальные линии отступов и выделение текущего уровня | Java Editor и Text Editor |
| [String Escape Highlight](#string-escape-highlight) | Читаемые символы Unicode. Щелчок переключает `Ж` и `\u0416` | Java Editor |
| [Trailing Whitespace](#trailing-whitespace) | Пробелы, табы и другие пробельные символы в конце строк | Java Editor и Text Editor |

## Установка

Можно установить весь набор или выбрать отдельные плагины. Для всех шести понадобится Eclipse IDE с Java Development Tools (JDT). Плагины требуют Java 21 или новее.

1. Подготовьте ZIP с p2-репозиторием, например `kigo-eclipse-plugins-1.1.0.release.zip`. Если у вас исходники, [соберите архив](#сборка) и возьмите его из `releng/dev.kigo.eclipse.repository/target/`.
2. Откройте **Help → Install New Software… → Add… → Archive…** и выберите ZIP целиком. Если репозиторий уже распакован, выберите **Local…** и укажите каталог с `p2.index`.
3. Раскройте **Kigo Eclipse Plug-ins**, отметьте нужные плагины и нажмите **Next**. Общий компонент Editor Support установится автоматически.
4. Завершите установку и перезапустите Eclipse. Для Java Type Hints и Scope End Hints проверьте, что [Code Minings включены](#настройка-inlay-hints).

<details>
<summary>Как выглядит список плагинов в окне Install</summary>

![Категория Kigo Eclipse Plug-ins со всеми шестью компонентами версии 1.1.0.release](docs/screenshots/installation.png)

</details>

Для **обновления** добавьте ZIP новой версии тем же способом и выберите **Help → Check for Updates**. Обновляйте установленные плагины Kigo вместе, поскольку они используют общую версию Editor Support.

Чтобы **удалить отдельный плагин**, откройте **Help → About Eclipse IDE → Installation Details → Installed Software**, выберите его по имени и нажмите **Uninstall…**. Завершите работу мастера и перезапустите Eclipse.

## Оформление кода

Снимки редактора сделаны в [светлой](docs/screenshots) и [тёмной](docs/screenshots/dark) темах Eclipse 4.38 с плагинами 1.1.0.

Чтобы повторить примеры, импортируйте [examples/test](examples/test) через **File → Import… → General → Existing Projects into Workspace** с флажком **Copy projects into workspace**. Проект использует JDK 21. Открывайте файлы по имени через **Ctrl+Shift+R**. Запускать `main` не требуется.

Из исходников можно [запустить отдельную Eclipse](#ручная-проверка-java-type-hints) со всеми шестью плагинами. Если проект `test` уже открыт, обновите его клавишей **F5**.

### Java Type Hints

В [TypeHintsDemo.java](examples/test/src/main/java/dev/kigo/example/TypeHintsDemo.java#L8) сразу видно, как `map(String::length)` превращает `Stream<String>` в `Stream<Integer>`. У переменной `lengths` показан итоговый тип `List<Integer>`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/java-type-hints.png">
  <img src="docs/screenshots/java-type-hints.png" alt="Типы words и lengths стоят после имён переменных, типы stream() и map() стоят на концах строк. У toList() отдельной подсказки нет.">
</picture>

- После имени переменной с `var` появляется тип, который вывел JDT. Явные объявления вроде `int count` и выражения с неизвестным типом пропускаются.
- Тип промежуточного вызова виден, только если справа до конца строки остались одни пробельные символы. Подсказка стоит **после всех пробелов и табов**. Код или комментарий справа скрывает её.
- Перенесите `.map(String::length)` на строку с `words.stream()`. Справа останется только `Stream<Integer>`. У завершающего `.toList()` отдельной подсказки нет.

Чтобы **перейти к объявлению**, удерживайте **Ctrl**, наведите указатель на нужное имя в подсказке и щёлкните левой кнопкой. Подчёркивается только выбранное имя. Это работает и в конце строки, и внутри вложенных типов.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/type-navigation.png">
  <img src="docs/screenshots/type-navigation.png" alt="В подсказке Stream&lt;Key&gt; подчёркнуто только имя Key. Выше видны два разных типа Item в Map&lt;Item, Item&gt;.">
</picture>

В [TypeNavigationDemo.java](examples/test/src/main/java/dev/kigo/example/TypeNavigationDemo.java#L20) у `index` можно отдельно открыть `Map`, `Key`, `List` или `Order`. У `pairs` первый `Item` ведёт к `Left.Item`, второй к `Right.Item`. У примитивов и знаков пунктуации перехода нет. Для библиотеки без подключённых исходников Eclipse откроет файл класса.

[Настроить оформление подсказок](#настройка-inlay-hints) · [Правила вывода типов](SPECIFICATION.md#правила-отображения)

### Scope End Hints

У закрывающей `}` видно, какой блок закончился. В [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java#L25) четыре соседние скобки закрывают условие, цикл, метод и класс. Подписи выглядят как комментарии и существуют только в редакторе.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/scope-end-hints.png">
  <img src="docs/screenshots/scope-end-hints.png" alt="Четыре подписи у закрывающих скобок указывают на if, for, main() и класс EditorDemo.">
</picture>

Подписи появляются у блоков **от 10 строк**, считая от `{` до `}` включительно. Заголовки длиннее 60 символов сокращаются. Добавьте комментарий после `}` на строке 25. Подпись `// if (values[i] > 0)` исчезнет. Плагин также пропускает строки с кодом справа от скобки, например `} else {`.

Порог длины фиксирован. [Цвета, фон и отступы](#настройка-inlay-hints) общие с Java Type Hints.

### Rainbow Brackets

В выражении `values[(i + 1) % values.length]` легко найти закрывающую `]` по цвету открывающей `[`. Вложенная пара `(i + 1)` получает другой цвет.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/rainbow-brackets.png">
  <img src="docs/screenshots/rainbow-brackets.png" alt="Внутри условия if квадратные, круглые и фигурные скобки окрашены по глубине вложенности.">
</picture>

В [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java#L17) сравните скобки в выражении на строке 17 и в комментарии на строке 20. Плагин раскрашивает `()`, `[]` и `{}` в коде, пропуская угловые скобки, комментарии, строки, символьные литералы и текстовые блоки.

**Цвета** подбираются автоматически по фону редактора. Через шесть уровней палитра повторяется. Отдельных настроек у плагина нет.

### Indent Guides

Вертикальные линии показывают уровни отступа. Линия текущего уровня выделена сильнее. Через пустую строку продолжаются уровни, общие для кода выше и ниже.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/indent-guides.png">
  <img src="docs/screenshots/indent-guides.png" alt="Направляющие проходят через пустую строку 19. Выделена четвёртая линия рядом с кареткой в теле if.">
</picture>

В [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java#L20) переместите каретку с комментария на строке 20 к `if` на строке 16. Акцент сместится на один уровень влево.

**Шаг направляющих** задаёт ширина табуляции текущего редактора. Для стандартного текстового редактора откройте **Window → Preferences → General → Editors → Text Editors → Displayed tab width**. При ширине 4 один таб или четыре пробела дают один уровень, восемь пробелов дают два. Учитываются и смешанные отступы. Отдельной страницы настроек у плагина нет.

### String Escape Highlight

В [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java#L4) строка `"\u1234 \u0416 \u0416"` выглядит как `"ሴ Ж Ж"`. Щёлкните левой кнопкой по первой `Ж` без клавиш-модификаторов. Раскроется только эта запись, как на снимке. Повторный щелчок по `\u0416` вернёт букву.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/string-escape-highlight.png">
  <img src="docs/screenshots/string-escape-highlight.png" alt="В LETTERS первая Ж раскрыта в \u0416, вторая осталась буквой. В FACE виден один эмодзи, в MESSAGE читается «Привет!».">
</picture>

- Плагин работает в строках, символьных литералах и текстовых блоках. В `FACE` две записи `\uD83D\uDE03` показываются как один символ 😃.
- Скопируйте строку в обычный текстовый редактор. В буфере останутся исходные записи Unicode.
- Комментарии, `\n`, экранированный обратный слеш в `"\\u0416"`, неполные записи и невидимые символы сохраняют исходный вид.

**Переключение** действует на одно вхождение в текущем редакторе. Если щелчок не сработал, снимите выделение текста и отпустите клавиши-модификаторы. Отдельных настроек нет.

### Trailing Whitespace

В [TrailingWhitespaceDemo.java](examples/test/src/main/java/dev/kigo/example/TrailingWhitespaceDemo.java#L6) намеренно оставлены пробелы, табы, неразрывные и идеографические пробелы. Строка 11 состоит только из пробельных символов и выделена целиком. На строке 14 подсветка заканчивается перед подсказкой типа.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/trailing-whitespace.png">
  <img src="docs/screenshots/trailing-whitespace.png" alt="В конце комментариев видны розовые полосы разной длины. После words.stream() выделены только пробельные символы перед типом Stream&lt;String&gt;.">
</picture>

Наберите букву после пробелов в первом комментарии. Подсветка исчезнет и вернётся, когда вы удалите букву. Плагин оставляет пробелы в файле и не создаёт предупреждений в **Problems**.

Чтобы **настроить подсветку**, откройте **Window → Preferences → General → Editors → Text Editors → Annotations** и выберите **Trailing Whitespace** в списке **Annotation types**.

| Параметр | По умолчанию | Что меняет |
|---|---|---|
| **Text as** | Включён, **Highlighted** | Вид выделения в тексте. Снимите флажок, чтобы скрыть его |
| **Color** | `#F6978F` | Цвет выделения |
| **Vertical ruler** | Выключен | Отметки на левом поле редактора |
| **Overview ruler** | Выключен | Отметки на обзорной полосе справа |

<details>
<summary>Где найти Trailing Whitespace в настройках Annotations</summary>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/trailing-whitespace-settings.png">
  <img src="docs/screenshots/trailing-whitespace-settings.png" alt="В Annotations выбран пункт Trailing Whitespace. Включено выделение Text as Highlighted, отметки на полях выключены.">
</picture>

</details>

## Настройка Inlay Hints

Откройте **Window → Preferences → Java → Editor → Code Minings** и установите флажок **Enable code minings**. Этот переключатель Eclipse управляет одновременно Java Type Hints, Scope End Hints и встроенными подсказками JDT.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/code-minings-settings.png">
  <img src="docs/screenshots/code-minings-settings.png" alt="В верхней части страницы Java → Editor → Code Minings включён флажок Enable code minings.">
</picture>

Для **настройки оформления** откройте **Window → Preferences → Kigo → Inlay Hints**. В строке поиска достаточно набрать `inlay`. Настройки действуют на Java Type Hints и Scope End Hints во всём рабочем пространстве. Встроенные подсказки JDT сохраняют свой стиль.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/dark/inlay-hints-settings.png">
  <img src="docs/screenshots/inlay-hints-settings.png" alt="Страница Kigo → Inlay Hints с автоматическими цветами, непрозрачностью 14%, радиусом и отступом 4 px. Внизу видны образцы обоих видов подсказок.">
</picture>

| Параметр | По умолчанию | Как настроить |
|---|---|---|
| **Use editor colors** | Включён | Автоматически подбирает цвета по теме редактора. Снимите флажок, чтобы выбрать их вручную |
| **Text color** | `#3C4B60` | Цвет текста в ручном режиме |
| **Background color** | `#2F69B3` | Цвет фона в ручном режиме до применения непрозрачности |
| **Background opacity (%)** | 14% | От 0 до 100%. При 0% остаётся только текст |
| **Corner radius (px)** | 4 px | От 0 до 12 px, максимум половина высоты подсказки. При 0 углы прямые |
| **Horizontal padding (px)** | 4 px | От 0 до 16 px с каждой стороны текста |

В **Preview** сразу видны оба вида подсказок. Укажите 0 в **Corner radius** и 10 в **Horizontal padding**. Нажмите **Apply**, чтобы обновить открытые редакторы. В [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java) у `int[]` и `// main()` появятся прямые углы и широкие поля. Чтобы вернуть исходный вид, нажмите **Restore Defaults**, затем **Apply and Close**.

## Если что-то не работает

| Что видно | Что проверить |
|---|---|
| В меню **Open With** нет **Java Editor** | Для Java-плагинов нужна Eclipse с JDT. В [тестовом запуске](#ручная-проверка-java-type-hints) JDT уже подключён |
| Пропали и типы, и подписи блоков | Откройте `.java` через **Open With → Java Editor** и проверьте [Enable code minings](#настройка-inlay-hints) |
| Нет типа у конкретного выражения | Проверьте **Project → Properties → Java Build Path** и ошибки компиляции. Для цепочки вызовов проверьте, где заканчивается строка |
| В примере не видны концевые пробелы | Проверьте **Text as** в [Annotations](#trailing-whitespace). Действия при сохранении могли удалить пробелы из копии файла |
| Вместо символа Unicode виден квадрат | Выберите шрифт с нужным символом или щёлкните по подсветке, чтобы увидеть исходную запись |

---

**Для разработчиков** · [Сборка](#сборка) · [Покрытие](#покрытие-тестами) · [Стресс-тесты](#стресс-тесты-java-type-hints) · [Разработка в Eclipse](#разработка-в-eclipse) · [Тестовый запуск](#ручная-проверка-java-type-hints) · [Новый плагин](#как-добавить-плагин) · [Версии и CI](#версии-и-ci) · [Журнал изменений](#журнал-изменений)

## Сборка

Установите JDK 21 и укажите его в `JAVA_HOME`. Выполните команду в корне проекта.

```sh
./mvnw clean verify
```

В Windows запустите `mvnw.cmd clean verify`. Wrapper скачает Maven 3.9.11. При первой сборке нужен доступ к Maven Central и download.eclipse.org. Устанавливать Eclipse для сборки не требуется.

[Корневой POM](pom.xml) подключает четыре группы модулей. Каждая группа перечисляет свои проекты и служит для них родительским POM.

| POM | Содержимое |
|---|---|
| [bundles/pom.xml](bundles/pom.xml) | Плагины редактора и общий бандл Editor Support |
| [features/pom.xml](features/pom.xml) | Устанавливаемые фичи |
| [tests/pom.xml](tests/pom.xml) | Тестовые бандлы и общие настройки Bnd и Equinox для тестов |
| [releng/pom.xml](releng/pom.xml) | Целевая платформа и p2-репозиторий |

Профиль `coverage` дополнительно подключает [модуль отчёта](coverage/pom.xml). Проект [examples/test](examples/test) для ручной проверки собирается отдельно.

Tycho использует Bnd для генерации манифестов, собирает бандлы и фичи, запускает JUnit Jupiter в Equinox и создаёт p2-репозиторий. Для тестов SWT нужен графический сеанс. На Linux без рабочего стола запускайте команды через `xvfb-run -a`, как в CI, например `xvfb-run -a ./mvnw -Pcoverage clean verify`. Результаты сборки находятся в `releng/dev.kigo.eclipse.repository/target/`.

- `repository/` — готовый update site. Для публикации скопируйте всё его содержимое на HTTP-сервер.
- `*.zip` — тот же репозиторий для [установки из локального архива](#установка). Скопируйте ZIP за пределы `target/` перед следующей сборкой с `clean`.

## Покрытие тестами

На JDK 21 запустите из корня проекта

```sh
./mvnw -Pcoverage clean verify
```

В Eclipse обновите проект `dev.kigo.eclipse.target` клавишей **F5** и выберите **Run → Run Configurations… → Maven Build → [Test Coverage](releng/dev.kigo.eclipse.target/Test%20Coverage.launch)**. Перед сборкой закройте тестовое окно Java Type Hints, поскольку `clean` удаляет каталог его запуска.

Откройте `coverage/target/site/jacoco-aggregate/index.html` в браузере. В отчёте JaCoCo можно перейти от бандла к пакету, классу и строкам исходного кода. Рядом сохраняются `jacoco.xml` и `jacoco.csv`. Обычная сборка без профиля `coverage` запускает тесты без агента.

Для проверки [порогов покрытия](AGENTS.md#тесты-и-покрытие) выполните два отдельных запуска. Сохраните или просмотрите отчёт после каждого запуска, поскольку следующий `clean` удаляет предыдущий результат.

```sh
# Юнит-тесты
./mvnw -Pcoverage clean verify '-Dtest=*UnitTest'

# Интеграционные тесты
./mvnw -Pcoverage clean verify '-Dtest=*IntegrationTest'
```

Tycho применяет фильтр к каждому тестовому бандлу. Имена классов юнит-тестов должны заканчиваться на `UnitTest`, интеграционных на `IntegrationTest`. Новые классы с этими суффиксами попадают в соответствующий запуск автоматически. По строкам `Tests run` проверьте, какие классы выполнились.

Для проверки одного компонента укажите его тестовый бандл. Например, для String Escape Highlight запустите из корня

```sh
./mvnw -pl :dev.kigo.eclipse.escapes.tests -am clean verify '-Dtest=*UnitTest'
./mvnw -pl :dev.kigo.eclipse.escapes.tests -am clean verify '-Dtest=*IntegrationTest'
```

Для проверки Trailing Whitespace выполните

```sh
./mvnw -pl :dev.kigo.eclipse.whitespace.tests -am clean verify
```

Для отладки доступна [PDE-конфигурация](bundles/dev.kigo.eclipse.whitespace/Trailing%20Whitespace%20%28PDE%29.launch).

Для проверки общих настроек и отрисовки отдельно от остальных плагинов используйте тестовый бандл редактора. Тесты [InlayStyleUnitTest](tests/dev.kigo.eclipse.editor.tests/src/dev/kigo/eclipse/editor/tests/InlayStyleUnitTest.java) и [InlayPreferenceIntegrationTest](tests/dev.kigo.eclipse.editor.tests/src/dev/kigo/eclipse/editor/tests/InlayPreferenceIntegrationTest.java) включены и в общие прогоны.

```sh
./mvnw -pl :dev.kigo.eclipse.editor.tests -am clean verify '-Dtest=*UnitTest'
./mvnw -pl :dev.kigo.eclipse.editor.tests -am clean verify '-Dtest=*IntegrationTest'
```

Юнит-тесты проверяют доменные правила и отдельные адаптеры. Тесты редактора используют виджеты SWT и документы JFace, проверяют диапазоны стилей, отрисовку, клики и отключение слушателей. Интеграционные тесты запускают компилятор JDT, проверяют регистрацию провайдера в Equinox и создают временный Java-проект. [WorkingCopyIntegrationTest](tests/dev.kigo.eclipse.typehints.tests/src/dev/kigo/eclipse/typehints/tests/WorkingCopyIntegrationTest.java) проверяет подсказки JFace при редактировании рабочей копии без сохранения. Для этого теста не требуется окно Eclipse.

Для расчёта покрытия строк используйте столбцы `Missed` и `Lines` в строке `Total` или корневой счётчик `LINE` в XML. Проценты в столбцах `Cov.` HTML-отчёта относятся к инструкциям и ветвям.

При добавлении бандла внесите его в зависимости [coverage/pom.xml](coverage/pom.xml). Для тестового бандла задайте `<scope>test</scope>`, чтобы учесть только данные выполнения. Агент отслеживает пакеты `dev.kigo.eclipse.*`. Для других пакетов дополните список `includes` профиля `coverage` в [корневом POM](pom.xml).

## Стресс-тесты Java Type Hints

Стресс-тесты входят в обычную сборку и в соответствующие раздельные запуски с JaCoCo. Чтобы выполнить только их, запустите на JDK 21 из корня проекта

```sh
./mvnw -pl :dev.kigo.eclipse.typehints.tests -am clean verify '-Dtest=*Stress*Test'
```

В Eclipse можно выбрать [TypeHintsStressIntegrationTest](tests/dev.kigo.eclipse.typehints.tests/src/dev/kigo/eclipse/typehints/tests/TypeHintsStressIntegrationTest.java) или [TypeHintsStressUnitTest](tests/dev.kigo.eclipse.typehints.tests/src/dev/kigo/eclipse/typehints/tests/TypeHintsStressUnitTest.java) и запустить через **Run As → JUnit Plug-in Test**.

Тесты генерируют исходники в памяти и создают временные проекты в тестовом workspace. Отдельно проверяются файл на 21 004 строки, проект из 128 файлов, серия из 100 правок и обработка 50 000 подсказок. [Критерии проверки](SPECIFICATION.md#нагрузочные-сценарии) описывают ожидаемые результаты. Время каждого сценария записывается в атрибут `time` элемента `testcase` в отчётах `tests/dev.kigo.eclipse.typehints.tests/target/surefire-reports/TEST-*Stress*.xml`. Оно включает подготовку данных и проверки.

## Разработка в Eclipse

[Архитектура Java Type Hints](SPECIFICATION.md#компоненты) и [общие компоненты редактора](SPECIFICATION.md#общие-компоненты) описаны в спецификации. Плагины с подсказками используют [InlayMining](bundles/dev.kigo.eclipse.editor/src/dev/kigo/eclipse/editor/inlay/InlayMining.java) из бандла `dev.kigo.eclipse.editor`. Импортируйте его вместе с плагинами.

1. Используйте Eclipse с JDT и PDE, поддерживающим **Bnd Builder** и **Bnd Nature**. Проверено в Eclipse IDE 4.42 с PDE. Добавьте JDK 21 в **Preferences → Java → Installed JREs**.
2. Через **File → Import… → General → Existing Projects into Workspace** выберите корень репозитория, включите **Search for nested projects** и импортируйте все проекты `dev.kigo.eclipse.*` без копирования. Сохраните расположение каталогов относительно корня репозитория, так как Bnd читает общий файл из `releng/`.
3. Откройте [eclipse.target](releng/dev.kigo.eclipse.target/eclipse.target), дождитесь загрузки и нажмите **Set as Active Target Platform**. Если платформа уже была активна, нажмите **Reload** и активируйте её заново. В конфигурацию Eclipse 4.38 с JDT добавлены четыре бандла аннотаций OSGi для Bnd. Включите **Project → Build Automatically** и дождитесь завершения сборки. После перехода со старого формата обновите проекты клавишей **F5** и выполните **Project → Clean…**. При ручной сборке повторите **Build All**, если на первом проходе JDT ещё не увидел сгенерированные манифесты.
4. Для отладки выберите **Debug → Debug Configurations… → Eclipse Application → Java Type Hints (PDE)**. [PDE-конфигурация](bundles/dev.kigo.eclipse.typehints/Java%20Type%20Hints%20%28PDE%29.launch) использует активную платформу и импортированные проекты. Проверьте наличие `org.eclipse.jdt.ui` и `dev.kigo.eclipse.typehints` на вкладке **Plug-ins**.
5. Для отдельного теста выберите [JdtTypeHintsIntegrationTest](tests/dev.kigo.eclipse.typehints.tests/src/dev/kigo/eclipse/typehints/tests/JdtTypeHintsIntegrationTest.java) и **Run As → JUnit Plug-in Test**.

## Ручная проверка Java Type Hints

Закройте предыдущую тестовую Eclipse, если она занимает `runtime-New_configuration`. Основную IDE можно оставить открытой.

- **Из Eclipse с m2e** обновите проект `dev.kigo.eclipse.target` клавишей **F5** и выберите **Run → Run Configurations… → Maven Build → Java Type Hints**. [Конфигурация](releng/dev.kigo.eclipse.target/Java%20Type%20Hints.launch) использует `runtime-New_configuration` рядом с основным workspace.
- **Из корня репозитория** выполните `./mvnw -Prun-type-hints -DskipTests verify` на JDK 21. По умолчанию откроется `~/eclipse-workspaces/runtime-New_configuration`. Для другого пути добавьте `-Dtypehints.workspace=/путь/к/workspace`.

В обоих случаях Tycho собирает все шесть [плагинов редактора](#оформление-кода), затем запускает Eclipse 4.38 с Java Development Tools. Состав запуска не зависит от загруженной в основной IDE целевой платформы. При первом запуске Tycho скачивает компоненты JDT. Сборка завершится после закрытия тестового окна.

1. В запущенной тестовой Eclipse откройте проект `test`. Если рабочее пространство новое, импортируйте [examples/test](examples/test) через **File → Import… → General → Existing Projects into Workspace** с флажком **Copy projects into workspace**.
2. Нажмите **Ctrl+Shift+R**, введите `TypeHintsDemo.java` и откройте [пример](examples/test/src/main/java/dev/kigo/example/TypeHintsDemo.java). В методе `copy` должны появиться `List<T>` после `a` и `Stream<T>` после `list.stream()`. У `int count` и завершающего `.toList()` подсказок нет.
3. В методе `main` поместите `words.stream().map(String::length)` на одну строку, оставив `.toList()` на следующей. В конце первой строки должен остаться только тип `Stream<Integer>` после `.map(String::length)`. Подсказка у `lengths` сохранится.
4. Замените `new int[]` на `new long[]`. Подсказка у `numbers` должна обновиться до `long[]` ещё до сохранения.
5. Чтобы проверить вывод программы, запустите [TypeHintsDemo.launch](examples/test/TypeHintsDemo.launch) в проекте `test`. Для просмотра подсказок запускать `main` не требуется.
6. Откройте [TypeNavigationDemo.java](examples/test/src/main/java/dev/kigo/example/TypeNavigationDemo.java). Удерживая **Ctrl**, щёлкните по `Order` в подсказке у `index`. Редактор должен выделить объявление записи `Order`. У `pairs` по очереди выберите два имени `Item`. Первое ведёт в `Left`, второе в `Right`. В подсказке `Stream<Key>` в конце строки можно перейти к `Key`.

## Как добавить плагин

В Maven каждый бандл и каждая фича имеют собственный `pom.xml`. PDE использует те же инструкции Bnd, что и Tycho. Для импорта из исходников предварительная сборка Maven не требуется.

1. Создайте проект в `bundles/<id>/` по образцу [Editor Support](bundles/dev.kigo.eclipse.editor). Сохраните `org.eclipse.pde.BndNature` и `org.eclipse.pde.BndBuilder` в `.project`. Включите модуль в [bundles/pom.xml](bundles/pom.xml). Имя каталога, проекта, Maven-артефакта и `Bundle-SymbolicName` должны совпадать.
2. В `pde.bnd` подключите [общие инструкции](releng/common.bnd), укажите `Bundle-Version: 0.0.0.qualifier`, зависимости в `Require-Bundle` и экспорт через `-exportcontents`. Оставляйте `Require-Bundle` на одной строке для предварительного чтения Tycho 4. Для зависимостей между нашими бандлами добавьте в POM зависимость `provided` версии `${project.version}`. Тогда `-pl … -am` соберёт и нужные модули.
3. Для расширений задайте `singleton:=true` и `-includeresource: plugin.xml` в Bnd и включите XML в `bin.includes` файла `build.properties`. Проверьте появление `plugin.xml` и `META-INF/MANIFEST.MF` в `bin/` после сборки Eclipse и в `target/classes/` после Maven. Эти копии генерируются.
4. Включите бандл в [feature.xml](features/dev.kigo.eclipse.typehints.feature/feature.xml) с версией ссылки `0.0.0`. Новую фичу с упаковкой `eclipse-feature` зарегистрируйте в [features/pom.xml](features/pom.xml) и [category.xml](releng/dev.kigo.eclipse.repository/category.xml).
5. Добавьте тестовый проект с упаковкой `eclipse-test-plugin` в [tests/pom.xml](tests/pom.xml) по образцу [тестового бандла](tests/dev.kigo.eclipse.typehints.tests). Родитель подключает Bnd и настраивает Equinox на загрузку сгенерированного манифеста. Включите оба модуля в [coverage/pom.xml](coverage/pom.xml), затем выполните `./mvnw -Pcoverage clean verify`.

## Версии и CI

### Смена номера

Единственный номер выпуска хранится в [`.mvn/maven.config`](.mvn/maven.config). Например, для следующего исправления после 1.1.0 измените одну строку

```properties
-Drevision=1.1.1-SNAPSHOT
```

Maven наследует `${revision}` через родительские POM. Bnd читает тот же файл через [common.bnd](releng/common.bnd) и получает `1.1.1.qualifier`. Меняйте номер в файле, чтобы PDE и Maven видели одно значение. После изменения выполните **Project → Clean…** в Eclipse и `./mvnw -Pcoverage clean verify` в корне. Для новой совместимой функции увеличьте MINOR, для несовместимого изменения увеличьте MAJOR и сбросьте младшие компоненты.

В исходных `pde.bnd` и `feature.xml` остаётся служебная версия `0.0.0.qualifier`. При проверке до генерации Tycho 4 может предупредить о несовпадении с Maven. Поэтому `tycho.strictVersions=false`, а CI проверяет наследование, сгенерированные манифесты и фактические версии в p2. [Спецификация](SPECIFICATION.md#версии-и-обновление-через-p2) описывает порядок обновления.

Диапазоны `Require-Bundle` описывают совместимость API. При использовании нового API увеличьте нижнюю границу, при смене основной версии пересмотрите и верхнюю. Перед сборкой 2.x, например, зависимость от общего бандла 2.x должна разрешать версию 2.0.0. В ссылках на плагины внутри фич и в категориях оставляйте `0.0.0`. У [демонстрационного проекта](examples/test/pom.xml), [Tycho](.mvn/maven.config) и [целевой платформы](releng/dev.kigo.eclipse.target/eclipse.target) собственные версии.

### Сборка и выпуск

| Назначение | Команда | Пример ZIP |
|---|---|---|
| Разработка | `./mvnw -Pcoverage clean verify` | `kigo-eclipse-plugins-1.1.0.20261226091631323.zip` |
| Стабильный p2-релиз | `./mvnw -Pcoverage,release clean verify` | `kigo-eclipse-plugins-1.1.0.release.zip` |

ZIP создаётся в `releng/dev.kigo.eclipse.repository/target/`. Скопируйте нужный архив перед следующей чистой сборкой. Закройте запущенную тестовую Eclipse перед `clean`.

В разработке Tycho подставляет время начала сборки в UTC вплоть до миллисекунд. Для p2-релиза профиль `release` подставляет постоянный квалификатор `release`, который сортируется после всех числовых сборок той же версии. Maven-координаты исходников сохраняют суффикс `-SNAPSHOT`. После выпуска увеличьте номер перед следующим изменением. Eclipse считает два архива с одинаковой полной версией одной поставкой.

Для обновления из нового архива следуйте [инструкции по установке](#установка).

### Журнал изменений

[git-cliff](cliff.toml) собирает журнал из истории текущей ветки. Теги вида `v1.1.0` разделяют выпуски. Записи после последнего тега попадают в раздел «Ещё не выпущено». Служебные коммиты слияния пропускаются. Для полной истории нужны все коммиты и теги.

Оформляйте каждое изменение отдельным коммитом по [правилам проекта](AGENTS.md#коммиты-и-журнал-изменений). Тип задаёт раздел журнала, область указывает компонент. Заголовок и описание читают пользователи. Например, сообщение об исправлении может выглядеть так

```text
fix(typehints): подсказки выровнены по базовой линии кода

При смешении шрифтов подпись смещалась к нижнему краю строки.
Теперь тип остаётся на уровне выражения и при переносе строки.
```

Для несовместимого изменения используйте заголовок вида `feat(editor)!: изменён формат настроек`. После описания отделите пустой строкой инструкцию по миграции с префиксом `BREAKING CHANGE: `. При squash сохраните заголовок и описание в итоговом коммите.

Запустите из корня проекта с установленным npm

```sh
# Сформировать полный журнал
npx --yes git-cliff@2.14.2 --offline --no-exec -o CHANGELOG.md

# Посмотреть только изменения после последнего тега
npx --yes git-cliff@2.14.2 --offline --no-exec --unreleased
```

При первом запуске npm загрузит git-cliff. Если он уже установлен, замените `npx --yes git-cliff@2.14.2` на `git cliff`. Флаг `--offline` отключает запросы git-cliff к удалённым сервисам. Журнал создаётся локально и не коммитится. CI [проверяет шаблон](.github/tests/test_changelog.py) на временном репозитории и сохраняет `CHANGELOG.md` как артефакт `changelog`. Неподдерживаемый тип, отсутствие области, тела сообщения или инструкции для изменения с `!` приводят к ошибке генерации.

### Проверка в CI

[GitHub Actions](.github/workflows/build.yml) собирает релиз по тегу вида `v1.1.0` и отклоняет тег с другим номером. Обычные push, pull request и ручные запуски на ветках создают сборку разработки. В артефактах сохраняются `jacoco-coverage` и архив с полной версией p2. Для установки извлеките внутренний ZIP из архивного файла GitHub Actions. Публикация и подпись плагинов не настроены.

[Тесты версий](.github/tests/test_versioning.py) можно запустить отдельно на Python 3.9+ без дополнительных библиотек. Первый тестовый класс проверяет структуру модулей, наследование версии и зависимости отчёта покрытия. Второй проверяет манифесты Bnd, ресурсы расширений, точный состав ZIP, версии внутри JAR и диапазоны обновления p2. Для проверки релиза задайте переменную окружения `RELEASE_TAG` равной тегу, например `v1.1.0`. Для сборки разработки оставьте её пустой.

```sh
python3 .github/tests/test_versioning.py VersionUnitTest
# После чистой сборки соответствующего профиля
python3 .github/tests/test_versioning.py VersionIntegrationTest
```
