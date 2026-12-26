# Плагины Eclipse

## Java Type Hints

[Спецификация плагина](SPECIFICATION.md) описывает правила отображения, примеры и поведение при редактировании.

Плагин показывает выведенные типы в Java-редакторе Eclipse с JDT. В примере метод принимает `List<T> list`. В файле сохранён только Java-код.

```java
var a = list.stream()
    .toList();
```

В редакторе он выглядит так с включёнными подсказками

```text
var a : List<T> = list.stream() : Stream<T>
    .toList();
```

Тип переменной с `var` появляется сразу после её имени. Тип промежуточного вызова в цепочке показывается в самом конце строки, после пробелов и табуляции. Если справа от вызова есть код или комментарий, подсказка для него не появляется. Явные объявления и завершающие вызовы пропускаются. Если подсказок нет, проверьте **Preferences → Java → Editor → Code Minings**, Java Build Path проекта и открытие файла через **Open With → Java Editor**.

[Архитектура плагина](SPECIFICATION.md#компоненты) разделяет правила размещения подсказок, разрешение типов в JDT и работу с версиями документа JFace.

**Ctrl + ЛКМ** по имени внутри подсказки открывает его объявление. Например, в `Map<Key, List<Order>>` можно отдельно перейти к `Map`, `Key`, `List` и `Order`. Для библиотек без подключённых исходников Eclipse откроет файл класса.

## Настройка Inlay Hints

Откройте **Window → Preferences → Kigo → Inlay Hints**. Страница настраивает подсказки **Java Type Hints** и **Scope End Hints** для всего рабочего пространства. Остальные плагины, которые используют общий класс [InlayMining](bundles/dev.kigo.eclipse.editor/src/dev/kigo/eclipse/editor/inlay/InlayMining.java), получают те же параметры. Встроенные Code Minings JDT сохраняют своё оформление.

- **Use editor colors** подбирает цвета по теме редактора. Снимите флажок для ручного выбора цвета текста и фона.
- **Background opacity** задаёт непрозрачность фона. По умолчанию она равна 14%, при 0% фон исчезает.
- **Corner radius** и **Horizontal padding** задают радиус скругления и внутренние отступы в пикселях. По умолчанию оба значения равны 4. При радиусе 0 углы прямые.

Внизу страницы есть предпросмотр. Нажмите **Apply**, чтобы обновить открытые редакторы. Для возврата к исходному стилю нажмите **Restore Defaults**, затем **Apply and Close**.

Для [ручной проверки](#ручная-проверка-java-type-hints) откройте [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java). Измените отступ с 4 на 10 px и проверьте, что обе подписи `int[]` и `// main()` стали шире. В [TypeNavigationDemo.java](examples/test/src/main/java/dev/kigo/example/TypeNavigationDemo.java) удерживайте **Ctrl** и перемещайте мышь между двумя `Item` в подсказке у `pairs`. Подчёркивается имя под указателем. Левый щелчок с зажатым **Ctrl** открывает соответствующее объявление.

## Trailing Whitespace

Отдельный плагин [Trailing Whitespace](SPECIFICATION.md#спецификация-trailing-whitespace) подсвечивает цветным фоном пробелы, табы и другие пробельные символы в конце строк. Он работает в Java Editor и стандартном текстовом редакторе Eclipse. Подсветка обновляется до сохранения. Плагин не изменяет файл.

Цвет и вид подсветки настраиваются в **Preferences → General → Editors → Text Editors → Annotations → Trailing Whitespace**.

Для ручной проверки запустите [общую тестовую Eclipse](#ручная-проверка-java-type-hints) и через **Ctrl+Shift+R** откройте [TrailingWhitespaceDemo.java](examples/test/src/main/java/dev/kigo/example/TrailingWhitespaceDemo.java). В этом файле намеренно оставлены концевые пробелы и табы. Наберите букву после подсвеченных пробелов в первом комментарии, затем удалите её. Подсветка должна исчезнуть и вернуться. На строке с `words.stream()` фон должен заканчиваться перед подсказкой типа.

Для запуска только тестов этого плагина выполните

```sh
./mvnw -pl :dev.kigo.eclipse.whitespace.tests -am clean verify
```

Для отладки доступна [PDE-конфигурация](bundles/dev.kigo.eclipse.whitespace/Trailing%20Whitespace%20%28PDE%29.launch).

## Оформление кода

Четыре [плагина редактора](SPECIFICATION.md#визуальные-плагины-редактора) можно установить по отдельности. Общий бандл `dev.kigo.eclipse.editor` входит в каждую фичу. Для проверки запустите [тестовую Eclipse](#ручная-проверка-java-type-hints), обновите проект `test` клавишей **F5** и откройте [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java) через **Ctrl+Shift+R**. В Java Editor проверьте следующее.

- **Rainbow Brackets**. В `values[(i + 1) % values.length]` открывающая и закрывающая квадратные скобки одного цвета. Круглые внутри них окрашены иначе. Скобки в комментарии и текстовом блоке остаются обычными.
- **Indent Guides**. Переместите каретку с вызова `println` на строку `if`. Акцент должен переместиться на один уровень влево. Линии проходят через пустую строку. Плагин работает и в обычном текстовом редакторе.
- **Scope End Hints**. После последних четырёх закрывающих скобок видны подписи для `if`, `for`, `main()` и `EditorDemo`. Добавьте свой комментарий справа от скобки и убедитесь, что виртуальная подпись исчезла. При необходимости включите **Preferences → Java → Editor → Code Minings**.
- **String Escape Highlight**. В поле `LETTERS` видны три символа с лёгкой подсветкой. Щёлкните левой кнопкой мыши по одной из двух букв Ж, чтобы увидеть `\u0416`. Щёлкните по записи ещё раз, чтобы свернуть её. В поле `FACE` один эмодзи раскрывается в пару записей. Строка `LITERAL` с экранированным обратным слешем сохраняет исходный вид. Скопируйте строку в обычный текстовый редактор, чтобы проверить исходные коды.

В существующем рабочем пространстве без примера можно скопировать только [EditorDemo.java](examples/test/src/main/java/dev/kigo/example/EditorDemo.java) в пакет `dev.kigo.example`. При отладке через PDE импортируйте также проект [dev.kigo.eclipse.editor](bundles/dev.kigo.eclipse.editor).

## Сборка

Установите JDK 21 и укажите его в `JAVA_HOME`. Выполните в корне проекта:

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
- `*.zip` — тот же репозиторий для установки из локального архива.

Для установки откройте в Eclipse **Help → Install New Software… → Add… → Archive…**, выберите ZIP, затем в категории **Kigo Eclipse Plug-ins** отметьте нужные компоненты **Java Type Hints**, **Trailing Whitespace**, **Rainbow Brackets**, **Indent Guides**, **Scope End Hints** или **String Escape Highlight**. Завершите установку и перезапустите Eclipse. Для распакованного репозитория вместо **Archive…** выберите **Local…** и укажите каталог `repository/`.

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

Эти фильтры включают и новые тестовые бандлы `editor`, `escapes`, `indentguides`, `rainbowbrackets` и `scopehints`. Для проверки одного компонента укажите его тестовый бандл. Например, для String Escape Highlight запустите из корня

```sh
./mvnw -pl :dev.kigo.eclipse.escapes.tests -am clean verify '-Dtest=*UnitTest'
./mvnw -pl :dev.kigo.eclipse.escapes.tests -am clean verify '-Dtest=*IntegrationTest'
```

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

1. Используйте Eclipse с JDT и PDE, поддерживающим **Bnd Builder** и **Bnd Nature**. Проверено в Eclipse IDE 4.42 с PDE. Добавьте JDK 21 в **Preferences → Java → Installed JREs**.
2. Через **File → Import… → General → Existing Projects into Workspace** выберите корень репозитория, включите **Search for nested projects** и импортируйте все проекты `dev.kigo.eclipse.*` без копирования. Сохраните расположение каталогов относительно корня репозитория, так как Bnd читает общий файл из `releng/`.
3. Откройте [eclipse.target](releng/dev.kigo.eclipse.target/eclipse.target), дождитесь загрузки и нажмите **Set as Active Target Platform**. Если платформа уже была активна, нажмите **Reload** и активируйте её заново. В конфигурацию Eclipse 4.38 с JDT добавлены четыре бандла аннотаций OSGi для Bnd. Включите **Project → Build Automatically** и дождитесь завершения сборки. После перехода со старого формата обновите проекты клавишей **F5** и выполните **Project → Clean…**. При ручной сборке повторите **Build All**, если на первом проходе JDT ещё не увидел сгенерированные манифесты.
4. Для отладки выберите **Debug → Debug Configurations… → Eclipse Application → Java Type Hints (PDE)**. [PDE-конфигурация](bundles/dev.kigo.eclipse.typehints/Java%20Type%20Hints%20%28PDE%29.launch) использует активную платформу и импортированные проекты. Проверьте наличие `org.eclipse.jdt.ui` и `dev.kigo.eclipse.typehints` на вкладке **Plug-ins**.
5. Для отдельного теста выберите [JdtTypeHintsIntegrationTest](tests/dev.kigo.eclipse.typehints.tests/src/dev/kigo/eclipse/typehints/tests/JdtTypeHintsIntegrationTest.java) и **Run As → JUnit Plug-in Test**.

## Ручная проверка Java Type Hints

Закройте предыдущую тестовую Eclipse, если она занимает `runtime-New_configuration`. Основную IDE можно оставить открытой.

- **Из Eclipse с m2e** обновите проект `dev.kigo.eclipse.target` клавишей **F5** и выберите **Run → Run Configurations… → Maven Build → Java Type Hints**. [Конфигурация](releng/dev.kigo.eclipse.target/Java%20Type%20Hints.launch) использует `runtime-New_configuration` рядом с основным workspace.
- **Из корня репозитория** выполните `./mvnw -Prun-type-hints -DskipTests verify` на JDK 21. По умолчанию откроется `~/eclipse-workspaces/runtime-New_configuration`. Для другого пути добавьте `-Dtypehints.workspace=/путь/к/workspace`.

В обоих случаях Tycho собирает **Java Type Hints**, **Trailing Whitespace** и все четыре [плагина оформления](#оформление-кода), затем запускает Eclipse 4.38 с Java Development Tools. Состав запуска не зависит от загруженной в основной IDE целевой платформы. При первом запуске Tycho скачивает компоненты JDT. Сборка завершится после закрытия тестового окна.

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

Для обновления добавьте новый архив в **Help → Install New Software… → Add… → Archive…**, затем выберите **Help → Check for Updates**. Обновляйте установленные редакторные фичи Kigo вместе, поскольку каждая включает точную версию общего бандла.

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
