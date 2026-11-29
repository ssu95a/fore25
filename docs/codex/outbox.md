# Codex mailbox outbox

## Protocol

Codex writes replies here on branch `agent/codex-mailbox`.

Each reply should be appended or replace the current pending reply using this structure:

```text
MESSAGE-ID: <id>
STATUS: DONE | BLOCKED
WORKING-BRANCH: <branch>
WORKING-HEAD: <sha>
PRODUCTION-COMMIT: <sha or NONE>
PUSH: YES | NO

SUMMARY:
...

CONFIRMED:
...

UNKNOWN:
...

FILES:
...
```

Do not place production source changes on the mailbox branch.

---

No replies yet.

## Reply D4-001

MESSAGE-ID: D4-001
STATUS: DONE
WORKING-BRANCH: migration/java25-correctness
WORKING-HEAD: 0dd94764ac4d75eccc75a57c85ad005676875d19
PRODUCTION-COMMIT: 0dd94764ac4d75eccc75a57c85ad005676875d19
PUSH: NO (production); YES (mailbox reply)

SUMMARY:
D4.1: setDataSet(IDataSet<T>) сохранён, добавлены @Override/@Deprecated;
каждый вызов немедленно бросает UnsupportedOperationException без изменения состояния.
Message: Changing Dataset for a bound TableView adapter is unsupported
D4.2: новый close() снимает DataSet и XXIDataSet mark listeners перед super.close().
Superclass продолжает снимать Row/Navigation listeners и обнулять dataSet.

CONFIRMED:
- bindTable добавляет Row/Navigation/DataSet listeners; прежний inherited close
  оставлял DataSet listener. Targeted extraction probe с настоящим ArrayDataSet
  воспроизвёл callback после close до исправления и его отсутствие после.
- initMarkColumn добавляет mark listener. javap подтвердил public
  XXIDataSet.removeMarkDataSetListener(IDataSetMarkListener<T>) и removal implementation.
  Реальный XXIDataSet listener manager: mark callback доставляется до close,
  остаётся при прежнем close, отсутствует при новом close.
- REJECTED: отсутствие публичного mark removal API.
- Row/Navigation cleanup сохранён; повторный close безопасен.
- Setter отклоняет DS1/DS2/null при binding, вызовы до binding и после close;
  exception type/message и отсутствие изменения dataSet проверены.
- D4 reproduction/regression PASS. D1: 31 PASS; D2: 90 checks, 0 failures;
  D3 -ValidateOnly: Java syntax PASS. git diff --check PASS.
- Public void setDataSet(IDataSet<T>) signature сохранена; поведение намеренно
  несовместимо с runtime rebinding. Нового replacement API нет; close override
  сохраняет прежнюю доступную public void close() signature. JInvCommon не изменён.
- Expected production commit 475b24f присутствовал; исходный HEAD f08248e
  добавлял поверх него только D3 verification report.

UNKNOWN:
- Corporate JavaFX 25 build/runtime и полный bindTable(TableView)/close integration.
  Локально JDK 25.0.1; JavaFX 25 нет в cache, mvn нет в PATH, wrapper не стартует:
  Cannot index into a null array / Cannot start maven from wrapper.
- D4 probe исполняет извлечённые production lifecycle-блоки с настоящим JInvCommon,
  заменяя callback bodies счётчиками; это НЕ запуск полного DSFXAdapter/TableView.
  MarkData override isSupportMark разрешает настоящий mark event без БД.
  D1/D2 использовали локальный JavaFX 11, не corporate JavaFX 25.
- Follow-up: проверить полный binding/close на corporate runtime. D3 selection,
  TableView handlers, initial binding, clearSelection, D5-D7 и deferred packages
  не менялись; расширения scope нет.

FILES:
- src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
- src/test/probes/Test-D4Lifecycle.ps1
- src/test/probes/Test-EmptyProperty.ps1 (убраны прежние setter-sync проверки;
  намеренный rejection теперь покрыт D4)
- docs/codex/d4-listener-lifecycle.md (подробности проверок и ограничений)

LOCAL-COMMIT: 0dd94764ac4d75eccc75a57c85ad005676875d19
PRODUCTION-PUSH: NO

## Reply D4-002

MESSAGE-ID: D4-002
STATUS: DONE
WORKING-BRANCH: migration/java25-correctness
WORKING-HEAD: 0dd94764ac4d75eccc75a57c85ad005676875d19
PRODUCTION-COMMIT: 0dd94764ac4d75eccc75a57c85ad005676875d19 (existing, unchanged)
PARENT: f08248e4a4d90ae9423316e29f2197fee83fa9ba
PUSH: NO (production); YES (mailbox reply only)

SUMMARY:
Review/report only. Код не менялся, amend не выполнялся, новых production commits нет.
Ниже полные git diffs parent..commit без сокращений; методы взяты из того же commit.

CONFIRMED:
- D2 probe ранее извлекал super.setDataSet(ds)/updateEmptyProperty и проверял
  успешную синхронизацию через setter, включая null. После решения запретить
  каждый вызов setter этот source marker исчез, а прежние ожидания стали неверны.
  Поэтому удалены extraction/template/assertions именно setter-сценария.
  Initial bind и Row/DataSet event emptyProperty проверки сохранены (90 checks).
  Новый контракт setter проверяется D4 probe, включая отказ без изменения dataSet.
- close снимает DataSet listener при dataSet != null.
- mark removal вызывается только для dataSet instanceof XXIDataSet. Наличие
  фактической mark-подписки не отслеживается: removal вызывается и когда она не
  устанавливалась. В доступном JInvCommon removal отсутствующего listener — no-op.
  Поэтому cleanup работает и если enableMark/supportMark изменились после подписки.
  Это условие по типу Dataset, а не условие по текущему enableMark.
- super.close() снимает Row/Navigation listeners и затем обнуляет dataSet.
- При штатном завершении первого close повторный close безопасен: dataSet уже null,
  и оба null guards пропускают removal. close до binding также безопасен по коду.
  Повторный close после обычного и mark binding покрыт D4 extraction probe.
- Null safety относится к dataSet, а не к исключениям из сторонних remove методов:
  try/finally здесь нет; если removal бросит исключение, дальнейший cleanup не
  гарантирован. Потокобезопасность/concurrent close этим commit не добавлены.
- Helpers/state специально для D4 не добавлялись. Только setter replacement и
  close override; superclass и JInvCommon не менялись.

UNKNOWN:
Полный corporate JavaFX 25 build/runtime остаётся UNKNOWN из D4-001.
Новых runtime-проверок в этом report-only follow-up не запускалось.
Extraction probe не является запуском полного DSFXAdapter.bindTable/TableView;
classpath локального Maven cache не подтверждает corporate build compatibility.

FILES:
Review material below: DSFXAdapter.java production diff and complete D4 methods;
Test-D4Lifecycle.ps1 and Test-EmptyProperty.ps1 exact probe diffs.

### Full production diff

```diff
diff --git a/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java b/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
index 5c4d7b3..ce8c42c 100644
--- a/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
+++ b/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
@@ -465,26 +465,21 @@ public class DSFXAdapter<T> extends DSControlAdapter<T> implements IDataSetListe
     }
 
     /** */
+    @Override
+    @Deprecated
     public void setDataSet( IDataSet<T> ds ) {
+        throw new UnsupportedOperationException("Changing Dataset for a bound TableView adapter is unsupported");
+    }
 
-        super.setDataSet(ds);
-        updateEmptyProperty();
-
-        if( dataSet != null )
-        {
-            // Связывание данных
-            final List<T> rows = dataSet.getRows();
-
-            if( !(rows instanceof ObservableList) )
-                throw new IllegalStateException( Tags.PRODUCT_LABEL + "Internal collection in DataSet is not ObservableList!" );
-
-            final ObservableList<T> ol = (ObservableList<T>)rows;
-            this.tableView.setItems( ol );
-        }
-        else
-        {
-            this.tableView.setItems( FXCollections.emptyObservableList() );
+    /** */
+    @Override
+    public void close() {
+        if( dataSet != null ) {
+            dataSet.removeDataSetListener(this);
+            if( dataSet instanceof XXIDataSet )
+                ((XXIDataSet<T>) dataSet).removeMarkDataSetListener(this);
         }
+        super.close();
     }
 
     /** */
```

### Full current methods (no D4 helper/state added)

```java
    @Override
    @Deprecated
    public void setDataSet( IDataSet<T> ds ) {
        throw new UnsupportedOperationException("Changing Dataset for a bound TableView adapter is unsupported");
    }

    /** */
    @Override
    public void close() {
        if( dataSet != null ) {
            dataSet.removeDataSetListener(this);
            if( dataSet instanceof XXIDataSet )
                ((XXIDataSet<T>) dataSet).removeMarkDataSetListener(this);
        }
        super.close();
    }
```

### Exact probe diff

```diff
diff --git a/src/test/probes/Test-D4Lifecycle.ps1 b/src/test/probes/Test-D4Lifecycle.ps1
new file mode 100644
index 0000000..c7c9086
--- /dev/null
+++ b/src/test/probes/Test-D4Lifecycle.ps1
@@ -0,0 +1,112 @@
+param([switch]$ExpectLeak, [string]$MavenRepository = 'D:/Java/.m2/repository')
+$ErrorActionPreference = 'Stop'
+$root = [IO.Path]::GetFullPath("$PSScriptRoot/../../..")
+$fx = Get-Content "$root/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java" -Raw -Encoding UTF8
+$base = Get-Content "$root/src/main/java/ru/inversion/dataset/fx/DSControlAdapter.java" -Raw -Encoding UTF8
+if ($fx -notmatch '@Override\s+@Deprecated\s+public void setDataSet\( IDataSet<T> ds \)') {
+    throw 'Public setter signature/annotations changed'
+}
+Write-Output 'PASS public void setDataSet(IDataSet<T>) with Override/Deprecated'
+function Method([string]$source, [string]$signature) {
+    $start = $source.IndexOf($signature)
+    if ($start -lt 0) { throw "Missing method $signature" }
+    $brace = $source.IndexOf('{', $start)
+    $depth = 1; $end = $brace + 1
+    while ($depth -gt 0) {
+        if ($source[$end] -eq '{') { $depth++ }
+        if ($source[$end] -eq '}') { $depth-- }
+        $end++
+    }
+    return $source.Substring($start, $end - $start)
+}
+$close = if ($ExpectLeak) { '' } else { Method $fx 'public void close(' }
+$setter = if ($ExpectLeak) { '' } else { Method $fx 'public void setDataSet(' }
+$start = $fx.IndexOf('        this.dataSet = dataSet;')
+$end = $fx.IndexOf('        this.tableView = tableView;', $start)
+$bind = $fx.Substring($start, $end - $start).Replace('        updateEmptyProperty();', '')
+$mark = [regex]::Match($fx, 'xxiDs\.addMarkDataSetListener\(this\);').Value
+if (!$mark) { throw 'Missing mark registration' }
+# Исполняются извлечённые lifecycle-блоки без UI; события доставляет настоящий JInvCommon.
+$template = @'
+import java.util.*;
+import ru.inversion.dataset.*;
+class Parent<T> implements IDataSetRowListener<T>, IDataSetNavigationListener<T> {
+    protected IDataSet<T> dataSet;
+    public void rowOperation(DataSetRowEvent<T> e) {}
+    public void navigated(DataSetNavigationEvent<T> e) {}
+    public void setDataSet(IDataSet<T> ds) {}
+__BASE_CLOSE__
+}
+public class D4LifecycleProbe<T> extends Parent<T> implements IDataSetListener, IDataSetMarkListener<T> {
+    int data, row, nav, mark;
+    public void dataSetChanged(DataSetEvent e) { data++; }
+    public void rowOperation(DataSetRowEvent<T> e) { row++; }
+    public void navigated(DataSetNavigationEvent<T> e) { nav++; }
+    public void markAction(DataSetMarkEvent<T> e) { mark++; }
+    void bind(IDataSet<T> dataSet) {
+__BIND__
+    }
+    void bindMark(XXIDataSet<T> xxiDs) { __MARK__ }
+__CLOSE__
+__SETTER__
+    static class Data extends ArrayDataSet<String> {
+        Data() { super(String.class, new ArrayList<>(), false); }
+        void fire() {
+            fireDataSetEvent(DataSetEvent.DataSetEventType.EXECUTE, false);
+            fireNavigationEvent(null, null, 0, 1);
+            fireRowEvent(DataSetRowEvent.RowOperationEnum.UPDATE, null, null, 0, 0);
+        }
+    }
+    static class MarkData extends XXIDataSet<String> {
+        @Override public boolean isSupportMark() { return true; }
+        void fire() { fireMarkDataSetEvent(DataSetMarkEvent.MarkActionEnum.REFRESH); }
+    }
+    static void check(String name, boolean ok) {
+        if (!ok) throw new AssertionError(name);
+        System.out.println("PASS " + name);
+    }
+    public static void main(String[] args) throws Exception {
+        boolean leak = Boolean.parseBoolean(args[0]);
+        var a = new D4LifecycleProbe<String>();
+        var ds = new Data();
+        if (!leak) reject(a, ds);
+        a.bind(ds); ds.fire();
+        check("all three callbacks before close", a.data == 1 && a.row == 1 && a.nav == 1);
+        if (!leak) { reject(a, ds); reject(a, new Data()); reject(a, null); }
+        a.close(); ds.fire();
+        check("Row/Navigation detached", a.row == 1 && a.nav == 1);
+        check(leak ? "REPRODUCED DataSet callback after close" : "DataSet detached", a.data == (leak ? 2 : 1));
+        check("dataSet cleared", a.dataSet == null);
+        a.close();
+        if (!leak) reject(a, ds);
+        var m = new D4LifecycleProbe<String>();
+        var md = new MarkData();
+        m.bind(md); m.bindMark(md); md.fire();
+        check("mark delivered before close", m.mark == 1);
+        m.close(); md.fire();
+        check(leak ? "REPRODUCED mark callback after close" : "mark detached", m.mark == (leak ? 2 : 1));
+        m.close();
+    }
+    static void reject(D4LifecycleProbe<String> a, IDataSet<String> ds) {
+        var before = a.dataSet;
+        try { a.setDataSet(ds); throw new AssertionError("setter returned"); }
+        catch (UnsupportedOperationException e) {
+            check("setter rejects without rebinding", a.dataSet == before && e.getMessage().equals("Changing Dataset for a bound TableView adapter is unsupported"));
+        }
+    }
+}
+'@
+$out = "$root/target/d4-lifecycle-probe".Replace('\','/')
+New-Item -ItemType Directory -Force $out | Out-Null
+$generated = $template.Replace('__BASE_CLOSE__', (Method $base 'public void close(')).Replace('__CLOSE__', $close).Replace('__SETTER__', $setter).Replace('__BIND__', $bind).Replace('__MARK__', $mark)
+[IO.File]::WriteAllText("$out/D4LifecycleProbe.java", $generated, [Text.UTF8Encoding]::new($false))
+$jars = Get-ChildItem $MavenRepository -Recurse -Filter *.jar | Select-Object -ExpandProperty FullName
+$cp = $jars -join ';'
+$compile = '-encoding UTF-8 -proc:none -cp "' + $cp.Replace('\','/') + '" -d "' + $out + '" "' + $out + '/D4LifecycleProbe.java"'
+[IO.File]::WriteAllText("$out/compile.args", $compile)
+& javac "@$out/compile.args"
+if ($LASTEXITCODE) { throw 'Compile failed' }
+$run = '-cp "' + $out + ';' + $cp.Replace('\','/') + '" D4LifecycleProbe ' + $ExpectLeak.IsPresent.ToString().ToLowerInvariant()
+[IO.File]::WriteAllText("$out/run.args", $run)
+& java "@$out/run.args"
+if ($LASTEXITCODE) { throw 'Probe failed' }
diff --git a/src/test/probes/Test-EmptyProperty.ps1 b/src/test/probes/Test-EmptyProperty.ps1
index ec1566f..0d00de8 100644
--- a/src/test/probes/Test-EmptyProperty.ps1
+++ b/src/test/probes/Test-EmptyProperty.ps1
@@ -21,9 +21,6 @@ $property = Get-SourceBetween '    private ReadOnlyBooleanWrapper emptyProperty;
 $binding = Get-SourceBetween '        this.dataSet = dataSet;' '        this.tableView = tableView;'
 $row = Get-SourceBetween '    public void rowOperation( DataSetRowEvent<T> event ) {' '        if( event.getRowOperation() == UPDATE )'
 $data = Get-SourceBetween '    public void dataSetChanged( DataSetEvent e ) {' '        if( e.isAfter() && e.getEventType() == DataSetEvent.DataSetEventType.EXECUTE )'
-$setter = Get-SourceBetween '        super.setDataSet(ds);' '        if( dataSet != null )'
-# Здесь проверяется только начальная синхронизация setter, без переподключения listeners из D4.
-$setter = $setter.Replace('super.setDataSet(ds);', 'this.dataSet = ds;')
 $template = @'
 import java.util.*;
 import javafx.beans.property.*;
@@ -35,9 +32,6 @@ public class DSFXAdapter<T> implements IDataSetRowListener<T>, IDataSetListener,
     void bind(IDataSet<T> dataSet) {
 __BINDING__
     }
-    void synchronizeSetter(IDataSet<T> ds) {
-__SETTER__
-    }
 __PROPERTY__
 __ROW__
     }
@@ -120,10 +114,6 @@ __DATA__
             ds.event(type, false);
             check(label + type + " AFTER empty", property.get());
         }
-        adapter.synchronizeSetter(new Data(1));
-        check(label + "setDataSet initial synchronization", !property.get());
-        adapter.synchronizeSetter(null);
-        check(label + "setDataSet null synchronization", property.get());
     }
     public static void main(String[] args) {
         scenario(false, 0);
@@ -135,7 +125,7 @@ __DATA__
     }
 }
 '@
-$generated = $template.Replace('__BINDING__', $binding).Replace('__SETTER__', $setter).Replace('__PROPERTY__', $property).Replace('__ROW__', $row).Replace('__DATA__', $data)
+$generated = $template.Replace('__BINDING__', $binding).Replace('__PROPERTY__', $property).Replace('__ROW__', $row).Replace('__DATA__', $data)
 $probeDir = Join-Path ([IO.Path]::GetTempPath()) ('fore25-empty-property-' + [Guid]::NewGuid().ToString('N'))
 New-Item -ItemType Directory -Path $probeDir | Out-Null
 $probeFile = Join-Path $probeDir 'DSFXAdapter.java'
```

## Reply D4-003

MESSAGE-ID: D4-003
STATUS: DONE
COMMIT: f08248e4a4d90ae9423316e29f2197fee83fa9ba
PARENT: 475b24f935aa0f38e1ed6993809ec18d71f4ac5f
WORKING-BRANCH: migration/java25-correctness
WORKING-HEAD: 0dd94764ac4d75eccc75a57c85ad005676875d19
PUSH: NO (production); YES (mailbox reply only)

DIFF SUMMARY:
Commit message (complete): docs: finalize D3 selection sync verification
Changed files (complete):
- M docs/codex/stage2-d3-selection-sync-investigation.md: +69 / -0.
Total: 1 file changed, 69 insertions, 0 deletions.
Parent relationship confirmed: this documentation commit is the direct parent
of 0dd94764ac4d75eccc75a57c85ad005676875d19.

PRODUCTION CODE CHANGES: NO
PROBE CODE CHANGES: NO
PUBLIC API CHANGES: NO
JInvCommon CHANGES: NO
DEFERRED AREAS CHANGED: NO
ONLY DOCUMENTATION: YES

CONFIRMED:
Добавлен только раздел «D3 final corporate verification» в конец D3 report.
Он фиксирует источник evidence (предоставленный пользователем corporate runtime
Java 25.0.1 / JavaFX 25, настоящий DSFXAdapter/TableView/ArrayDataSet), исходный
дефект до fix, root cause, принятый fix 475b24f, compatibility и итог D3 CLOSED.
Описание selectedIndexProperty listener и directional guard относится к ранее
принятому production fix; этот documentation commit Java-код не изменяет.

Матрица и приведённый output согласуются со всеми результатами, указанными
в D4-003 как уже записанные corporate results:
- P2 PASS.
- P1 REJECTED_GAP: Table и Dataset согласованы на row 2.
- P1 additional methods PASS: select(item), selectFirst, clearAndSelect.
- P3 PASS (selectLast).
- P4 PASS: Dataset остаётся на B (index=1), Table index=-1/item=null.
- P5 PASS: точный NAV=[0->1, 1->2].
- SCENARIOS COMPLETED=P1,P2,P3,P4,P5,INITIAL_BINDING; PROBE STATUS=VALID EXIT=0.
- Initial binding сохранён: Table selectedIndex=-1, Dataset current index=2.
- clearSelection semantics сохранены; новая semantics отсутствующей current row
  не вводилась.
- Feedback loop не наблюдался в проверенном P5: дополнительных обратных
  navigation callbacks не было. Это не обобщается на все interleavings/Datasets.

Отчёт явно ограничивает вывод проверенной P1-P5 matrix, не объявляет устранёнными
все stale-queue/interleaving риски и не включает D4-D7 в документационную задачу.
logback, JInvXMLViewer и весь package ru.inversion.diff не изменены: полный diff
затрагивает только один Markdown-файл, без удаления предыдущего содержимого.

UNKNOWN:
Это review сохранённого отчёта и его соответствия recorded corporate results,
а не новый независимый запуск corporate runtime. Исходный внешний runtime log
в этом follow-up не получен и заново не исполнялся.

VERDICT:
CONFIRMED documentation-only commit. Содержание согласовано с corporate results,
перечисленными в D4-003; production/probe/API/JInvCommon/deferred изменений нет.
Код не менялся, existing commits не amend, production branch не push.
Этот ответ не выполняет и не предполагает разрешения на production push.

FULL DIFF:
Exact git diff 475b24f935aa0f38e1ed6993809ec18d71f4ac5f..f08248e4a4d90ae9423316e29f2197fee83fa9ba
(no path filter, no omissions):

```diff
diff --git a/docs/codex/stage2-d3-selection-sync-investigation.md b/docs/codex/stage2-d3-selection-sync-investigation.md
index 539c1ce..db1acaa 100644
--- a/docs/codex/stage2-d3-selection-sync-investigation.md
+++ b/docs/codex/stage2-d3-selection-sync-investigation.md
@@ -378,3 +378,72 @@ Trace содержит BEFORE/IMMEDIATE/AFTER snapshots с table index/item, Dat
 Подтверждено наличие обоих probe files в рабочем дереве. Запуск runner без `-ValidateOnly` действительно выполняет Maven compile, компиляцию отдельного Java probe и его main, запускающий toolkit и P1–P5. В output явно печатаются `MODE=CORPORATE_EXECUTION`, вход/возврат настоящего `bindTable` и `SCENARIOS COMPLETED=P1,P2,P3,P4,P5,INITIAL_BINDING` при технически успешном завершении. Это executable probe, а не только обновление отчёта.
 
 Повторно проверены PowerShell parsing, Java 25 syntax parsing и whitespace новых probe files. Corporate type-check и runtime результаты по-прежнему UNKNOWN до запуска на корпоративной машине. Конкретная невозможность минимального bindTable не установлена: код использует настоящий binding и при его ошибке выводит stack trace, UNKNOWN и non-zero, без fallback на fake/mock. Production code/API и JInvCommon не изменены; commit/push не выполнялись.
+
+## D3 final corporate verification
+
+### Контекст и источник evidence
+
+- Repository: `ssu95a/fore25`.
+- Branch: `migration/java25-correctness`.
+- Accepted production fix commit: `475b24f935aa0f38e1ed6993809ec18d71f4ac5f` — `fix: synchronize table selection with dataset row`.
+- Пользователь предоставил результаты повторного запуска probe на корпоративной машине: Java 25.0.1, JavaFX 25, production DSFXAdapter, настоящий TableView и ArrayDataSet.
+- Результаты ниже являются corporate runtime evidence пользователя, а не локальной симуляцией. Исторические UNKNOWN предыдущих разделов отражают состояние на момент первоначального investigation; для проверенной P1–P5 matrix они разрешены этим запуском.
+
+### CONFIRMED: defect до fix
+
+Контрольный Dataset → Table путь работал (P2 PASS), но programmatic `table.select(2)` оставлял Dataset на row 0 при Table selection 2 (P1 CONFIRMED_GAP). `selectLast()` воспроизводил то же расхождение: table.index=2, dataset.index=0.
+
+Root cause: DSFXAdapter не имел общего listener на изменение selection. Table → Dataset synchronization зависела от mouse/key events, которые programmatic selection не генерирует.
+
+### Accepted fix и compatibility
+
+В `src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java` добавлен listener `selectedIndexProperty`, обрабатывающий только валидный индекс через существующий `refreshCurrentRow()` и прежний index-based Dataset setter. Private directional guard `insideInSetTableSelection` установлен непосредственно вокруг Dataset-driven `select(index)` в queued `positionRow`, чтобы изменение Table selection не инициировало обратный Dataset setter. Контракт существующего `insideInSetCurrentRow` и legacy mouse/key handlers сохранён.
+
+Public/protected API не изменён; изменений прикладного кода не требуется. Cleanup/rebinding listeners не расширялся до D4.
+
+### CONFIRMED: corporate results после fix
+
+| Сценарий | Результат |
+| --- | --- |
+| P2 Dataset → Table | PASS |
+| P1 programmatic select(2) | REJECTED_GAP: Table и Dataset согласованы на row 2 |
+| P1 additional methods | PASS: select(item), selectFirst, clearAndSelect |
+| P3 selectLast | PASS |
+| P4 clearSelection | PASS: Dataset остаётся на B |
+| P5 rapid Dataset navigation | PASS; точный trace NAV=[0->1, 1->2] |
+
+Итоговый output предоставленного запуска:
+
+```text
+P2 RESULT=PASS
+P1 RESULT=REJECTED_GAP
+P1 ADDITIONAL METHODS=PASS
+P3 RESULT=PASS
+P4 RESULT=PASS (Dataset remains on B)
+P5 RESULT=PASS NAV=[0->1, 1->2]
+SCENARIOS COMPLETED=P1,P2,P3,P4,P5,INITIAL_BINDING
+D3 PROGRAMMATIC SELECTION GAP — REJECTED
+PROBE STATUS=VALID EXIT=0
+```
+
+Точный P5 trace содержит только `0->1` и `1->2`. Дополнительных reverse navigation callbacks `2->1` / `1->2` нет: отсутствие feedback loop в этом сценарии подтверждено runtime probe.
+
+### Сохранённые semantics и границы
+
+Initial binding не изменён: после binding Table selectedIndex=-1, Dataset current index=2. Это отдельно подтверждено corporate запуском и остаётся отдельным вопросом, вне D3 fix.
+
+`clearSelection()` сохраняет прежнее observable behavior: Table index=-1 и item=null; Dataset index=1 и row=B. Новая semantics отсутствующей current row не вводилась.
+
+Закрытие относится к проверенному D3 contract валидного selection при прежнем index mapping. Оно не означает устранения всех возможных stale-queue/interleaving рисков или проверки всех Dataset implementations. D4–D7 не исправлялись; D4 не начат этой документационной задачей.
+
+### Итог
+
+**D3 — CLOSED**
+
+```text
+PUBLIC API CHANGES: NONE
+JInvCommon CHANGES: NONE
+D4-D7 CHANGES: NONE
+```
+
+В рамках final verification update изменён только этот Markdown-отчёт. Production и probe code не изменены. Push не выполнялся.
```

---

## Reply D5-001

- MESSAGE-ID: D5-001
- STATUS: DONE
- BRANCH: `migration/java25-correctness`
- HEAD: `0dd94764ac4d75eccc75a57c85ad005676875d19` (local HEAD and GitHub ref verified)
- PRODUCTION CHANGES: NONE
- PRODUCTION COMMIT / PUSH: NONE

### CONFIRMED

**Call sites and consumers.** `DSFXAdapter.java:1049–1060` defaults the no-arg and callback-only entry points to `parallel=true`; the three-argument overload forwards the selected mode with `readAllRecords=false`. `JInvTable.java:844–891` defaults its ordinary overloads to parallel; the one-boolean overload sets `readAllRecords`. Both `executeQueryBlock` overloads explicitly use `parallel=false` with a null callback. The explicit-mode overloads forward caller arguments; the final table wrapper silently skips missing adapter/Dataset. No in-tree invocation of the Block overloads or explicit sync caller with a non-null callback was found. `ViewTab.java:93` and `EditTab.java:439` call the Dataset, and `TSFXAdapter.java:712` belongs to a different adapter. `AbstractBaseController.java:3111`, `JInvKeyboardManager.java:155–158`, `OrderByManager.java:120` and the adapter's own call at line 1418 use the default parallel entry. `JInvLovSearchPane.java:95–126` passes `postExecQuery` through the default parallel table overload. It throws on false, and on true checks page size, selects a row and clears the filter. It can also throw during success handling. The default adapter callback queues error reporting on FX only for `false` with non-null Throwable.

**Synchronous guard.** `boolean checkForFullScan()` returns true when the guard is inapplicable (non-JInvTable/non-XXIDataSet, big-table mode off or absent ViewContext) or allows execution. Its two false returns follow a non-YES answer from `Alerts.yesNo`: the full scan prompt or a prompt after COUNT exceeds `BIG_T_MAX_RECORD`. Dialog dismissal also fails the YES comparison. False skips the main query; guard work such as COUNT may already have run. Accepted full scan clears ordering; accepted large COUNT clears ordering only above `BIG_T_MAX_SORTED`. Defaults are 100 / 1000. Guard exceptions reach the query branch's error callback.

| Synchronous outcome | Main query | Callback attempts before fix | Positioning and propagation |
| --- | --- | --- | --- |
| Query returns normally | 1 | 0 | Queues row 0 in finally |
| Main query throws | 1 | 1 × `(false, original Throwable)` | Queues row 0; original error is handled by callback unless callback throws |
| Guard throws | 0 | 1 × `(false, original Throwable)` | Same finally |
| Guard returns false | 0 | 0 | Still queues row 0 |
| Dataset absent at entry | 0 | 0 | Returns before listener resolution and positioning |
| Listener resolution throws before try | 0 | 0 | Exception escapes; no positioning. Null listener plus a plain TableView casts to JInvTable and throws ClassCastException. A null table would fail at getter dereference if reachable. A null controller return alone is harmless in sync mode. |
| Error callback throws | As above | 1, no retry | Finally still attempts to queue row 0; callback exception escapes if finally completes |
| `positionRow(0)` scheduling throws | As above | Existing count, no extra callback | Finally exception escapes and can mask the callback exception |
| Queued positioning code throws | As above | Existing count, no extra callback | Failure occurs later on the FX thread, outside the query catch |

Sync checks/query/error callback and the enqueue attempt run on the caller thread under this adapter's `DATA_SET_LOCK`. The queued UI work does not acquire that lock in `positionRow`. Callback execution on FX depends on the caller in sync mode; the callback is not an acknowledgement that row selection or UI rendering has completed.

**Parallel comparison.** Selection is cleared before submitting the first action. `int checkForFullScan(Holder<Integer>)` classifies the request on the worker under `DATA_SET_LOCK`: 0 direct, 1 full scan, 2 large COUNT, 3 large COUNT with sort removal on approval. The 0 path invokes query and callback on that worker under the lock. The positive path resolves ViewContext and queues `alertFullScan` on FX. Approval launches a second worker action whose `executeRun` does not explicitly acquire this lock; refusal launches nothing and sends no callback. `JInvAction.handle` submits a Task to the pool on normal enabled/accepted dispatch; errors/aborts outside the worker try and exceptions inside the later FX prompt body have no guaranteed query callback. Worker errors caught by the adapter attempt positioning first, then `(false,th)`; if positioning enqueue throws, error notification can be skipped. Both worker success callbacks are inside their query try. A throwing success consumer can receive a second attempt as `(false, callbackThrowable)`, subject to successful positioning enqueue. Failure callbacks that throw escape the adapter worker lambda. This is comparison evidence only.

### BEFORE FIX evidence

Local JDK 25.0.1 extraction probe PASS (exit 0). It compiles the method's production prelude and sync block verbatim, with an outer sync-only selector and doubles for Dataset, guard, scheduling and controller. Results: success 1 query / 0 callbacks; query failure 1 / 1 with false and identical Throwable; guard failure 0 / 1; declined 0 / 0 with positioning attempt; null 0 / 0 without positioning; plain-table cast escaped before query/callback/positioning; a throwing failure callback escaped once after finally; simulated positioning failure masked that callback exception. Every observed callback asserted caller-thread and lock ownership. The simulated guard and scheduling outcomes exercise control flow; the extraction does not run JavaFX, Alerts, or the real Dataset.

Local command from repo root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-D5ExecuteQuery.ps1
```

Corporate command from repo root with Java 25 on PATH, project classes built from the reported HEAD under `target/classes` and `FORE25_CORPORATE_DEPS` set to the semicolon-separated project dependency classpath (including JInvCommon and JavaFX 25):

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -Command '. .\src\test\probes\Test-D5ExecuteQuery.ps1 -CorporateClasspath ("target/classes;" + $env:FORE25_CORPORATE_DEPS)'
```

The corporate runner loads the real adapter and JavaFX, uses ArrayDataSet through a forwarding IDataSet proxy to record execute calls and inject an error, and checks success/error/null/cast without an external DB. Full-scan dialogs and FX positioning failure injection are outside that runner.

### HYPOTHESIS

Public callback documentation and the parallel consumer support one result notification when an attempted query returns normally or fails, with `(true,null)` / `(false,th)`. The current synchronous success path omits that notification. No in-tree non-null sync consumer establishes stronger completion, cancellation, or precondition guarantees.

Proposed minimal internal change, pending approval: in the sync block track successful return of the Dataset call. In the existing `finally`, add an inner `try/finally`; its try invokes `(true,null)` only when the query returned normally, and its finally retains `positionRow(0)`. Placing success notification outside the query catch prevents a throwing success callback from being reported as a second query result. Preserve the existing caller thread/lock, query errors, positioning on all existing guarded paths and public/protected signatures. With this ordering a success callback can throw to the caller and positioning still runs; an enqueue failure can mask that exception as on the existing error path. Leave cancellation silent unless explicitly approved otherwise. Agree on a cancellation signal and check consumers before introducing one; `(false,null)` already causes the LOV consumer to throw, and `(true,null)` denotes successful execution.

### UNKNOWN

External sync callers and their cancellation/completion expectations; corporate JavaFX/ArrayDataSet run and real full-scan dialog runtime. No evidence supports adding callbacks for missing Dataset or pre-try failures. No external database was accessed for probes.

### Local changes

`git status --short --branch` showed `migration/java25-correctness...origin/migration/java25-correctness` and only these untracked probe files:

- `src/test/probes/Test-D5ExecuteQuery.ps1`
- `src/test/probes/d5/D5ExecuteQueryProbe.java`

Only this mailbox reply is published.

---

## Reply D5-002

- STATUS: DONE
- BRANCH: `migration/java25-correctness`
- LOCAL COMMIT: `692ed672b6215dd5845491b7bb818f36ae324b10`
- PARENT: `0dd94764ac4d75eccc75a57c85ad005676875d19`
- PRODUCTION PUSH: NO

The initial checkout matched the expected baseline and contained only the two untracked D5 probes. The final production checkout is clean and one commit ahead of its origin tracking ref.

### Changed files

- `src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java`
- `src/test/probes/Test-D5ExecuteQuery.ps1`
- `src/test/probes/d5/D5ExecuteQueryProbe.java`

The inner catch covers the guard and Dataset query. Early returns for refusal and handled failure let successful execution fall through to one success callback without a flag. The outer finally still attempts row positioning on every path that enters the sync block. Success callback exceptions escape without a failure retry. The callback runs on the caller thread under the same lock before the positioning enqueue attempt. Public/protected signatures, runtime defaults, parallel execution, full-scan dialog logic, and JInvCommon are unchanged.

### Complete production diff

```diff
diff --git a/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java b/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
index ce8c42c..d6969e3 100644
--- a/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
+++ b/src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java
@@ -1274,11 +1274,16 @@ public class DSFXAdapter<T> extends DSControlAdapter<T> implements IDataSetListe
             synchronized( DATA_SET_LOCK )
             {
                 try {
-
-                    if( checkForFullScan() )
+                    try {
+                        if (!checkForFullScan()) {
+                            return;
+                        }
                         getDataSet().executeQuery(readAllRecords);
-                } catch (Throwable th) {
-                    callBack.accept( false, th );
+                    } catch (Throwable th) {
+                        callBack.accept(false, th);
+                        return;
+                    }
+                    callBack.accept(true, null);
                 } finally {
                     positionRow(0);
                 }
```

### Probes

Run from the repository root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-D5ExecuteQuery.ps1 -Before
powershell -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-D5ExecuteQuery.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-D5ExecuteQuery.ps1 -Corporate
```

BEFORE reads the parent source from Git without checking it out. AFTER reads the working source. Both extraction runs passed on JDK 25.0.1 (exit 0). They compile the extracted production prelude and sync block with test doubles; they do not exercise the real adapter, Dataset, dialog, or JavaFX queue.

| Case | BEFORE | AFTER |
| --- | --- | --- |
| Successful query | 1 query, 0 callbacks | 1 query, 1 × `(true,null)`, then positioning attempt |
| Query throws | 1 query, 1 × `(false, original)` | Same |
| Guard throws | 0 queries, 1 × `(false, original)` | Same |
| Guard declines | 0 queries, 0 callbacks, positioning attempted | Same |
| Null Dataset | 0 queries, 0 callbacks, no positioning | Same |
| Controller cast fails before try | Original cast exception escapes, no callback or positioning | Same |
| Success callback throws | Callback never reached | 1 success attempt, original callback exception escapes after positioning attempt |
| Failure callback throws | 1 failure attempt, original callback exception escapes after positioning attempt | Same |
| Simulated positioning enqueue throws | Enqueue exception escapes and masks a pending failure callback exception, with no extra notification | Same, including masking of a pending success callback exception; a normal successful query still gets its one success callback before enqueue throws |

Callback checks assert original Throwable identity on errors, caller thread, lock ownership, count and order. The corporate probe passed a JDK parser-only syntax check. Corporate mode uses installed Maven and the project's cached dependencies offline, with buildnumber skipped. Local invocation stopped before compilation because `mvn` is absent from PATH. The real adapter/JavaFX 25 integration result remains UNKNOWN. The corporate probe exercises success, query failure, both throwing callbacks, null Dataset, and pre-try cast. Real full-scan dialogs and positioning enqueue failure are outside that integration probe. No external DB was used.

### D5-002 follow-up — 2026-11-21

- The local extraction probe was rerun on Oracle JDK 25.0.1 and passed all 12 scenarios. It checks the synchronous branch with test doubles.
- IntelliJ IDEA's bundled Apache Maven 3.9.16 starts from PowerShell. With the settings and repository under D:/Java/.m2, the latest offline rerun reached Java compilation.
- The compiler could not resolve corporate APIs used by fore25, including SqlDialect.forLovPredicate(String, List<String>), TaskContext.getJdbcTracer(), XXIConnectorException.isRemote(), and JDBC trace classes. The D5 commit retains the executeQuery signature. The corporate probe did not execute, so its JavaFX 25 integration result remains UNKNOWN.
- The user will handle the build setup separately. Once the matching dependencies are available, rerun Test-D5ExecuteQuery.ps1 -Corporate and record the result. Continue with the next audit item once its scope is available in the inbox.
- Production HEAD is 692ed672b6215dd5845491b7bb818f36ae324b10. No production changes or push in this follow-up.

## Reply D5-003

- Verdict — the extraction probe covers the sync callback regression. Corporate validation is pending. The committed runner requires Maven on PATH and reports all nonzero Java launcher exits through one generic error.
- Working branch is `migration/java25-correctness`. Clean local HEAD `692ed672b6215dd5845491b7bb818f36ae324b10`, parent `0dd94764ac4d75eccc75a57c85ad005676875d19`, one commit ahead of its tracking ref. Production PUSH: NO.
- Complete committed PowerShell and Java sources are in [docs/codex/d5-probe-runner-review.md](d5-probe-runner-review.md).

### Extraction review

`-Before` reads DSFXAdapter.java at the hard-coded parent SHA via `git show SHA:path`, without checkout. The default mode reads DSFXAdapter.java from disk, so it represents the committed D5 version on the verified clean checkout. The runner regex locates the four-argument overload, copies the prelude up to `Runnable executeRun`, inserts an `if (!parallel)` wrapper and appends the original synchronized block from `synchronized( DATA_SET_LOCK )` through the overload's closing branches. It inserts this text into a generated Java class. The changed inner try/catch, success callback and finally are copied verbatim. The async branch is omitted. This is a text extraction tied to the current source layout.

The generated class provides a local lock, fake Dataset and Table, and controlled replacements for full-scan guard, positioning, Platform.runLater and error handling. It calls the sync branch with a supplied callback on the caller thread and checks the event sequence, lock ownership and exception identity. It covers success, query/guard errors, refusal, null Dataset, the pre-try cast, throwing callbacks and a simulated positioning enqueue failure. It does not verify actual JavaFX scheduling, production guard behavior, real Dataset semantics or a database. Prior BEFORE and AFTER extraction runs exited 0, and the later AFTER rerun passed all 12 scenarios. This review inspected the committed sources.

### Corporate review

`-Corporate` resolves `java` and `mvn` from PATH. Maven invokes offline `compile` and `dependency:build-classpath` with profile `build` and buildnumber skipped. The launcher then places `target/classes` and the resolved test-scope dependencies on the classpath and compiles/runs the probe in Java source-file mode. The POM requests JavaFX 25 and JInvCommon 1.0.0. JDK feature 25 is checked by the source. The actual artifacts must be present and API-compatible in the corporate cache.

The probe starts real JavaFX, binds the production DSFXAdapter to a plain TableView in an unshown Stage and supplies a small property-backed listener. Its IDataSet interface proxy forwards calls to a real ArrayDataSet and unwraps reflective exceptions. For executeQuery(true) it records and delegates, and for executeQuery(false) it injects an exception before the Dataset is called. The proxy changes concrete type and identity. In this setup the plain TableView and non-XXIDataSet skip the interactive full-scan branch. The probe can check the success and injected failure callback values/count, FX-thread delivery, escaped callback exceptions, null Dataset and pre-try cast. The FX barrier checks for observed uncaught errors in queued work, with no assertion of row selection, enqueue count, or lock ownership. It does not cover real guard refusal/exception, enqueue failures, DB behavior, or actual execution of the false/read-limited Dataset query.

The latest corporate attempt reached production compilation and failed on unavailable or incompatible corporate APIs including SqlDialect.forLovPredicate(String, List<String>), TaskContext.getJdbcTracer() and JDBC trace types. The Java probe never started. Corporate JavaFX 25 result remains UNKNOWN pending the build setup.

### Windows commands

From the corporate checkout root, with JAVA_HOME already set to the corporate JDK 25 and Maven settings/cache configured:

```powershell
$env:Path = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:Path
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-D5ExecuteQuery.ps1 -Corporate
```

The committed script has no direct wrapper support. The equivalent manual wrapper invocation below adds a distinct probe type-check before the JavaFX run. The wrapper is pinned to Maven 3.8.8 and needs its distribution available. Maven is offline for the project build, while wrapper bootstrap can still need the distribution. Use the configured corporate settings/repository for either invocation.

```powershell
$classpathFile = Join-Path $PWD ("target/d5-wrapper-" + [guid]::NewGuid().ToString('N') + ".txt")
& .\mvnw.cmd '-o' '-Pbuild' '-Dmaven.buildNumber.skip=true' '-DskipTests' 'compile' 'dependency:build-classpath' "-Dmdep.outputFile=$classpathFile" '-DincludeScope=test'
if ($LASTEXITCODE -ne 0) { throw 'Wrapper or project compile/classpath failed' }
$dependencies = (Get-Content -LiteralPath $classpathFile -Raw).Trim()
if (!$dependencies) { throw 'Maven returned an empty dependency classpath' }
$classpath = (Join-Path $PWD 'target/classes') + [IO.Path]::PathSeparator + $dependencies
$classes = New-Item -ItemType Directory -Path (Join-Path $PWD ("target/d5-probe-" + [guid]::NewGuid().ToString('N')))
& (Join-Path $env:JAVA_HOME 'bin/javac.exe') '-cp' $classpath '-d' $classes.FullName '.\src\test\probes\d5\D5ExecuteQueryProbe.java'
if ($LASTEXITCODE -ne 0) { throw 'D5 Java probe compilation/type-check failed' }
$runClasspath = $classes.FullName + [IO.Path]::PathSeparator + $classpath
& (Join-Path $env:JAVA_HOME 'bin/java.exe') '--enable-native-access=ALL-UNNAMED' '-cp' $runClasspath 'D5ExecuteQueryProbe'
if ($LASTEXITCODE -ne 0) { throw 'D5 JavaFX execution failed; inspect the runtime diagnostic' }
```

With the committed runner, a Maven nonzero exit gives `D5 corporate Maven compile/classpath failed`. Java source compilation diagnostics and runtime assertions/timeouts both give `D5 corporate probe failed`; inspect the launcher output to distinguish them. For the manual invocation, javac errors stop at the type-check step. JavaFX startup/linkage errors are runtime setup failures, and assertion/timeout diagnostics identify a failed or incomplete probe run. Exit 0 plus the AFTER FIX PASS marker is the expected integration result. The manual wrapper sequence was reviewed statically and has not been run against compatible corporate artifacts.

## Reply D5-004

- Status — DONE, pending corporate execution and review.
- Local test-only commit — `60e70689f7eeed990c64f19669b35b817d3f82b8`.
- Parent — `692ed672b6215dd5845491b7bb818f36ae324b10`.
- Branch — `migration/java25-correctness`, clean and two commits ahead of its tracking ref.
- Production changes — NONE. Production PUSH — NO.

Corporate mode validates Java and javac 25 using JAVA_HOME first and PATH when unset. It prefers Maven on PATH and falls back to the repository wrapper. Maven can use the configured repositories. The runner compiles the probe with javac and runs the compiled class, using quoted argument files and a unique target directory. Maven compile/classpath, Java probe type-check and JavaFX runtime/assertion failures have separate messages and nonzero exits. The integration assertions and extraction test behavior are preserved.

### Verification

- PowerShell parser reported zero errors. Git diff --check passed.
- BEFORE and AFTER extraction each passed all 12 scenarios with exit 0. BEFORE observed no success callback; AFTER observed one (true, null) callback before positioning.
- An invalid JAVA_HOME was rejected with a JDK 25 diagnostic and nonzero exit.
- A local JDK 25 smoke test independently verified javac/java argument files with paths containing spaces.
- Actual corporate JavaFX 25 execution remains UNKNOWN pending the user run with compatible dependencies.

### Corporate invocation

From the repository root with JDK 25 and Maven settings/cache configured:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-D5ExecuteQuery.ps1 -Corporate
```

### Exact PowerShell diff

```diff
diff --git a/src/test/probes/Test-D5ExecuteQuery.ps1 b/src/test/probes/Test-D5ExecuteQuery.ps1
index fb1a2ab..f05659e 100644
--- a/src/test/probes/Test-D5ExecuteQuery.ps1
+++ b/src/test/probes/Test-D5ExecuteQuery.ps1
@@ -6,25 +6,67 @@ param(
 
 $ErrorActionPreference = 'Stop'
 $root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
-$java = (Get-Command java -ErrorAction Stop).Source
 if ($Corporate) {
-    $maven = (Get-Command mvn -ErrorAction Stop).Source
-    $dependencyFile = Join-Path $root ('target/d5-dependencies-' + [Guid]::NewGuid().ToString('N') + '.txt')
+    if ($env:JAVA_HOME) {
+        $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
+        $javac = Join-Path $env:JAVA_HOME 'bin/javac.exe'
+        if (!(Test-Path -LiteralPath $java -PathType Leaf) -or !(Test-Path -LiteralPath $javac -PathType Leaf)) {
+            throw "JAVA_HOME must point to a JDK 25 with java.exe and javac.exe: $env:JAVA_HOME"
+        }
+    } else {
+        $java = (Get-Command java -CommandType Application -ErrorAction SilentlyContinue).Source
+        $javac = (Get-Command javac -CommandType Application -ErrorAction SilentlyContinue).Source
+        if (!$java -or !$javac) { throw 'JDK 25 required: set JAVA_HOME or put java and javac on PATH' }
+    }
+    $javaVersion = & $java '--version'
+    if ($LASTEXITCODE -ne 0 -or ($javaVersion -join "`n") -notmatch '^(?:openjdk|java) 25(?:[. +\-]|$)') {
+        throw "D5 requires Java 25. $java reported: $javaVersion"
+    }
+    $javacVersion = & $javac '--version'
+    if ($LASTEXITCODE -ne 0 -or ($javacVersion -join "`n") -notmatch '^javac 25(?:[. +\-]|$)') {
+        throw "D5 requires javac 25. $javac reported: $javacVersion"
+    }
+
+    $maven = (Get-Command mvn -CommandType Application -ErrorAction SilentlyContinue).Source
+    if (!$maven) {
+        $maven = Join-Path $root 'mvnw.cmd'
+        if (!(Test-Path -LiteralPath $maven -PathType Leaf)) {
+            throw 'D5 requires mvn on PATH or mvnw.cmd in the project root'
+        }
+    }
+    $output = Join-Path $root ('target/d5-corporate-' + [Guid]::NewGuid().ToString('N'))
+    New-Item -ItemType Directory -Path $output | Out-Null
+    $dependencyFile = Join-Path $output 'dependencies.txt'
     Push-Location $root
     try {
-        & $maven '-o' '-Pbuild' '-Dmaven.buildNumber.skip=true' '-DskipTests' 'compile' 'dependency:build-classpath' "-Dmdep.outputFile=$dependencyFile" '-DincludeScope=test'
+        & $maven '-Pbuild' '-Dmaven.buildNumber.skip=true' '-DskipTests' 'compile' 'dependency:build-classpath' "-Dmdep.outputFile=$dependencyFile" '-DincludeScope=test'
         if ($LASTEXITCODE -ne 0) { throw 'D5 corporate Maven compile/classpath failed' }
     } finally {
         Pop-Location
     }
+    if (!(Test-Path -LiteralPath $dependencyFile -PathType Leaf)) {
+        throw 'D5 corporate Maven compile/classpath failed: dependency file is missing'
+    }
     $dependencies = [IO.File]::ReadAllText($dependencyFile).Trim()
-    if (!$dependencies) { throw 'Maven returned an empty dependency classpath' }
+    if (!$dependencies) { throw 'D5 corporate Maven compile/classpath failed: dependency classpath is empty' }
     $classpath = (Join-Path $root 'target/classes') + [IO.Path]::PathSeparator + $dependencies
-    & $java '--enable-native-access=ALL-UNNAMED' '-cp' $classpath (Join-Path $PSScriptRoot 'd5/D5ExecuteQueryProbe.java')
-    if ($LASTEXITCODE -ne 0) { throw 'D5 corporate probe failed' }
+    $probeSource = Join-Path $PSScriptRoot 'd5/D5ExecuteQueryProbe.java'
+    $compileArgs = Join-Path $output 'javac.args'
+    $runArgs = Join-Path $output 'java.args'
+    $runClasspath = $output + [IO.Path]::PathSeparator + $classpath
+    # Кавычки в файлах аргументов сохраняют пробелы, а прямые слеши исключают экранирование путей.
+    [IO.File]::WriteAllLines($compileArgs, @('-cp', ('"' + $classpath.Replace('\', '/') + '"'),
+        '-d', ('"' + $output.Replace('\', '/') + '"'), ('"' + $probeSource.Replace('\', '/') + '"')))
+    [IO.File]::WriteAllLines($runArgs, @('--enable-native-access=ALL-UNNAMED',
+        '-cp', ('"' + $runClasspath.Replace('\', '/') + '"'), 'D5ExecuteQueryProbe'))
+    & $javac "@$compileArgs"
+    if ($LASTEXITCODE -ne 0) { throw 'D5 corporate Java probe compilation/type-check failed' }
+    & $java "@$runArgs"
+    if ($LASTEXITCODE -ne 0) { throw 'D5 corporate JavaFX runtime/assertion failed' }
     return
 }
 
+$java = (Get-Command java -ErrorAction Stop).Source
 $relativePath = 'src/main/java/ru/inversion/dataset/fx/DSFXAdapter.java'
 if ($Before) {
     $baseline = '0dd94764ac4d75eccc75a57c85ad005676875d19'
```

## Reply GUI-001

### D5 publication

Pushed exactly `60e70689f7eeed990c64f19669b35b817d3f82b8` to `migration/java25-correctness` by fast-forward after verifying the clean checkout and the two approved commits. Verified the remote SHA with git ls-remote. D5 corporate JavaFX 25 runtime remains UNKNOWN.

### GUI inventory and selected path

- JInvTable installs JInvTableViewSkin. The skin uses the Legacy header, filter toolbar and status bar. JInvTable tracks the selected column. JInvTableColumn has distinct sizing/preferences and cell-editing paths. The small smoke uses an in-memory item list, two real columns and cell selection, without entering saved preference or Dataset paths.
- JInvTextField installs JInvTextFieldButtonSkin. It uses the Legacy text formatter and focus hooks. JInvTextArea installs JInvTextAreaSkin. Both skins have context-menu installation and ownership logic. The run targets focused text replacement in JInvTextField.
- JInvComboBox creates JInvComboBoxListViewSkin, which synchronizes text through the editable ComboBox's editor. Popup opening, list traversal and commit/cancel are future runtime checks.
- TestIconMain shows FXML/CSS but targets icons and sets a fixed icon path. Existing D3/D5 probes use a plain JavaFX TableView and do not show their Stage. The new harness uses a minimal inline FXMLLoader document plus the production css/general.css, also used by JInvMainFrame. SceneBuilder and full application forms are outside this run.
- JInvPropertySheet/JInvPropertySheetSkin wrap ControlsFX. JInvToolBar/JInvToolBarSkin and property editor/toolbar interaction are next-tier checks. Table-skin child initialization is covered only as part of creating and laying out the table.
- The candidate path uses a normal JavaFX Stage/Scene and no Dataset, BaseApp bootstrap, login or business DB. Whether it completes on the corporate JavaFX 25 runtime remains to be verified.

### Harness

- `src/test/probes/gui/LegacyGuiSmoke.java`
- `src/test/probes/Test-LegacyGuiSmoke.ps1`

From the repo root on an interactive Windows desktop with JDK 25 and corporate Maven settings configured:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1
```

Uses mvn on PATH, with fallback to the existing mvnw.cmd. Maven resolves the project classpath and compiles production classes with buildnumber skipped. The launcher separately compiles the smoke and runs it with that classpath. The smoke logs Java/JavaFX versions and Legacy class origin. It requires a shown and focused Stage, the actual Legacy table/editor skins, a laid-out cell in the second column, selection of row B and that column, focus transfer from table to editor, and text replacement. It loads the inline FXML and attaches the production stylesheet before CSS/layout. Success prints GUI-001 PASS with exit 0. The window closes when the assertions finish. If desktop policy withholds focus, activate the smoke window within 30 seconds.

Table edit commit/cancel, persisted sizing, physical mouse/key gestures, menu ownership, TextArea, ComboBox popup, SceneBuilder, full forms and ControlsFX interoperability remain outside the smoke assertions. All real GUI results remain UNKNOWN until a run reaches JavaFX.

### Local result

Java 25 parser and PowerShell parser checks passed. Verified FXMLLoader's InputStream overload against the cached JavaFX 25 jar. Git diff --cached --check passed on the GUI files. The local run used IDEA Maven 3.9.16 and the existing offline cache. It reached project compilation but failed on corporate API mismatches including SqlDialect.forLovPredicate(String, List<String>) and TaskContext.getJdbcTracer(). It exited nonzero at the Maven stage before Java smoke compilation or window creation.

The first local attempt also exposed duplicate applications returned by PowerShell for mvn on this machine (mvn.cmd and extensionless mvn). GUI-001 explicitly takes the first result. The already approved D5 runner uses the same unfiltered lookup pattern and was left as published.

Local test-only commit `74fa142a5af7722809e6ce842be0581d0fe7cd8c`, parent `60e70689f7eeed990c64f19669b35b817d3f82b8`. Working tree clean. Production changes for GUI-001 NONE. GUI-001 push NONE. Stopped for review.

## Reply GUI-002

### Verdict

The commit is suitable for publication as a narrow test-only harness, with the runtime result still **UNKNOWN**. The previous local launch stopped at project compilation because the cached corporate dependencies lack APIs such as SqlDialect.forLovPredicate(String, List<String>) and TaskContext.getJdbcTracer(). This review was static. No new GUI or Maven run was performed.

### Exact review evidence

- Local branch `migration/java25-correctness`, clean, one commit ahead of its tracking ref.
- HEAD `74fa142a5af7722809e6ce842be0581d0fe7cd8c`, parent and remote tracking SHA `60e70689f7eeed990c64f19669b35b817d3f82b8`.
- Added `src/test/probes/gui/LegacyGuiSmoke.java` (134 lines) and `src/test/probes/Test-LegacyGuiSmoke.ps1` (54 lines). Total 188 additions and zero deletions.
- [Complete exact diff and both committed sources](gui-001-review.md). Verified all three blocks against Git. The commit passes git diff --check.
- Production, supported public/protected APIs, JInvCommon and deferred areas are untouched. No changes to the local GUI commit. Production PUSH: NO.

### What this run can establish

The harness calls Stage.show on the FX thread and requires that the Stage is both focused at the callback and showing when it runs the checks. FXMLLoader instantiates the actual no-argument Legacy controls, the scene uses the project's CSS resource, and the harness verifies the production table/editor skin types. Two real Legacy columns have in-memory values. Applying CSS and laying out the scene must produce a TableCell with the second row's second-column value and a positive column width. clearAndSelect must update the selected row and the Legacy selected-column index. Focus must transfer from table to editor, and editing uses selectRange and replaceSelection on the real editor. These are programmatic interactions. Physical key/mouse input, table edit commit, menu ownership, ComboBox, SceneBuilder and the corporate app shell are outside the assertions.

The inline FXML is a valid minimal route through the actual loader and Legacy constructors. It has no relative includes or controller injection. Missing production classes, constructor/resource-bundle failures or a missing CSS resource fail setup. The general.css URL is attached and applyCss is called, but no style-specific value is asserted and JavaFX may log CSS warnings without failing. PASS establishes only the explicit control assertions, not full stylesheet validity or full form/resource resolution.

### Runtime and launcher findings

- Focus denied by Windows should keep the test waiting or fail a focus assertion rather than give PASS. The 30-second wait is on the verdict after Platform.startup returns. There is no outer process watchdog for a stalled toolkit startup or shutdown. Run on an interactive desktop and activate the smoke window if necessary.
- The nested runLater gives already queued FX tasks an opportunity to run before close and success. It is not a guarantee that later pulses or delayed work all finish. The FX-thread exception handler can complete the verdict exceptionally before success. The window closes after the checks, and the main thread calls Platform.exit then System.exit. Failures exit nonzero and do not print GUI-001 PASS. The current launcher does not emit a literal UNKNOWN marker for setup failures, so runtime evidence remains UNKNOWN when Maven, javac, native startup or focus prevents the assertions from completing. An assertion failure after valid setup should be recorded as a failed smoke with its diagnostic.
- The runner uses JAVA_HOME/bin when set and otherwise PATH, validating both java and javac major version 25. Maven chooses the first application on PATH and falls back to the existing root mvnw.cmd only when no mvn is found. The fallback is present in source; it was not run in this review. Maven can use configured repositories. If JAVA_HOME is unset and PATH selects java 25, the Maven installation or toolchains may still select a distinct compiler. Set JAVA_HOME to the corporate JDK before running.
- A unique target/gui-001-* folder contains dependency output, args and smoke classes. Windows paths with spaces are kept in single PowerShell arguments for Maven, while javac/java use quoted argfiles with forward slashes. The project compiles before the smoke, and Maven/classpath, javac and runtime errors each have their own diagnostic and nonzero exit.
- JavaFX is supplied by the project's Maven classpath with target/classes and test-scope dependencies. The smoke verifies javafx.version after startup. The main class does not extend Application, so it explicitly starts the toolkit. Native access is enabled for unnamed modules. A working Windows JavaFX native artifact and desktop session are still required. A module-access or native loading failure is a runtime setup diagnostic. This review did not verify the resolved corporate classpath or an actual displayed window.

### Corporate Windows command

From the repo root in an interactive desktop session, with JAVA_HOME set to JDK 25 and corporate Maven configured. No external business database required.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1
```

## Reply GUI-003

- Push succeeded by fast-forward. Local and remote `migration/java25-correctness` are both at `74fa142a5af7722809e6ce842be0581d0fe7cd8c`, verified remotely with `git ls-remote`. Parent is `60e70689f7eeed990c64f19669b35b817d3f82b8`. The pre-push worktree was clean and the commit adds only the two reviewed smoke test files.
- Production source, public/protected APIs and JInvCommon changes: NONE.
- GUI JavaFX 25 runtime: UNKNOWN. D5 corporate runtime remains pending separately.

From the corporate Windows checkout of `migration/java25-correctness`, in an interactive desktop session with JAVA_HOME set to JDK 25 and corporate Maven settings configured:

```powershell
git pull
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1
```

Record GUI PASS only when the launcher prints `GUI-001 PASS` and exits 0. For failures, report the exact diagnostic and classify the stage as Maven/classpath, javac, toolkit/native startup, application infrastructure, or focus/layout/assertion. No follow-on implementation was started.

## Reply GUI-004

- GUI-001 is CLOSED for its tested matrix based on the user's corporate BUILD SUCCESS, visible Stage and GUI-001 PASS. The user reported nonblocking unnamed-module and icon-path warnings. This is not evidence of complete component or full-form equivalence.
- Added `src/test/probes/gui/LegacyEditorsSmoke.java` and extended `src/test/probes/Test-LegacyGuiSmoke.ps1` with `-Editors`. The default launcher still selects the original GUI-001 class. Maven settings, including MAVEN_ARGS, are inherited.
- Local test-only commit `22d2dffff9d48558193a3c95184fe1ed94b51244` with parent `504f94d6fa4331ce3fe5e561afb8a96e510ebacd`. Clean working tree, one commit ahead of origin. [Exact review diff](gui-004-review.md).
- Production source, API, POM, Maven wrapper and JInvCommon changes: NONE. Working branch push: NO.

### Smoke coverage

The harness uses real Legacy TextArea and editable ComboBox with their production skins, project CSS, a shown/focused Stage and nonzero layout. It exercises programmatic TextArea focus, selection and replacement. It checks the skin-installed menu is populated, yields to a request handler, leaves a caller-supplied menu intact, and restores the original skin menu after removal.

The ComboBox test applies an explicit trim/uppercase converter, checks selection/index/value/editor consistency, and runs Legacy forceCommitValue for both a changed value and normalization back to the same value. It requests actual popup show/hide. After FX pulses it checks the skin popup content belongs to a showing PopupWindow owned by the Stage, then checks the window is hidden, combo focus is retained and focus can move back to the TextArea. The harness does not perform physical input or invoke a context-menu action, SQL extension styling, external editor, LOV, login, or database operations. No BaseApp bootstrap or icon path is configured. A resource or desktop failure should be classified from its diagnostic rather than treated as a confirmed control bug.

### Checks and command

Java 25 parser and PowerShell parser passed. Local Maven compile/classpath with existing settings and offline cache reported BUILD SUCCESS. Both smoke sources passed explicit javac type-check against the project's classes and dependency classpath. Git diff --check passed on the staged test files. No Stage was launched locally. **GUI-004 corporate JavaFX 25 runtime remains UNKNOWN.**

From the checkout containing the local GUI-004 commit, run on an interactive Windows desktop with JDK 25 and Maven settings already configured:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -Editors
```

Expect GUI-004 PASS and exit 0 only after all assertions complete. The launcher distinguishes Maven/classpath, javac and JavaFX errors. The harness identifies focus/layout/menu/commit/popup failures and reports a focus/pulse timeout separately. No GUI-005 or other follow-on started.



---

## Reply GUI-005

**MESSAGE-ID:** GUI-005  
**STATUS:** DONE, published; interactive runtime verification pending

**GUI-004 push:** Fast-forward from `504f94d6fa4331ce3fe5e561afb8a96e510ebacd` to `22d2dffff9d48558193a3c95184fe1ed94b51244`. Before push, the working tree was clean, the local branch and exact single parent matched the authorization, and `git ls-remote` returned the approved parent. After push, `git ls-remote` returned `22d2dffff9d48558193a3c95184fe1ed94b51244`. GUI-004 PASS is the user's reported interactive result for the TextArea and ComboBox matrix.

**GUI-005 push:** `migration/java25-correctness` at `13ceedc419941bb53b701707e2d0a737af9edeba`, parent `22d2dffff9d48558193a3c95184fe1ed94b51244`, clean tree. Fast-forward from the parent to this exact test-only commit under the confirmed standing approval.

- Added `src/test/probes/gui/LegacyTableEditingSmoke.java` and extended `src/test/probes/Test-LegacyGuiSmoke.ps1` with `-TableEditing`. No flag still selects GUI-001 and `-Editors` selects GUI-004. Maven invocation retains the caller's environment and settings.
- `JInvTable` inherits the TableView edit path, and its separate read-only setting controls table actions. `JInvTableColumn` constructors set JavaFX editable to false. The probe explicitly enables editability on table and column, uses the real `JInvTableViewSkin` and the public `JInvTextFieldTableCell.forTableColumn()` factory with an observable property per row. The editor is deprecated and has no in-repository instantiation outside its factory. The filter-specific `ChoiceFilterController.EditingCell` takes a `TaskContext` and couples commit to filter parameters and optional database persistence.
- The probe checks visible Stage, production CSS, Legacy skin, realized editable cells, and entry via `table.edit(0, name)`. It checks editor focus and cell selection, injects Enter key release into the real editor, and checks that exactly the first property changes once. The production Enter handler selects and edits the next row, whose editor must receive focus. The probe changes its draft and clears editing through `table.edit(-1, null)`; row two stays selected, both model values and change counts remain as expected, and the editor is removed. This cancel scenario has no mouse press because the Legacy cell's mouse filter can remember the editing position and trigger a commit on cancel. Coverage is programmatic, including synthetic Enter. Physical input, persisted values and interaction with a business Dataset remain outside this matrix.
- Local checks passed for PowerShell parsing, JDK 25 javac against existing real `target/classes` and the GUI-004 Maven dependency classpath, and staged `git diff --check`. Interactive JavaFX 25 GUI status UNKNOWN pending user execution. The runner distinguishes Maven/classpath, javac and runtime failures. The harness labels setup, layout, focus, selection, editing, model and cancel failures. A focus/FX timeout requires an interactive desktop check before attributing a control defect.
- Production source, public/protected API, POM/wrapper, JInvCommon, D6/D7, logback, JInvXMLViewer and ru.inversion.diff changes NONE.

Run from the project root on an interactive Windows desktop with JDK 25 and corporate Maven settings:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableEditing
```

Successful execution prints `GUI-005 PASS` and exits 0.

### Full exact diff

```diff
diff --git a/src/test/probes/Test-LegacyGuiSmoke.ps1 b/src/test/probes/Test-LegacyGuiSmoke.ps1
index 7de4105ec8a19cccf1958af1acb95c067d183b88..0c4c8603caf150950de72ede504162ad2d1bd68c 100644
--- a/src/test/probes/Test-LegacyGuiSmoke.ps1
+++ b/src/test/probes/Test-LegacyGuiSmoke.ps1
@@ -1,10 +1,19 @@
-param([switch] $Editors)
+[CmdletBinding(DefaultParameterSetName = 'Default')]
+param(
+    [Parameter(ParameterSetName = 'Editors')]
+    [switch] $Editors,
+    [Parameter(ParameterSetName = 'TableEditing')]
+    [switch] $TableEditing
+)
 
 $probeId = 'GUI-001'
 $probeClass = 'LegacyGuiSmoke'
 if ($Editors) {
     $probeId = 'GUI-004'
     $probeClass = 'LegacyEditorsSmoke'
+} elseif ($TableEditing) {
+    $probeId = 'GUI-005'
+    $probeClass = 'LegacyTableEditingSmoke'
 }
 $ErrorActionPreference = 'Stop'
 $root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
diff --git a/src/test/probes/gui/LegacyTableEditingSmoke.java b/src/test/probes/gui/LegacyTableEditingSmoke.java
new file mode 100644
index 0000000000000000000000000000000000000000..94ef3631a2f6e523a9882ba2383f0a7e25612435
--- /dev/null
+++ b/src/test/probes/gui/LegacyTableEditingSmoke.java
@@ -0,0 +1,191 @@
+import java.util.Objects;
+import java.util.concurrent.CompletableFuture;
+import java.util.concurrent.TimeUnit;
+import java.util.concurrent.TimeoutException;
+import javafx.application.Platform;
+import javafx.beans.property.SimpleStringProperty;
+import javafx.beans.property.StringProperty;
+import javafx.event.Event;
+import javafx.scene.Scene;
+import javafx.scene.control.TextField;
+import javafx.scene.input.KeyCode;
+import javafx.scene.input.KeyEvent;
+import javafx.scene.layout.StackPane;
+import javafx.stage.Stage;
+import ru.inversion.fx.form.controls.JInvTable;
+import ru.inversion.fx.form.controls.JInvTableColumn;
+import ru.inversion.fx.form.controls.renderer.JInvTextFieldTableCell;
+import ru.inversion.fx.form.controls.skin.JInvTableViewSkin;
+
+@SuppressWarnings("deprecation")
+public final class LegacyTableEditingSmoke {
+    private record Row(StringProperty name) {
+        Row(String name) {
+            this(new SimpleStringProperty(name));
+        }
+    }
+
+    private final CompletableFuture<Void> verdict = new CompletableFuture<>();
+    private final Row first = new Row("First");
+    private final Row second = new Row("Second");
+    private Stage stage;
+    private JInvTable<Row> table;
+    private JInvTableColumn<Row, String> name;
+    private boolean started;
+    private int firstChanges;
+    private int secondChanges;
+
+    public static void main(String[] args) {
+        var smoke = new LegacyTableEditingSmoke();
+        int exit = 1;
+        try {
+            require(Runtime.version().feature() == 25, "setup: Java 25 required");
+            Platform.startup(() -> smoke.runChecked(smoke::show));
+            smoke.verdict.get(30, TimeUnit.SECONDS);
+            System.out.println("GUI-005 PASS");
+            exit = 0;
+        } catch (TimeoutException failure) {
+            System.err.println("GUI-005 UNKNOWN: timed out waiting for Stage focus or FX queue. Use an interactive desktop.");
+        } catch (Throwable failure) {
+            System.err.println("GUI-005 failed; see the setup, focus, or editing diagnostic below.");
+            failure.printStackTrace(System.err);
+        } finally {
+            Platform.exit();
+        }
+        System.exit(exit);
+    }
+
+    private void show() {
+        Platform.setImplicitExit(false);
+        Thread.currentThread().setUncaughtExceptionHandler((thread, failure) -> verdict.completeExceptionally(failure));
+        String version = System.getProperty("javafx.version", "UNKNOWN");
+        require(version.equals("25") || version.startsWith("25."), "setup: JavaFX 25 required: " + version);
+        System.out.println("Java=" + Runtime.version() + " JavaFX=" + version);
+        System.out.println("Legacy controls=" + JInvTable.class.getProtectionDomain().getCodeSource().getLocation());
+
+        table = new JInvTable<>();
+        name = new JInvTableColumn<>("Name");
+        require(!name.isEditable(), "setup: Legacy column should start non-editable");
+        table.setEditable(true);
+        name.setEditable(true);
+        name.setCellValueFactory(cell -> cell.getValue().name());
+        name.setCellFactory(JInvTextFieldTableCell.forTableColumn());
+        first.name().addListener((property, before, after) -> firstChanges++);
+        second.name().addListener((property, before, after) -> secondChanges++);
+        table.getColumns().add(name);
+        table.getItems().setAll(first, second);
+        table.getSelectionModel().setCellSelectionEnabled(true);
+
+        var scene = new Scene(new StackPane(table), 420, 240);
+        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/css/general.css"),
+                "setup: production CSS missing").toExternalForm());
+        stage = new Stage();
+        stage.setTitle("GUI-005 Legacy table editing smoke");
+        stage.setScene(scene);
+        stage.focusedProperty().addListener((property, before, focused) -> {
+            if (focused) later(() -> {
+                if (stage.isFocused() && !started) {
+                    started = true;
+                    startEdit();
+                }
+            });
+        });
+        stage.show();
+        stage.requestFocus();
+    }
+
+    private void startEdit() {
+        stage.getScene().getRoot().applyCss();
+        stage.getScene().getRoot().layout();
+        require(stage.isShowing() && table.getSkin() instanceof JInvTableViewSkin<?>
+                        && table.getWidth() > 0 && name.getWidth() > 0,
+                "layout: visible Legacy table skin and column required");
+        require(table.isEditable() && name.isEditable() && cellAt(0).isEditable() && cellAt(1).isEditable(),
+                "setup: table, column and both realized Legacy cells must be editable");
+        table.requestFocus();
+        require(stage.isFocused() && table.isFocused(), "focus: table did not receive focus");
+        table.getSelectionModel().clearAndSelect(0, name);
+        table.edit(0, name);
+        later(this::commitAndMove);
+    }
+
+    private void commitAndMove() {
+        TextField editor = requireEditor(0);
+        editor.setText("Updated first");
+        Event.fireEvent(editor, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.ENTER,
+                false, false, false, false));
+        requireModel();
+        later(this::cancelSecond);
+    }
+
+    private void cancelSecond() {
+        TextField editor = requireEditor(1);
+        require(!cellAt(0).isEditing() && cellAt(0).getGraphic() == null,
+                "navigation: first cell still has an editor after Enter");
+        editor.setText("Discard this");
+        table.edit(-1, null);
+        later(() -> {
+            require(table.getEditingCell() == null && !cellAt(1).isEditing() && cellAt(1).getGraphic() == null,
+                    "cancel: second cell or table remains in editing state");
+            requireSelected(1);
+            requireModel();
+            System.out.println("Legacy table edit, single-property commit, Enter navigation/focus and cancel passed");
+            stage.close();
+            verdict.complete(null);
+        });
+    }
+
+    private TextField requireEditor(int row) {
+        requireSelected(row);
+        var position = table.getEditingCell();
+        var cell = cellAt(row);
+        require(position != null && position.getRow() == row && position.getTableColumn() == name
+                        && cell.isEditing() && cell.getGraphic() instanceof TextField,
+                "editing: Legacy editor not active at row " + row);
+        var editor = (TextField) cell.getGraphic();
+        require(stage.isFocused() && stage.getScene().getFocusOwner() == editor && editor.isFocused(),
+                "focus: Legacy cell editor did not receive focus at row " + row);
+        return editor;
+    }
+
+    private void requireSelected(int row) {
+        var selection = table.getSelectionModel();
+        require(selection.isSelected(row, name) && selection.getSelectedCells().size() == 1
+                        && selection.getSelectedItem() == table.getItems().get(row),
+                "selection: expected only row " + row + " in Name");
+    }
+
+    private void requireModel() {
+        require("Updated first".equals(first.name().get()) && firstChanges == 1
+                        && "Second".equals(second.name().get()) && secondChanges == 0,
+                "model: expected one change to first row and zero to second; got "
+                        + first.name().get() + "/" + firstChanges + ", " + second.name().get() + "/" + secondChanges);
+    }
+
+    private JInvTextFieldTableCell<?, ?> cellAt(int row) {
+        return table.lookupAll(".table-cell").stream()
+                .filter(node -> node instanceof JInvTextFieldTableCell<?, ?> cell
+                        && cell.getTableColumn() == name && cell.getIndex() == row && !cell.isEmpty()
+                        && cell.getWidth() > 0 && cell.getHeight() > 0)
+                .map(node -> (JInvTextFieldTableCell<?, ?>) node)
+                .findFirst()
+                .orElseThrow(() -> new AssertionError("layout: no realized Legacy cell for row " + row));
+    }
+
+    private void later(Runnable action) {
+        Platform.runLater(() -> runChecked(action));
+    }
+
+    private void runChecked(Runnable action) {
+        if (verdict.isDone()) return;
+        try {
+            action.run();
+        } catch (Throwable failure) {
+            verdict.completeExceptionally(failure);
+        }
+    }
+
+    private static void require(boolean condition, String message) {
+        if (!condition) throw new AssertionError(message);
+    }
+}
```



---

## Reply GUI-005-PUBLISH

DONE. Fast-forwarded `migration/java25-correctness` from `22d2dffff9d48558193a3c95184fe1ed94b51244` to `13ceedc419941bb53b701707e2d0a737af9edeba` and verified the latter SHA with `git ls-remote`. The starting tree was clean. JDK 25 compilation against existing project classes and Maven dependencies, PowerShell parsing and `git diff --check` passed. See Reply GUI-005 for the exact diff. Interactive JavaFX 25 result remains UNKNOWN.

Review caveat. Programmatic cancellation does not exercise the branch where a table mouse press sets the Legacy cell's `editingCell` field and `cancelEdit()` fires a commit event before calling its superclass. This is a potential data-integrity risk pending a targeted probe after the GUI-005 runtime result. Physical input, actual Escape cancellation and Dataset persistence are outside the current smoke. Enter is synthetic and the model is an in-memory JavaFX property.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableEditing
```



---

## Reply GUI-006

**Status** DONE. Fast-forward publication to `migration/java25-correctness` from `13ceedc419941bb53b701707e2d0a737af9edeba` through the two commits below. The working tree was clean, and the two parents matched the authorized linear range. The branch and this reply are published atomically and the two remote refs are checked after push.

- A, Maven settings. `e2d57812410df5ca800c4ade422286612d0ec803` adds optional `-SettingsFile` to the existing PowerShell runner. It resolves and validates a literal file path before Maven starts and supplies `-s` and the absolute path as separate arguments. Omission supplies no extra arguments and preserves the caller's Maven environment/defaults. [Exact commit diff](https://github.com/ssu95a/fore25/commit/e2d57812410df5ca800c4ade422286612d0ec803)
- B, cancellation smoke. `8ead483ae4eba6a972b474ea969aa783e953b33e` adds `LegacyTableCancelSmoke.java` and `-TableCancel`. It shows a Stage with the real table, skin, column and cell factory. It runs unarmed programmatic cancel, an in-editor synthetic primary press followed by Escape dispatched to the focused editor, and the same press followed by `table.edit(-1, null)`. The probe records drafts, model values, actual property changes, commit event row/column/value, focus and selection across each action. It checks editor teardown, no commits or model changes in the first two cases, and no double commits or cross-row writes. [Exact commit diff](https://github.com/ssu95a/fore25/commit/8ead483ae4eba6a972b474ea969aa783e953b33e)

**Confirmed in source.** The production table mouse filter records the editing position on press, Escape clears it, and `cancelEdit()` explicitly fires an edit-commit event when that position is present. A single event carrying the draft and matching a single model change after only press plus programmatic cancel supplies behavioral evidence of that branch without private-field access. That outcome is recorded and allowed. If no commit occurs, the probe reports UNKNOWN for mouse-capture coverage. Whether an actual outside click or native Escape reproduces the same behavior, and whether any genuine discard action incorrectly saves a value, remain open. Synthetic events exercise JavaFX dispatch. Native pointer targeting, focus-loss/click-away behavior and Dataset persistence are outside this probe.

**Verification.** On JDK 25.0.1, compiled all four GUI harnesses against existing project classes and the resolved GUI-004 dependencies. PowerShell parsing and dispatch for default, `-Editors`, `-TableEditing`, and `-TableCancel` passed. A Windows batch receiver confirmed native argument boundaries for a settings path with spaces and brackets. Omitted and missing-file cases also passed. No Maven credentials were read for these checks. Both staged whitespace checks passed. GUI-005 PASS is the user's reported result for programmatic edit, synthetic Enter and programmatic cancel. GUI-006 interactive JavaFX 25 result remains UNKNOWN pending user execution.

From the repository root on an interactive Windows desktop with JDK 25:

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableCancel -SettingsFile 'C:\Path With Spaces\settings.xml'
```

Omit `-SettingsFile` to use existing Maven configuration. `GUI-006 PASS` requires the expected Escape and control invariants plus observed mouse-armed commit. The harness reports the scenario and before/action/after diagnostics for investigation.

Production code, public/protected API, POM, Maven wrapper, JInvCommon, main, D6/D7, logback, JInvXMLViewer and ru.inversion.diff were outside the change.



---

## Reply GUI-007

**Status** DONE, investigation and test-only probe. Fast-forward to `0b4b2d65b05ec637959ca3a81a81df5d4d650cd3` from `8ead483ae4eba6a972b474ea969aa783e953b33e` on `migration/java25-correctness`. The test commit and this reply are published atomically and checked with `git ls-remote`. [Complete source diff](https://github.com/ssu95a/fore25/commit/0b4b2d65b05ec637959ca3a81a81df5d4d650cd3)

**Observed in the user's GUI-006 run.** The mouse-plus-Escape scenario discarded the model change and emitted zero commits. The same editor reopened with that discarded draft while the model was still Original. In the next GUI-006 scenario, the user-supplied probe wrote a different draft before committing; that run does not establish that an untouched reentry commits the previous draft.

**Lifecycle.** Legacy `startEdit()` calls `super.startEdit()` before using the editor. Local JavaFX 25 bytecode shows that `TableCell.startEdit()` calls its item-update routine before entering editing state. Legacy `updateItem(T, boolean)` assigns text to the editor only for a nonempty item while the cell is editing and the editor already exists. On first allocation Legacy explicitly clears the fresh TextField after creation. On reentry it reuses the field and sets the cell label from the converter, never assigning that label to the reused TextField at start. This establishes first-allocation behavior (blank), while the intended UX for each new session remains unspecified. Legacy cancel removes the graphic and filters without resetting the TextField, and JavaFX superclass cancel emits cancellation without refreshing item text. A dirty item can invoke an item refresh during a later layout and potentially reset text while editing. A layout pulse alone does not guarantee an item refresh. The reuse conditions of interest are the same realized cell, the existing editor and absence of a refreshing update during the new edit.

**Probe.** `-EditorReentry` uses the production Legacy cell and skin in a visible Stage without a DB. It records the first edit, sets a unique draft, routes synthetic Escape, and requires the model and commit counts to stay unchanged. It reopens the same realized cell without editing its text and logs the initial editor identity, draft and model immediately and after a pulse. Then it routes an in-editor synthetic mouse press and calls `table.edit(-1, null)`. It correlates commit event row/column/value with actual property changes and requires the second row to stay untouched. The program prints GUI-007 REPRODUCED and exits nonzero only for the diagnosed stale-draft commit, or reports other invariant/setup failures independently. It reports UNKNOWN if no mouse-armed commit is observable. GUI-007 PASS means that the exercised commit carried a value other than the discarded draft. It imposes no exact initial-text policy. Physical click-away and Dataset persistence remain outside this scenario.

**Local verification.** The four Java harness sources compiled against existing production classes and resolved JavaFX 25 dependencies. PowerShell parsing and dispatch passed for default, Editors, TableEditing, TableCancel and EditorReentry with SettingsFile. Staged whitespace checks passed. Interactive JavaFX 25 GUI-007 runtime remains UNKNOWN pending user execution. No production Java, API, POM, wrapper, JInvCommon or deferred-module change.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -EditorReentry -SettingsFile 'C:\Path With Spaces\settings.xml'
```



---

## Reply GUI-008

**Status** DONE. Fast-forward to `fa4af1b688b4e20662663a110bad2b86fe1fe48c` from `0b4b2d65b05ec637959ca3a81a81df5d4d650cd3` on `migration/java25-correctness`. The fix and this reply are published atomically and both remote refs verified. [Exact production and regression diff](https://github.com/ssu95a/fore25/commit/fa4af1b688b4e20662663a110bad2b86fe1fe48c)

**Root cause and fix.** Legacy `startEdit()` reuses the TextField and previously refreshed only the cell label. The JavaFX 25 superclass updates the item before entering editing state, so the Legacy update hook cannot be relied on for editor initialization. Each successful new session now initializes the editor from the current item before attaching it and requesting focus. An active session ignores another start request. Null starts blank. A configured converter formats non-null items, and string form is a defensive start-time fallback without a converter. Existing conversion on commit keeps its previous contract. Resetting only on Escape would leave the confirmed first-allocation problem. Relying on layout refresh would leave setup timing dependent on item invalidation. Disabling mouse-armed commit would change established Legacy behavior. The change in visible behavior is that first edit of a nonempty String now starts with its value instead of blank. Public/protected declarations match before and after, checked with javap. No changes to JInvCommon or deferred modules.

**Local RED/GREEN on interactive Windows Java 25.0.1 / JavaFX 25.** The existing user-reported GUI-007 RED was reproduced locally against the baseline class. Escape produced zero commits and property changes. Untouched reentry kept the draft through a pulse, and synthetic mouse press plus programmatic cancel committed it exactly once to row 0. A separate cold-only run of the same cold assertion against the baseline showed row 1 change from Other to an empty string with zero typing. Both RED cases exited 1. On the fixed Maven-built class, Escape still produced zero commits. Reentry showed Original both immediately and after a pulse. Untouched armed cancel emitted one event carrying Original and zero property changes. Cold first edit showed Other and produced one event carrying Other and zero property changes. No cross-row writes or duplicate commits. The end-to-end runner printed GUI-007 PASS and exited 0.

**Additional checks.** Local Maven 3.9.11 offline `-Pbuild compile` and the end-to-end dependency classpath build succeeded with the existing custom settings and cache. All smoke sources compiled on JDK 25. GUI-001, GUI-004, GUI-005 and GUI-006 also passed on the local JavaFX 25 desktop with the rebuilt cell and real project classes. Staged whitespace checks passed. The tests use synthetic input and in-memory properties. Physical click-away, production Dataset persistence and arbitrary converter round trips remain outside the matrix. A separate user rerun in the corporate environment is pending.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -EditorReentry -SettingsFile 'C:\Path With Spaces\settings.xml'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableCancel -SettingsFile 'C:\Path With Spaces\settings.xml'
```



---

## Reply GUI-009

**Status** DONE. Fast-forward from `fa4af1b688b4e20662663a110bad2b86fe1fe48c` to `0a328b9f1ec960837862db2cd785abf2a42309ec` on `migration/java25-correctness`. The test commit and this reply are published atomically and both remote refs are verified with `git ls-remote`. [Exact test and runner diff](https://github.com/ssu95a/fore25/commit/0a328b9f1ec960837862db2cd785abf2a42309ec)

**Design.** A visible Stage with production CSS, real `JInvTable`, `JInvTableColumn`, `JInvTableViewSkin`, and the real `DSFXAdapter.bindTable()` binds three actual JInvCommon ArrayDataSet rows. Two ordinary JPA-annotated String properties bind via `setFieldName()`, EntityMetadataFactory and the production cell factory. The probe installs no custom cell factories or model copies. Source inspection found that a controller is optional in `bindColumns()`, and the fixture has neither SQL sort metadata nor a query expression needing a dialect. The skin's filter title listener branch applies to XXIDataSet. This route worked with no controller or BaseApp bootstrap.

**Verified on local interactive Windows, Java 25.0.1 / JavaFX 25.**

- The Legacy cells rendered A/Alpha, B/Bravo and C/Charlie in two columns. All three TableView entries were the identical objects returned by ArrayDataSet.
- Synthetic Down sent through the focused table moved selection and Dataset 0->1. Then Dataset cursor 1->2 selected row 2. Independent traces for navigation and selection both read [0->1, 1->2], with exactly one adapter navigation callback per action and correct row identities throughout.
- Mutating the existing bean left the visible text at Charlie through a pulse. The production column uses StubObservableValue, whose listener registration methods are no-ops. `adapter.refresh()` rebuilt visible values and rendered Charlie updated, keeping the selected row and the neighboring value.
- The adapter observer overrides callbacks only to count and delegates each to the production implementation. A test subclass of real ArrayDataSet invokes its inherited event publisher to exercise Dataset-level notification, since ArrayDataSet.executeQuery(boolean) only positions the cursor. Independent listeners proved delivery before and after adapter.close(). After close, real cursor navigation, the explicitly emitted Dataset notification, and updateCurrentRow reached the independent listeners, with zero callbacks to the closed adapter and no selection move from post-close cursor navigation. The test does not treat adapter.close() as TableView disposal.

**Checks.** JDK 25 javac for all GUI sources, PowerShell parsing and dispatch for all six modes, and staged whitespace checks passed. Full PowerShell launcher with the existing custom Maven settings and local cache completed Maven `-Pbuild compile` and dependency classpath resolution, then printed `GUI-009 PASS` and exited 0. A separate corporate rerun is pending. Physical input, SQLDataSet, business forms and DB persistence are outside the observed scope. Only the Java probe and PowerShell test runner changed.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -DataBinding -SettingsFile 'C:\Path With Spaces\settings.xml'
```



---

## Reply GUI-010

**Status** DONE for standalone production FXML/controller and SDI close. Test-only fast-forward from `0a328b9f1ec960837862db2cd785abf2a42309ec` to `789c2e59de58a963701f72fa46fe5f02e3de3df8` on `migration/java25-correctness`. The test commit and this reply are published atomically. Both remote refs are checked with `git ls-remote`. [Exact test and runner diff](https://github.com/ssu95a/fore25/commit/789c2e59de58a963701f72fa46fe5f02e3de3df8)

**CONFIRMED in source.** `FXFormLauncher.showInternal()` delegates to `AbstractBaseController.internalShow()`. It calls `BaseApp.APP().reportGuiLaunch()` before FXML and later uses the application's view preference service for frame mode. `initFormController()` attaches TaskContext and ViewContext, initializes keyboard handling, installs Stage close/show handlers and calls `initViewSettings()`. First show invokes `internalInit()`, whose `beforeInit()` needs BaseApp ModuleService and can check a license. `AbstractBaseController.initialize(URL, ResourceBundle)` is the separate FXMLLoader entry point that binds the return properties and registers the lifecycle listener. `ViewContext.of(stage)` can wrap an explicit Stage without application globals. The existing production `JInvTextAreaForm.fxml` declares its own `JInvTextAreaFormController`, injected TextArea, and standard OK button.

**CONFIRMED on local interactive Windows, Java 25.0.1 / JavaFX 25.** FXMLLoader loaded the production resource and exact production controller. The fixture explicitly supplied an existing Stage, ViewContext, String payload, edit mode, empty init properties and a return callback, with saved dimensions disabled. Package access lets it invoke the real controller `init()`, standard button configuration and register the real SDI `internalOnClose` handler without reflection, subclassing or stubbing BaseApp. `init()` populated the injected editor from controller data. A pulse confirmed visible production CSS, Legacy TextArea skin and laid-out controls. Programmatic OK fired the production action, which set the bound return result and dispatched one WINDOW_CLOSE_REQUEST. The real handler reached ON_OK then ON_CLOSE, delivered one RET_OK callback with no exception and hid the form. The production close-resource progress Stage appeared and disappeared, leaving no showing windows. This uses the no-entity, no-owned-TaskContext branch. Saved dimensions are disabled and the form collects no preference records, so the DAO's empty-list guard avoids SQL.

**UNKNOWN outside this run.** Full launcher startup, first-show BEFORE_INIT/INIT/AFTER_INIT/RUNTIME orchestration, login, keyboard setup, ModuleService, licensing, nonempty preferences, owned TaskContext cleanup, SQLDataSet, business forms and physical input. The next launcher check needs an actual initialized BaseApp with the application services and the form's supported TaskContext, on a sanctioned desktop. A standalone Stage cannot exercise that entry point. GUI-009 remains user-confirmed PASS for ArrayDataSet, and Caffeine 2.9.3 Unsafe warnings remain DEFERRED third-party compatibility debt.

**Verification.** Compiled all GUI probe sources on JDK 25. PowerShell parser and dispatch checks passed for all seven modes. Maven `-Pbuild compile` and dependency classpath resolution completed with existing custom settings and local cache, followed by `GUI-010 PASS` and exit 0. Standalone direct GUI invocation also passed. The unnamed-module and missing icon path warnings were nonblocking. Staged whitespace checks passed. Only the probe and test runner changed.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -FormLifecycle -SettingsFile 'C:\Path With Spaces\settings.xml'
```



---

## Reply GUI-011

**Status** Read-only investigation complete. Full-launcher execution BLOCKED under the isolated no-login/no-DB constraints. JavaFX 25 full-launcher runtime **UNKNOWN**. GUI-010 remains the user's confirmed PASS for the standalone production FXML/controller and SDI close path. No executable launcher probe or working-branch commit. The verified working branch remains `789c2e59de58a963701f72fa46fe5f02e3de3df8`.

### CONFIRMED dependency chain

1. `FXFormLauncher.show()` assembles launch options. `showInternal()` delegates to `AbstractBaseController.internalShow()`, which calls `BaseApp.APP().reportGuiLaunch()` synchronously before scheduling FX work. Without BaseApp the path ends here. The FX task loads FXML, reads frame mode from the actual ViewPrefAppService and PRP configuration (SDI is the fallback), creates and attaches the Stage and controller, then calls `initFormController()`. `ViewContext.of(stage)` can wrap a real explicit Stage but supplies neither app services nor login context. [FXFormLauncher](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/FXFormLauncher.java#L376) [AbstractBaseController](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/AbstractBaseController.java#L474)
2. `BaseApp.init()` publishes the singleton and performs pre-run configuration, but full `start(Stage)` prepares the primary ViewContext, calls `LoginManager.login()`, and on success runs the upgrade check, after-login configuration and main-window startup. Login uses an authenticated datasource or dialog; the pseudo-connection setting still goes through the login flow. `internalAfterLogin()` initializes DB_USER and after-login properties and installs database locale handling. The in-repo BaseApp subclass SearchMain inherits the normal start/login path. No supported no-login BaseApp test bootstrap was found in the repository or probes. Calling init alone is insufficient evidence of an initialized application, and was not attempted. [BaseApp init/start](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/app/BaseApp.java#L408) [LoginManager](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/app/login/LoginManager.java#L340)
3. `initFormController()` receives TaskContext, ViewContext, mode, data and result property, initializes keyboard handling and view settings, installs the close handler, and registers one-shot initialization on Stage showing. `internalInit()` transitions BEFORE_INIT -> INIT, invoking license check when SSCODE is present, the real ModuleService, state decorator, data/FXEntity setup, controller `init()`, control binding/configuration and standard buttons. It then enters AFTER_INIT and RUNTIME. The TextArea controller inherits null SSCODE, so its per-form license check is skipped by production logic. ModuleService lookup still executes. A supplied non-owned TaskContext still enters the session-title path; inspection with `javap -c` confirmed the dependency's `assignSessionTitle()` and `restoreSessionTitle()` obtain a JDBC connection for Oracle `dbms_application_info.set_action`. Ownership determines context closing, not those calls. [Controller initialization](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/AbstractBaseController.java#L1292) [Before-init hook](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/AbstractBaseController.java#L1475)
4. Passing null TaskContext is not a supported isolation strategy. `internalAfterInit()` calls `getTaskContext()`, which lazily creates an owned context, and asks the real view preference service for a connection indicator. That service reads DB_USER preferences, whose uncached PrefStorage path uses the application's common TaskContext and executes a SQL call. The indicator lookup can catch errors and continue; reaching RUNTIME alone would therefore not establish a healthy bootstrap. The system's existing `JInvTextAreaForm.show()` passes the app's common TaskContext. Its String payload is not an entity and avoids entity-save work, but leaves the application's session and preference dependencies in place. [After-init](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/AbstractBaseController.java#L1666) [View preference indicator](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/app/service/ViewPrefAppService.java#L1017) [Production TextArea entry](https://github.com/ssu95a/fore25/blob/789c2e59de58a963701f72fa46fe5f02e3de3df8/src/main/java/ru/inversion/fx/form/JInvTextAreaForm.java#L23)

### Smallest supervised next experiment

Decide whether an existing, normally authenticated corporate JavaFX 25 desktop session may be used for a single TextArea form. Within that app's approved test entry point, invoke the real nonmodal `FXFormLauncher<String>` with its existing parent ViewContext, actual non-owned TaskContext, production JInvTextAreaForm FXML, fore bundle, a String payload and saved dimensions disabled. Register `controllerCallback` before show and use it to attach the lifecycle listener before the Stage is shown. Register `closeCallback` for exactly one RET_OK and error observation. Verify visible payload and BEFORE_INIT -> INIT -> AFTER_INIT -> RUNTIME, then press standard OK and observe ON_OK -> ON_CLOSE, window teardown, close-resource completion and parent context still operational. Treat any initialization exception, including caught indicator/prefs errors, as evidence to investigate. This is a plan only. No runtime proof of corporate services, preferences or cleanup exists yet for this path.

Validation was inspection of repository sources and dependency bytecode, plus clean branch and whitespace checks. No application, login, SQL session or launcher was started. No `-FullFormLauncher` command exists. Production, tests and configuration were left intact. Caffeine remains deferred.



---

## Reply GUI-012

**Status** DONE, test-only. Working branch fast-forward from `789c2e59de58a963701f72fa46fe5f02e3de3df8` to `2077722f0fb27b807dfa9bbac4bf9f43cf1d3dbc`, published atomically with this outbox reply and checked via `git ls-remote`. [Exact source diff](https://github.com/ssu95a/fore25/commit/2077722f0fb27b807dfa9bbac4bf9f43cf1d3dbc)

### Confirmed hierarchy and source-level contracts

```text
TextField -> JInvTextField
  -> JInvRegExpTextField
  -> F7FilterTextField
  -> ParamCellTextField (abstract; anonymous implementations in filter editors)
  -> JInvTextFieldCUR -> JInvCURTextField (deprecated alias)
  -> JInvValueField<T>
       -> JInvNumberField<T>
            -> JInvIntegerField
            -> JInvLongField
            -> AbstractBigDecimalField
                 -> JInvBigDecimalField -> JInvPercentField
                 -> JInvMoneyField
       -> JInvTimeField
       -> JInvTimeFieldNew
       -> JInvTextFieldFormatted
       -> JInvCustomValueField<T>
PasswordField -> JInvPasswordField (adjacent)
TextArea -> JInvTextArea (shared ITextFieldBase boundary)
```

| Class | Text, value, normalization and state | Runtime boundary / priority |
|---|---|---|
| JInvTextField | Text is the value surface. Case formatter, skin context menu, tooltip and selection cache; trim listener exists but is not installed by the constructor. State starts NULL. Validated LOV requires controller and validator manager in AFTER_INIT/RUNTIME; completion can replace or append text. | Base edit, menu and focus tested. LOV, skin replacement and external/inner button lifecycle UNKNOWN. |
| JInvRegExpTextField | Inherits base formatter and skin. Text listener checks nonempty text/configured regex, marks ERROR on failure and restores NULL/VALUE from ERROR. No typed property. | Standalone regex cases feasible; validation transitions on initial entry and clearing UNKNOWN. |
| F7FilterTextField | Text listener switches VALUE/LIST/EXPRESSION modes and validates according to filter metadata, with empty text leading to NULL on the value path. | Static colors dereference BaseApp view preferences; isolated construction is outside this probe. Filter correctness and LOV UNKNOWN. |
| ParamCellTextField | Inherited text/formatter; overridden keyboard handlers send Enter/focus loss to commit and Escape to cancel. F9 can invoke LOV. Constructor changes shared focus-on-error flag. | Needs concrete filter cell integration to exercise commit/cancel; ordering and shared focus effect UNKNOWN. |
| JInvTextFieldCUR | Separate String curValue trims and maps null to empty; writes text, and early form lifecycle changes sync the curValue. CUR validator and LOV button integrate with the form. | Default lazy LOV uses BaseApp common TaskContext; check/choice semantics UNKNOWN in real forms. |
| JInvCURTextField | Deprecated alias inheriting CUR behavior and dependencies. | Same boundary as CUR. |
| JInvValueField | Abstract typed property, inherited text and skin; clipboard copies full typed value or selected text without spaces; accepted LOV value is converted to declared type. Null/state semantics are subclass-owned. | Typed clipboard and LOV paths UNKNOWN. |
| JInvNumberField | Text/value listeners use reentrancy flags. Empty maps to null/NULL after a real text change; converter exceptions mark ERROR. Focus loss reformats non-error values without reparsing through the text listener. | Constructor mismatch confirmed below. Real focus and event count tested in four descendants. |
| JInvIntegerField | Nullable integer property and fixed TypeStringConverter through JInvCommon. Inherits base formatter and numeric focus/state rules. | Min/max and upper overflow tested. |
| JInvLongField | Nullable long property and fixed TypeStringConverter. Same rules with 64-bit range. | Min/max and upper overflow tested. |
| AbstractBigDecimalField | Non-null typed assignments use configured scale and HALF_UP. Null remains null; formatting delegated. | Data integrity on scale and locale round trips is higher priority than cosmetic output. |
| JInvBigDecimalField | Parser maps comma to dot and removes regex whitespace. Display uses configured grouping, space separator and dot decimal. Defaults: scale 2, grouping off. Mutable formatters shared by a weak cache. | Grouped comma input, rounding and focus tested with grouping enabled. Dynamic scale/current rendered value and off-FX access UNKNOWN. |
| JInvPercentField | Inherits decimal parser, display and rounding; configurable static default scale with per-field override. | Standalone feasible. No GUI-012 evidence for percent-specific scale changes. |
| JInvMoneyField | Default scale 2; shared DecimalFormat, MoneyStringConverter and bounded parse cache. Accepts separators, grouping spaces and shorthand suffixes. Typed property enforces scale; converter discards its non-mutating round() return. | Grouped comma parse, HALF_UP and focus tested. Shorthand, malformed suffixes, settings changes, precision extremes and cross-thread formatter/cache behavior UNKNOWN. |
| JInvTimeField | LocalTime, seconds mode, dedicated formatter and JInvTimeSkin. Guarded text/value updates; conversion failure marks ERROR, empty clears value, focus loss normalizes valid values. | Separate standalone time probe. Range, partial edits and seconds toggling UNKNOWN. |
| JInvTimeFieldNew | LocalTime with replacing mask formatter. Text listener treats leading underscore as NULL and otherwise calls LocalTime.parse; no empty guard at charAt(0). Value changes write empty or formatted text. Inherited button skin. | Source-level exception candidate only, since the actual formatter may mask some empty paths. Check real clear/delete, paste, invalid time and seconds toggling in GUI-013. |
| JInvTextFieldFormatted | String value, mask formatter replaces base formatter when configured. Empty clearText leads to empty value/NULL, partial masked text ERROR; complete text yields masked or stripped value, and value changes write back to text. | Standalone feasible. Partial masks, paste/delete, mask changes and feedback UNKNOWN. |
| JInvCustomValueField | Delegates property, type and text-state calculation to ICustom. No default value/null contract. Each setCustomImpl adds another text listener capturing that implementation. | Lifecycle candidate when replacing implementations; no runtime proof. Use a real configured implementation for subsequent tests. |
| JInvPasswordField | Separate JavaFX PasswordField with Legacy required/validation support. | Inventory only. |
| JInvTextArea | Separate TextArea and skin; shares ITextFieldBase value/label/LOV boundary. | GUI-004 already covers its edit/menu behavior. |

### Local interactive evidence and triage

On Windows Java 25.0.1 / JavaFX 25, the visible Stage used production CSS and real JInvTextFieldButtonSkin instances. The plain field passed empty/null/normal text, programmatic selection and replacement, and menu ownership when an application handler or custom menu was present. All four numeric fields passed typed assignment, valid edit, invalid edit preservation with ERROR, same-value recovery, clear-to-null, and a second valid edit. Each produced four value notifications and six text notifications before focus testing, and zero value changes on focus loss. Integer/Long upper overflow retained the old value. Both decimals normalized grouped comma input to value 12345.69 at scale 2, and displayed 12 345.69 after focus loss on the test desktop. Solo constructor samples confirmed that all four numeric String constructors with "42" render "42" while typed value remains null and state NULL. Source explains the divergence: initial text is passed to super before the numeric listener is installed. This is a confirmed observable integrity inconsistency; intended constructor contract, external usages and persistence impact remain UNKNOWN. In-repo creation sites found use no-arg constructors. The diagnostic reports this observation separately from the PASS matrix.

Prioritize that constructor/value divergence and time/mask conversion/clearing before lifecycle risks. Next lifecycle candidates are LOV listener replacement, repeated custom-implementation listeners and direct skin listeners surviving dispose. Shared DecimalFormat/cache concerns require workload/threading evidence; no performance or cosmetic fixes are proposed. GUI-013 should independently test both time fields and formatted masks through real clear/delete, invalid/partial text, paste, programmatic assignment, focus loss and seconds toggling, with uncaught FX exception capture. Keep that separate from numeric contract decisions.

Full PowerShell launcher with existing custom settings completed Maven -Pbuild compile and dependency resolution, then printed GUI-012 PASS with exit 0. JDK 25 javac for all GUI sources, PowerShell parsing and all eight dispatch modes, and staged whitespace checks passed. The probe distinguishes RED invariants from execution/setup failures. Physical input, actual LOV providers, skin replacement and application validation dialogs were outside this run. No production changes.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFields -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply GUI-012A

**Status** DONE. Fast-forward from `2077722f0fb27b807dfa9bbac4bf9f43cf1d3dbc` to `0ee740be4ff8a314a0a3b08f280b0bbda3cde770` on `migration/java25-correctness`, published atomically with this reply and verified via `git ls-remote`. [Exact source and regression diff](https://github.com/ssu95a/fore25/commit/0ee740be4ff8a314a0a3b08f280b0bbda3cde770)

**Contract and usage.** Source search of production Java, XML and FXML found no live String-constructor caller or FXML declaration for these numeric classes. Controls creates Integer, Long and BigDecimal via no-arg constructors; Part_FindById uses no-arg Long; the Dataset aggregators instantiate no-arg JInvNumberField. Runtime behavior in downstream callers remains UNKNOWN. String construction uses the initial-text superclass overload, while typed overloads explicitly set the typed property. Neither the constructor declarations nor repository callers establish a display-only numeric mode. The same text entered after construction parses immediately, and merely leaving a nonempty String-constructed field previously erased the text. Treat valid initial numeric text as input to the existing typed conversion, consistent with runtime edits. Preserve the literal entered spelling until normal focus formatting. Null and empty remain null/NULL; malformed text remains visible with ERROR and no typed number.

**Fix.** Reuse the same text-to-value conversion routine from the text listener and constructor initialization. It keeps the existing guards, converter lookup, error handling, value property, and rounding. Generic JInvNumberField uses TypeStringConverter(Number.class); Integer and Long use their existing fixed converters and nullable properties. Decimal and Money continue to use their existing converters and AbstractBigDecimalField's scale/HALF_UP property; Percent continues to supply its own default scale through the decimal hierarchy. The initializer is package-private and each built-in concrete String constructor calls it only for its exact runtime class. Thus an ancestor cannot trigger a derived converter, value setter or scale override before the descendant is initialized, especially BigDecimal -> Percent. Unknown downstream subclasses keep their legacy initialization behavior. The pre-existing valueProperty lookup used for listener registration is unchanged. No text toggling and no new public/protected signatures.

**Local RED/GREEN on interactive Windows JDK 25.0.1 / JavaFX 25.** On baseline, all five leaf String constructors with 42 displayed 42 with null/NULL, then lost all text after untouched focus loss. Invalid text stayed in NULL. The final harness was also run against the six recompiled baseline classes and printed GUI-012 RED (exit 1), including generic Number mismatch. On GREEN the same harness reported 42 or 42.00 with VALUE at construction and after untouched focus, with zero value notifications. Null/empty and invalid cases passed for all five fields; the three decimal leaves rounded 42.555 to 42.56. Typed Integer/Long/BigDecimal/Percent constructors and the existing GUI-012 live numeric and base field matrix passed. The generic Number initial value matched the existing edit path. Full PowerShell launcher with custom settings completed Maven -Pbuild compile and dependency classpath resolution, then printed GUI-012 PASS and exited 0. javap -protected output was identical for all six production classes. Staged whitespace checks passed; the runner and other modes were untouched. This establishes local behavior with programmatic focus and input, while a separate user rerun, downstream subclasses and domain persistence remain unverified.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFields -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply VF-001

**Status** DONE. Fast-forward from `0ee740be4ff8a314a0a3b08f280b0bbda3cde770` to `44b7fed91ebe394cc691f553d74847df043c7c54` on `migration/java25-correctness`, published atomically with this reply and verified using `git ls-remote`. [Exact production and regression diff](https://github.com/ssu95a/fore25/commit/44b7fed91ebe394cc691f553d74847df043c7c54)

**Typed data and validation contract.** Binder.bindValueControl binds the field's typed valueProperty bidirectionally to the FXEntity property. Controls.getValue returns that typed value for JInvValueField. The visible VF-001 probe uses the same JavaFX bindBidirectional API with SimpleObjectProperty as an in-memory model surrogate, and does not exercise Binder, FXEntity or an actual form. The actual standard OK source path in VM_INS/VM_EDIT/VM_NONE installs the StateValidator via configControls, calls ValidMan.validate in internalOnClose before onOK, and consumes the close request on failure. ValidMan runs the state gate before the other validators when validation proceeds. StateValidator rejects an ERROR control when it is not read-only. This is source evidence only. Actual custom actions, validators and business persistence remain UNKNOWN.

**Interactive RED/GREEN, Windows Java 25.0.1 / JavaFX 25.** Same visible Stage and production skin with JInvIntegerField and JInvMoneyField before and after. Initial state was null/NULL. Model assignment updated both sides; valid editing, invalid draft, recovery, clear-to-null and second recovery ran in sequence. In ERROR, the visible invalid draft kept the last valid field and model value and made no typed change. Per field, the pre-focus sequence had five exact field/model transitions and six text notifications. Valid focus loss made zero typed/model changes and at most one text reformat. No callback storm observed.

| Returned ClipboardContent | RED | GREEN |
|---|---|---|
| Integer full ERROR, visible bad integer | 42 | bad integer |
| Money full ERROR, visible bad money | 12346.70 | bad money |
| Integer full valid | 42 | 42 |
| Money full valid, visible 12 346,70 | 12346.70 | 12346.70 |
| Money grouped partial, selected 12 346 | 12346 | 12346 |
| Both ERROR partial, selected bad | bad | bad |
| Both empty and cleared | no string | no string |

The RED run exited 1 only on the invalid full-copy checks. The GREEN run printed VF-001 PASS and exited 0. Tests invoked actual getClipboardContent directly. The OS clipboard and physical input were outside the matrix. The correction is confined to JInvValueField.getClipboardContent: on full nonempty ERROR selection it returns the exact selected visible text. Full valid copies still use the typed value when nonnull. Partial copies still remove spaces. The numeric synchronization and standard validation code were untouched. No public/protected API change.

**Source-only lifecycle findings.** JInvTextField.setLOV sets the new reference, invokes onSetLov and adds a new anonymous listener to that LOV's valueProperty. Neither replacement nor unbindLOV detaches the old listener; unbind clears the reference and removes the button. The listener calls setTextValueFromLov with a lookup of the current getLOV, so stale notifications could act on the replacement or a null reference. Repeated same-instance registration can attach multiple listeners. JInvCustomValueField.setCustomImpl updates the current implementation used by valueProperty and adds a listener that captures the passed implementation. Prior listeners can still invoke replaced implementations; reattaching the same implementation can duplicate the callback. Replacement of a bound implementation may also strand the original property binding, pending proof. For VF-002, use a supported real no-DB LOV provider if available, exercise A -> B -> unbind and repeated same-provider install with callback counts, then independently test custom implementation replacement, clearing and property identity. No lifecycle production changes in VF-001.

Maven -Pbuild compile and dependency classpath generation succeeded with the existing custom settings for both runs. All GUI sources compiled with JDK 25. PowerShell parser and nine dispatch modes passed. Staged whitespace checks passed.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ValueFields -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply VF-002

**Status** Custom listener ownership FIXED and verified. Dynamic bound-property replacement needs a contract decision. LOV read-only, standalone runtime BLOCKED. Test/fix fast-forward from `44b7fed91ebe394cc691f553d74847df043c7c54` to `e5e9032d3d455efb92f7cfabda0cdb4fbee86648` on `migration/java25-correctness`, published atomically with this reply and verified via `git ls-remote`. [Exact fix and regression diff](https://github.com/ssu95a/fore25/commit/e5e9032d3d455efb92f7cfabda0cdb4fbee86648)

### Custom implementation

Repository Java and FXML search found no production callers of setCustomImpl and no dynamic replacement contract. The existing setter and delegated property support exercising implementation replacement and text callbacks in a standalone test. External callers and a promise of transparent migration of existing bindings are UNKNOWN. Since the field follows only one implementation for its value and type, letting retired implementations process current text is inconsistent with that ownership. Each setter call formerly added an anonymous listener capturing that implementation and never removed it. The narrow fix stores a single removable listener, detaches it before switching, uses only the active implementation, skips identity-repeat attachment and detaches on null. Installation still does not process existing text. On detach it leaves state alone and does not define typed access without an implementation. Property delegation, public and protected declarations, and JInvValueField clipboard/typed semantics are unchanged.

### Exact RED/GREEN evidence on Windows Java 25.0.1 / JavaFX 25

The visible real JInvCustomValueField used production skin and CSS. Counters A and B implement the real ICustom interface using distinct JavaFX properties. Initial text was `initial`, both callback counts were zero, state NULL and field/model null. A's original property was bound bidirectionally to an in-memory model. A's callback returns VALUE, B's ERROR, making the active state visible in the trace.

| Action | RED callbacks | GREEN callbacks | GREEN field / state / model |
|---|---|---|---|
| A, edit one | A:one | A:one | A:one / VALUE / A:one |
| Replace with B, edit two | A:two, B:two | B:two | B:two / ERROR / A:one |
| Model writes model-only with B active | no additional text callback | no additional text callback | B:two / ERROR / model-only |
| Install same B, edit three | A:three, B:three, B:three | B:three | B:three / ERROR / model-only |
| Reinstall A, edit four | A:four, B:four, B:four, A:four | A:four | A:four / VALUE / A:four |
| Clear implementation, edit detached | A:detached, B:detached, B:detached, A:detached | none | no active typed read / VALUE / A:four |

RED exited 1. On RED, obsolete A wrote A:two and later A:three into the original bound model even while B owned the field; after detach, obsolete A wrote A:detached. GREEN printed VF-002 PASS (custom listener ownership) and exited 0. No FX exception was observed. In both versions, replacement exposed B's property and the model continued to bind to A's original property. Reinstalling A re-exposed that exact original property. On GREEN, model-only stayed on A while B's edits updated B only; A reinstallation recovered the model-only value before the next edit. Transparent replacement under an existing binding remains BLOCKED as a contract decision. Choose whether to require callers to unbind/rebind explicitly or design a stable field-owned property with defined transfer, rebinding and null semantics. There is no silent binding transfer in this fix.

### LOV source audit and blocker

`AbstractLovBase` initialization dereferences `BaseApp.APP().getViewPrefService().getLovSmallCountRows()` and catches AppException only. A standalone no-BaseApp provider subclass would therefore fail superclass initialization with a null dereference. An in-memory value property alone cannot reach the real LOV API. No fake BaseApp or bootstrap mutation was used. Source confirms that every `JInvTextField.setLOV` registration installs a new listener, replacement drops the reference without removing the old listener, and `unbindLOV` clears the reference and button only. The old provider property holds its listener, which captures the field and resolves current `getLOV()`; repeated same-provider calls also register multiple callbacks. Stale update, duplicate invocation and post-unbind exception are source-level candidates. Actual counts, field mutations, exception and reachability were not measured. Binder and form/filter call sites use setLOV for configured providers; none of the reviewed usages establishes same-instance reinstallation as a promised feature. A dedicated test in an authorized real BaseApp context should cover A -> B -> B -> unbind with a real no-query provider and separate callback, binding and provider ownership diagnostics before a fix. No LOV code changed.

### Verification

Maven -Pbuild compile and dependency classpath generation succeeded via the existing settings. Local VF-002 RED/GREEN and post-fix VF-001 PASS used actual interactive JavaFX 25. JDK 25 compiled all GUI sources; PowerShell parser and all ten dispatch modes passed. Staged whitespace checks passed. Full form, SQL and physical input remain outside this matrix.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ValueLifecycle -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply VF-003

**Status** Read-only architecture investigation complete. Design approval pending. Working branch and remote HEAD remain `e5e9032d3d455efb92f7cfabda0cdb4fbee86648`. Only this mailbox reply was published.

### Evidence and current contract

A repository-wide usage search, including Java and FXML, found no production installation of ICustom, no production implementation or FXML declaration of this field, and no advertised replacement contract. The only executable usage found is the VF-002 test. External consumers may call the public raw setter or depend on property-object identity, so their behavior is UNKNOWN. [Field and ICustom](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/main/java/ru/inversion/fx/form/controls/JInvCustomValueField.java#L12) [VF-002 sequence](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/test/probes/gui/LegacyValueLifecycleSmoke.java#L95)

`valueProperty()` and `getClassValue()` delegate to the current implementation. The generic method and raw setter do not enforce a stable concrete runtime type or stable Property object across installations. `JInvValueField.getValue()/setValue()` consult the property at call time. Controls reads that typed value and writes by converting via the current type and setting the current property. The separate editor-string path reads displayed text. `Binder.bindValueControl()` instead calls `bindBidirectional` on the Property instance returned at bind time. JavaFX connects those objects; a later accessor returning another object cannot redirect the link. Binder also configures LOV and validation for the control at bind time. Native bidirectional relationships cannot be reliably detected or enumerated via Property.isBound(), which reports unidirectional binding. [JInvValueField](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/main/java/ru/inversion/fx/form/controls/JInvValueField.java#L40) [Controls set](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/main/java/ru/inversion/fx/form/controls/Controls.java#L112) [Controls get](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/main/java/ru/inversion/fx/form/controls/Controls.java#L159) [Binder](https://github.com/ssu95a/fore25/blob/e5e9032d3d455efb92f7cfabda0cdb4fbee86648/src/main/java/ru/inversion/fx/form/Binder.java#L101)

### User-confirmed runtime, VF-002 on Java 25 / JavaFX 25

| Phase | Display and state | Current typed property | Model bound at first setup |
|---|---|---|---|
| Install A on existing text | initial / NULL, no text callback | A, null | null on A |
| Edit one with A | one / VALUE | A, A:one | A:one |
| Install B, edit two | two / ERROR | B, B:two | A:one on A |
| Model writes model-only; repeat B then edit three | three / ERROR, one B callback on edit | B, B:three | model-only on A |
| Restore A, before editing | three / ERROR | original A, model-only | still model-only on A |
| Edit four then detach with null and edit detached | detached / VALUE, zero callbacks after detach | no implementation | A:four on original A |

A's original Property remains valid and bound, but is not the field property while B is installed. Runtime example: after B:two, a direct Controls.getValue read would see B:two by source, while a business-model read of the original binding sees A:one. VF-002 simulated the bind call with a JavaFX property, not a business form or persistence. After null, source guarantees that typed access via valueProperty/getValue/getClassValue or Controls conversion dereferences a missing implementation. The probe deliberately only observed text, the last state and the old model in that phase. Neither persistence impact nor a downstream broken caller is proven.

### Options and recommendation

| Contract | Correctness and compatibility |
|---|---|
| Configure once before any typed access or Binder call | Keeps the implementation-owned Property and its identity. Recommend treating the same instance as a no-op, null before configuration as still unconfigured, and rejecting a different instance or null after configuration before changing the listener, state or value. Typed access while unconfigured should fail explicitly, rather than reporting a false valid value. Requires ICustom to return the same nonnull Property and fixed compatible type for its configured lifetime. Preserves signatures and direct property ownership, but callers that legitimately replace or detach an already configured implementation would see a new failure. This cannot safely be limited to detected bound fields. |
| Stable field-owned Property | Binder and external listeners keep one object while implementations change. Changes the published property identity and any consumer assumption of getting the implementation's own property or subtype. Before switching, choose authoritative value (preserve field/model value versus adopt the replacement's value), validate the type and writability and define null/detach; do not rely on bindBidirectional's initial synchronization direction. Detach old listeners, install the new delegate in defined order, suppress feedback and reentrant overwrites, and leave the old configuration intact if transfer fails. Optional unconfigured phase, binding before configuration and text/state synchronization need explicit contracts. Useful when live replacement is a real requirement, with the broadest compatibility surface. |
| Caller-managed unbind/rebind | Retains current exposed property identity per implementation. Caller must retain and unbind the old Property, transfer the chosen authoritative value and reconnect the replacement to the model and dependent observers or validators. Existing Binder supplies no general automatic replacement protocol. Third-party bindings may be invisible, which makes missed rebinding a silent integrity risk. Could work inside a single audited owner transaction, but is unsuitable as a general field guarantee. |

**Recommendation.** Approve a configure-once field with fail-fast replacement and detach after configuration. The single design decision is whether applications must support swapping an implementation on an already configured/bound field. No repository usage requires it. If such a requirement is confirmed, use the stable field-owned property design with an explicit transfer policy instead of claiming the existing API can migrate bindings transparently.

**State is a separate axis.** Reinstalling A with B's ERROR and detaching with retained VALUE are confirmed stale states relative to the active implementation. State is only the last result returned by ICustom.setText and is independent of typed property changes; the current API has no side-effect-free validator or formatter from which to infer a new state. Setting NULL/VALUE from the typed value would conflate invalid draft and null model; calling setText during install could mutate an already-bound model. Under configure-once, rejecting the transitions before effects removes both replacement scenarios without assigning invented states. Initial nonempty text still has no defined replay policy. If replacement is required, specify a policy for text, typed value and validation state on replace/detach before implementation. Do not opportunistically reset ERROR or VALUE.

**Smallest follow-up after approval.** For configure-once, add a focused regression for first configuration, idempotent same-instance assignment, stable Property and model on rejected B/null, unconfigured access and unchanged state/text on rejection. Keep the original VF-002 evidence as the pre-contract baseline and make any future probe changes explicit because its current accepted replacement path cannot also assert rejection. Preserve VF-001 and retain active-only listener coverage. No new runtime was executed in VF-003. This report uses the user's JavaFX 25 result plus source, usage and Git checks. No implementation, tests or application configuration changed.



---

## Reply NUM-001

**Status** Test-only investigation complete, **RED reproduced**. Fast-forward from `e5e9032d3d455efb92f7cfabda0cdb4fbee86648` to `4c75d9943927aebe9c91e1ec235afce1c6a63f7d` on `migration/java25-correctness` was published atomically with this reply and verified via `git ls-remote`. [Exact test/runner diff](https://github.com/ssu95a/fore25/commit/4c75d9943927aebe9c91e1ec235afce1c6a63f7d)

### Contracts and usage

- `MoneyStringConverter` parses to raw BigDecimal using one optional leading sign, separators, spaces/NBSP and several shorthand suffixes. Its unused `round(new MathContext(...))` result does not affect that number. MathContext precision refers to significant digits, so assigning that result would create unrelated precision loss. Display formatting uses the public static mutable money formatter with its own rounding mode. Typed setting and accepted edits of both fields pass through AbstractBigDecimalField's property setter, which uses current scale and HALF_UP. This is separate from display formatting. Constructor paths remain consistent with GUI-012A.
- `JInvMoneyField` uses a static shared converter and static formatter. TableColumnMoney also returns that same public formatter, and the decimal TableColumn and tree column use its scale for defaults. The production settings setter has no in-repo invocation outside Money's static initialization found by search. `Controls` constructs JInvBigDecimalField with no args. No FXML declarations of these three field classes were found. Percent inherits decimal parsing and formatting with its own static default scale until its instance fraction property is created. No supported off-FX call path was established. External corporate access to the public formatter and converters is UNKNOWN.
- `JInvBigDecimalField` uses a lazily created inner converter, accepts commas as decimal points and strips regex whitespace. It looks up a mutable DecimalFormat by fraction digits and grouping and retains a strong reference while in use. Changing grouping or scale changes that field's formatter reference. This does not itself assign the existing typed value. The weak-cache key omits FORMAT locale and other symbol configuration; locale reuse across an existing key is a source-level concern, not stress-tested. Percent depends on this same mechanism; no new Percent runtime matrix in NUM-001.

### Local interactive Java 25.0.1 / JavaFX 25

| Scenario | Result |
|---|---|
| Direct parser exact decimal input | CONFIRMED 1.005, -1.005, zero, space/NBSP grouping, comma/dot and long precision preserved. The default formatter displayed 1.00 and -1.00 for the half ties. |
| Shorthand | OBSERVED +1.25K -> 1250.00, -2T -> -2000, 3M -> 3000000 and analogous Cyrillic suffixes. 12K34 -> 12034 and K -> 0 observed; intended shorthand grammar beyond the tested examples remains UNKNOWN. |
| Invalid direct input | CONFIRMED abc and 1.2,3 rejected. RED bare + and - both returned zero without any digits. |
| Typed assignment and edit | CONFIRMED both fields held 1.01 after typed 1.005 and -1.01 after edit -1.005. Long integral digits remained exact with HALF_UP to scale 2. Malformed 1.2,3 produced ERROR with zero typed notifications and kept the prior amount. Typed null and valid recovery passed. |
| Money draft after a valid amount | RED replacing 12.34 with a bare - produced text -, value 0.00, state VALUE, one text and one typed notification. The draft was accepted as a number and overwrote the previous value on the ordinary edit listener path. |
| Focus and settings | CONFIRMED both fields formatted on focus loss with zero typed notifications. Changing decimal grouping/scale left current text and typed value unchanged and the peer retained its formatter. After lowering scale 3 to 2, existing 1.245 stayed typed as 1.245 while the new converter display was 1.24. Whether live settings changes should rescale or refresh immediately is UNKNOWN. Money formatter replacement likewise left existing text/value alone; a new typed assignment used scale 3. |
| Money and decimal locale/grouping | CONFIRMED default spaced roundtrip, comma decimal at scale 3, and localized ar-EG digits under restored FORMAT configuration for both fields. RED in US FORMAT locale with money grouping=false: the formatter still emitted 12,345.67, which its own parser rejected at the second separator. Source sets grouping symbols when enabled but never calls setGroupingUsed with the flag. |

### Retained allocations and limits

JInvTextField skin, case formatter, text/focus/selection listeners and common control properties are baseline costs. Incrementally, JInvNumberField allocates a default TypeStringConverter and installs one text, one focus and one typed-value listener per field. Both decimal leaves override converter selection, so the inherited per-instance converter is still retained but neither leaf uses it. AbstractBigDecimalField allocates a distinct rounding ObjectProperty per field on listener registration; the inherited JInvNumberField value-property slot is bypassed. JInvBigDecimalField adds a formatter reference, one lazy nonstatic converter when exercised, and a lazy fraction-digits property/listener when configured. Money keeps the actual converter and DecimalFormat static. Parsing also has temporary per-miss allocations (builders, token list and arithmetic), outside the retained-field inventory.

Measured after warmup on the FX thread, read-only identity inspection in 100 decimal and 100 money objects held strongly through the count. All 100 freshly constructed decimal fields had null converter and formatter slots. After assigning a value they held 100 distinct converters sharing one formatter for their common configuration. Both batches had 100 distinct typed properties and 100 inherited default converter objects; Money's actual formatter/converter remained 1/1 static. The memory batch measures identity, not byte size or attached-scene layout costs. **Retained bytes UNKNOWN.**

The Money cache is access-order, strong and shared, with a bound of 250 pairs, not a per-field cost. A run of 300 more distinct strings left 250 entries and evicted the older sentinel. The same raw parse object was reused across global formatter replacement. That agrees with current exact parsing and unused rounding; settings-independent raw parsing did not cause incorrect output in the tested cache case. Hit-rate and allocation benefit beyond observed identity reuse UNKNOWN. Decimal weak slots/live were 5/5 in this run. A live field retains a strong reference; a format can be recreated after its final strong owner disappears and GC clears the weak referent. The source loop records a null slot using an index advanced only for live entries, so after dead entries it can replace the wrong slot and does not prune all dead wrappers. Longer growth or a leak was not established. No GC forcing, memory optimization or concurrency stress.

**One next correctness fix.** Reject nonblank sign-only input in MoneyStringConverter before it can yield zero, so the existing field ERROR path retains the previous typed amount. Use the same RED probe for GREEN; retain zero, signed valid amounts and verified shorthand grammar. Keep the independent grouping=false finding separate.

**Verification.** Full PowerShell/Maven launcher with existing custom settings completed BUILD SUCCESS and the visible JavaFX 25 probe exited 1 with four expected RED assertions (two signs, one field overwrite, one grouping roundtrip). JDK 25 compiled all GUI sources, PowerShell parsing and eleven dispatch modes passed, and staged whitespace checks passed. Tests used programmatic input/focus and no DB. Production remained unchanged. GUI-013 was stopped; its local draft and logs were retained under ignored target paths and were excluded from this commit.

```powershell
git pull --ff-only
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -MoneyDecimal -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply NUM-002

**Status** DONE. Focused sign regression GREEN. Full MoneyDecimal suite has one independently known RED. Fast-forward from `4c75d9943927aebe9c91e1ec235afce1c6a63f7d` to `13b60790a434a9d261dde3392342d6184823ac6b` on `migration/java25-correctness` was published atomically with this reply and verified via `git ls-remote`. [Exact production and test diff](https://github.com/ssu95a/fore25/commit/13b60790a434a9d261dde3392342d6184823ac6b)

**Fix.** Move the existing leading space/sign scan before the parse cache lookup. If only the sign and parser-tolerated spaces remain, throw NumberFormatException without passing through the cache or numeric accumulation. Space classification includes NBSP via Character.isSpaceChar. The existing trim/empty return stays in place. Numeric values, suffix grammar, scale, rounding, cache policy, formatter and public/protected declarations retain their existing behavior. The field's existing conversion-exception path sets ERROR and keeps the last valid typed value.

**Windows Java 25.0.1 / JavaFX 25 RED/GREEN.** Same strengthened visible MoneyDecimal probe against baseline and fixed Maven builds. Before the fix, all eight direct sign cases (bare signs, ordinary spaces, NBSP, mixed surroundings) returned zero. Both sign-only field edits overwrote the previous amount with 0.00/ VALUE and emitted one typed event. Baseline also retained the grouping check and printed NUM-001 RED findings=11 (exit 1).

- Focused GREEN. All eight direct inputs threw NumberFormatException. Editing 12.34 to minus left visible minus, typed 12.34 and ERROR. After recovery to -12.35, editing to plus left visible plus, typed -12.35 and ERROR. Each invalid edit emitted one text event and zero typed events. Recovery via -12.35 and +12.36 gave VALUE and one typed event each. Real signed and unsigned zero, signed numeric amounts, signed K/T/M samples, long precision and prior decimal assertions passed. Observed K -> 0 and 12K34 -> 12034 were unchanged.
- Remaining grouping RED. US FORMAT locale with grouping=false emits 12,345.67 and its own parser rejects it. The full runner printed NUM-001 RED findings=1; PowerShell surfaces the nonzero exit. BUILD SUCCESS and the GUI trace confirm actual execution.
- UNKNOWN. Physical keyboard and real persistence paths were outside this test. User rerun of this commit is pending.

Maven -Pbuild compile, dependency classpath generation and probe javac passed with existing custom settings. PowerShell parser and staged whitespace checks passed. The diff contains only MoneyStringConverter.java and LegacyMoneyDecimalSmoke.java.

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -MoneyDecimal -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply NUM-003

**Status** DONE / GREEN. Fast-forward from `13b60790a434a9d261dde3392342d6184823ac6b` to `2f88c30e8b46f0eeb51433265b1d9faaaf2d2a54` on `migration/java25-correctness`. Published atomically with this reply and verified via `git ls-remote`. [Exact source and regression diff](https://github.com/ssu95a/fore25/commit/2f88c30e8b46f0eeb51433265b1d9faaaf2d2a54)

**Cause and fix.** The shared DecimalFormat inherited the FORMAT locale's default grouping flag because the factory changed the grouping symbol and size without applying the boolean argument. One call to `setGroupingUsed(grouping)` in `JInvMoneyField.initDefaultMoneyFormatter()` now applies the setting. Enabled grouping retains the configured space separator and group size three. Decimal separators, fraction digits, HALF_UP value assignment, display rounding, public/protected API, and parser grammar/cache are unchanged.

**Local RED/GREEN on interactive Windows Java 25.0.1 / JavaFX 25.** The same strengthened smoke was used for both builds. RED found eight display/roundtrip assertion failures for disabled grouping (dot/comma, plus/minus), e.g. `12,345.67` and `-12,345,67`; the grouped cases and NUM-002 stayed green. After the fix, all eight US FORMAT combinations of sign, separator and grouping produced exact display strings and parsed to the original signed BigDecimal of scale 2:

| Decimal separator | Grouping disabled | Grouping enabled |
|---|---|---|
| Dot | `12345.67`, `-12345.67` | `12 345.67`, `-12 345.67` |
| Comma | `12345,67`, `-12345,67` | `12 345,67`, `-12 345,67` |

At each formatter replacement, the already existing money field retained typed `71.005` and displayed `71,005`, with zero text and value notifications. The direct formatter output reflects the selected scale/display rules while the stored property stays intact. Existing scale/rounding, long precision, shorthand, grouping, ar-EG samples, BigDecimalField and sign-only regressions passed. Locale and original formatter are restored by the existing teardown. Results for other locales, physical input and actual persistence remain UNKNOWN.

Maven -Pbuild compile, dependency lookup and probe javac passed with the existing settings. PowerShell parse and staged whitespace checks passed. The full local run produced `NUM-001 PASS (tested invariants)` and exit 0. Only the money formatter and its focused test changed.

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -MoneyDecimal -SettingsFile "D:\Java\.m2\settings.xml"
```



---

## Reply NUM-004

**Status** DONE / GREEN. Fast-forward from `2f88c30e8b46f0eeb51433265b1d9faaaf2d2a54` to `ca05ae3c991973f48269542309041fd3eaf426ec` on `migration/java25-correctness`, published atomically with this reply and verified via `git ls-remote`. [Exact source and regression diff](https://github.com/ssu95a/fore25/commit/ca05ae3c991973f48269542309041fd3eaf426ec)

**Compatibility.** TypeStringConverter stores only a final target Class and delegates parsing and display conversion to TypeConverter. No repository consumers of distinct default object identity or mutable converter state were found. The two Dataset aggregate controls create ordinary JInvNumberField instances and replace their converters using setConverter with the existing Long or Money converter. Integer, Long, Money and BigDecimal override converter selection; Percent inherits the BigDecimal path. The fix assigns one private static final default to the existing per-field slot. The setter still replaces only that field's slot, with no change to signatures, override dispatch, conversion/rounding, constructor order or listeners. External reliance on protected default-converter identity remains UNKNOWN.

**Local visible Windows Java 25.0.1 / JavaFX 25.** The same strengthened MoneyDecimal test before and after the change showed:

| Retained identity in the live batch | Baseline | Optimized |
|---|---:|---:|
| Inherited defaults in 100 used BigDecimal fields | 100 | 1 |
| Inherited defaults in 100 used Money fields | 100 | 1, same object as BigDecimal batch |
| Defaults in two ordinary Number fields | 2 | 1, same object as both batches |
| Actual BigDecimal converter objects | 100 | 100 |
| BigDecimal/Money typed properties | 100/100 | 100/100 |
| Actual Money converter | 1 | 1 |

Reflection read the retained references and verified actual Money converter dispatch for all Money fields. Constructor conversion on the two ordinary fields still yielded 7; a custom converter on the first parsed custom:21 and rendered custom:22, while the peer parsed 21 and rendered 22 using its original default. Baseline exited 1 only on the two new default-identity assertions. The optimized full run printed NUM-001 PASS (tested invariants) and exited 0. Existing grouping, sign-only, rounding, precision, locale and event assertions passed. Measured object identities, not retained bytes. Total retained bytes remain UNKNOWN.

Maven -Pbuild compile, dependency classpath generation, probe javac and PowerShell parsing passed. Staged whitespace checks passed. Only JInvNumberField and the MoneyDecimal probe changed. No other memory tuning.

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -MoneyDecimal -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```



---

## Reply NUM-005

**Status** Read-only investigation DONE. Recommendation: **retain the lazy per-instance JInvBigDecimalConverter**. No compatible reduction in retained converter objects was established. Working branch and verified remote SHA remain `ca05ae3c991973f48269542309041fd3eaf426ec`. Only this mailbox reply was published.

### Retention and usage

| Layer | Incremental retained objects or references |
|---|---|
| JInvTextField / JavaFX | Control state, skin and its nodes, base formatter and text/focus/selection infrastructure belong to the shared control baseline. |
| JInvNumberField | References the shared immutable NUM-004 default unless a different converter is assigned. The field already supplies text, focus and typed-value listener registrations. Both decimal and Money override converter selection. TypeStringConverter owns only a final Class and delegates conversion. |
| AbstractBigDecimalField | One rounding ObjectProperty per used field, initialized by virtual valueProperty lookup when the base registers its listener. The shadowed parent slot adds no second allocated property. The setter applies current scale with HALF_UP; formatting is separate. |
| JInvBigDecimalField | One lazy, stable nonstatic converter per field after getConverter is invoked. Its enclosing-instance reference provides the current formatter. Each field retains a formatter reference; the actual mutable DecimalFormat is shared by matching settings. Explicit fraction property access allocates an owner-specific IntegerPropertyBase with one change listener. Changing grouping does not need that property. |
| JInvPercentField | Inherits the same converter and formatter; supplies its static default scale until its per-field fraction property is allocated. |
| JInvMoneyField | Actual converter is static because its formatter is global; a different ownership contract. |

Repository search found Controls constructing JInvBigDecimalField with no arguments, Percent as the in-repo subclass, and no FXML declarations or production caller retaining this field's public getConverter found. The public API still exposes a retained converter handle; external users and subclass expectations are UNKNOWN. JInvNumberField uses virtual getConverter for parse, typed display and focus normalization. The converter parses without owner settings, but its public toString calls that owner's formatter on each call. The legacy setConverter slot is separate from the overriding decimal getter. The converter/field back-reference is not by itself a leak; an external holder of the converter could extend the lifetime of its owning field. No such retention was demonstrated. [Decimal field](https://github.com/ssu95a/fore25/blob/ca05ae3c991973f48269542309041fd3eaf426ec/src/main/java/ru/inversion/fx/form/controls/JInvBigDecimalField.java#L27) [Numeric base](https://github.com/ssu95a/fore25/blob/ca05ae3c991973f48269542309041fd3eaf426ec/src/main/java/ru/inversion/fx/form/controls/JInvNumberField.java#L17) [Percent](https://github.com/ssu95a/fore25/blob/ca05ae3c991973f48269542309041fd3eaf426ec/src/main/java/ru/inversion/fx/form/controls/JInvPercentField.java#L9)

### Evidence on visible Java 25 / JavaFX 25

A temporary untracked diagnostic under target used production controls, skin and CSS on one Stage. With US FORMAT and argument 12345.6789, A at scale 2 ungrouped returned 12345.68; B at scale 3 grouped returned 12 345.679. After changing A to scale 4 grouped, the **same retained converter handle** returned 12 345.6789, and B's handle still returned 12 345.679. A kept its original property, typed value and displayed text at 12345.68 through the settings change. Percent with temporary default scale 4 rendered 12345.6789 and the same handle rendered 12345.679 after explicit scale 3. The FORMAT locale and Percent default were restored in the isolated process. Probe PASS, javac PASS. The accepted MoneyDecimal NUM-004 run already counted 100 actual converters and one formatter for 100 used Decimal fields, with one inherited default across both batches. No new heap measurement. Retained bytes UNKNOWN; object counts do not imply a byte saving, and allocation sampling would not establish retained size.

### Weak DecimalFormat cache

**Demonstrated:** while B held the US scale-3 grouped formatter, switching FORMAT to ar-EG and configuring a new field with the same key reused ASCII digits (first U+0031). A fresh scale-7 key used Arabic-Indic digits (first U+0661), and the localized sample parsed to the expected BigDecimal. This demonstrates locale-dependent reuse after an explicit in-process locale switch. Whether applications require live FORMAT switching or that display behavior reaches users is UNKNOWN. Current fields also hold their selected formatters directly. Sharing formatters is distinct from sharing converters.

**Rejected by source inspection:** the proposed incorrect replacement index for the *first* cleared weak reference. The loop advances i for live entries only, but before the first dead slot all preceding entries are live, so i equals the actual list index when nullIndex is initially captured. Later dead entries do not replace nullIndex. For example, [live, dead, live, dead] records index 1 correctly. A matching live entry returns without pruning dead wrappers, and a miss reuses a single dead slot or appends when none is found. Cache size after workload churn and GC is UNKNOWN. No forced GC, leak conclusion or cache change.

### Alternatives and recommendation

- **Keep current lazy per-owner adapter.** Preserves stable handle identity, current settings, overridable scale and Percent behavior. One object per used field; unused fields retain no allocated adapter.
- **Static nested adapter with explicit owner or supplier.** Still needs one adapter and a reference to owner-dependent state per used field; a capturing supplier can add another allocation. No demonstrated saving.
- **Share immutable converters keyed by formatting configuration.** Could reduce adapter counts for common keys but changes previously obtained handles into settings snapshots, or changes identity on settings mutation. Both violate demonstrated live behavior. A mutable shared converter would cause cross-field settings interference. Per-owner delegation preserves behavior but reintroduces the per-owner object or additional tracking.
- **Split a shared parser from display.** Parsing is owner-independent already, but keeping a live public getConverter still requires the owner-aware adapter. Extracting parsing alone offers no retained-adapter reduction. A weak owner reference also changes escaped-handle behavior and adds an object.

Retain the current per-instance converter and existing formatter sharing. No production or tracked test change and no implementation-branch push. The verified dependency on live owner settings is stronger evidence than the speculative memory savings from converter sharing.



---

## Reply CTRL-001

**Status** DONE, read-only. Audited `Controls.java` at `ca05ae3c991973f48269542309041fd3eaf426ec`. Working branch and verified remote SHA remain at that commit. Only this mailbox reply was published. Local scratch diagnostics live under ignored `target/ctrl-001-local`; no tracked code/test change. [Audited source](https://github.com/ssu95a/fore25/blob/ca05ae3c991973f48269542309041fd3eaf426ec/src/main/java/ru/inversion/fx/form/controls/Controls.java)

### Public method map and production paths

| Family | Methods and representative consumers |
|---|---|
| Value and editor state | setValue/getValue/getStringValueFromEditor. DSControlAdapter and TSControlAdapter populate editors on row motion; DCFXAdapter reads IN and writes OUT through this helper; F7FilterDialog reads filter values and separately reads the editor-string surface for expression transfer; ValidMan and ReqValidator read values. Binder instead binds JInvValueField.valueProperty directly to FXEntity and configures validation, avoiding dispatch on every typed bind update. |
| Properties and metadata | setProperty/hasProperty/getProperty, field-name extraction and clear, validation and value-changed flags. Binder and AbstractBaseController discover fields; ValidMan validation focus paths and F7 consume flags. Metadata reads are weakly typed and can initialize JavaFX maps via getProperties; the observables have separate semantics. |
| Interactivity and scrolling | disableControl/enableControl, editableProperty/isEditable, scrollToNode/getRecursiveBoundsOfParent. JInvTextField/Calendar/ComboBox/ChoiceBox/Button and others route readOnly changes here. Validation uses ancestor traversal and scrolling. |
| Graph discovery and ownership | getParentStreamOfControl, getControllerProperty/getControllerFromControl, getDsAdapterFromControl, getControlList/getNodeList/getNodeByFieldName, non-control registration/getter. Controller association is a nearest marked Parent property, including self when it is a Parent; it does not follow an arbitrary detached popup or logical-owner pointer. Binder and AbstractBaseController use tree and non-control discovery; ValidViewDecorator and JInvKeyboardManager use ancestry. |
| Factories, column metadata and UI helper | getControlByClass, createColumnByClass, column field/title/filter and traversal methods, getSerialVersionUID, tooltip bundle and timing. F7FilterDialog and CalendarRangeDialog use typed controls, PropertySheet uses the numeric factory with a fallback, DSFXAdapter uses typed column creation and leaf walks, ViewPrefAppService persists table columns, and context menus/F7 request column titles. |

**Dispatch contract boundaries.** Null control means no-op/null in set/get. ICustomValueControl takes precedence and receives raw value; JInvRadioGroup has a writer-specific string conversion and a custom reader. JInvValueField writes convert with getClassValue and TypeConverter, while reads return the typed property regardless of ERROR. Generic text returns null for empty text; string results are also normalized at the getValue boundary. Plain CheckBox null writes false, whereas the string-specific checkbox has its own write/read path; editor-string view for a checkbox is its boolean text. Legacy ComboBox writes a selected value; the plain ComboBox accesses value; editor-string reads this committed value even on editable combos. A choice box and JInvTable have special read paths without matching generic write paths. Unsupported dispatch generally throws, with the DatePicker exception below. Custom setter side effects and external public consumers remain UNKNOWN. The probe confirmed typed 42 versus visible '-' in ERROR and an editable combo with value/Controls string 'committed' while the editor displayed 'draft'. These are distinct data surfaces. A custom action can read them, but this does not establish a save/validation bypass. The known standard OK state gate remains as documented in VF-001.

### Prioritized findings

| Rank / methods | Concrete evidence and consequence | Status |
|---|---|---|
| 1 / HIGH, setValue + getValue plain DatePicker | Direct set from 2025-01-02 to 2025-03-04 and null clear both returned normally while the picker retained 2025-01-02. Reproduced through actual `DSControlAdapter.bindControl(picker, null, row -> row)` and real ArrayDataSet navigation: mapping callback ran twice, dataset advanced to 2025-03-04, picker stayed 2025-01-02. The enclosing DatePicker branch accepts the type but writes only JInvCalendarTime/Calendar, while getter handles plain DatePicker. A stale date can survive row changes or clear. No in-repo plain DatePicker constructor/FXML use was found; external adapter usage and business persistence are unknown. | CONFIRMED |
| 2 / MED-HIGH, getNodeList | TabPane with empty tab and SplitPane with an empty ScrollPane produced two null entries, despite one real nested control visit. A normal predicate calling getId threw NPE. The sibling getControlList and getNodeByFieldName succeeded; their instanceof-based predicates tolerate null. AbstractBaseController and ViewPrefAppService consume getNodeList; many current predicates are null-safe, so current business failure coverage is UNKNOWN. | CONFIRMED |
| 3 / MED-HIGH, disableControl | TextInputControl with bound editable threw `A bound value cannot be set`. A bound-visible Button was left visible and not actually disabled, though the pseudo-class path still runs. Plain read-only text and hidden button became editable/visible after disable/enable, and ComboBox focusTraversable became true. Existing enable docs describe forcing these states, so automatic restoration of arbitrary user settings is not an established contract. Two disables then one enable blocked and then delivered one synthetic press (0/1), rejecting the duplicate-filter problem for that matrix. Overlapping independent restrictions and app-specific bindings remain UNKNOWN. | CONFIRMED behavior; ownership contract UNKNOWN |
| 4 / MED, getTitleFromTableColumn and clearPropertyNameInControl | Detached Legacy column threw NPE and one in a plain TableView threw ClassCastException before returning a valid header. Plain column with empty text and Label graphic returned the field ID. Filter/table menu calls exist, but tested malformed ownership is outside their normal attached Legacy table fixture. Null prompt clear threw NPE. Prompt field token fails explicitly by design and no active external caller of the private migration helper was found. | CONFIRMED concrete inputs; production exposure UNKNOWN |
| 5 / MED memory, isControlValueChanged and non-control getter | First boolean read changed fresh TextField from no property entries to retained SimpleBooleanProperty with the control as bean, and returned false. Validation/F7 call this predicate, and observer access needs a durable property; pure reads and property access are distinct. First non-control getter retained a mutable ArrayList under root properties; both reads returned the same list and registration mutated it. The getter source constructs a new empty ArrayList even on the existing-list path; this is a temporary allocation in source and actual optimized allocation rates are UNKNOWN. Read-only call sites and callers that legitimately register are both present. | CONFIRMED retained identities; SOURCE-PROVEN construction path |
| 6 / MED migration, setTooltipStartTiming | Exact JavaFX 25: classpath Tooltip reflection returned while both public showDelay values stayed 1000 ms; the source mutates a shared private behavior timeline, so hover timing/handler effects are unverified. A Tooltip subclass failed with NoSuchFieldException because getDeclaredField inspects runtime class. Named javafx.controls without opens failed with InaccessibleObjectException. Public Tooltip.setShowDelay(Duration) changed only the first tooltip to 123 ms independently in both runs. No in-repo consumer of the private-reflection helper found. | CONFIRMED, no module settings changed |
| 7 / LOW-MED, traversal and factories | Runtime found TableView all/leaf 2/1, nested TreeTable getAll 1 because it returns top-level only, and parent stream starts with self. Source visits wrapper before logical children in item/tab order, intentionally skips editor internals of calendar/spinner/Legacy table/text/editor composites and excludes ButtonBar/Panes from control results. There is no identity deduplication; distinct-node fixture had one visit. Nested tree preference consumers warrant a separate contract test before recursion changes. getControlByClass takes exact wrapper/temporal types and returns null for unsupported types; property-sheet fallback is deliberate. Controller lookup materializes the entire parent chain even on first match and getNodeByFieldName walks all matches to detect ambiguity. Column recursion collects current leaves, so caching without invalidation risks stale metadata. | Runtime examples + SOURCE-PROVEN allocation/order; duplicate identity and speed impact UNKNOWN |

Flags and non-control lists are per-node or per-container retained state. LinkedList element nodes, list/stream pipelines, reflection and eager ancestor lists are temporary work; no exact bytes, hot-path latency or leak was measured. Static consumeFilter and Tooltip behavior are shared, not per-control allocations. An external reference to metadata or a listener can affect lifetime, but no retained-owner leak was demonstrated. Non-control list mutability and dirty flag identity must be preserved for existing callers.

### One first targeted regression/fix

Fix only the silent plain DatePicker write branch in Controls.setValue. Use the existing direct and real DSControlAdapter/ArrayDataSet fixtures as RED/GREEN for new date and null clear; add sentinels for JInvCalendar LocalDate and JInvCalendarTime LocalDateTime (including time), no spurious notifications when assigning the same value, and the generic unsupported-type route. The expected narrow design is to retain the time-aware case first, then apply the existing LocalDate conversion to ordinary DatePicker as well. Before accepting a fix, verify the Legacy cases and no mutation on conversion failure. This addresses confirmed data integrity before read allocations or migration cleanup.

**Validation and limits.** JDK 25.0.1 javac against repository compiled classes; actual JavaFX 25 toolkit runs on both classpath and named modules, using standalone controls and real in-memory Dataset adapter. No new production build, full form, SQL, BaseApp or physical input exercise. No new production, test, API, module or dependency changes.


---

## Reply CTRL-002

**Status:** Implemented. RED/GREEN verified on Windows, Java 25.0.1 and JavaFX 25 with a visible Stage. Implementation commit: [dafb93d64e2a1a2d8cd47589aa6c672e574c35ca](https://github.com/ssu95a/fore25/commit/dafb93d64e2a1a2d8cd47589aa6c672e574c35ca), parent ca05ae3c991973f48269542309041fd3eaf426ec, on `migration/java25-correctness`.

**Root cause and diff.** `DSControlAdapter.navigated` queues a call to `Controls.setValue` with the mapped row value. The DatePicker branch used to skip the write to a plain DatePicker because its LocalDate arm required JInvCalendar. The only production diff changes that inner `else if` to `else`. The JInvCalendarTime branch still comes first and uses the existing LocalDateTime conversion. Other DatePicker instances use the existing LocalDate conversion, including JInvCalendar. The typed read path, editor handling and signatures are unchanged.

| Check | RED on parent, exit 1 | GREEN on implementation, exit 0 |
| --- | --- | --- |
| Direct DatePicker write and null clear | Old typed date retained in both cases | 2025-03-04, then null, from both the value property getter and Controls.getValue |
| Real DSControlAdapter and in-memory ArrayDataSet | Cursor advanced to the second date and then a row with a null date, but the picker retained 2025-01-02 | Picker and typed read follow 2025-01-02, 2025-03-04, null |
| Invalid string and repeated equal LocalDate | Invalid string silently ignored because the write was skipped | TypeConverterException, prior typed date preserved, zero change events. Equal LocalDate reassignment adds zero change events |
| JInvCalendar and JInvCalendarTime | PASS | PASS. JInvCalendar accepts LocalDate and null. JInvCalendarTime retains 13:42:17 and accepts null |

**Additional checks.** Same regression source on RED and GREEN. PowerShell parse, Maven compile with existing custom settings, MoneyDecimal, DataBinding (GUI-009) and default GUI smoke (GUI-001) all passed. Remaining GUI dispatch modes were left untouched and were not rerun. Database save and forms requiring BaseApp bootstrap were outside the standalone fixture.

Windows recheck from the repository root:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -DatePickerBinding -SettingsFile "D:\Java\.m2\settings.xml"
```

---

## Reply CTRL-003

**Status** — Implemented and verified on Windows with Java 25.0.1 and JavaFX 25. A non-force push advanced `migration/java25-correctness` from `dafb93d64e2a1a2d8cd47589aa6c672e574c35ca` to `c21a17e0b2ba8305a02d405449052f9aa0b5b607`. Both SHAs were verified with `git ls-remote` before and after the push, respectively. [Exact commit and diff](https://github.com/ssu95a/fore25/commit/c21a17e0b2ba8305a02d405449052f9aa0b5b607)

`Tab.getContent()`, `ScrollPane.getContent()` and `TitledPane.getContent()` can return null. The production diff adds an early return on null at the start of `Controls.helperGetListNodeInternal`, before the predicate. Existing depth-first order, container inclusion, composite exclusions and public signatures are preserved. The checked production consumers in `AbstractBaseController` and `ViewPrefAppService` select nodes with `instanceof` and do not use null entries. The test diff adds the `-NodeTraversal` runner mode and `NodeTraversalSmoke.java`.

| Check | RED on parent (exit 1) | GREEN on implementation (exit 0) |
| --- | --- | --- |
| Default predicate | Empty tab, ScrollPane and TitledPane each contributed one null | Each empty container returns only itself |
| `node.getId()` predicate | Received null and threw `NullPointerException` | Received each actual node once in expected order and returned the split pane and nested field in order |
| Traversal and lookup | Default traversal order assertion failed due to null entries. Control traversal and field lookups passed | Exact depth-first node order including containers, spinner editor excluded, control order preserved, unique and missing field lookups correct, duplicate rejected |

The same smoke source opened a Stage in both runs. PowerShell syntax and Maven `-Pbuild` compile passed with the existing settings. `-DatePickerBinding`, `-MoneyDecimal` and `-DataBinding` each passed on the fixed version. Coverage is limited to the standalone JavaFX and in-memory fixtures. Full forms and dynamic FXML trees remain unverified. `main` and `JInvCommon` were left untouched.

Windows recheck from the repository root with JDK 25 and Maven available:

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -NodeTraversal -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

---

## Reply CTRL-004

**Status** — Read-only investigation complete on `migration/java25-correctness` at `c21a17e0b2ba8305a02d405449052f9aa0b5b607`. Windows Java 25.0.1, JavaFX 25, real controls on the FX application thread in a shown Stage. The runner compiled only an ignored probe under `target/ctrl004` against the existing production classes and dependency classpath. Production and tracked tests were left intact.

### Contract and callers (source-proven)

- `Controls.java:247–343`. Both `Node` and `Control` convenience overloads delegate to `disableControl(Node, boolean)`. The Javadoc specifies that enable makes text editable and buttons visible. The implementation sets target values from the requested mode without saving prior values. There are no active in-repository calls to the named `enableControl` overloads outside `Controls`; false transitions use the boolean overload.
- `AbstractBaseController.bindControls:1505–1528` binds the controls first and applies `Controls::disableControl` to the binding-filtered list in read-only form modes when an FX entity exists. This is a separate writer from individual `readOnly` listeners. The loop has no per-control exception recovery. A binding conflict can therefore stop that loop partway through; an actual affected form startup is UNKNOWN.
- `JInvTextField`, `JInvTextFieldCUR`, `JInvTextArea` and `JInvPasswordField` wire `readOnly` to the `TextInputControl` branch (`editable = !disable`). `JInvTextFieldCUR` adds a listener atop the inherited one. `JInvCalendar` and its descendant `JInvCalendarTime` use the earlier `DatePicker` branch, which writes editable directly and leaves popup behavior outside that property. `JInvTextField` also binds its embedded buttons' native `disable` to `readOnly` and to editable/`buttonIgnoresEditable` policy. Its `editableOrLovEditable` binding has separate semantics. `ManageFilterController` sets the three filter fields' read-only state, and `JInvPropertySheetSkin` sets it on read-only editors. `JInvFEDialog` binds a separate plain `TextArea` to its source editor's editable property; a collision with this helper on that dialog target was not established.
- `JInvButton` applies hide/show with an early return for writable visibility. Bound visibility falls through to the CSS `disabled` pseudo-class only. `ChoiceFilterController.afterInit` binds visibility for actual `JInvButton` instances `btOK` and `btCancel`; concurrent use of their read-only transitions in that dialog is UNKNOWN.
- `JInvChoiceBox` and `JInvComboBox` set focus traversability, then add/remove the shared filter for mouse pressed/released/clicked. `JInvCheckBox`, `JInvMenuButton`, `JInvRadioButton` and the active `JInvTreeTable` listener reach the generic focus/mouse-transparency branch. `JInvRadioGroup` applies that same helper to its current `Control` toggles. `AbstractBaseController` assigns radios to these groups and `Binder` binds the group value, so group and individual read-only listeners can reach the same radio. No reference count or owner identity is present in the boolean overload.
- Null, `Label`, `ScrollPane`, `SplitPane`, `TabPane`, `TitledPane`, `ScrollBar` and `JInvTable` return directly; the helper does not recurse. `JInvXMLViewer` delegates to its own `setReadOnly`, with inverse editable binding on its internal code area. That viewer's bootstrap reads BaseApp and was source-checked only.

### Reproduction matrix (confirmed runtime)

| Fixture | JavaFX 25 observation |
| --- | --- |
| Plain TextField and DatePicker | With editable initially false, disable/enable yields false then true. With editable bound to true, disable throws `A bound value cannot be set` before CSS, leaves editable true, and preserves the binding. After moving the source to false, enable also throws. |
| Actual JInvTextField listener | Starting with editable false, `setReadOnly(true)` then `false` ends editable=true. With editable bound true, `setReadOnly(true)` reports a listener exception through the FX thread's uncaught exception handler and leaves readOnly=true, editable=true, bound=true and CSS `disabled` absent. |
| Button | Initially hidden becomes visible after disable/enable. With visibility bound true, disable returns with visible=true, native disabled=false and CSS `disabled` present. `Button.fire()` still delivers one action. Actual `setDisable(true)` suppresses the next programmatic fire. The helper can clear the CSS state even while native disabled remains true. |
| ComboBox and ChoiceBox | Initially focusTraversable=false becomes true after disable/enable. With focus bound, the setter throws before filter or CSS changes. Two disables consume all three synthetic mouse event types; one unbound enable restores all three and a second enable still delivers all three. If focus is bound to false after disabling and before enabling, enable throws and all three events remain blocked until unbinding and enabling. |
| Generic CheckBox | Enable forces focusTraversable=true and mouseTransparent=false, even if initially false and true respectively. Bound focus aborts at the first setter. Bound mouse transparency throws at the second setter after focus has already been written; the binding survives. |
| ScrollPane | Bound or unbound focus is untouched. Its contained TextField remains editable. |
| Real JInvRadioGroup and JInvRadioButton | With both reasons set, releasing the group leaves radio.readOnly=true but focus=true, mouseTransparent=false and CSS `disabled` absent. Releasing the individual while group.readOnly=true produces the same interaction state. Native ancestor disable remains effective after helper enable (`isDisable=false`, `isDisabled=true` on the radio), even though the helper clears the shared CSS pseudo-class. |

The event counts use `Event.fireEvent` at the control and an event handler for each type. Button action uses `fire()`. Physical mouse/keyboard gestures, popup navigation, form/DB validation, and production frequency of late focus bindings are UNKNOWN. The focus and editable observations come from the real JavaFX properties. A silently ineffective read-only transition is an integrity/UX risk; a production save bypass is unproven.

### State ownership and next step

JavaFX unidirectional binding makes its source the value owner. The tested setters throw even if an assignment would match the source. `isBound()` can guard that kind of write, while bidirectional binding has different semantics and may propagate changes. A helper-wide skip policy could report success while leaving editable or clickable controls active. Fail-fast preserves the signal and preflight can avoid a partial generic update, but callers such as read-only form setup can still fail and listener exceptions can leave requested and effective state divergent. Binding owner composition can express multiple reasons explicitly at the caller, with bindings/listeners only where needed. Restoring a snapshot on enable would change the documented force-enable behavior, risk overwriting intervening changes, and need storage and lifecycle rules for the affected nodes; a snapshot alone cannot identify two overlapping owners. None of these alternatives provides a measured retained-byte estimate. [JavaFX 25 property API](https://openjfx.io/javadoc/25/javafx.base/javafx/beans/property/Property.html)

Native `setDisable` propagates down to descendants and changes mouse/key delivery. The existing policy includes hiding buttons, making text non-editable and preserving some interaction, and selectively consuming mouse events. The public method should retain its specialized policy. [JavaFX 25 Node API](https://openjfx.io/javadoc/25/javafx.graphics/javafx/scene/Node.html#disableProperty())

**One proposed RED/GREEN task** — Release the helper's three mouse filters on enable for `ChoiceBox` and the non-DatePicker `ComboBoxBase` path even when focus traversal has become bound. In this specific enable path, leave focus traversal binding-owned, remove the helper filters, and clear the helper's grey state while respecting an effective native disabled state. Use no per-control snapshot. Keep disable-time policy and the normal unbound focus write. The target is stale input suppression after an explicit enable, where focus traversal and mouse delivery are already distinct mechanisms.

For both a `ChoiceBox` and `ComboBox`, start writable and enabled, call disable twice, inject pressed/released/clicked and assert zero deliveries. Bind focus traversal to false, enable twice, and assert no exception, all three events delivered exactly once per sequence, and the property remains bound and follows its source in both directions of change. Assert absence of helper grey state on an otherwise enabled control. Include an ancestor-disabled case asserting native disabled and its styling stay effective, the unbound repeated-cycle sentinel, and a bound-at-disable sentinel for the existing failure behavior. The current revision is RED on bound enable with zero deliveries. Resolving editable conflicts or agreeing on ownership for radio/group restrictions is outside this single follow-up.

---

## Reply CTRL-005

**Status** — Read-only audit complete at production commit c21a17e0b2ba8305a02d405449052f9aa0b5b607. Contract confirmed by the user: readOnly suppresses user-originated value changes while programmatic writes and model-to-GUI propagation remain supported. The Windows probe used Java 25.0.1 and JavaFX 25, a shown Stage, real Legacy controls and the FX application thread. It compiled an ignored probe against the existing production classes and Maven-resolved classpath. No production source, tracked test, dependency or module configuration was modified.

### Evidence and input provenance

The initial Robot run failed its unlocked positive controls while the operator was using input over RDP. Concurrent input may have affected that run. The repeat with exclusive input passed the unlocked controls and is reported below. The first matrix uses targeted Event.fireEvent key and mouse events routed through actual JavaFX skins and control handlers. For keyboard tests, the probe requested focus and checked retained focus in the radio fixture. Supplying a mouse target bypasses scene picking, including mouseTransparent. Both probes ran to completion with exit 0. This is a diagnostic exit code. [JavaFX 25 Robot API](https://openjfx.io/javadoc/25/javafx.graphics/javafx/scene/robot/Robot.html)

| Legacy control / input | Unlocked positive control | readOnly=true, confirmed under targeted JavaFX dispatch |
| --- | --- | --- |
| JInvTextField / JInvTextArea | Typed x changes abc to abcx. Ctrl+C copies selected abc. Backspace deletes selection. | Text remains abc after typing and Backspace, focus and copy remain available. Tested the text surface and standard skin; additional application editors and LOV integrations remain unverified. |
| JInvCalendar / JInvCalendarTime | F9 and arrow mouse sequence open a closed popup. Targeted day-cell selection changes March 10 to March 12; CalendarTime retains 13:42. | Neither tested path opens a closed popup. If the calendar popup was already open via show() before locking, it remains open and its day-cell event changes the value to March 12. This already-open case was run on JInvCalendar. |
| JInvComboBox (noneditable) | Mouse opens popup; focused Down changes A to B. | Mouse filter prevents the tested open sequence, but focused Down still changes A to B. The final popup mouse sequence did not select an item even unlocked; physical popup item selection remains UNKNOWN. |
| JInvChoiceBox | The closed-popup gesture probe did not open it even unlocked. With show() used solely to set up a visible popup, dispatch to item B selects B. | Locking while the popup is open leaves it open; the same item B dispatch changes the value. Conclusions about opening a closed popup require a positive control. |
| JInvCheckBox | Targeted mouse events and focused Space each change false to true. | Focused Space still changes false to true. Targeted mouse also toggles, but bypasses mouse transparency and does not establish a physical hit. |
| JInvButton | Targeted mouse and Space produce two actions. | Writable visibility hides the button. With visible bound true, the targeted mouse and Space each execute an action despite the grey pseudo-class. Separate programmatic fire() adds a third action. Binding survives and source=false hides the button. Action delivery is distinct from a control value change. |

**Bound-property runtime.** A bound editable=true causes the JInvTextField readOnly listener to report an exception while readOnly remains true. The focused typing and Backspace sequences still edit its text. Changing the source dynamically to false blocks those same sequences while the binding stays intact and copy still works. A bound focusTraversable=true causes the JInvComboBox listener to fail before filter installation. The synthetic mouse opens the popup and focused Down changes A to B. Changing the focus source to false preserves the binding and does not retroactively install filters: targeted mouse still opens and focused Down still changes A to B. Neither result implies a physical key can reach an unfocused control.

### Radio owner overlap and model propagation

The fixture used two actual JInvRadioButton instances with values A and B, one JInvRadioGroup and a bidirectionally bound SimpleStringProperty representing the model. Each trial reset selection to A, focused B before locking, then started a fresh model-change counter. Production Binder uses the same group value property with conversion to the FXEntity property; an actual FXEntity and persistence were outside the fixture.

| Owner state on B | Effective interaction flags | Targeted Space with B focused | Targeted mouse / programmatic selectToggle(B) |
| --- | --- | --- | --- |
| Both true | focusTraversable=false, mouseTransparent=true, CSS disabled=true; focus retained | B, one model change | B / B, one model change each; targeted mouse bypasses picking here |
| Released group only | group=false, radio=true; focusTraversable=true, mouseTransparent=false, CSS disabled=false | B, one model change | B / B, one model change each |
| Released radio only | group=true, radio=false; focusTraversable=true, mouseTransparent=false, CSS disabled=false | B, one model change | B / B, one model change each |
| Fully unlocked | both false; focusTraversable=true, mouseTransparent=false, CSS disabled=false | B, one model change | B / B, one model change each |

**Programmatic runtime.** With the date control locked, actual ArrayDataSet and DSControlAdapter navigated to March 10, March 12 and null. The final run observed one value change per row because the prior value differed. A run that started with March 10 produced 0/1/1 changes. Locked model-to-radio write A→B selected B and emitted one model change. Locked direct text, choice, combo and calendar-time updates each emitted one change. Checkbox setSelected(true) emitted one change when the preceding value was false and zero when it was already true. These are programmatic operations, independent of input dispatch.

### Source paths and prioritization

- Controls.disableControl sets editable for TextInputControl and DatePicker. JInvTextField and JInvTextArea wire their own readOnly listeners to it. JInvTextField uses separate embedded-button disable bindings; JInvLOVButton also has a readOnly-sensitive visibility binding. JInvCalendar gates show() on editable, gates F9 on editable plus valid state, and consumes F4 release. CalendarTime inherits the gate and has a separate date-time value synchronized with the date property. A check at show() cannot intercept an event delivered to a popup that was already opened. The standalone fixture used the default JavaFX skin because no BaseApp feature supplied a calendar skin. [JavaFX 25 ComboBoxBase API](https://openjfx.io/javadoc/25/javafx.controls/javafx/scene/control/ComboBoxBase.html)
- JInvComboBox and JInvChoiceBox listen to readOnly; Controls writes focusTraversable and then adds or removes only the three mouse filters. Generic JInvCheckBox, JInvRadioButton and JInvMenuButton reach the branch that changes focus traversal, mouse picking and CSS. JInvButton listens to readOnly and uses the Button visibility branch. ChoiceFilterController.afterInit binds visible on real JInvButton instances btOK and btCancel; collision in that actual dialog remains UNKNOWN. MenuButton activation and accessibility action were source-checked only.
- AbstractBaseController.bindControls applies a separate view-mode policy after Binder. It also assigns JInvRadioButton instances to JInvRadioGroup. The group listener writes directly to each current toggle via Controls, while JInvRadioButton's own listener writes independently. Binder.bindNonControlComponent binds group.valueProperty bidirectionally to FXEntity. The confirmed last-writer flag transition and focused Space model write are separate defects: composing flags alone would leave the both-locked keyboard path open.
- Highest integrity priority is the radio path because a focused activation and either owner release changed the bound model in the fixture. Closed combo keyboard, already-open popup commits, and bound text edits were also reproduced with Robot input as detailed below. Manual physical input, actual business-form frequency, FXEntity processing, and DB persistence remain UNKNOWN. No memory cost was measured.

### Exclusive Windows Robot rerun

The repeat ran on Java 25.0.1 and JavaFX 25 with synthetic=false and exclusive mouse/keyboard use. JavaFX Robot drove the Windows window and its popup hit-testing. The probe used requestFocus() to set up selected keyboard cases and show() to set up the already-open popup cases. Unlocked typing, selection, toggles and button actions all worked. No hand-operated input was tested.

| Case | Observed through Robot input |
| --- | --- |
| Radio, both owners locked | B retained focus. Click left model A with zero notifications. Space selected B and produced one model notification. |
| Radio, either owner released | With the other owner still locked, click and Space each selected B and produced one notification in separate trials. The fully unlocked positive control behaved the same way. |
| Text field and area | Unlocked typing and deletion changed text. Locked typing and deletion left abc intact; Ctrl+C copied selected abc. With bound editable=true the locked text field still accepted input after the listener exception. Source=false blocked edits and retained copy and the binding. |
| ComboBox and CheckBox | Lock blocked the tested click. Down on the focused combo still selected B. Space on the focused checkbox still selected it. With bound focus traversal, the combo listener threw before installing filters; the popup opened and B could be selected with source=true and again after switching it to false. Down also changed A to B in both source states. |
| ChoiceBox and calendar | Unlocked popup selection worked. From closed, the locked controls resisted the tested opening gestures. When opened before locking, a click selected B in ChoiceBox and March 12 in Calendar. CalendarTime was tested for the closed-popup case. |
| Button with bound visible=true | While locked, click and Space each fired one action. Separate programmatic fire() added a third action. Switching the visibility source to false hid the button and preserved the binding. |

Programmatic selectToggle(B) and model-to-radio writes each propagated once while locked. ArrayDataSet navigation through DSControlAdapter still delivered March 10, March 12 and null, with one calendar value change per transition in this run. The rerun confirms both the retained-focus keyboard defect and the actual mouse-picking difference between two locked owners and either partial release. The single proposed radio correction below retains priority.

### One recommended RED/GREEN correction

Scope the follow-up to JInvRadioButton/JInvRadioGroup user activation. Apply effective readOnly as the logical OR of the radio's own flag and its current Legacy group's flag, so either owner may release without enabling a radio still locked by the other. Gate value-changing user activation even when the radio has retained focus. Preserve programmatic setValue, ToggleGroup.selectToggle and bidirectional model updates; preserve public signatures and avoid global snapshot/restore state. Group attachment, reassignment and detachment must update effective state without leaving a listener or stale restriction on the old group. No broader focus policy is implied by the contract.

RED/GREEN acceptance: on a shown JavaFX 25 Stage, compare both locked, each partial release, radio-only and group-only from a fresh fixture, then fully unlocked. With B focused before locking, try Space and any supported activation shortcut; use a physical mouse on B and verify by hand that all locked cases hold A with zero model notifications, with full unlock producing B and one notification. A native positive control must pass before treating a blocked physical gesture as evidence. Also assert equivalent targeted keyboard outcomes in automation and verify direct selection and model→radio still update once while locked. Exercise group reassign/detach and native ancestor disable as compatibility sentinels. Extend the independent Windows manual matrix to Tab/focus and copy, ComboBox Down, ChoiceBox/calendar popup lock while open, checkbox Space and bound text typing. These are verification cases for the audit findings, not additional implementation assignments.

---

## Reply CTRL-006

**Status** — Implemented on Windows Java 25.0.1 and JavaFX 25. Production advanced by fast-forward from `c21a17e0b2ba8305a02d405449052f9aa0b5b607` to `6797a24554d40026025e49cd26d73f8503f93cd5`. Both revisions were checked with `git ls-remote`. [Exact commit and diff](https://github.com/ssu95a/fore25/commit/6797a24554d40026025e49cd26d73f8503f93cd5)

### Change and compatibility

The radio's own and group's listeners previously wrote interaction flags independently. An owner releasing its restriction could therefore re-enable the radio. Focus traversal flags and mouse transparency did not stop activation of a focused radio. JavaFX 25 toggle-arrow behavior calls `selectToggle` directly, so watching `fire()` alone would also miss selection through a sibling.

`JInvRadioButton` now reads effective readOnly as the OR of its own property and its current Legacy group property. The existing group listener refreshes its current Legacy toggles, and the radio's toggle-group property listener refreshes on transitions to or from a locked group. The pre-selection guards cover Space and Enter activation, primary mouse activation, access through `AccessibleAction.FIRE`, and arrow selection of or from a locked radio. Arrow target resolution follows JavaFX 25 wraparound, orientation and disabled-target skipping. The plain-group filter covers standard ToggleButton peers in mixed groups such as the export controller's format group. Native disabled is respected and its CSS state is preserved when a read-only owner releases. Bound focus/mouse-transparency properties remain owned by their sources while activation is guarded. [JavaFX ButtonBehavior source](https://raw.githubusercontent.com/openjdk/jfx/jfx25/modules/javafx.controls/src/main/java/com/sun/javafx/scene/control/behavior/ButtonBehavior.java)

Explicit programmatic `fire()` remains available and retains its original JavaFX behavior. The accessibility action is guarded independently. `selectToggle`, direct selected writes, group.setValue and bidirectional model writes use the existing selection pipeline. No public property identities, existing signatures, constructors or Binder behavior changed. Production diff is limited to the two authorized radio files.

There is no effective-state property, per-radio snapshot or new reference from a Legacy group to a detached button. A radio stores one additional toggle-group listener registration, and JavaFX stores registrations for shared key and mouse handlers. For a plain group with Legacy members, a shared list listener watches membership and installs a shared arrow handler on standard toggle peers. The old peer is unregistered on removal, and remaining peer handlers and the list listener are removed after the last Legacy member leaves. The handlers capture no group or radio instance. No retained-byte measurements were performed.

### RED and GREEN

Tracked `RadioReadOnlySmoke` first ran RED before production editing, using real controls and a bidirectionally bound SimpleStringProperty on a shown Windows Stage. The final probe was additionally run against the original two production classes compiled into an isolated classpath overlay. Unlocked positive controls passed and RED returned 1. GREEN returned 0 using the normal runner with Maven `-Pbuild` and the user settings.

| Case | RED | GREEN |
| --- | --- | --- |
| Unlocked Space, targeted click and Right | A → B, one model notification | A → B, one model notification |
| Both locked, only group locked, only radio locked, either owner released | Targeted Space, Right from A, targeted click and accessibility FIRE each selected B and wrote the group/model once | Every case preserves selected A, group A and model A, with zero notifications |
| Released both owners | Space selects B once | Space selects B once |
| Programmatic write while locked | selectToggle, model write, group.setValue, selected write and explicit fire each select B once | Same five paths select B once |
| Membership and native disabled | Detach could leave stale flags, and unlock could clear the native disabled pseudo-class | Reassign, detach, reattach, old/new group toggles and native ancestor disable pass |
| Mixed plain group | Arrow from a stock radio can select a locked Legacy peer | Blocked across late stock attachment, detach/reattach and bulk attachment. Unlocked arrow still selects the next radio. |

The matrix above uses targeted `Event.fireEvent` and a separate direct accessibility action. Targeted mouse events bypass native scene picking. Full application forms, real FXEntity integration, radio-specific DataSet navigation, and DB persistence are UNKNOWN. `-NodeTraversal`, `-DatePickerBinding`, `-MoneyDecimal` and `-DataBinding` (GUI-009) passed on the final version. PowerShell syntax and `git diff --check` passed.

### Exclusive Windows Robot verification

With the user's confirmation of exclusive mouse and keyboard access, the same tracked probe ran on Windows Java 25.0.1 / JavaFX 25 with Robot input. Both unlocked positive controls for Space and click passed on each revision, as did unlocked Right. The baseline exited 1 and the published fix exited 0 with `CTRL-006 PASS`.

| Input case | Baseline | Published fix |
| --- | --- | --- |
| Robot click, both owners locked | A, zero model notifications | A, zero |
| Robot click, either owner releases while the other holds | B, one notification for each release case | A, zero in both cases |
| Robot Space on B with retained focus and Right from A, any locked case | B, one notification | A, zero |
| Robot Right from a stock radio into a locked Legacy radio in a mixed group | B, including after detach/reattach and bulk attach | Arrow does not change selection. The stock radio stays selected. Unlocked Right still selects Legacy. |
| Full unlock and separate programmatic updates while locked | B, one notification per tested change | B, one notification per tested change |

Robot exercised Windows input routing and mouse picking. The accessibility action and explicit programmatic writes in the run were direct calls. Hand-operated input remains UNKNOWN.

Independent Windows recheck from the repository root:

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -RadioReadOnly -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

For the Robot variant, add `-RobotInput` to that command only after obtaining exclusive mouse and keyboard access, including RDP. The probe checks unlocked input before interpreting locked cases.

---

## Reply CTRL-007

**Status** — Implemented and verified on Windows with Java 25.0.1 and JavaFX 25. The production branch advanced from `6797a24554d40026025e49cd26d73f8503f93cd5` to `cf7b05c45319624f3f0134a78d59410484829af9` via fast-forward. Both remote SHAs were checked. [Exact commit and diff](https://github.com/ssu95a/fore25/commit/cf7b05c45319624f3f0134a78d59410484829af9)

### Root cause and change

The inherited JavaFX list behavior handles Up/Down by calling the selection model, even when the focused control has been removed from focus traversal. The previous Controls call also wrote focusTraversable before installing mouse filters, so a binding exception prevented mouse protection. An already-open popup has separate event routing. In editable mode the inner TextField could change a draft, which JavaFX committed on focus loss. [JavaFX 25 ComboBoxListViewBehavior source](https://raw.githubusercontent.com/openjdk/jfx/jfx25/modules/javafx.controls/src/main/java/com/sun/javafx/scene/control/behavior/ComboBoxListViewBehavior.java)

Only `JInvComboBox.java` changed in production. It guards Up/Down before skin selection and guards the editable Enter-release commit. It toggles the existing three mouse-filter event types locally and leaves a bound focus property owned by its source. Locking closes and disarms the popup. Calls to show() while locked leave it closed, including explicit programmatic show() calls. Unlock restores normal opening. The existing skin and the combo's editable property stay in use. For the standard writable editor flag, locking cancels the current draft and makes the inner editor non-editable. Unlock restores the flag only if the combo changed it. No converter, valueFactory, nullable, value/selection property or native disabled setting is replaced. Additional retained state is a boolean, self-owned listeners and registrations for shared handlers. Memory in bytes was not measured.

### RED and GREEN

The tracked regression first ran before production modification and returned RED with unlocked controls passing. The final probe also ran against an isolated compile of the original JInvComboBox and returned 1. GREEN on the real `JInvComboBoxListViewSkin` with Maven `-Pbuild` returned 0. Both used a shown Stage and real controls and model listeners.

| Case | Original | Fixed |
| --- | --- | --- |
| Unlocked Down/Up and arrow/popup mouse selection | Each supported gesture changed selection/value/model once | Same |
| Retained focus on Down/Up, unbound and bound focus | Selection/value/model each changed once under readOnly | Desired A or B retained, zero selection/value/model events |
| Bound focus source true/false, source changed while locked, repeated lock/unlock | Bound-value exception and mouse could open popup | Binding intact, no exception, locked popup stays closed; after unlock arrows and popup selection work once |
| Popup already open before lock | B could still be chosen, one model change | Closed on lock, A retained with zero events |
| Editable Backspace then focus loss | Draft changed and committed into selection/value/model | Standard editor inhibits edit, A retained and zero events; combo remains editable |
| Programmatic and model writes under lock | Updates work | setValue, selectionModel.select, setSelectedValue, Controls.setValue and bidirectional model write work, one event in each observable per change |
| Actual ArrayDataSet and DSControlAdapter under lock | A, B, null in editable fixture | Same, one event in each observable per row transition |

PowerShell parsing, `git diff --check`, `-RadioReadOnly`, `-NodeTraversal`, `-DatePickerBinding`, `-MoneyDecimal` and `-DataBinding` passed. Model binding coverage used SimpleStringProperty and the real adapter. Full business forms, FXEntity Binder integration and DB persistence remain UNKNOWN. The standard editor test uses a round-tripping converter. A caller-owned binding on the inner editor's editable property is left intact; if it keeps the editor editable, editing through that custom configuration is outside the verified protection. Replacing the skin and other readOnly controls are outside CTRL-007.

Input for this change was targeted JavaFX dispatch, including popup cell events. It verifies skin processing but targeted mouse dispatch bypasses native scene hit testing. Robot was not run without confirmation of exclusive mouse and keyboard access. Hand-operated input was not tested. The Windows Robot audit from CTRL-005 remains prior baseline evidence.

Independent Windows recheck from the repository root:

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ComboReadOnly -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

For Windows Robot input, add `-RobotInput` only once exclusive mouse and keyboard access, including RDP, is confirmed.

---

## Reply CTRL-008

**Status:** READ-ONLY investigation complete. Confirmed model writes under readOnly on the JavaFX 25 editor focus-loss path.
**Production:** `migration/java25-correctness` at `cf7b05c45319624f3f0134a78d59410484829af9`. Mailbox base `dbf85d264b987be74e5faa6e2641a7d4629da486`.

### CONFIRMED runtime

Windows JDK 25.0.1 and JavaFX 25, shown Stage on the FX thread, production JInvComboBox and JInvComboBoxListViewSkin recompiled into ignored target. Observable model: bidirectional SimpleStringProperty. Counts below are selection/value/model changes from A/0; editor text is recorded separately. Keyboard and popup mouse input used targeted JavaFX dispatch. Focus transfer and explicit API calls were direct calls. Robot and manual physical input were not run because exclusive desktop input was not established. Targeted popup cell dispatch bypasses OS hit testing.

| Case | Draft and focus | Selection/value/model |
| --- | --- | --- |
| Unlocked positive controls | Backspace + KEY_TYPED B produced draft B. Separate runs used Enter, focus transfer and explicit forceCommitValue. Normal popup mouse selection and Up/Down worked. | Prior to commit A/A/A, 0/0/0. Each successful action produced B/B/B, 1/1/1. |
| Locked with ordinary unbound editor | Backspace + B left draft A. Enter moved focus. Separate focus-loss and forceCommitValue runs also left draft A. | A/A/A, 0/0/0 throughout for the round-tripping converter. |
| Locked with caller-owned editor editable binding | Source false at lock left editor noneditable. Source changed to true under lock and the still-bound editor accepted Backspace + B. Draft B with focus retained. | A/A/A and 0/0/0 until commit. Binding intact, no bound-property write required. |
| Same bound editor, targeted Enter press then release | Focus lost and change had already happened after KEY_PRESSED; release added no write. | B/B/B, 1/1/1. This observation does not ascribe the write to the skin's Enter-release handler. |
| Same bound editor, direct next.requestFocus after targeted editing | Focus lost without any Enter event. | B/B/B, 1/1/1. This isolates the implicit commit of a user-style draft. |
| Same bound editor, direct forceCommitValue after targeted editing | Focus retained; explicit helper committed B. | B/B/B, 1/1/1. The draft came from targeted input and the commit invocation was programmatic. |
| Locked with ordinary editor, diagnostic asymmetric converter | toString(A)=a, fromString(a)=a. cancelEdit displayed a, with no local text edit. Moving focus committed a despite editorEditable=false. | Before focus transfer A/A/A, 0/0/0. After transfer a/a/a, 1/1/1, selected index -1. This is a separate mechanism and fixture; prevalence of such converters in locked forms is unknown. |
| Explicit public show(), arrow click and F4 while locked | Popup stayed closed. Locking an already open popup also closed it. | A/A/A, 0/0/0. |
| Diagnostic ancestor show bypass, then targeted click on B | A test-only special method handle invoked ancestor show on the same production combo, with readOnly=true. Popup was visible. | Opening alone kept A/A/A, 0/0/0. Popup B click produced B/B/B, 1/1/1. This simulates removing the opening guard and is not a normal public route. |
| Explicit editor.setText(B) then forceCommitValue in locked ordinary editor | Programmatic draft B accepted while editorEditable=false; force committed without loss of focus. | A/A/A and 0/0/0 after setText; B/B/B and 1/1/1 after explicit force. |
| Locked programmatic value/model updates | setValue, selectionModel.select, setSelectedValue, Controls.setValue and direct bound-model write. Real ArrayDataSet and DSControlAdapter navigated A, B, null in editable mode. | Each transition propagated exactly once to selection/value/model. |

The existing ComboReadOnlySmoke was rerun directly against the locally recompiled production combo/skin and cached project classpath: CTRL-007 PASS, Java exit 0. This was a runtime rerun, with no Maven rebuild. Temporary local probe and results are under ignored target/ctrl008. The probe includes the bound=false state observation and false-to-true transition; a separate bound-false-only gesture matrix was not run.

### SOURCE-PROVEN paths and compatibility

- JInvComboBox.applyReadOnly closes and disarms the control on lock and filters mouse events on the combo. lockEditor calls JavaFX ComboBox.cancelEdit to replace draft text with its rendered value, then sets the inner TextField noneditable only when the property is writable. The combo's own editable mode stays true. Searches of tracked application source found no caller binding the inner editor's editable property. External use is unknown.
- The installed JavaFX 25 bytecode shows that ComboBox registers a focused-property listener in its constructor. On focus loss it calls final commitValue(), which checks combo.isEditable(), reads the editor text, calls converter.fromString and sets value. Neither the editor editable state nor JInvComboBox.readOnly participates. The skin has a separate Enter KEY_RELEASED conversion path in ComboBoxPopupControl, which the CTRL-007 filter targets. The observed KEY_PRESSED focus transfer demonstrates why the release gate is insufficient. A focus listener added after ComboBox construction or a value rollback cannot be assumed to prevent the first model notification. A skin-only Enter change cannot remove the native constructor listener.
- Repository popup caller JInvKeyboardManager.fireOpenEvent calls ComboBox.show on keyboard Up/Down paths. The JavaFX behavior also opens via arrow/mouse, F4 and Alt+Up/Down. ComboBoxBase accessibility actions route through show/hide. The standard ComboBoxListViewSkin synchronizes popup list selection into the combo; the popup has its own dispatch route. JInvComboBox.applyReadOnly owns its explicit inherited hide call. The source search found no application caller explicitly opening a locked JInvComboBox for inspection and no combo-specific external hide or popup lifecycle handlers in this checkout. The public override changed observable behavior from pre-CTRL-007 inherited show, but whether external callers rely on locked viewing is unknown. Simply restoring inherited show would reopen the demonstrated selection path; a public viewing policy would need selection protection before model events, including popup keyboard and accessibility paths.
- JInvComboBox.forceCommitValue delegates to JInvComboBoxListViewSkin.forceCommitValue. It tests combo editable, reads the editor, parses through the converter with exception fallback, writes only a changed value, and resynchronizes the display. It does not check readOnly or editor editable. It relies on the installed custom skin (null or a different skin can fail independently of readOnly). The concrete application caller is ButtonValidationListener, a Scene mouse filter installed by AbstractBaseController. On a qualifying MOUSE_PRESSED on another IJInvControl with a focused JInvComboBox, fall-through past validation/ERROR takes the force path without a readOnly check. Thus the helper can be invoked on behalf of a user action. The direct probe verifies the callee can write; the full form callback was traced in source. No application call to the inherited combo commitValue or cancelEdit was found besides lockEditor's cancelEdit.
- Separate popup path: F7FilterDialog.initSearchControl wires JInvBindings.bindAutoCompletion(edSearch) to the combo editor. JInvAutoCompletionComboBoxBinding.showPopup compares converted draft and current value; completeUserInput applies the ControlsFX completion, converts the editor text and can call comboBox.setValue, with no readOnly gate. This popup is independent of JInvComboBox.show. The source path is established; the locked F7 screen, a popup already pending at lock, and actual selectable suggestions under lock remain unverified.
- Binder.bindComboBox uses bidirectional FXEntity binding or explicit valueFactory/model listeners; a leaked combo value can flow to the field. Controls.setValue delegates to setSelectedValue and DSControlAdapter drives row-to-control changes. Blocking setValue, the selection model, or the public force method indiscriminately would affect legitimate updates. Actual FXEntity and business form behavior was not exercised.

### HYPOTHESIS and UNKNOWN

Context-menu cut/paste, drag/drop, IME, undo/redo, formatter-driven edits, and accessibility text actions may supply drafts through routes other than the tested keys. A KEY_TYPED-only filter is inadequate as a completeness claim. Clipboard copy and selection should remain available where the control currently supports them. There is no proof of a normal public route into the standard locked popup after CTRL-007. External callers, replacement skins, full forms/validation, physical input and DB persistence remain UNKNOWN.

### Priority and one follow-up

Open one narrow RED/GREEN task for **preventing a user-edited inner-editor draft from reaching the model with a caller-owned editable binding**. First reproduce B through targeted typing and focus transfer on the real skin; also assert Enter press/release and the qualifying validation mouse-press route. Prefer rejecting user edits at their input entry points while locked, preserving the live editor binding and allowing display sync and explicit programmatic editor commits. Confirm the scope with paste/cut/context menu, drag/drop, IME and applicable accessibility routes before claiming completeness. If a validation-specific guard is needed, place it at the user-origin caller after proving the route in runtime. Do not treat all calls to the public helper as user activity. A formatter swap would change application-owned editor state; avoid assuming it is compatible. Use shared handlers or existing lifecycle where practical; no per-focus snapshots or listeners retained by retired skins/editors. Retained bytes were not measured.

GREEN must show no user-driven draft or model change and zero selection/value/model notifications under the locked bound=true and false-to-true cases, while preserving copy/selection, normal unlocked typing/commit, CTRL-007, programmatic editor.setText + forceCommitValue, direct value/selection/model writes and real adapter navigation. Verify repeated lock/unlock and unchanged binding identity. Keep the asymmetric-converter case as an explicit known failing diagnostic until a compatible guard for the native implicit conversion has been proven; an input-only correction cannot solve it. Keep the standard popup opening behavior as-is in this task. If locked viewing is desired, decide the public show policy explicitly and first prove the popup cannot commit before changing it.

Only this mailbox reply was prepared for publication. Production and tracked tests were left unchanged.

---

## Reply CTRL-009

**Status:** RED reproduced before the production edit. GREEN passed on Windows JDK 25.0.1 and JavaFX 25.
**Production:** `migration/java25-correctness` from `cf7b05c45319624f3f0134a78d59410484829af9` to `5fc050d452e32adf55407512c8e9b5e9cc13fa75`, fast-forward push and remote SHA verified.

### Cause and change

The old readOnly listener delegated to the generic Controls branch, which changed focus traversal, mouse transparency and the disabled pseudo-class. A CheckBox that had already acquired focus could still arm on Space press. JavaFX ButtonBehavior fired the CheckBox on Space release, writing selected and the bidirectionally bound model. The generic branch also wrote bound focus/mouse properties without checking binding ownership.

JInvCheckBox now checks readOnly before native activation. A shared key filter blocks activation presses and disarms before release so the skin can clear its key-down state. A shared mouse filter blocks primary activation even with mouseTransparent bound false and prevents an armed gesture from completing across the lock. The accessibility FIRE override gates the assistive activation entry point. Direct CheckBox.fire() keeps its JavaFX behavior, including native disabled handling. A direct executeAccessibleAction(FIRE) call intentionally takes the same gated route as accessibility activation. The readOnly listener changes focus and mouse properties only when writable and preserves their existing lock/unlock defaults. Disabled CSS reflects readOnly or native/ancestor disabled. The fix adds no instance fields, cache or per-instance closures beyond those already present. It adds two event-filter registrations and one shared disabled-listener registration per control. Retained bytes were not measured.

The exact diff adds the input/style changes in JInvCheckBox.java, the tracked CheckBoxReadOnlySmoke.java and the -CheckBoxReadOnly script mode. JInvCheckBoxString, renderer/table editor, Controls, ComboBox, build/dependency configuration, main and JInvCommon were untouched. [Production diff](https://github.com/ssu95a/fore25/commit/5fc050d452e32adf55407512c8e9b5e9cc13fa75)

### RED/GREEN, shown Stage with production controls and skins

Counts below are changes to selected/model plus emitted ActionEvent for the Boolean fixture. Keyboard/mouse results used targeted JavaFX events, including primary press/release sent to the actual control. Accessibility used a direct accessibility action call rather than a screen reader. Robot was not run because exclusive desktop input was not established. Native mouse hit testing, physical input and OS accessibility integration remain UNKNOWN.

| Scenario | RED on original JInvCheckBox | GREEN |
| --- | --- | --- |
| Unlocked positive controls | Space, primary mouse gesture and accessibility FIRE each toggled false to true with 1/1/1 | Same |
| Retained focus, locked Space from false and true | Both directions toggled selected/model, with 1/1/1 | State retained, 0/0/0 in both directions |
| Space pressed before lock and released under lock | 1/1/1 in both directions | 0/0/0; next Space after unlock toggled once, 1/1/1 |
| Primary press before lock, release under lock | 1/1/1 | 0/0/0 |
| Bound readOnly, focusTraversable and mouseTransparent with live focus/mouse sources | Focus setter threw. Space, targeted primary mouse and accessibility FIRE each wrote the model | Bindings remained live and intact. Each activation attempt produced 0/0/0; no listener exception |
| Unidirectionally bound selected | Space tried writing selected and threw | No throw or notifications from Space. Source change still updated selected once |
| Ancestor native disable and CSS | Unlock cleared the native disabled pseudo-class. Ancestor reenable while readOnly cleared locked CSS | Both transitions preserved the applicable CSS state; native-disabled direct fire had 0/0/0 |
| Programmatic setSelected, selectedProperty.set and bound Boolean model write while locked | 1/1/0 per change | 1/1/0 per change; no additional event for repeating the same value |
| Direct programmatic fire while locked and native enabled | 1/1/1 | 1/1/1 |
| Real ArrayDataSet with DSControlAdapter | false to true to false, 1/1/0 per transition | Same |

Both JInvCheckBoxString constructors were exercised with Y/N mappings and a bidirectional StringProperty model. Locked Space from the checked state on RED changed Y to N and added one selected, one value and one string-model notification in each constructor. On GREEN, locked Space from unchecked, checked and indeterminate produced zero selected, indeterminate, value and string-model notifications. Programmatic selected, setValue and model writes still mapped Y/N with exactly one change per affected observable. Direct setIndeterminate(true) retains the constructor-specific behavior: the no-arg constructor maps the value/model to null once, while the text constructor changes indeterminate alone until setValue(null) is called. This distinction was also observed on RED. SetValue(null) produced no redundant notification when the value was already null. Full business forms and DB persistence were not exercised.

PowerShell parsing and Maven -Pbuild compile passed. The final CTRL-009 script exited 0. Accepted regression probes ComboReadOnly, NodeTraversal, DatePickerBinding, MoneyDecimal and DataBinding passed when freshly compiled and run against the same Maven production classes and classpath. The initial direct RadioReadOnly run failed its mixed-group unlocked-arrow assertion; the official -RadioReadOnly script rerun passed the full matrix, including that assertion, with exit 0.

### Independent Windows rerun

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -CheckBoxReadOnly -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

Expect `CTRL-009 PASS` and exit 0. Add `-RobotInput` only with exclusive Windows desktop input available.

---

## Reply CTRL-010

**Status:** READ-ONLY audit complete. Selection/model writes confirmed. Preserving programmatic show while reliably preventing selection remains a policy/design decision.
**Production:** `migration/java25-correctness` at `5fc050d452e32adf55407512c8e9b5e9cc13fa75`. Mailbox base `ab25df7ae3ad4cb7196091950e2ce01f900d792a`.

### CONFIRMED runtime

Windows Java `25.0.1+8-LTS-27`, JavaFX `25`, production JInvChoiceBox and default ChoiceBoxSkin, FX thread and shown Stage. A/B items and a bidirectional SimpleStringProperty model. Counts are selected-index/value/model changes. The fixture recompiled the unmodified JInvChoiceBox against the local build and dependency classpath. The final audit process exited 0 after asserting the positive controls and reproductions. Inputs were targeted JavaFX events; pointer dispatch bypasses OS picking. Accessibility used direct calls to the control/menu item's accessibility entry points. Explicit API calls and adapter navigation are marked separately.

| Scenario | Observation |
| --- | --- |
| Unlocked keyboard positive control | Space opens. Popup Down focuses B; Enter commits B and closes the popup. A→B, 1/1/1. |
| Unlocked pointer positive control | Primary press/release at the control center opens. Targeted primary dispatch to the actual B menu-item node commits B, 1/1/1. Both positive controls passed before locked assertions. |
| Open before lock | readOnly transition leaves popup showing and A unchanged initially, 0/0/0. Separate keyboard and pointer runs then commit B under readOnly, each 1/1/1. |
| Focus retained, locked and originally closed | Space and Down reopen without an immediate value change; Down→Enter in each reopened popup commits B, 1/1/1. Up, F4, Enter, Alt+Up and Alt+Down did not open or select in either mode in this Windows fixture. Popup Escape closed when unlocked, 0/0/0. |
| Targeted primary click, closed under lock | Writable focusTraversable case stayed closed, 0/0/0. |
| readOnly and focusTraversable both bound | Two lock/unlock cycles generated four bound-value exceptions, delivered to the FX thread's uncaught-exception handler. Both bindings remained intact, and focus source false→true propagated while locked. In each locked cycle targeted primary click opened and B selection wrote the model, 1/1/1. |
| Accessibility | Direct EXPAND opened the locked ChoiceBox, 0/0/0. Direct FIRE on the actual B menu-item node then committed B, 1/1/1. The SHOW_MENU action was not the ChoiceBox expansion entry point in this runtime. |
| Application show()/hide() while locked | Explicit show opened with 0/0/0; B remained user-selectable through the live popup and changed the model, 1/1/1. Explicit hide closed normally. |
| Native ancestor disabled | With popup initially closed, attempted explicit show, Space, pointer and EXPAND left it closed, 0/0/0. Model→control still worked, 1/1/1. Disabling the ancestor while the popup was already open left it visible, and targeted B pointer activation still committed, 1/1/1. |
| Programmatic updates while locked | setValue, selectionModel.select, setSelectedValue using valueFactory and model→control updates each propagated exactly once. setValue(null) selected index -1 and propagated null, 1/1/1. setSelectedValue(null) retained B, 0/0/0, per existing API. |
| DataSet navigation while locked | Real ArrayDataSet with Binder.bindChoiceBox and DSChoiceBoxAdapter navigated A→B→A, each 1/1/1. Separate diagnostic generic DSControlAdapter binding hit the existing unsupported Controls.setValue dispatch for JInvChoiceBox; the specialized ChoiceBox adapter is the supported path used for this check. Null-row behavior of the specialized adapter was not established. |

### SOURCE-PROVEN on this checkout and installed JavaFX 25

- Both JInvChoiceBox constructors call Controls.disableControl when readOnly changes. Its ChoiceBox branch writes focusTraversable before installing mouse filters, and has no bound-property guard, keyboard filter or popup hide. It does not set native disable.
- ChoiceBoxBehavior maps Space release and Down release to showPopup; Space press cancels an existing popup. Escape/Cancel release cancel. Enter mappings live in a two-level-focus child input map; the Windows fixture did not activate them. Primary mouse release within the control opens a closed popup, and mouse release when already showing closes it. Neither focused opening nor public ChoiceBox.show commits by itself. JavaFX ChoiceBox.executeAccessibleAction maps EXPAND and COLLAPSE to show and hide. ChoiceBox.show checks native disabled state.
- ChoiceBoxSkin owns a separate ContextMenu. Its popup accessor is package-private. The skin creates a RadioMenuItem action that resolves the item index and calls the live selection model directly. ContextMenuContent routes pointer, keyboard and accessibility through MenuItemContainer.doSelect. This checks item-level disable, updates the menu radio mark, then fires the item action. A filter on the ChoiceBox alone cannot protect that action. Native temporary window focus/resize behavior was not substituted for model protection.
- Binder's field binding uses bidirectional FXEntity binding or valueFactory mapping and setSelectedValue. The public DataSet bind method constructs DSChoiceBoxAdapter, whose navigation calls selectionModel.select. Guarding the selection model or applying rollback after notification would break the contract. ExportController/Export.fxml is an actual repository use: it fills formats, sets initial value and reads the value. No application caller opening this ChoiceBox for locked viewing, specific popup hooks, or custom ChoiceBox skin was found in this checkout. External consumers are unknown.

### Feasibility and concrete next action

**Recommend documenting the limitation.** A small close-on-lock change plus bound-safe focus handling, control-level mouse/Space/Down guards, and an accessibility EXPAND guard can remove the ordinary reopening routes. Closing itself was tested: it left A and 0/0/0, but a subsequent explicit show reopened. While explicit show is supported, the baseline reproduced a subsequent menu action writing B. An unconditional show guard would change current public API semantics, including intentionally opening a list for viewing, so it needs a separate policy decision. Such a closure policy could reuse the existing readOnly listener and shared filters without adding an instance field; it would still add filter registrations. Exact retained bytes are unknown.

A test-only ContextMenu ACTION filter, attached after discovering the visible stock popup via Window.getWindows and ownerNode identity, blocked targeted pointer, keyboard, accessibility FIRE and even a direct hidden MenuItem.fire, all with 0/0/0. But the menu checked B while the control still held A, and still showed B checked on reopen. Bytecode explains the mismatch: the menu sets the mark before sending ACTION. Disabling discovered menu entries preempted the tested pointer/accessibility activation, but a production solution would need dependable popup ownership/identity, lock/unlock, item regeneration and skin replacement handling. Owner-node discovery and the observed stock popup ID are not a supported typed ChoiceBox popup API. A discovery-based gate would add popup or per-item registrations and lifecycle management beyond the evidence for a narrow fix. It is not a proposed production solution.

For a form that requires an input lock, document that JInvChoiceBox.readOnly is insufficient to protect the model. Close any open popup before applying native disable where disabled interaction is acceptable, and verify the form's model updates. A separate display control can serve inspection-only forms. If the application wants a production ChoiceBox policy change later, first decide whether explicit show under lock may be closed; the audit does not authorize that change.

### UNKNOWN / validation limits

Robot was NOT RUN because exclusive Windows input was unavailable. Physical keyboard/mouse picking, screen-reader integration, alternate skins/platforms, external callers, real FXEntity business forms and DB persistence remain unverified. The accepted regression suite was not rerun for this read-only task. The ignored local fixture is `target/ctrl010/ChoiceReadOnlyAudit.java`; runtime output and installed JavaFX bytecode diagnostics are in the same directory. No production or tracked-test changes were made.

---

## Reply CTRL-011

**Status:** READ-ONLY audit complete. Confirmed model writes under readOnly with a caller-owned editable binding. Recommend documenting the limitation.
**Production:** `migration/java25-correctness` at `5fc050d452e32adf55407512c8e9b5e9cc13fa75`. Mailbox base `571e839a4f5186e7fb167b7219ed42eaf795cd76`.

### CONFIRMED runtime

Windows Java `25.0.1+8-LTS-27` and JavaFX `25`, real JInvTextField/JInvTextFieldButtonSkin, shown Stage, focused field and bidirectional SimpleStringProperty model. Counts are text/model notifications per operation. Keyboard and committed IME text used targeted JavaFX events. Clipboard used actual Windows clipboard text with probe data. The built-in menu used real MenuItem nodes and direct accessibility FIRE; the fixture explicitly refreshed the stock menu before the menu checks. OS clipboard access for popup tests required the normal Windows execution context; the initial restricted run could not establish menu Paste. Clipboard snapshot restoration was attempted after the run if the current text still matched the probe's last write.

| Scenario | Result |
| --- | --- |
| Unlocked, editable bound true, positive controls | KEY_TYPED, Backspace, Delete, Ctrl+V, Ctrl+X, synthetic committed IME text, stock menu Paste/Cut, and shortcut undo/redo each worked, 1/1. Selection, Ctrl+C and stock menu Copy put selected text on clipboard with 0/0. |
| Locked, editable bound true | Lock kept focus and readOnly=true. The listener emitted JInvTextField.editable: A bound value cannot be set to the FX thread's uncaught-exception handler. The same mutations still worked, 1/1 each. Copy/selection still worked, 0/0. |
| Bound source true→false→true while locked | Binding intact. With false, the tested key/IME mutations stayed at 0/0 and freshly populated menu omitted Paste/Cut. With true again the same edits resumed, 1/1. Unlock while bound also emitted the bound-value exception. |
| Locked, ordinary writable editable | Native editable=false blocked the tested key/IME routes and omitted Paste/Cut in a freshly populated menu. Selection, keyboard and menu Copy still worked with 0/0. |
| Menu generated before lock, ordinary writable editable | Menu stayed showing after editable became false. The already-enabled Cut entry remained actionable; direct FIRE on the live menu node changed abcd→cd, 1/1. |
| Direct accessibility SET_TEXT | In the locked writable case with editable=false, the direct accessibility entry point changed text and model, 1/1. OS screen-reader availability of this action remains unverified. |
| Ancestor disabled with readOnly active | Targeted typing/Backspace left text unchanged, 0/0; model→GUI still worked, 1/1. This check did not establish clipboard/menu/accessibility behavior across ancestor disable. |
| Programmatic paths | Locked setText, textProperty and model writes and Controls.setValue each gave 1/1 with the bound-true field. With the ordinary locked field, the stock uppercase formatter normalized programmatic setText, textProperty and Controls.setValue without replacing the formatter, 1/1 per change. |
| Real ArrayDataSet and DSControlAdapter | While locked with editable bound true, navigation made A→B→null visible in text and model, 1/1 per row. |
| Diagnostic custom TextFormatter veto | Returning null for content changes under lock blocked targeted typing with 0/0. It also blocked setText and textProperty writes with 0/0. The already-seeded native undo changed text/model, 1/1, bypassing the filter. A formatter value-model write still reached the display with 1/1 through the formatter's separate value/display path. |

### F9, LOV and contextual changes

- Used a small JInvTextField subclass overriding only showLOV to record calls and optionally publish a distinct test result. It retained the production F9 handler, native control and skin. Unlocked F9 entered the route and the stub result wrote text/model once. Locked F9 with editable bound true did the same. With source false, F9 was blocked until buttonIgnoresEditable=true; that flag restored the locked user-key path and the stub result generated 1/1. Direct programmatic showLOV on the fixture also still delivered its result.
- The real JInvLOVButton installed through setInnerButton was disabled through a binding and invisible under lock; direct Button.fire had no effect. A real external JInvLOVButton attached through setTextField in the tested ordering was registered as the external button, visible and enabled under lock. Its **direct** Button.fire reached the same stub and generated 1/1. This demonstrates the action wiring, not physical button hit testing or all external-button layouts.
- Production F9 calls commitValue before showLOV and checks editable OR buttonIgnoresEditable plus validation state, with no readOnly check. With a real converter-backed TextFormatter and a stub chooser that performed no write, targeted typing produced text seedx while the formatter model remained seed (1 text event, 0 formatter-model events). F9 then changed the formatter model to seedx exactly once, with zero additional text events.
- Actual showLOV delegates to AbstractLovBase.showChoiceList when present; the LOV value listener updates text via setText or append/replace depending on configuration. Authorized programmatic LOV updates must retain both forms. The real chooser, validation and DB-backed results were not run. The stock extra Edit Dialog item goes through JInvFEButton/JInvFEDialog. The dialog binds its inner area's editable to the source field but uses a null result converter when its opening snapshot is readOnly, so that built-in route has a separate write-back check. A dialog opened before switching readOnly relies on its opening snapshot; actual late-lock dialog behavior was not tested.

### SOURCE-PROVEN and feasibility

JInvTextField constructors install the readOnly→Controls.disableControl listener. Controls attempts setEditable on TextInputControl with no binding guard, and the exception occurs before the CSS update. Merely skipping the setter preserves the binding and leaves the bound-true field editable. Binder.bindTextField binds text bidirectionally through TFSCnv; DSControlAdapter navigation sends values through Controls.setValue. A content mutation can therefore reach the model before any later listener rollback.

The stock CaseSensitiveFormatter is already field-owned and can delegate to an inner filter; JInvTextFieldFormatted and time controls can install different formatters. JavaFX 25 uses a formatter filter for both edit replacements and ordinary programmatic text assignment. Undo/redo operate on content directly; direct accessibility SET_TEXT uses setText. The stock menu snapshots editable at population and calls programmatic mutation APIs, and the skin deliberately preserves application-owned menus/handlers. F9, external buttons and delayed LOV results are independent routes. A single key filter misses menu, IME and accessibility. A blanket replacement/mutation override would also intercept API calls used for application updates. Origin cannot be inferred from TextFormatter.Change, and the temporary veto demonstrated both overblocking and bypass.

**Single recommended next action:** document that JInvTextField.readOnly with caller-bound editable is insufficient to protect mutable model values. The audit did not establish a small, complete fix that keeps the binding, application formatter and programmatic APIs compatible. Hardening only F9, or closing and guarding the stock context menu, fixes specific entry points but leaves the rest. Complete support under arbitrary caller binding would require coordinated input/IME, contextual, accessibility and LOV policy and lifecycle handling. Shared filters could avoid new per-instance handler objects, but still add registrations; formatter wrappers or menu/LOV tracking would add per-instance state and lifecycle costs. Exact retained bytes are unknown. Forms that require enforcement should enforce it at their model/action boundary and verify the display/inspection path independently.

### UNKNOWN

Robot NOT RUN because exclusive input was unavailable. Physical keyboard, mouse/clipboard gestures, OS IME composition, drag/drop, screen-reader behavior, app-owned context handlers, full FXEntity forms, real LOV/DB and production subclass runtime matrices remain unverified. No accepted regressions were rerun in this read-only audit. The local fixture and evidence are under ignored `target/ctrl011`. No production or tracked-test files changed.

---

## Reply CTRL-012

**Status:** READ-ONLY audit complete. Confirmed date/datetime writes from an already-open popup and additional bound-editor commit paths. Recommend documenting the limitation.
**Production:** `migration/java25-correctness` remained at `5fc050d452e32adf55407512c8e9b5e9cc13fa75`. Mailbox base `34925e29513a8740c4c47d19d8434be08e104634`.

### CONFIRMED runtime

Windows Java `25.0.1+8-LTS-27`, JavaFX `25`, shown Stage, actual JInvCalendar(), JInvCalendar(LocalDate), and JInvCalendarTime. All used the stock JavaFX DatePickerSkin, with no BaseApp. The ignored fixture recompiled the unchanged production calendar classes against the existing Maven classpath. Each fixture established its unlocked popup and text-entry positive controls before testing the locked variants. The final fixture exited 0. Counts below are date/datetime/model notifications; the date-only fixtures have no datetime observable. Separate models used bidirectional SimpleObjectProperty<LocalDate> or SimpleObjectProperty<LocalDateTime> on the same control properties selected by Binder.

| Case | Result |
| --- | --- |
| Unlocked popup positives | F9 and primary-arrow dispatch each opened; clicking the actual March 12 day changed March 10→12. Separate keyboard run focused the March 12 cell, then Enter selected it. Each change was 1/0/1 for date-only and 1/1/1 for CalendarTime, which retained exactly 13:42:00. |
| Unlocked typed positive | Replacing the selected editor text with a valid date/datetime changed the draft with 0/0/0. Direct focus transfer committed March 12, 1/0/1 or 1/1/1. CalendarTime used an explicit seconds field for deterministic checks. |
| Popup open before writable readOnly transition | Parent and editor became noneditable, but popup stayed showing with March 10, 0/0/0. Targeted pointer and focused Enter selected March 12 in separate runs, each 1/0/1 or 1/1/1. CalendarTime again retained 13:42:00. |
| Popup initially closed, writable lock | F9, arrow, programmatic show and direct accessibility EXPAND did not open or write. Those routes opened when unlocked. Targeted F4, Space, Down and Alt+Up/Down did not open even unlocked in this fixture. Down/Alt arrows could transfer focus, which in unlocked CalendarTime triggered a separate time-only reparse. |
| Native ancestor disabled | Disabling with popup already showing left it open; targeted day selection still wrote March 12 with normal counts in all variants. Starting closed, explicit show under ancestor disable remained closed. |
| Outer editableProperty externally bound | Two lock/unlock cycles plus a final lock each delivered an editable bound-value exception to the FX thread's uncaught-exception handler, five per fixture. readOnly and the binding remained active. With source true, F9, arrow, explicit show and direct EXPAND opened and subsequent day selection each wrote March 12, with normal counts. With source false while locked, explicit show and targeted text mutation were blocked; changing back to true restored editing. |
| Bound-true locked editor commit | Targeted valid editing followed by a direct focus transfer wrote March 12 once. Targeted Enter on the editor also transferred focus and produced the same write by the time dispatch completed. This does not isolate Enter's own commit callback from the focus-loss callback. |
| Bound-true locked CalendarTime, no draft edit | Focus loss reparsed unchanged displayed 10.03.2026 13:42 and changed business-model seconds from :14 to :44 in the final run, with no date event (0/1/1). The minute mask does not display seconds and the converter supplies current seconds when parsing minute input. |
| Explicit forceCommitValue while locked | Invalid draft preserved value (0/0/0), valid draft changed the date, and empty draft cleared date/datetime/model once. The writable locked editor also accepted a direct programmatic force of a valid draft. A draft typed before a writable lock survived native focus loss with 0/0/0 and was then committed by a direct force call. A same-date CalendarTime explicit force changed only time/model to 18:25, 0/1/1. |
| Programmatic dates while locked and bound true | setValue(LocalDate), direct bound-model writes, Controls.setValue and, for CalendarTime, setDateTimeValue all propagated once. The date-only setter kept the existing 13:42 in CalendarTime; datetime paths carried 18:25 exactly. |
| Real ArrayDataSet and DSControlAdapter | All variants on locked, bound-true controls navigated March 9→March 12→null. Each row applied once in date/model and, where present, datetime. CalendarTime carried 09:15 and 18:25 exactly, then cleared both properties. |
| Diagnostic explicit hide immediately after writable lock | Closed the popup and left date/datetime/model untouched, 0/0/0. Subsequent explicit show remained closed under the existing noneditable policy. Displayed text could still be selected programmatically. |

All key and pointer input above was targeted JavaFX dispatch. Day cells were selected in the actual popup scene. Targeted mouse dispatch bypasses OS picking. EXPAND was a direct accessibility API call, and focus transfer, hide/show and explicit force were direct calls. Robot NOT RUN because exclusive Windows input was not established.

### SOURCE-PROVEN

- Both JInvCalendar constructors delegate readOnly to Controls.disableControl. The DatePicker branch calls setEditable without checking binding ownership and does not hide the popup. Both constructors install the keyboard filter, including the F4 release suppression and the F9 editable/non-ERROR condition. Only the no-arg constructor installs initEditor, the application DateConverter, and its extra focus hooks; the LocalDate constructor used the JavaFX LocalDateStringConverter in this fixture. CalendarTime inherits the no-arg setup and replaces the converter. createDefaultSkin asks BaseApp for the JInvDataPickerSkin feature when one exists, and otherwise returns the stock skin. There is no implementation of that feature in this checkout.
- JInvCalendar.show gates on isEditable; stock ComboBoxBase.show additionally checks native disabled. Arrow and accessibility expansion lead to show. JInvKeyboardManager can consume focused Down/Up for navigation; the observed Alt/arrow-key non-opening result has no unlocked opening positive for those routes. Stock DatePickerSkin configures editor editability, but DatePickerContent.selectDayCell directly calls setValue and hide from the popup; it has no check of JInvCalendar.readOnly. The independently dispatched popup action is why a control-node input filter alone cannot protect an already-open popup.
- DatePicker's native focus callback uses its final commitValue(), which checks editable. The stock popup-control skin has a distinct editor Enter conversion path. The editor's stock context menu comes from JavaFX text-input behavior when no context menu property is supplied; its actions and their actual dispatch/commit under lock were not exercised here. The accessibility open path was tested; editor accessibility mutation/commit and custom popup accessibility were not.
- forceCommitValue calls the converter even while locked or native noneditable. CalendarTime's converter can write dateTimeValue before returning a LocalDate, including for same-date time changes and empty input. ButtonValidationListener has a qualifying Scene mouse-press branch that calls forceCommitValue on a focused JInvCalendar after its validation/error branches, without checking readOnly there. The forced commit runtime checks were direct, while the full validation/form dispatch was source traced.
- CalendarTime synchronizes inherited value and dateTimeValue two ways. Date-only changes preserve an existing time; when there is no datetime yet, its non-null date path supplies current time. Binder binds dateTimeValue for CalendarTime, valueProperty for the date-only control. Controls.setValue dispatches CalendarTime before DatePicker. These data-flow paths must remain available and must not be used for user-origin filtering or post-notification rollback.

### Decision

**Recommend documenting the limitation.** Immediate hide on lock is a small mitigation for an already-open stock popup in the ordinary writable case. It can reuse the existing readOnly listener and needs no new control fields or listener objects. But moving hide into the listener would need to avoid the bound-setter exception, and guarding reopening with readOnly would change the existing successful explicit show behavior for a locked, externally bound editable-true control. Leaving show available still exposes the independently committing popup. Neither closure policy addresses bound editor/focus commits, the CalendarTime time-only conversion, or the separate validation/force route. A comprehensive solution would require coordinated entry-point policy, including BaseApp skin verification, and likely additional registrations/lifecycle handling. Exact retained bytes are unknown.

State that readOnly is not a data-integrity boundary for these calendars. Native disable alone was insufficient when the popup was already open; forms that rely on native disable should close an open popup first and validate programmatic flow in context. This audit proposes no production or skin edit.

### UNKNOWN

BaseApp-provided/external skin behavior, physical picking/keyboard, OS accessibility and editor context-menu gestures, actual validation callback in a running business form, full FXEntity/DB persistence, and copy to the system clipboard were not verified. The temporary fixture and local evidence are under ignored `target/ctrl012`. No tracked source or test files changed and no implementation branch push was made.

---

## Reply CTRL-013

**Status:** RED reproduced before the production edit. GREEN verified on Windows JDK `25.0.1+8-LTS-27` and JavaFX `25`.
**Production:** `migration/java25-correctness`, baseline `5fc050d452e32adf55407512c8e9b5e9cc13fa75`, verified final commit `2e8c11556690e49968c575fd13d00e0b998dbacc`.

The prior predicate called getValueChangedProperty, which initializes a SimpleBooleanProperty and stores it in Node.getProperties. Inspection of the installed JavaFX 25 Node bytecode confirmed that getProperties creates the observable map and backing HashMap on first access. hasProperties only tests the existing field and map emptiness. Repository callers include F7FilterDialog through ValidMan.

The production diff changes only Controls.isControlValueChanged. It returns false for a null node or one with no properties, then looks up CONTROL_VALUE_CHANGED and returns the existing BooleanProperty.getValue if present. No allocation, mutation, cache, listener registration or instance field is introduced by the predicate. The reserved key still accepts BooleanProperty values, and the existing ClassCastException for an unexpected non-null type is retained. getValueChangedProperty and setControlValueChanged were left unchanged. [Exact production and test diff](https://github.com/ssu95a/fore25/commit/2e8c11556690e49968c575fd13d00e0b998dbacc)

### RED/GREEN evidence

The tracked ValueChangedFlagSmoke used real Pane instances on the JavaFX toolkit thread without a Stage. It exercised the same assertions against original and changed Controls.

| Check | RED, exit 1 | GREEN, exit 0 |
| --- | --- | --- |
| Pristine Node hasProperties before/after first/after repeat | false/true/true; predicate result was still false | false/false/false |
| Node with one unrelated metadata entry | False, but inserted the flag with one map notification | False, flag absent, zero map notifications; unrelated metadata identity preserved |
| Explicit getter and setter identity/notifications | Stored the one property; true and false notified exactly once each, repeated true did not notify | Same; an explicit false setter on a fresh node still creates the property |
| Existing bound BooleanProperty | Same instance and binding; observed true→false→true, two source-driven notifications | Same, zero Node map notifications from reads |
| Null predicate | False | False |

The allocation conclusion for a pristine read follows from the executed predicate and the JavaFX hasProperties implementation, in addition to the no-mutation assertions. Exact allocated or retained bytes were not measured.

Maven -Pbuild compile, PowerShell parsing and git diff --check passed. CheckBoxReadOnly, ComboReadOnly, RadioReadOnly, NodeTraversal, DatePickerBinding, MoneyDecimal and DataBinding were freshly compiled and run against the Maven-built production classes. All seven exited 0. GUI tests used targeted dispatch where the existing probe exercises input; no Robot input was used.

### Independent Windows rerun

```powershell
git pull --ff-only origin migration/java25-correctness
git rev-parse HEAD
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ValueChangedFlag -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

Expect `CTRL-013 PASS` and exit 0.

---

## Reply CTRL-014

**Status:** BLOCKED by unsafe null-clearing behavior in the supported selection-to-DataSet path. No production commit or push.
**Production:** `migration/java25-correctness` remains at `2e8c11556690e49968c575fd13d00e0b998dbacc`. Mailbox base `51cba63`.

### RED and provisional candidate

Windows Java 25.0.1+8-LTS-27 / JavaFX 25, shown Stage on the FX thread. Programmatic API calls only. The no-arg and items constructors with A/B, and a mapped Entry→Integer fixture, all passed the direct setSelectedValue positive control with one selected-index, item, value and bound-model notification. Original Controls.setValue(Node,…) and Controls.setValue(Object,…) threw java.lang.RuntimeException: Unsupported class control: ru.inversion.fx.form.controls.JInvChoiceBox. A retained its selection and model, 0/0/0/0. RED process exit 1.

The provisional diff was a single branch in Controls.setValue(Object,Object): JInvChoiceBox delegates non-null to setSelectedValue(value), and calls native setValue(null) for null. Maven -Pbuild compile and PowerShell parsing passed. The provisional -ChoiceSetValue run exited 0 on ordinary lists: both constructors, mapped 22→Entry B, getValue returning Entry T, exactly 1/1/1/1 on changes, zero additional events for repeats and unmatched keys, null clearing to index -1, and readOnly programmatic updates. Existing direct setSelectedValue(null) remained a no-op. Generic DSControlAdapter with ArrayDataSet navigated mapped 22→11→null and a missing row, one notification per observable and change. Specialized Binder/DSChoiceBoxAdapter with only non-null items left its source cursor at row 1 on clear and still navigated afterward. These are provisional results for the tested lists, not acceptance of the complete fix.

### Blocking evidence

A separate JavaFX program used the real specialized Binder.bindChoiceBox/DSChoiceBoxAdapter and ArrayDataSet with contents [A, B, null]. B at index 1 was valid and selected, with the source cursor at row 1. All three routes reproduced the same transition in the actual runtime:

| Route | Selected index events | Final value/index | DataSet cursor |
| --- | --- | --- | --- |
| Native setValue(null) | 1→-1→2 | null / 2 | 1→2 |
| Native selectionModel.clearSelection() | 1→-1→2 | null / 2 | 1→2 |
| Provisional Controls.setValue(choice,null) | 1→-1→2 | null / 2 | 1→2 |

JavaFX ChoiceBox has a value-change listener that resolves items.indexOf(newValue) and selects the index when found. With a literal null item, clearing the value selects that item again. DSChoiceBoxAdapter reacts synchronously to selected-index changes by calling setCurrentRowNum. A second clear would be too late to prevent the cursor notification. This differs from a missing row on the **generic** binding path, where the ChoiceBox items are still [A, B].

The inbox requires STOP when clearing can cause unsafe navigation. The candidate and runner changes were removed, leaving tracked code and tests at baseline. Local evidence and fixtures are under ignored `target/ctrl014`, including `ChoiceSetValueSmoke.java`, `SpecializedNullDiagnostic.java`, `red.log`, `green.log` and `specialized-null.log`. The provisional -ChoiceSetValue runner is not present in the published branch. The baseline fixture can be compiled against the existing target/classes and the Maven test-scope classpath and run as ChoiceSetValueSmoke. Previously accepted regression modes were not rerun after the blocker; no production change was published.

A separate decision is needed on the contract for literal null items in a specialized ChoiceBox DataSet before publishing a fix that clears selection. No changes were made to JInvChoiceBox, Binder, adapters or readOnly logic.

---

## Reply — Controls.java follow-up

Verified workspace changes on migration/java25-correctness at baseline `2e8c11556690e49968c575fd13d00e0b998dbacc`.

- Column titles: the original implementation threw NullPointerException on a detached JInvTableColumn and ClassCastException in a stock TableView. It also fell back to the ID when an empty text property had a visible Label graphic. The fix consults the controller only for JInvTable, handles empty text and missing title, and keeps existing attached-table title/tooltip precedence.
- Non-control components: the writable getter allocates only when its list is missing and still returns the same live mutable list. Binder and radio initialization use findNonControlComponents. A read of an empty container leaves its properties untouched, and reads of populated containers return the same stored list.
- Bounds and scrolling: identity conversion returns the supplied bounds; an unrelated ancestor produces IllegalArgumentException with a specific message. scrollToNode avoids moving the viewport for the content root or an already visible target, and accounts for both ends of the target and the configured vertical range.

Windows Java 25 / JavaFX 25. Maven -Pbuild compile and git diff --check passed. All 14 focused assertions passed, including nested up/down scrolling in a shown ScrollPane with vmin=10/vmax=30. CTRL-003 and GUI-009 passed. CTRL-006 initially failed the mixed-group unlocked-arrow check in a direct run. The complete official -RadioReadOnly rerun passed with exit 0.

The code changes are local to the workspace. This mailbox commit publishes the report. CTRL-014 and its null DataSet navigation blocker are separate.

---

## Reply CTRL-CONTROLS-FOLLOWUP

- Controls: getTitleFromTableColumn handles detached/stock columns and graphic/tooltip fallbacks. The non-control component getter preserves the live mutable list and allocates only on first use; Binder and AbstractBaseController use the non-creating lookup. Bounds conversion handles identity and rejects unrelated ancestors. Scrolling uses the nearest containing ScrollPane and its vertical range. Controller lookup and traversal avoid intermediate work while retaining property identity and traversal order.
- Production commit: `8a993e3e4aa7b24611902ac8fa8380288586b939` on `migration/java25-correctness` (verified fast-forward, local and remote HEAD match). Tracked `ControlsFollowupSmoke` via `-ControlsFollowup`. After publication, `git status --short --branch` showed a clean production checkout in sync with origin.
- PASS: Maven `-Pbuild compile`, PowerShell parse, `git diff --check`, and `-ControlsFollowup`. NodeTraversal, DataBinding, ValueChangedFlag, DatePickerBinding, CheckBoxReadOnly, ComboReadOnly and MoneyDecimal passed. RadioReadOnly passed the separate official rerun after a mixed-group unlocked-arrow failure in the direct batch.
- Remaining: CTRL-014 stays BLOCKED and its setter experiment is absent. Full business forms, DB and physical input were not run. No further follow-up changes are pending.

---

## Reply CTRL-015

**Status:** DONE. **Production:** baseline `8a993e3e4aa7b24611902ac8fa8380288586b939`, final `47c31310fac24692dc1b7b3118a127825de52a01` on `migration/java25-correctness`. [Exact diff](https://github.com/ssu95a/fore25/commit/47c31310fac24692dc1b7b3118a127825de52a01)

DSChoiceBoxAdapter now registers each listener once and restores the prior synchronous guard in finally. The original exception still reaches the JavaFX thread handler. No fields, handlers, API, or null-policy changes.

Windows JDK 25.0.1 / JavaFX 25, shown Stage, programmatic selection and navigation with real ArrayDataSet dispatch. The test subclass counted registration attempts and injected one exception before delegating a cursor write. The installed AbstractDataSetBase delegates listener registration to ListenerManBase, which deduplicates by object identity and dispatches synchronously.

| Scenario | RED | GREEN |
| --- | --- | --- |
| Row/navigation registration attempts | 2/2 | 1/1 |
| A→B→A and repeated B selection | Three adapter navigation callbacks for three DataSet events; one index and value change each, zero extra on repeat | Same |
| INSERT AFTER_CURRENT | One DataSet row event, one adapter callback and one ChoiceBox list addition (C) | Same |
| Navigation after failed selected-index cursor update | DataSet reached index 1 (C), ChoiceBox stayed at index 2 (B), zero selection/value events | DataSet and ChoiceBox reached index 1 (C); one selection/value event each; subsequent selection still navigated |
| Literal null item in A/B/null | Direct ChoiceBox.setValue(null) selected index 2 and moved cursor to row 2, one navigation event | Same. CTRL-014 remains BLOCKED |

Separate pre-existing observation during fixture setup: on this dependency, INSERT LAST with cursor at 0 for [A,B] appends C but reports event index 1, and the adapter's added sublist consequently contains B. Installed AbstractDataSetBase bytecode uses currentRow+1 on that append path. This is outside CTRL-015; the verified test uses AFTER_CURRENT while preserving the independent observation.

Maven `-Pbuild compile`, PowerShell syntax and diff checks passed. ControlsFollowup, ValueChangedFlag, CheckBoxReadOnly, ComboReadOnly, NodeTraversal, DatePickerBinding, MoneyDecimal and DataBinding passed. RadioReadOnly failed the mixed-group unlocked-arrow check in the first batch and first standalone run, then passed in paired JavaFX runs with both original and fixed adapters. The check was intermittent, with no reproduced difference attributable to this edit. No Robot, DB or full business-form run.

Independent Windows rerun:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ChoiceAdapter -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

---

## Reply CTRL-016

**Status:** READ-ONLY audit complete. CTRL-014 remains BLOCKED on the null policy. **Base:** `47c31310fac24692dc1b7b3118a127825de52a01`, verified local and remote after published DONE CTRL-015. Windows Java `25.0.1+8-LTS-27` / JavaFX `25`; actual controls, FX thread, direct programmatic operations. No synthetic or physical input was needed. Probe and exact event log are under ignored `target/ctrl016`.

**CONFIRMED runtime.** Started each operation at B/index 1. Counts are selected-item/value/model notifications; index events and DataSet navigation are listed separately. Plain fixtures bind a T-valued property. The FXEntity fixtures use the actual production Binder and an annotated entity with an Integer field R.

| Fixture / operation | Index transitions | Item/value/model changes | DataSet navigation / exception |
| --- | --- | --- | --- |
| A/B, positive non-null selection; structured key 2 → Row B | 0→1 | 1/1/1; Controls.getValue returns T | 0→1 for specialized adapter; no exception |
| Any fixture, direct setSelectedValue(null) | none, stays 1 | 0/0/0 | none |
| A/B, native setValue(null), clearSelection or select(-1) | 1→-1 | 1/1/1 | Specialized cursor stays 1, with no navigation event |
| A/B/null and structured A/B/null, same three clear operations | 1→-1→2 | 1/1/1 | Specialized cursor 1→2 once, no exception without mapped FXEntity binding |
| Explicit select(2) or valid DataSet navigation to literal null row | 1→2→-1→2 | 1/1/1 | One cursor event 1→2 when specialized |
| Valid DataSet navigation to A; invalid DataSet -1/99 or selection 99 | A: 1→0; invalid: none | A: 1/1/1; invalid: 0/0/0 | A: 1→0 once; invalid: no event, cursor unchanged |
| Mapped FXEntity with Row::key, non-null in both directions | A↔B once per call | 1/1/1 per direction, key 1↔2 | No exceptions or duplicate model notification |
| Mapped FXEntity with Row::key, A/B, native setValue(null) and clearSelection | 1→-1 | 1/1/0, stale key 2 | One NullPointerException through FX thread handler |
| Same strict FXEntity plus specialized A/B/null, native clear or DataSet nav to null | Clear 1→-1→2; navigation 1→2→-1→2 | 1/1/0, stale key 2 | Cursor 1→2 once; one NullPointerException |
| Same specialized fixture with null-aware mapper | Same index and cursor transitions | 1/1/1; model becomes null | No exception; cursor still moves to row 2 |
| Mapped FXEntity receives model key null; selected non-null item can itself project null | Key write leaves selection/cursor unchanged. Explicitly selecting a non-null item with a null key keeps that item selected. | Key change emits one model event in each case | No exception |

Additional sentinels: with [A,null,B] and Row::key, a scan for matching key 2 or unmatched key 99 threw before reaching the tail, with zero selection/model/navigation events. Production Controls.setValue still threw Unsupported class control for both 2 and null.

**SOURCE-PROVEN.** Controls.getValue exposes the control value T, with its existing empty-string normalization. The setter has no ChoiceBox branch. setSelectedValue scans for raw item equality or projected R equality and skips null input entirely; a scan can call the mapper on a null list element. FXEntity Binder uses bidirectional T binding without a factory; with a factory it projects cb.getValue unconditionally and calls setSelectedValue on model changes. The DataSet Binder overload constructs DSChoiceBoxAdapter rather than installing that FXEntity binding. Combined tests deliberately applied both APIs. JavaFX clears then reselects a matching null item via value/index synchronization. DSChoiceBoxAdapter forwards index changes to setCurrentRowNum; installed ArrayDataSet rejects negative and out-of-range indexes and accepts index 2 even when its row is null. Hence absence of choice (-1), valid null row (2), and null projected key are separate observable states.

**Policy options (not implemented):**

| Option | Compatibility and integrity impact |
| --- | --- |
| A. Forbid literal null items in specialized DataSet | Removes cursor selection of null by clearing, but rejects data currently accepted by ArrayDataSet and may need validation/migration for external forms. A null value still reaches strict FXEntity mappers when clearing. |
| B. Keep literal null as a selectable row | Preserves explicit navigation and its cursor event. A generic clear must be distinguished from row selection; projected-null policy is still needed to avoid stale model keys. |
| C. Allow generic clear only without literal null | The A/B runtime showed no cursor event. A guard can protect A/B/null from accidental navigation, but strict Binder still fails on A/B clear, and callers need a defined outcome when clear is refused. |
| D. Explicit no-selection operation at the adapter boundary | Can express intent without overloading a selected null row. Needs an explicit cursor/model notification contract and a supported way to avoid JavaFX reselecting the null row. API/lifecycle changes and migration risk are larger. |

**Recommended next RED/GREEN task, conditional on approval:** split out a non-null-only Controls.setValue dispatch for supported JInvChoiceBox lists, delegating to existing R mapping while preserving the currently unsupported generic null call. Verify one notification per real transition and zero for identical/unmatched keys on valid fixtures; include a literal-null-before-match sentinel so existing mapper failure is visible. Keep generic clear BLOCKED. This is a proposed separate scope, not approval to edit.

**Architectural question:** should a future generic null write preserve the current selection and cursor, or clear selection and the model key while keeping the cursor, reserving literal-null row selection for explicit index/navigation?

**HYPOTHESIS / UNKNOWN:** prevalence of literal null items and strict factories in external consuming forms, and real DB/persistence effects, remain unknown. The in-memory FXEntity result establishes property behavior, not a database write. Production and tracked tests were untouched in CTRL-016.

---

## Reply CTRL-017

**Status:** DONE. **Production:** base `47c31310fac24692dc1b7b3118a127825de52a01`, final `4e7ee03b6a85fac0e09b4a2d73d7cfce36e88eca` on `migration/java25-correctness`. [Exact diff](https://github.com/ssu95a/fore25/commit/4e7ee03b6a85fac0e09b4a2d73d7cfce36e88eca)

Only the ChoiceBox-to-FXEntity listener in Binder changed. It sends a null key without invoking the factory for a null ChoiceBox value. Existing non-null projection and model-to-control handling remain intact. No new listeners or instance state.

Windows Java 25.0.1 / JavaFX 25, shown Stage, actual annotated FXEntity and production Binder, strict Row.key mapping. Direct programmatic calls; no Robot.

| Operation | RED | GREEN |
| --- | --- | --- |
| A/B native setValue(null) and clearSelection, starting at B | Each index 1→-1, one item/value change, key stays 2, zero model events, one null mapper call and one NPE delivered to the FX thread handler | Same index/item/value; one model event 2→null, no mapper call or exception. Repeat null gives zero extra events. |
| Specialized A/B/null DataSet navigation to row 2 | Index 1→2→-1→2, one cursor event, one item/value change, stale key 2 and one NPE | Identical index/cursor/item/value transitions; one key event, no null mapper call or exception. |
| Non-null model/key and control mapping | Positive in both directions; real control→model writes projected once, independently of the existing reverse scan. Unmatched key on A/B retained selection. | Same, including recovery after null. Model→control key null still leaves the selection as before. |

Maven -Pbuild compile, PowerShell parse and git diff --check passed. BinderChoiceNull and nine direct regression probes passed. RadioReadOnly failed the initial unlocked-arrow check and then passed with both original and fixed Binder in a paired rerun. Full business forms and DB persistence were not run. Generic Controls setter, literal-null/cursor policy and CTRL-014 remain unchanged.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -BinderChoiceNull -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

---

## Reply CTRL-018

**Status:** DONE. **Production:** base `4e7ee03b6a85fac0e09b4a2d73d7cfce36e88eca`, final `11b1641e12efaa45cb82a8ec58f530b028f5acf0` on `migration/java25-correctness`. [Exact diff](https://github.com/ssu95a/fore25/commit/11b1641e12efaa45cb82a8ec58f530b028f5acf0)

JInvChoiceBox.setSelectedValue now skips literal-null list entries before comparing or projecting a non-null key. Public signatures, mapped/unmapped equality, null-key no-op, cursor policy and CTRL-014 are unchanged. No new allocations or per-instance state.

Windows Java 25.0.1 / JavaFX 25, real controls on shown Stage. Both constructors tested, direct programmatic operations only.

- RED: positive A/B lists selected B once. With A/null/B, both mapped key 2 and plain B threw before B; unmatched keys also threw. Each failed lookup had zero selected-index/item/value/model notifications and retained A.
- GREEN: both paths select B after the literal null, with 1/1/1/1 notifications. Repeating B, unmatched lookup and null-key no-op emit 0/0/0/0. A non-null row projecting null is ignored for a non-null search key.
- Explicit literal-null selection with specialized ArrayDataSet still selects index 1 and moves the cursor to 1, with one navigation event. The existing BinderChoiceNull regression with a real FXEntity still passes, including null-row navigation. No change to Controls, Binder or DSChoiceBoxAdapter in this commit.

Maven -Pbuild compile, PowerShell parse and diff check passed. ChoiceNullLookup and BinderChoiceNull passed through their Windows runner modes. ChoiceAdapter, ControlsFollowup, ValueChangedFlag, DataBinding, CheckBoxReadOnly, ComboReadOnly, MoneyDecimal, NodeTraversal, DatePickerBinding and the official RadioReadOnly run passed. No physical-input, full forms or DB runs.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ChoiceNullLookup -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

---

## Reply CTRL-019

**Status:** DONE. **Production:** baseline `11b1641e12efaa45cb82a8ec58f530b028f5acf0`, final `a4edd28f2d68e461c676e01a5a72880d8929cd54`. [Exact diff](https://github.com/ssu95a/fore25/commit/a4edd28f2d68e461c676e01a5a72880d8929cd54)

Only Controls.setValue(Object,Object) gained a non-null JInvChoiceBox branch delegating to setSelectedValue. The Node overload shares that implementation. Null still throws the exact previous RuntimeException, and Controls.getValue returns T.

Windows Java 25.0.1 / JavaFX 25, programmatic operations on the FX application thread. RED: both overloads threw Unsupported class control for valid non-null String and mapped keys, with 0/0/0/0 index/item/value/model events. Direct selection passed. GREEN: both constructors and both overloads select B once (1/1/1/1), including a list containing a literal null and a non-null row projecting null. Repeated/unmatched keys add zero notifications. Initial selection is empty in the fixtures. The specialized A/B and A/B/null fixtures kept cursor 1 with zero navigation, selection or model events on rejected null writes. Direct setSelectedValue(null) remained a no-op.

Actual generic DSControlAdapter and ArrayDataSet navigated using keys 2 and 1 with one transition per row. Generic null navigation remains unsupported; not driven through the adapter's error UI. CTRL-014 stays BLOCKED.

Maven -Pbuild compile, PowerShell parse and diff check passed. ChoiceNonNullSet and all twelve regression probes passed, including BinderChoiceNull, ChoiceNullLookup, ChoiceAdapter and the official RadioReadOnly run. Robot and DB not run.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ChoiceNonNullSet -SettingsFile "D:\Java\.m2\settings.xml"
$LASTEXITCODE
```

---

## Reply CTRL-020

**Status:** DONE / NO CHANGE. **Production base and final SHA:** `a4edd28f2d68e461c676e01a5a72880d8929cd54`.

The unsupported ChoiceBox editor conversion is reproducible as a **direct API call**. It is not reached by the current F7 expression switch. The only source call sites are inside the legacy Boolean ExpressionChangeListener, whose installation in generatePaneByMapFilterItems is commented out. Installed bytecode creates only F7ExpressionChangeListener, which toggles visibility/focus and does not copy a value via Controls. The inline F7FilterTextField toggle changes its own value type.

Bound JInvChoiceBox can pass the info-control filter, but createFilterItemFromControl copies field metadata and factoryList. Only JInvComboBox, radio and checkbox inputs get a replacement item control there. initMainControl uses a supplied item control, list wrapper, typed default or F7 text editor. An external filter modifier can supply a custom control, but still uses the active visibility-only switch. No repository F7 customization supplying JInvChoiceBox was found. JInvCheckBoxString is wrapped as a JInvComboBox using checked/unchecked strings; the inactive listener also explicitly skips a direct CheckBox.

| Check | Evidence |
| --- | --- |
| TextField/DatePicker/ComboBox direct supported conversions | PASS, text transfer preserved draft and returned displayed date / selected String in the respective probes |
| ChoiceBox direct conversion | Unsupported class control; no real F7 route established |
| CheckBoxString direct conversion | Selected true returns editor string true; its distinct configured control value is Y |
| Full stock F7 dialog switch | Runtime UNKNOWN. F7FilterTextField initialization requires BaseApp view preferences, absent in the standalone JavaFX fixture. No artificial listener was installed. |

Windows Java 25.0.1 / JavaFX 25, direct API probes on FX thread, ignored target/ctrl020. No production/test changes. No full-app notification counts or DB/filter query execution measured. StringConverter.toString(T) is display text, TypeConverter.convertToString(T) is the existing generic ComboBox extraction, and projected R is its business key. No active F7 transfer establishes any of those as the right ChoiceBox representation. Recommend no change.

---

## Reply CTRL-021

**Status:** DONE (test-only). **Base:** `a4edd28f2d68e461c676e01a5a72880d8929cd54`. Final branch HEAD `ce32f72ccc4a03ccc09f959da9b9d2e77d00f993`. [Exact test-only diff](https://github.com/ssu95a/fore25/commit/ce32f72ccc4a03ccc09f959da9b9d2e77d00f993)

Windows Java 25.0.1 / JavaFX 25, targeted key dispatch, no Robot. Official baseline fresh processes #1–5 exited 0; #6 exited 1 at mixed group unlocked arrow, with the locked checks passing. The ten timing-instrumented natural runs exited 0; several nevertheless recorded a missing stock skin at the first locked gesture, followed by installation before the positive check. Logging may have affected timing.

In an ignored diagnostic, executing the existing mixed-group sequence in one FX turn reproduced the exact unlocked assertion failure with stock skin=null. Window active, stock focus owner, both toggles enabled, both unlocked at the positive, selection stayed stock. The paired run changed only CSS initialization, installed RadioButtonSkin, and the same Right selected Legacy; both prior locked checks still retained stock. JavaFX bytecode shows RadioButtonSkin creates ToggleButtonBehavior, whose Right mapping calls ToggleGroup.selectToggle. Production's group filter still intercepts locked traversal, but a missing stock skin otherwise makes a locked negative vacuous. The deterministic boundary probe reproduced the same before/after result.

The tracked fix applies CSS immediately after attaching the mixed-group nodes and asserts both skins are installed before the gestures. It preserves targets, key events and every assertion, adds no sleeps and changes only RadioReadOnlySmoke.java. Production source unchanged. All ten fresh official fixed runs exited 0. DataBinding, ChoiceNonNullSet and ControlsFollowup also passed through their official modes. Maven compile and git diff --check passed. Physical input was not tested.

Windows recheck: `-RadioReadOnly -SettingsFile "D:\Java\.m2\settings.xml"` on Test-LegacyGuiSmoke.ps1. Diagnostic sources and per-run logs remain ignored under target/ctrl021. Worktree clean after publication.

---

## Reply CTRL-022

**DONE (test-only).** Implementation HEAD and GitHub match at `a5901c251ce76a122a31e8c832b3199f33735c24`; clean worktree. Added only LegacyFormCancelSmoke.java and the -FormCancel runner. The fixture adds standard btCancel to the real FXML, which ships only btOK.

| Route | Consumed requests | Observed lifecycle | Hidden / cleanup / RET_CANCEL callback |
| --- | --- | --- | --- |
| Cancel | false | ON_CANCEL → ON_CLOSE | 1 / 1 / 1 |
| Window close request | false | ON_CANCEL → ON_CLOSE | 1 / 1 / 1 |
| Veto, then Cancel | true, false | ON_CANCEL → RUNTIME → ON_CANCEL → ON_CLOSE | 1 / 1 / 1 (all zero after veto) |
| closeNow | false | ON_CLOSE | 1 / 1 / 1 |

Windows Java 25.0.1 / JavaFX 25 PASS for FormCancel, FormLifecycle (GUI-010), DataBinding (GUI-009), ControlsFollowup and RadioReadOnly. Maven compile, PowerShell parser and staged diff check passed. Physical window-decoration input and singleton registry remain UNKNOWN. Rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -FormCancel -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-023

**DONE / READ-ONLY.** Implementation HEAD verified unchanged at `a5901c251ce76a122a31e8c832b3199f33735c24`; worktree clean.

**CONFIRMED (Java/JavaFX 25):** public Binder.bind with real FXEntity, three stock TextFields and controller/ViewContext. All-valid baseline propagated both ways: three model notifications for two editor writes and one model write, nine text notifications. Invalid middle property produced the Binder wrapper exception with cause IllegalArgumentException: Not found property 'missing'. First and third remained live both ways: three model and six text notifications, middle field unchanged. Fixing metadata and retrying restored all three with counts 3/9, no duplicate observable changes on this route. This does not count internal listener registrations or cover validator retry.

**SOURCE-PROVEN:** Binder continues after per-control exceptions, binds non-control components and then throws. AbstractBaseController.internalInit exits before subsequent configuration; SDI and embedded initialization handlers call close() on failure. **UNKNOWN:** corporate form reuse after error, custom caller cleanup, validation/LOV retry duplication; retention beyond the caller lifetime is a hypothesis.

Fail-fast metadata prevalidation adds another pass and covers only detectable setup errors; best-effort with documented partial state preserves existing propagation; transactional rollback requires recording every attachment and reversals across validation, adapters and LOV, with higher complexity and memory cost. No contract evidence justifies changing behaviour. No tracked changes.

---

## Reply CTRL-024

**DONE.** Implementation HEAD and GitHub match at `7282d378cf144d15bfb61b0cf944def96cbb577b`; clean worktree. Production diff is one guard in SceneKeyManager.getActionRecursive before reading CONTROL_PARENT. Added SceneKeyLookupSmoke.java and -SceneKeyLookup.

RED exit 1 on original implementation after successful action assertions: stock focused button and inner VBox changed from no properties map to allocated empty maps during F7 lookup. hasProperties remained false/false because those maps were empty; direct read of the private backing field in the test distinguishes absence from emptiness without initializing it. GREEN exit 0 in three fresh processes: both maps remained absent, metadata map identity preserved. Identical actions before/after: [nearest, logical, global, release, handler, handler]; target events [F7 release, F8 press, F7 press, F7 press]. The nearest filter consumed before reaching the target, logical override won over the physical parent, and disabled/security-blocked filter candidates left dispatch to the handler. No duplicate calls.

Maven compile, PowerShell parser, staged diff check, GUI-009, GUI-010, RadioReadOnly and ControlsFollowup passed. Rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -SceneKeyLookup -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-025

**DONE / READ-ONLY.** Implementation HEAD verified unchanged at `7282d378cf144d15bfb61b0cf944def96cbb577b`; worktree clean. Java/JavaFX 25 probe ran with an attached Stage, real JInvTextField behaviour and bidirectional StringProperty, and a minimal AbstractLovBase provider with the real value property/default check. A test BaseApp subclass supplied view preferences only.

**CONFIRMED runtime:** attaching a prepopulated LOV left the model unchanged; a subsequent programmatic change produced one text and one model notification. ACCEPT produced one LOV, one text and one model notification before one true callback; CANCEL produced only one false callback, including two repeated cancellations. Equal distinct String caused one update attempt but no value/text/model change notification; same reference caused no attempt. Focused selection replaced `tail` with `chosen` in `base,tail`; append quoted `x,y` and notified the model once. Equal-value validation short-circuited. With the default AbstractLovBase predicate, validateOnOk passed doSetValue=false but still mutated LOV, text and model once; production providers with their own predicates may behave differently.

**CONFIRMED data-integrity issue:** changing an old LOV after replacement appended the active LOV's value again (one extra text/model notification). Registering the same LOV again caused two appends and two text/model notifications for a single change. A later write to that LOV after unbind raised two listener NullPointerExceptions and zero model writes.

**SOURCE-PROVEN:** JInvTextField registers an invalidation listener capturing the field and reading current getLOV(); replacement/unbind does not remove it. A strongly reachable former LOV can therefore retain the field through its property and listener; application-level retention duration is unmeasured. JInvEntityLov maps RET_OK to setEntityValue before its callback, and cancel skips the value assignment. JInvTextField forwards the callback without a second text write. JInvLOVButton forwards navigation on acceptance, restores focus on cancel. ButtonValidationListener marks a click on the focused field's own LOV button as opening a choice dialog; LovValidator forwards the doSetValue flag to the provider. **UNKNOWN:** native modal/DB flow and end-to-end button/focus replay in a corporate form.

One scoped follow-up: manage a lazily created JInvTextField LOV listener, detach it from the former value property on replacement/unbind, and keep only one registration on same-LOV reattachment. Preserve selection, callback and validation semantics. No tracked changes.

---

## Reply CTRL-026

**DONE.** Implementation HEAD and GitHub match at `0c3af0c77f4c056314e268764184e857b4c423b8`; clean tree. Changed only JInvTextField.java, new LovListenerLifecycleSmoke.java and Test-LegacyGuiSmoke.ps1.

RED → GREEN on Java 25 / JavaFX 25: former-provider write 1 → 0 model changes; same-provider reattach 2 → 1 append/model changes; detached-provider write 2 → 0 NPEs. Other observers remained active, including another field sharing the provider. Initial attachment left model unchanged; accepted choice updated once, cancel twice delivered two callbacks with no writes, equal replacement generated zero observable changes, selected text replacement and comma quoting passed. Field holds one nullable reference; callback object created once at first successful LOV attachment and reused. No eager object allocation on fields without a LOV.

Direct lovProperty().set bypasses listener setup, as before. The former listener ignores writes while the property points elsewhere; supported setter/unbind performs detachment. Direct property ownership was kept outside scope. Native DB modal not run. Maven compile, PowerShell parse, staged diff check, TextFields, DataBinding, FormCancel and BinderChoiceNull PASS. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -LovListenerLifecycle -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-027

**DONE.** Implementation HEAD verified at `2390e7cdac4a463b1be24082b6502df0e54a4aa7`, clean worktree. Changed only AbstractLovBase.createDefaultCheck, new LovDefaultValidationSmoke and runner mode. Default false returns success without assignment, true retains assignment. No per-instance state; equality shortcut, entity/custom predicates unchanged.

RED exit 1: direct checkValue(false) and LovValidator.validateOnOk each emitted one LOV, text and model change for both distinct text and null. GREEN exit 0: all four emitted zero and retained all values; direct true and normal validation each emitted one of each, equal values zero. Replacement and unbind passed. Windows Java/JavaFX 25; Maven compile, PowerShell parse, staged diff check, LovListenerLifecycle, TextFields, FormCancel, DataBinding PASS. Rerun `src/test/probes/Test-LegacyGuiSmoke.ps1 -LovDefaultValidation -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-028

**DONE / ARCHITECTURE DECISION NEEDED (READ-ONLY).** HEAD unchanged at `2390e7cdac4a463b1be24082b6502df0e54a4aa7`. Temporary attached JavaFX 25 probe with real JInvLOVButton and controlled provider passed.

Field-only delegates to the editor provider: cancel no write/TAB, accept updates the field and emits one synthetic TAB. Provider-only calls its own provider with a null filter. Field → provider switches the handler/getters to standalone, but the button still holds the old field in inherited metadata and disable/visible bindings still follow it. Provider → field replaces the provider and delegates through the field. Reattaching the same or a different field raised RuntimeException (bound disable value cannot be set); on distinct reattach the action pair still points to the former field while inherited metadata points to the new one.

Source: JInvChoiceButton configures the icon; JInvLOVButton owns the action pair and bindings, inherited JInvButton.setTextField writes separate metadata and may set disable directly. Internal TextField/Area/CUR and help-controller wiring use field mode. Provider constructors implement standalone mode. ButtonValidationListener recognises the reporting field for validation deferral. Native modal/DB and real corporate mouse replay remain UNKNOWN.

Recommend keeping two exclusive modes unless a caller establishes a combined-mode contract. A focused future task can make mode transitions consistent by releasing old bindings/metadata and testing reattachment atomically. Retention through live button metadata/bindings is confirmed; lifetime in the corporate app is unmeasured. No tracked changes.

---

## Reply CTRL-029

**DONE / READ-ONLY.** HEAD unchanged at `2390e7cdac4a463b1be24082b6502df0e54a4aa7`. CONFIRMED via real FXFormLauncher, FXML, SDI Stage and annotated JInvFXFormController in a temporary no-DB fixture. First launch reached RUNTIME; second launch was suppressed before veto. Sending WINDOW_CLOSE_REQUEST to a controller returning false kept its Stage visible with zero callbacks. Launching again opened a second visible Stage of the same class. Accepting close on both and reopening worked; three total close callbacks after closing the last Stage.

SOURCE-PROVEN: internalShow registers by class before controller initialization and brings an existing Stage forward. internalOnClose finally removes by class on normal close, consumed Cancel/WAIT, validation/onOK rejection and exceptions alike. closeNow bypasses veto; SDI finalization happens on WINDOW_HIDDEN, whereas the no-Stage branch finalizes inline and launcher MDI creation is commented out. Launcher catch also removes on initialization failure. With duplicates, removing by class can remove another controller's registration (source implication; untested). Corporate DB, WAIT/kill-session, exception and MDI runtime remain UNKNOWN.

Recommend a separate fix that preserves registration on consumed veto, removes only the matching owner on accepted close, and covers init/close errors explicitly so failed launches cannot strand a registry entry. Preserve distinct SDI and no-Stage finalization paths. No tracked changes.

---

## Reply CTRL-030

**DONE / READ-ONLY.** HEAD unchanged at `2390e7cdac4a463b1be24082b6502df0e54a4aa7`. Temporary Windows JavaFX 25 Stage with real JInvTextField, counting validators, observing ValidMan subclass and a minimal view preference service.

CONFIRMED: single registration validates once on blur. Two registrations of the same instance validate twice within one focus dispatch. Disabling registration through unbind removes both copies; focus dispatch still comes from the first manager. A second manager can explicitly validate but receives zero automatic focus dispatches, even after the first manager's validator is unbound. Six controlled text edits yielded six model notifications. Unbound no-LOV control retained its metadata contents and no dirty marking. LOV reattach left one LovValidator; former provider gave zero writes, current provider validated on blur and validateOnOk did not mutate.

CONFIRMED independent defect: when a validator instance was registered on two controls, unbinding it from one removed it from both. Source: getValidators backing removal uses only validator equality, while registration keys by control and validator. Recommend one focused task to constrain removal to the requested control and preserve duplicate-add semantics.

SOURCE-PROVEN: first focus/change listeners capture the manager and the node Boolean marker prevents any later manager installing replacements; list unbind does not remove the listener. Controller initialization is the usual manager owner; the scene's ButtonValidationListener also captures it. Corporate reuse/retention, DB and click replay remain UNKNOWN. No tracked changes.

---

## Reply CTRL-031

**DONE / TEST-ONLY.** Published and verified clean implementation HEAD `3805ac5ba9096de48fc9697014d1d8063805dd29`. Added only LovIntegrationSmoke.java and runner mode. On Windows Java 25 / JavaFX 25 real Stage, JInvTextField, AbstractLovBase provider and LovValidator, accept produced one LOV/text/model event before its callback; cancel/equal produced zero; reattach caused one quoted append, former/detached writes only notified provider observers, no NPE. validateOnOk emitted zero writes and normal validation one per property. Real JInvLOVButton.fire() emitted exactly one synthetic TAB after accept and none on cancel. Physical mouse input, native DB modal and corporate validation replay remain UNKNOWN.

Maven compile, PowerShell parse, staged diff check and all nine modes passed: LovIntegration, LovListenerLifecycle, LovDefaultValidation, FormCancel, FormLifecycle, TextFields, DataBinding, SceneKeyLookup, ControlsFollowup. Windows rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -LovIntegration -SettingsFile "D:\Java\.m2\settings.xml"`.

| Task | Status | Implementation change / finding |
| --- | --- | --- |
| CTRL-026 | DONE | `0c3af0c77f4c056314e268764184e857b4c423b8` — listener ownership |
| CTRL-027 | DONE | `2390e7cdac4a463b1be24082b6502df0e54a4aa7` — default read-only validation |
| CTRL-028 | DONE / architecture decision | Button mode transition can retain prior bindings and reattach can fail |
| CTRL-029 | DONE / read-only | Real SDI launcher opened duplicate singleton after veto |
| CTRL-030 | DONE / read-only | Validator unbind can remove another control's registration; first manager retains automatic focus routing |
| CTRL-031 | DONE / test-only | `3805ac5ba9096de48fc9697014d1d8063805dd29` — integration smoke |

---

## Reply CTRL-032

**DONE.** Verified implementation HEAD `cad4dfd39cda4cb1f23bb8610d7ab24c00123bb5`. Real launcher + annotated FXML controller: before veto duplicate suppressed; RED after veto 2 visible singleton stages, 0 callbacks; GREEN 1 visible, 0 callbacks. Accepted Cancel and closeNow each allow reopen, with one callback and resource cleanup per closing controller (3 total across the complete sequence).

Only AbstractBaseController.java, new SingletonCloseVetoSmoke and runner changed. Registry release is by identity, after accepted SDI WINDOW_HIDDEN or inline completion, and on launcher/close error paths. Veto and validation rejection preserve the registration. No instance fields. Init failure/rejected OK runtime deferred to matrix if feasible; WAIT/DB/MDI UNKNOWN. Maven compile, PowerShell parse, staged diff check, SingletonCloseVeto, FormCancel, FormLifecycle and DataBinding PASS. Windows rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -SingletonCloseVeto -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-033

**DONE.** Verified implementation HEAD `562b9a917a6c708dd6f18cb10112a6aca3d7653f`. RED in both A/B orders: after unbinding one control, shared validator invoked zero times on the other. GREEN: one invocation on the other, distinct validator preserved on removed control, one model event per edit; same-control duplicate positive still validates twice before removal.

ValidMan.getValidators now scopes removal by control and validator. No instance state or changes to focus dispatch. Added ValidatorScopedUnbindSmoke and runner mode only. Java/FX25 Maven compile, PowerShell parse, staged diff check, ValidatorScopedUnbind, LovIntegration, LovDefaultValidation, FormCancel and DataBinding PASS.

---

## Reply CTRL-034

**BLOCKED (local API ownership).** Verified clean HEAD `562b9a917a6c708dd6f18cb10112a6aca3d7653f`; no production/test commit. JavaFX 25 real Stage field-only accept, cancel and standalone positives passed. RED exit 1: same and distinct reattach each threw bound-disable exception. On distinct call action pair held former field while inherited metadata held the new field, both Boolean properties still bound. RED probe and log preserved under ignored target/ctrl-mission.

A blanket unbind before super would also remove binding owned by an external caller. In production JInvTextField.setLOV itself replaces the button's disable binding with a readOnly-aware binding. JavaFX BooleanProperty exposes bound status but no public source identity; a marker in the button cannot detect a subsequent external rebind. Superclass writes metadata and may assign disable directly. Need explicit ownership/transfer policy or permission to make superclass attachment binding-safe before changing behaviour; mixed provider mode remains out of scope. Independent singleton, validator and read-only tasks can continue under protocol.

---

## Reply CTRL-035

**DONE / TEST-ONLY.** Verified HEAD `aba018ab2e14bab5c774668d3ab9b74d32ae7fa1`. Extended the CTRL-032 fixture and added -SingletonLifecycleMatrix. Real SDI launcher: veto and rejected onOK preserve one visible owner, no callback or cleanup. Accepted Cancel and closeNow each close the owner and permit reopening. Controlled init exception returned through the same failed controller with one callback and one cleanup, then a clean instance reopened. Five closures each had matching ownership and cleanup.

SingletonLifecycleMatrix, SingletonCloseVeto, FormCancel, FormLifecycle, Maven compile, PowerShell syntax and staged diff check passed. Corporate MDI/WAIT/DB and launcher-level exception before Stage show remain UNKNOWN. No production edit.

---

## Reply CTRL-036

**DONE / TEST-ONLY.** Verified HEAD `dce04163498221af2f86c8eaec84d77d3974dfc6`. New ValidatorMultiControlSmoke and runner only. Real focused JavaFX Stage: six blur dispatches and six model notifications for six edits; shared/distinct validator calls 4/2 across the sequence. Both unbind directions preserve the opposite field's registrations; duplicate same-control adds still validate twice. Reattached LOV produced one validator, old/detached changes did not write the model, validateOnOk was read-only. ValidatorMultiControl, ValidatorScopedUnbind, LovIntegration, Maven compile, PowerShell parse and staged diff check PASS.

---

## Reply CTRL-037

**DONE / READ-ONLY.** HEAD unchanged at `dce04163498221af2f86c8eaec84d77d3974dfc6`. Real JInvTextField reparented across two Scenes with different controller metadata; getController resolved the new controller. M1 validated before and after move. After explicit M1 unbind, automatic blur still dispatched through M1 with no validator; M2 ran only on explicit validation. M1/M2 dispatch 3/1, all three edits produced one model notification apiece, node marker true.

Source: node focus/change callbacks capture M1 and the Boolean marker suppresses M2 setup. This gives a strong path from live control to M1/controller until callbacks are removed. Normal FXFormLauncher loads a fresh FXML root and installs its owner; no supported cross-controller reuse path established in this checkout, so corporate impact and retention duration are UNKNOWN. If reuse is adopted, give manager registration explicit detach/transfer semantics with lazily stored listener handles only for validated controls; avoid eager state or changing duplicate validator semantics.

---

## Reply CTRL-038

**DONE / READ-ONLY.** HEAD unchanged at `dce04163498221af2f86c8eaec84d77d3974dfc6`. JavaFX 25 real field, Stage and skin: direct set exposed provider through getLOV/showLOV and delivered accepted callback but installed no value listener or button, so model stayed unchanged. Direct replacement preserved old button, read new provider and wrote zero model events. Direct null preserved the button with no active provider/callback.

Externally binding to the already installed provider preserved its listener while active; a bound-source replacement did not install a new one. setLOV to a different provider while bound threw the standard bound-property exception and detached the old listener before it failed. Unbind property then call the public setter restored updates and supported unbind removed the LOV button. Also observed that a previously ignored invalidation could suppress a subsequent write on reinstall until the provider value was read. Model events across the fixture: [installed, bound same provider, reattached]; one accepted callback per direct provider.

Production usage found Binder, form/filter and sheet callers using setLOV; no production Java/FXML caller directly mutating/binding lovProperty found. External clients UNKNOWN. Keep setter-owned lifecycle as the documented supported route until a compatibility decision is made. If direct property ownership is approved, specify bound-setter failure atomicity before implementation and retain lazy allocation.

---

## Reply CTRL-039

**DONE / READ-ONLY.** HEAD unchanged at `dce04163498221af2f86c8eaec84d77d3974dfc6`. Real Stage + JInvTextFieldButtonSkin: same-provider reattach and replacement created three distinct buttons. After runLater drained, wrapper followed only last button; old provider produced zero writes, active one, detached zero. Settled unbind cleared the inner reference and wrapper binding. No-LOV sentinel had no LOV button or lazily allocated LOV value listener.

CONFIRMED retained stale binding: setLOV then unbindLOV in the same FX turn leaves getInnerButton null, but queued JInvWrapButton.setInnerButton work then restores bindings to the removed button. Wrapper action identity matched removed button and its text followed a later write to the removed button. Strong path: live field skin → wrapper bound properties → obsolete inner-button properties. This establishes retention and observable ghost UI for this event order; lifetime in deployed forms/GC behavior UNKNOWN. Normal settled replacement showed no historical wrapper binding. Recommend a scoped wrapper follow-up to discard queued callbacks that no longer target current inner button, with same-turn unbind/replacement regression. No tracked changes.

---

## Reply CTRL-040

**DONE / NO_CHANGE (READ-ONLY).** HEAD unchanged at `dce04163498221af2f86c8eaec84d77d3974dfc6`. DSFXAdapter.setDataSet explicitly rejects replacing a bound TableView Dataset; DSControlAdapter supports row/navigation listener replacement for separately bound controls. Table bind installs view handlers, selection listener, item projection and metadata; close removes Dataset/mark/row/navigation listeners and clears Dataset, but is not a table-handler unbind contract. Current launcher/binder usages do not establish close-and-reuse of the same table as supported.

Fresh JavaFX 25 GUI-009-derived probe: A/B/C render and row identity, navigation 0→1→2 and refresh passed. setDataSet(null) rejected with UnsupportedOperationException, leaving adapter Dataset and selection identity unchanged. After close, independent late row/navigation/Dataset observers fired and adapter counts stayed navigation=3, rows=0, dataset=1, with stable selection. No unsupported A→B scenario fabricated. Recommendation: retain fresh table/adapter lifecycle; define teardown and ownership explicitly before any future same-table rebind support. Corporate SQL integration UNKNOWN.

---

## Reply CTRL-041

**DONE / regression battery.** Stable clean implementation HEAD `dce04163498221af2f86c8eaec84d77d3974dfc6`. Fresh Windows Java 25.0.1 / JavaFX 25 processes, all exit 0:

| Mode | Exit | Mode | Exit |
| --- | --- | --- | --- |
| SingletonCloseVeto | 0 | SingletonLifecycleMatrix | 0 |
| ValidatorScopedUnbind | 0 | ValidatorMultiControl | 0 |
| FormCancel | 0 | FormLifecycle | 0 |
| DataBinding | 0 | LovListenerLifecycle | 0 |
| LovDefaultValidation | 0 | LovIntegration | 0 |
| SceneKeyLookup | 0 | ChoiceNonNullSet | 0 |
| BinderChoiceNull | 0 | RadioReadOnly | 0 |
| ControlsFollowup | 0 | LovButtonReattach | skipped, CTRL-034 BLOCKED |

Maven -Pbuild compile, PowerShell parse and diff check passed. No implementation commit for this battery. Independent user acceptance, physical input, corporate DB/modal and MDI/WAIT remain UNKNOWN.

---

## Mission Summary CTRL-032–041

Four implementation-branch commits, fast-forward and verified; HEAD `dce04163498221af2f86c8eaec84d77d3974dfc6`. Two production fixes, two test-only commits, four read-only audits, one local blocker and one final battery. All ten Replies are in this outbox.

| Task | Status | Implementation commit or decisive result |
| --- | --- | --- |
| CTRL-032 | DONE | `cad4dfd39cda4cb1f23bb8610d7ab24c00123bb5` — RED 2 visible after veto; GREEN 1, 0 callbacks; accepted close/reopen once each |
| CTRL-033 | DONE | `562b9a917a6c708dd6f18cb10112a6aca3d7653f` — opposite-control validator calls 0 → 1 in both orders; one notification per edit |
| CTRL-034 | BLOCKED | Same/new field reattach: two bound-disable exceptions; action pair and inherited metadata diverged; binding ownership decision required |
| CTRL-035 | DONE / test-only | `aba018ab2e14bab5c774668d3ab9b74d32ae7fa1` — rejected OK retains owner; one callback/cleanup per closure including controlled init failure |
| CTRL-036 | DONE / test-only | `dce04163498221af2f86c8eaec84d77d3974dfc6` — six blur dispatches, six model events, shared/distinct calls 4/2 |
| CTRL-037 | DONE / read-only | Reparented control dispatch M1/M2 3/1 including explicit M2 call; supported production reuse UNKNOWN |
| CTRL-038 | DONE / read-only | Direct property mutations skip button/listener setup; bound setter can throw after detaching old listener; external contract UNKNOWN |
| CTRL-039 | DONE / read-only | Same-turn unbind can leave stale action/text bindings on wrapper; one active-provider model write, zero detached writes |
| CTRL-040 | DONE / no change | Bound-table rebind explicitly unsupported; late A events after close did not reach adapter |
| CTRL-041 | DONE | 15 fresh smoke processes exit 0; CTRL-034 mode skipped |

Three priorities for architect decision:

1. Guard deferred wrapper binding against an obsolete inner button, with same-turn unbind/replacement coverage.
2. Define JInvLOVButton binding ownership and same-mode transfer before fixing reattachment. Preserve caller-provided bindings and exclusive modes.
3. Specify writable lovProperty lifecycle and failure atomicity for externally bound properties before changing public behaviour. Keep lazy allocation.

No mission changes to main, JInvCommon, CTRL-014 or CAL-TIME-001. No successor task assigned.

---

## Reply CTRL-042

**DONE / TEST-ONLY.** Verified fast-forward implementation HEAD `f4f2903181be6b4c2ff0dd19d002a87fe6a99afb` on Windows Java 25.0.1 / JavaFX 25. Only SingletonCloseVetoSmoke.java changed.

Unmodified baseline: SingletonCloseVeto 5/5 passed locally; SingletonLifecycleMatrix failed on run 3 (runs 1–2 passed) with the same owner-2 assertion inside ProgressBinder.showStageProcess / Stage.showAndWait seen by the independent user. An ignored diagnostic copy held the cleanup worker until the original queued check ran. At that check: owner showing=false, callbacks=2, result owner matched, RET_CANCEL, exception=null, lifecycle=ON_CLOSE, cleaned=0, owned progress showing=true, nested loop=true. After releasing the worker and observing WINDOW_HIDDEN: callbacks=2, cleaned=1, progress showing=false, nested loop=false, successful singleton reopen. In the init-failure diagnostic the same window yielded callbacks=4, cleaned=0 before hidden and callbacks=4, cleaned=1 after loop unwind, then reopen. Synchronous accepted Cancel checks run after event dispatch returns; those checks were retained.

The test now listens for WINDOW_HIDDEN on the resource-progress Stage owned by the exact form, then verifies on the FX thread after nested loop exit. All original cleanup, callback, identity, return and reopen assertions retained. GREEN: 10/10 fresh JVMs per mode plus one official runner pass per mode. FormCancel, FormLifecycle, ValidatorScopedUnbind, DataBinding, Maven compile, PowerShell parse and staged diff check all passed. Independent user acceptance of CTRL-032/035/042 remains pending.

Windows rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -SingletonCloseVeto -SettingsFile "D:\Java\.m2\settings.xml"` and the same command with `-SingletonLifecycleMatrix`.

---

## Reply CTRL-043

**DONE.** Verified HEAD `a62b145212b12455fe8cc3a6fa66c82f3a047be1`. RED: A→null and A→B→null became visible and bound again; A→B and A→null→B assigned CONTROL_PARENT to obsolete buttons. Stable A and LOV-over-FE priority passed. GREEN: both detached wrappers hidden with all six properties unbound; both replacement cases follow only B with the proper parent; obsolete buttons have no wrapper parent. Active routes each wrote once per provider change and once per button choice, detached routes zero. Added only an identity guard before any deferred write, no additional instance state.

JavaFX 25 focused official PASS plus 5/5 fresh JVMs, LovListenerLifecycle, LovIntegration, TextFields, FormCancel, ControlsFollowup, Maven compile, PowerShell parse and staged diff check PASS. Rerun `src/test/probes/Test-LegacyGuiSmoke.ps1 -WrapButtonDeferred -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-044

**DONE.** Verified HEAD `31de47899b2b22e0dddbe374bfd02fd297236f3c`. RED in both rejected setLOV(other) and unbindLOV: old provider emitted its change but the model was silent. GREEN: exactly one model write after each rejected operation, same provider/button and validation flag, zero property events during failure, native exception class and message preserved. Successful unbound replacement, repeat and detach passed. Unused field has no LOV listener.

JInvTextField skips detachment if the property is bound, then uses the original JavaFX setter to throw. This preserves the ordering for successful unbound calls and adds no state. Direct property lifecycle remains out of scope. BoundLovSetter, LovListenerLifecycle, LovDefaultValidation, LovIntegration, WrapButtonDeferred, DataBinding, FormCancel, Maven compile, PowerShell parse and staged diff check PASS.

---

## Reply CTRL-045

**DONE / TEST-ONLY.** Verified `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`. Real Stage/skin combined matrix: same-turn A→null and A→B→null left hidden/unbound wrappers and zero writes; A→null→B, repeat B, rejected bound calls, accepted button choice and recovery produced exactly [current, choice-1, recovered]. Equal replacement and obsolete-provider writes were silent; readOnly and non-editable blocked the wrapper; active bindings followed only the current button. Field delegation and standalone provider mode remained exclusive (one standalone choice). No field reattachment expectation. LovBindingInterleaving, WrapButtonDeferred, BoundLovSetter, LovIntegration, TextFields, ControlsFollowup, Maven compile, PowerShell parse and staged diff check all PASS. No production edit.

---

## Reply CTRL-046

**DONE / READ-ONLY.** HEAD unchanged `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`. SOURCE-PROVEN: AddLinkPane.fxml includes a sibling external JInvLOVButton; AddLinkPaneController.initLov attaches it with setTextField and then calls field.setLOV, matching the audited order. AbstractBaseController also supports external idTextField wiring through JInvButton.setTextField. Field removes inner button on a changed non-null external reference; setLOV can reinstall one while external remains assigned. Skin suppresses its overflow button with an external reference, but wrapper layout still uses wrapper visibility.

CONFIRMED on real focused Stage/skin, sibling external JInvLOVButton, and controlled provider: external→setLOV left both visible (external managed, wrapper unmanaged); external fire, inner wrapper fire, and synthetic F9 each opened once and wrote once, the three model values were [choice-1, choice-2, choice-3]. Replacing external after setLOV hid wrapper and cleared inner reference and property bindings. Wrapper's unbound onAction still held the old handler. Clearing external did not rebuild the inner button; explicit setLOV did. Replacing skin left a new empty wrapper and active provider, while the retained old wrapper still had its button/bindings. Source shows raw field listeners capture former skin and dispose does not unregister those listeners. Lifetime/impact in corporate forms, native input and DB-backed help dialog UNKNOWN.

Recommend an isolated tested precedence contract for external→LOV and LOV→external based on the real help form before changing behavior. Treat old skin listener teardown separately; no change to CTRL-034 or existing exclusive modes.

---

## Reply CTRL-047

**DONE / READ-ONLY.** Stable clean implementation HEAD `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`. Windows Java 25.0.1 / JavaFX 25, fresh processes:

| Mode | Exit | Mode | Exit |
| --- | --- | --- | --- |
| WrapButtonDeferred | 0 | BoundLovSetter | 0 |
| LovBindingInterleaving | 0 | LovListenerLifecycle | 0 |
| LovDefaultValidation | 0 | LovIntegration | 0 |
| TextFields | 0 | FormCancel | 0 |
| FormLifecycle | 0 | SingletonCloseVeto | 0 |
| SingletonLifecycleMatrix | 0 | ValidatorScopedUnbind | 0 |
| ValidatorMultiControl | 0 | DataBinding | 0 |
| SceneKeyLookup | 0 | ControlsFollowup | 0 |
| RadioReadOnly | 0 | LovButtonReattach | SKIPPED (CTRL-034 BLOCKED) |

17/17 passed on first run; no flaky outcome observed in this battery. Maven -Pbuild compile, PowerShell parse and diff check passed. Wrapper had 0 stale writes, rejected bound setter and unbind each preserved a single subsequent write, integration emitted exactly [current, choice-1, recovered]. Validator matrix retained 6 blur dispatches/6 model events. Singleton veto retained one visible form and zero callbacks; matrix cleanup and reopen passed. No implementation change. Corporate DB, physical input and MDI remain UNKNOWN. CTRL-033 independent user PASS still pending; accepted CTRL-032/035/042 confirmation is recorded in inbox. Independent acceptance of new mission tests UNKNOWN.

---

## Mission Summary CTRL-043–047

| Task | Status | Commit / proof |
| --- | --- | --- |
| CTRL-043 | DONE | `a62b145212b12455fe8cc3a6fa66c82f3a047be1`: RED four obsolete callback routes, GREEN none; 5/5 fresh focused passes plus official runner |
| CTRL-044 | DONE | `31de47899b2b22e0dddbe374bfd02fd297236f3c`: active provider updates after both rejected bound mutations 0→1, same exception and button |
| CTRL-045 | DONE / test-only | `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`: 0 writes in both detached routes, 3 expected in active/recovered sequence and 1 standalone choice |
| CTRL-046 | DONE / read-only | Real help-form attachment order reproduced two visible buttons; three routes each opened and wrote once. Old handler and skin ownership require review. |
| CTRL-047 | DONE / read-only | 17 smoke processes exit 0; blocked reattach mode skipped; no new commit. |

Three follow-ups for architect decision:

1. Define external-vs-inner LOV precedence and restoration on detach, covering the real help form and both setter orders.
2. Audit and test former skin disposal, especially listener lifetime and cached wrapper actions across skin replacement.
3. Resolve CTRL-034 binding ownership before enabling same-mode field reattachment; preserve bindings supplied by callers. Direct writable lovProperty lifecycle remains a separate open contract.

Three commits published fast-forward, exact implementation SHA verified. main, JInvCommon, CTRL-014, CTRL-034 and CAL-TIME-001 stayed outside the change set. No successor task assigned.

---

## Reply CTRL-048

**DONE / READ-ONLY.** Verified clean production HEAD `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`. Ignored probe target/ctrl048/SkinDisposalAudit.java, Windows Java 25 / JavaFX 25, actual shown Stage and focus, real control and skin subclasses observing public behavior. One exploratory run and three fresh JVMs all reproduced the same counts.

**CONFIRMED runtime:** On the original skin, text/width/font/external-button change invoked overflow calculation once each. After public setSkin(null) and replacement, former dispose ran once and getSkinnable returned null, yet text/width/external changes invoked calculation twice, and old overflow visibility and focus pseudo-class still changed. The managed font callback stayed at one. No-LOV control also showed two text callbacks after replacement, despite no LOV button. Old wrapper retained its inner button, bound handler/tooltip and tracked the old button's text; new wrapper started empty with provider intact. External and internal actions each wrote once before replacement; post-replacement synthetic F9 and ordinary provider change each wrote once, and same-turn unbind wrote zero. No duplicate model/LOV action through normal routes in this fixture. No physical input or DB used.

**SOURCE-PROVEN:** Direct externalButton/text/width listeners capture the old skin through checkOverflow; focus listener accesses its wrapper. dispose clears owned context menu and calls super.dispose but does not remove these listeners. Strong path is live field property → listener → former skin → old wrapper and button. Wrapper visibility listener also requests field layout. Font uses registerChangeListener; observed teardown differentiates it from the direct registrations. No runtime GC claim. Production lookup found the constructor installing the default skin, but no routine in-repo JInvTextField skin-replacement path. Public JavaFX API replacement is reproducible.

**HYPOTHESIS / UNKNOWN:** repeated replacements can accumulate obsolete UI work/objects; prevalence, retained byte count and corporate business impact unknown. Old handler retention by itself does not establish user access to the detached button. Narrow next task: test and detach skin-owned listeners and wrapper bindings at dispose, keeping handles on the skin only, verifying direct counts 2→1, old pseudo-class frozen, current skin live and model counts unchanged. Preserve button precedence, CTRL-034 and writable LOV contract.

---

## Reply FORE25-TRIAGE

**Read-only follow-up to CTRL-048, 2026-11-25.** Verified implementation baseline `4de3d8a680bb2820be733d89c8cee0dfe3c1e80f`. Ten candidates ranked by evidence and potential impact. Temporary probes for the first three are under ignored `target/fore25-triage/`. This report requests triage, with no implementation changes.

| Priority | Code | Evidence and next check |
| --- | --- | --- |
| 1 | JInvTextArea.setLOV / addLovValueListener | **Reproduced.** A former provider overwrote a draft with the current provider value. Three attachments added three toolbar buttons; after setLOV(null), one provider change raised two NPEs. Start with listener and toolbar ownership, preserving accepted-choice and model notification semantics. |
| 2 | DSFXAdapter.close / refreshCurrentRow | **Reproduced.** KEY_RELEASED delivered to a still-shown table after adapter close reached the old handler and raised NPE at refreshCurrentRow. The established late-DataSet-event checks still passed. Test post-close input independently of the unsupported same-table rebind contract. |
| 3 | ValidMan.getValidators | **Reproduced.** In a three-validator list, removeAll(v1,v3) left only v2 in the returned list but actual validation still invoked v2 and v3. Listener processes only one subchange. Cover disjoint removals while preserving CTRL-033 scoping and same-control duplicate semantics. |
| 4 | Binder.bind | **CTRL-023 runtime.** Exception leaves successful controls bidirectionally attached. Determine whether supported callers reuse a partially bound form before proposing failure semantics. |
| 5 | JInvTextField.externalButton / setLOV | **CTRL-046 runtime.** Attachment order changes inner-button visibility. External-first order exists in AddLinkPane. Decide precedence using the real form contract. |
| 6 | JInvWrapButton.setInnerButton | **CTRL-046 runtime.** After settled detach the hidden wrapper is unbound but still holds the previous onAction value. User reachability unknown. Distinct from the fixed deferred-rebind race. |
| 7 | ValidMan.initListenersOnControl | **CTRL-037 runtime.** A moved control still dispatches automatic blur validation through the former manager. Supported application reparenting remains unknown. |
| 8 | JInvTextAreaSkin.dispose | **Source candidate.** Direct scene/editable listeners capture skin; registered external-editor action accesses getSkinnable. Reproduce after real skin replacement before proposing a fix. |
| 9 | JInvTabPaneSkin.initialise | **Source candidate.** Switching back to Side.LEFT adds another tab-list listener. Count processing after repeated side toggles and check normal left-tab rendering. |
| 10 | SceneKeyManager.getActionRecursive | **CTRL-024 runtime plus source.** Candidate selected before enabled/security checks. A blocked match may reserve the key and suppress another eligible action in the same list. Confirm intended precedence before changing it. |

Recommend considering 1–3 as independently scoped RED → GREEN tasks. CTRL-049 is assigned separately in inbox. CTRL-034 ownership, CTRL-014 and CAL-TIME-001 remain outside this triage.

---

## Reply CTRL-049

**DONE.** Verified clean implementation HEAD `582a7899172c3beef845dbb2393bfc3e5d02e75f` after fast-forward. Only JInvTextFieldButtonSkin.java, new TextFieldSkinDisposalSmoke.java and its runner mode changed.

**RED → GREEN (Windows Java 25 / JavaFX 25):** original Stage positive counts text/width/external/font 1/1/1/1. After public unset/replacement, original text/width/external counts 2/2/2 vs fixed 1/1/1; font 1 in both. No-LOV text counts across three replacements 2/3/4 vs 1/1/1. Original disposed wrapper reacted to focus/old button text and queued attachment could bind again; fixed retired overflow/focus stayed frozen, wrapper lost all six bindings and owned handler, pending button acquired no CONTROL_PARENT. Active wrapper received focus/blur, caller context menu and field action survived, provider identity preserved. Three choices and one ordinary LOV update each produced one model event, two text edits brought total to six, detach produced zero. No LOV callback object on unused field.

**Ownership and cost:** switched five direct subscriptions to existing SkinBase lifetime management. Overflow routes share one Consumer instead of four captures; reuse existing managed handler/weak change listener with five more property-map registrations per skin, no new JInvTextField fields or helper allocation. Disposal detaches only retired skin wrapper's currently attached button; matching bound action is cleared. Wrapper already empty after ordinary detach, replacement-skin LOV restoration and button precedence remain separate. No heap-byte/GC, corporate DB or physical-input claims; independent acceptance pending.

Official focused PASS plus 3/3 fresh JVMs. TextFields, ControlsFollowup, WrapButtonDeferred, BoundLovSetter, LovBindingInterleaving, LovListenerLifecycle, LovDefaultValidation, LovIntegration, FormCancel and FormLifecycle all exit 0. Maven compile, PowerShell parse and staged diff check passed. Windows rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -TextFieldSkinDisposal -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-050

**DONE.** Baseline `582a7899172c3beef845dbb2393bfc3e5d02e75f`; verified fast-forward implementation HEAD `6d36746616ce26fee2e42acefce57571131ffb6e`. Only JInvTextArea.java, new TextAreaLovLifecycleSmoke.java and runner changed.

**RED → GREEN, Windows Java 25 / JavaFX 25.** Original first update 1 copy / 1 model event; repeat A 2 copies / 1 event → 1/1. Former A while B active 2 copies / 1 unwanted draft overwrite → 0/0. Detached A/B and later settled A emitted 2/1/3 exceptions respectively → 0/0/0, with zero copies and model events. Owned toolbar entries now remain one while attached and zero after null; caller items preserve identity/order. Bound set/clear kept original JavaFX rejection, toolbar, provider and model; following current-provider update 1/1. Toolbar and targeted F9 accepted once each; two existing copy attempts and one model event per accepted choice remain. Cancellation delivered one false callback and zero copies/events. Eight total model events in GREEN including the explicit draft edit, no uncaught FX exceptions.

The field adds one nullable attachment reference; the reusable listener holder allocates only on first LOV use and holds the observed property and owned button. The button is reused while attached and removed by identity on null. No new helper/listener/button is allocated on an unused area. setTextField(null) cannot detach a JInvLOVButton association; common button API untouched. A separately simulated delayed accepted completion from retired A still routed the legacy callback and copied current B text onto a draft; former A's value notification alone no longer writes. Delayed completion ownership remains outside this change. Actual DB prevalence, heap bytes and physical input UNKNOWN.

Official TextAreaLovLifecycle exit 0 plus 3/3 fresh JVMs. TextFields, ControlsFollowup, LovListenerLifecycle, LovDefaultValidation, LovIntegration, BoundLovSetter, LovBindingInterleaving, TextFieldSkinDisposal, FormLifecycle, FormCancel and Editors all exit 0. Maven `-Pbuild compile` via runner, PowerShell parse and staged diff check passed. Independent acceptance pending. Rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -TextAreaLovLifecycle -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-051

**DONE.** Clean baseline `6d36746616ce26fee2e42acefce57571131ffb6e`; fast-forward implementation head verified `171cb8c6347cae958907debcf0774ba6d3b85d11`. Only DSFXAdapter.java, new TableAdapterCloseSmoke.java and runner mode changed.

**RED → GREEN (Windows Java 25 / JavaFX 25).** Shown table: pre-close DOWN release made one cursor refresh and HOME was consumed by the adapter, both versions. After two close calls, baseline DOWN caused one NPE in refreshCurrentRow, caller recorded only pre-close DOWN, HOME consumption [true,true]. GREEN closed DOWN caused zero refreshes/exceptions and reached the caller (two total DOWN releases); HOME consumption [true,false]. Late navigation, row and execute each reached their independent Dataset observer once, adapter stayed at [1,0,1], and table selection stayed at index 1. Repeated close passed.

Adapter retains exact KEY_RELEASED handler and KEY_PRESSED filter and unregisters only those before Dataset teardown. Two nullable references, no eager helper, no additional handler object beyond the two formerly created at bind. Caller registrations and old Dataset teardown preserved. Mouse filters and pending paging remain outside the keyboard-detach scope; same-table rebind contract unchanged. Corporate SQL and independent user acceptance UNKNOWN.

Official TableAdapterClose and 3/3 fresh JVMs, existing DataBinding (GUI-009 close/late-event), ChoiceAdapter and ChoiceNullLookup all exit 0. Maven compile, PowerShell parse and staged diff check passed. Windows rerun: `src/test/probes/Test-LegacyGuiSmoke.ps1 -TableAdapterClose -SettingsFile "D:\Java\.m2\settings.xml"`. Standalone session stops here as required by inbox eab0f12f; separately launched batch CTRL-052–055 may now use the verified head.

---

## Reply CTRL-052

**DONE.** Baseline `171cb8c6347cae958907debcf0774ba6d3b85d11`; verified fast-forward `e708fdda5d8669e52a52e628e332216ef737c6fc`. Original disjoint removeAll(v1,v3) returned [2] but invoked [2,3], exit 1. GREEN invoked [2], exit 0. Contiguous removal, add/replace/clear, shared validator isolation and historical duplicate add/remove semantics passed. Both ValidMan list observers now process every subchange, preserving existing order and adding no state. New ValidatorSubchangesSmoke and runner mode. Official plus 3/3 fresh JVMs, ValidatorScopedUnbind, ValidatorMultiControl (six actual blur dispatches and model events), LovIntegration, Maven compile, PowerShell parse and staged diff check passed. Independent acceptance pending. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -ValidatorSubchanges -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-053

**DONE.** Baseline `e708fdda5d8669e52a52e628e332216ef737c6fc`; verified fast-forward `2d18941e3fd7911f3df27c65ec26061062e3c6d4`. Original repeated public skin replacement: 3 actions on first scene, 4 leftover including caller, 2 on second; retired editable callback removed a toolbar item and visibility bindings survived. GREEN counts 1/1 (caller only)/1, one stub F4 dispatch, zero retired dispatches. Real focus and scenes; no external editor executed. Active toolbar, caller context menu and original TextArea LOV model counts survived.

Only JInvTextAreaSkin, focused test and runner. Skin-owned scene/editable subscriptions managed by SkinBase; unregisters only matching action/node from prior scene/at dispose, unbinds its toolbar/FE visibility. Two nullable references on skin, action allocated upon first attachment and reused, no new field-level state. Retained externally held individual toolbar buttons/width callbacks, native external editor and independent acceptance not covered. Official TextAreaSkinDisposal plus 3 fresh processes, TextAreaLovLifecycle, Editors, FormLifecycle, FormCancel, SceneKeyLookup, Maven compile, PowerShell parse, staged diff check exit 0. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -TextAreaSkinDisposal -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-054

**DONE.** Baseline `2d18941e3fd7911f3df27c65ec26061062e3c6d4`; verified fast-forward `5bc3c8bd02a22cb13cd5a7d45b941b86d29061e5`. Real Stage; deliberately bound style sentinel counted each style attempt via its expected exception, while ordinary tab style/selection/attached content passed. RED→GREEN attempts initial TOP 0→0, first LEFT 1→1, fourth LEFT 4→1, TOP after LEFT 4→1 (existing styling eligibility preserved), replacement already LEFT 5→1. Only JInvTabPaneSkin, new smoke and runner. Lifetime-managed list subscription installed once, managed side/width observers; one boolean per skin, no per-tab fields or eager helpers. Official plus 3 fresh JVMs, NodeTraversal, ControlsFollowup, Editors, Maven compile, PowerShell parse and staged diff check passed. Independent acceptance pending. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -TabPaneSkinListeners -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-055

**DONE.** Baseline `5bc3c8bd02a22cb13cd5a7d45b941b86d29061e5`; verified fast-forward `ed5533d8d03c1ca1500b65660060d47ce336e3d3`. RED hidden wrapper fire after settled detach routed [A,A] and retained A action/parent. GREEN routed [A], old action and parent absent; subsequent same-turn ABA and settled A→B produced [A,B,caller] with no old dispatch, preserving caller unbound action, a foreign parent and LOV-over-FE priority. Programmatic fire on real shown Stage; physical input untested.

Only JInvWrapButton, new WrapButtonOwnershipSmoke and runner. Clear wrapped matching action on detach/replacement only when it was bound and identical to old source's handler; remove CONTROL_PARENT only when it points to this wrapper. No new state, no empty map allocation for pending buttons. Public properties reveal bound status, not arbitrary external source identity; no simultaneous external binding with the same action was established. Existing CTRL-043 deferred guard and CTRL-049 skin cleanup pass; common LOV and button attachment semantics not expanded.

Official plus 3 fresh JVMs; WrapButtonDeferred, BoundLovSetter, LovBindingInterleaving, TextFieldSkinDisposal, TextAreaLovLifecycle, Maven compile, PowerShell parse, staged diff check exit 0. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -WrapButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"`. Independent acceptance pending. Batch CTRL-052–055 completed, stop after this reply.

---

## Reply CTRL-056

**DONE / READ-ONLY.** Verified HEAD `ed5533d8d03c1ca1500b65660060d47ce336e3d3`. Compiled/run ignored FocusManagerAudit.java with Java 25 and JavaFX 25 on real Stage (exit 0). Detach/readd field in a second Scene changed getController to M2. Automatic blur still invoked M1 before and after move. After explicit M1 unbind, blur dispatched to M1 with no validator; explicit M2 validation worked. Dispatch totals M1/M2=3/1 (M2 automatic=0); model=[before,moved,old removed] exactly once each. A shared validator on an unrelated control stayed registered in both managers.

ValidMan binds focus/change closures once via CONTROL_FOCUS_LISTENER; unbind changes validator list and decoration, not listener ownership. CTRL-033/052 cover list scope and subchanges, not transfer. AbstractBaseController creates manager per controller and normal launcher builds fresh FXML graph; no supported move between controller lifetimes established. Confirmed behavior, contractual defect UNKNOWN. Preserve single ownership unless transfer is required; smallest follow-up would explicitly release/reattach manager-owned listeners on transfer, with no eager per-control state. No production or tracked-test changes.

---

## Reply CTRL-057

**DONE / READ-ONLY.** Verified HEAD `ed5533d8d03c1ca1500b65660060d47ce336e3d3`. Ignored BinderPartial.java, Java 25/JavaFX 25, shown Stage, real FXEntity and three stock TextFields. Clean bind: 3 model/9 text events for two control writes and one model write. Invalid middle metadata throws Binder wrapper, cause IllegalArgumentException: Not found property 'missing'. First and third remained bidirectional (3 model/6 text events). After metadata repair, retry restored 3/9 with no duplicate observable notifications. After ordinary Stage close (fixture retains controls; not full controller launcher), 3/9 still propagated. StringProperty typed unbind did not detach the converter route (model changed to unbound); Bindings.unbindBidirectional(Object,Object) then kept that model value when text changed to generic-unbound. Final diagnostic exit 0.

Ownership: Binder installs converter linkage per successful control before collecting errors; other routes include validators/adapters/LOV and non-control components before the first error is wrapped. AbstractBaseController bindControls is the production caller; init failure requests close, with no Binder rollback in that path. App-level reuse/retention and validator duplication remain UNKNOWN. Partial binding is confirmed, transactional contract unproven. If production caller reuse is established, scope a fix to preflighting named field mappings or exact converter-binding detach on that caller's failure; avoid global rollback that could discard intentional edits or unrelated attachments.

---

## Reply CTRL-058

**DONE / READ-ONLY.** Verified HEAD `ed5533d8d03c1ca1500b65660060d47ce336e3d3`. Ignored KeyReservationAudit.java (adapted CTRL-024 fixture) Java 25/FX25, actual Stage focus, targeted F7 through SceneKeyManager.filterHandler, exit 0. For each controlled disabled and security-denied action: blocked-first same node and blocked child/allowed parent yielded 0 calls and unconsumed; allowed-first and eligible parent alone yielded exactly 1 allowed call and consumed; only blocked yielded 0/unconsumed. Denied handlers never called; fixture flags did not change real security settings.

SceneKeyManager appends registrations, chooses first matching key/phase at nearest context before checking enabled/security, and performs global fallback only when lookup returns no candidate. Thus confirmed candidate shadowing is independent of event consumption. Intentional reservation versus starvation is an architectural decision. Preserve existing behavior until approved; if fallback is desired, distinguish disabled vs denied policy explicitly, scope change to candidate selection and test same-node, parent, global and handler precedence without making denied actions executable. Corporate security policy UNKNOWN.

---

## Reply CTRL-059

**DONE / READ-ONLY.** Verified HEAD `ed5533d8d03c1ca1500b65660060d47ce336e3d3`. Ignored ExternalLovAudit.java, Java 25/FX25, attached Stage and production controls; exit 0. AddLinkPane.fxml has sibling external JInvLOVButton and field; AddLinkPaneController.initLov calls external.setTextField then field.setLOV(lov,true). That exact order with local provider showed both buttons (laid-out widths 24/24, validateFromLOV=true), each button fire and synthetic F9 opened/wrote once. Setting a new external after LOV hid/detached the wrapper; clearing external left it empty until explicit setLOV. CTRL-055 cleared retired action/parent; CTRL-049 cleared former skin bindings; replacement skin remained empty with provider intact. CTR-045 and TextArea CTRL-050 cover separate ownership contracts.

**Confirmed input-path gap:** readOnly suppressed inner fire and F9 (0 opens), but external stayed enabled; external Button.fire() reached the real handler and produced 1 open and 1 model write. Native click and actual DB-backed help form not run. Minimal separate follow-up: guard field-delegated external LOV user activation for a readOnly field, preserving programmatic provider updates, standalone button and existing binding ownership. No priority change needed for that fix. External-only vs allowing both affordances and whether external detach should restore inner are architectural decisions; current observations alone do not select a policy.

---

## Reply CTRL-060

**DONE / READ-ONLY.** Final verified clean implementation HEAD `ed5533d8d03c1ca1500b65660060d47ce336e3d3`; no implementation writes throughout batch.

Windows fresh Java 25/FX25 processes, runner src/test/probes/Test-LegacyGuiSmoke.ps1, each with -SettingsFile "D:\Java\.m2\settings.xml". Exact exit matrix: TextFieldSkinDisposal exit=0; TextAreaLovLifecycle exit=0; TableAdapterClose exit=0; ValidatorSubchanges exit=0; TextAreaSkinDisposal exit=0; TabPaneSkinListeners exit=0; WrapButtonOwnership exit=0; TextFields exit=0; ControlsFollowup exit=0; WrapButtonDeferred exit=0; BoundLovSetter exit=0; LovBindingInterleaving exit=0; LovListenerLifecycle exit=0; LovDefaultValidation exit=0; LovIntegration exit=0; FormCancel exit=0; FormLifecycle exit=0; DataBinding exit=0; ChoiceAdapter exit=0; ValidatorScopedUnbind exit=0; ValidatorMultiControl exit=0; SceneKeyLookup exit=0; Editors exit=0. All 23 exited 0 on first battery run. Runner Maven -Pbuild compile passed, PowerShell parser and git diff --check clean. CTRL-034 reattachment intentionally excluded (open contract). RadioReadOnly, ChoiceNullLookup and other out-of-matrix modes not run in this focused battery. Physical input and corporate DB unavailable; no new independent acceptance or heap measurements.

| Task | Status | Scope / result |
| --- | --- | --- |
| CTRL-051 | Accepted prior to batch | `171cb8c6347cae958907debcf0774ba6d3b85d11` DSFXAdapter keyboard release/press teardown; two nullable references, same two bind-time handlers; late Dataset events isolated |
| CTRL-052 | Accepted prior to batch | `e708fdda5d8669e52a52e628e332216ef737c6fc` ValidMan consumes all list subchanges; no state or registration added |
| CTRL-053 | Accepted prior to batch | `2d18941e3fd7911f3df27c65ec26061062e3c6d4` TextArea skin owns two nullable references, one lazy action/reusable registration, two managed listener paths, unbinds toolbar/FE at disposal |
| CTRL-054 | Accepted prior to batch | `5bc3c8bd02a22cb13cd5a7d45b941b86d29061e5` TabPane skin adds one boolean, manages side/width and one list registration after LEFT, no per-tab state |
| CTRL-055 | Accepted prior to batch | `ed5533d8d03c1ca1500b65660060d47ce336e3d3` JInvWrapButton removes matching retired action/parent; no new state or listeners |
| CTRL-056 | DONE, audit | Prior manager still receives automatic blur after graph move; supported cross-controller transfer UNKNOWN |
| CTRL-057 | DONE, audit | Partial bind confirmed, retry clean on observed route; converter unbind requires Object overload in fixture |
| CTRL-058 | DONE, audit | Disabled and denied first candidates shadow eligible actions without consumption; reservation contract open |
| CTRL-059 | DONE, audit | Both affordances in external-first order; external field-delegated handler under readOnly opens/writes once while inner/F9 zero |
| CTRL-060 | DONE, verify | 23/23 smoke modes; clean unchanged implementation HEAD |

Prior regression ownership: CTRL-049 `582a789` JInvTextFieldButtonSkin adds five lifetime-managed property registrations instead of direct listeners, uses shared overflow callback; no field-level state. CTRL-050 `6d36746` JInvTextArea adds one nullable reference, one lazy attachment/listener and one button while attached. No retained-byte estimate. Each prior commit includes only its named implementation class, focused probe and runner.

Highest-priority follow-up: isolate readOnly guard on external field-delegated LOV activation, keeping standalone/provider write semantics. Separately resolve validator transfer, Binder failure/cleanup, hotkey reservation, and external-vs-inner precedence only if caller contracts require changes. No implementation changes authorized or performed. Batch stops here.

---

## Reply CTRL-061

**DONE.** Baseline `ed5533d8d03c1ca1500b65660060d47ce336e3d3`; verified fast-forward HEAD `1db820ca0c7c0c3d2e32f1dbbfe92bc780485b1e`. Only JInvLOVButton.java, ExternalLovReadOnlySmoke.java and runner changed. Guard rejects explicit readOnly on JInvTextField/JInvTextArea before any focus scheduling or LOV dispatch. No new state, allocation, listener or binding; visual enabled appearance unchanged.

Windows Java 25 / JavaFX 25 shown Stage with AddLinkPane external-first arrangement and controlled provider. RED exit 1: locked external TextField with both ignoreEditable settings produced 2 opens/callbacks/copies/model writes/TAB events and 4 focus requests; locked TextArea button opened once. GREEN exit 0: zero on all measured locked paths, including TextArea. Editable external/inner/F9 opened once each. With editable=false but readOnly=false, existing external activation worked; ignoreEditable=true preserved external/inner/F9. Standalone and editable TextArea worked, field resumed after unlock, programmatic provider writes and direct showLOV preserved. Separate residual: explicit readOnly plus ignoreEditable=true still permits legacy F9 to open once (both RED and GREEN); this keyboard route is outside the button-only assignment. Native input, corporate DB and independent acceptance UNKNOWN.

Official ExternalLovReadOnly + 3 fresh JVMs, TextFields, ControlsFollowup, LovIntegration, LovDefaultValidation, LovListenerLifecycle, BoundLovSetter, LovBindingInterleaving, TextFieldSkinDisposal, TextAreaLovLifecycle, WrapButtonOwnership, RadioReadOnly, ComboReadOnly and CheckBoxReadOnly all exit 0. Maven compile, PowerShell parse and staged diff check passed. Windows: `src/test/probes/Test-LegacyGuiSmoke.ps1 -ExternalLovReadOnly -SettingsFile "D:\Java\.m2\settings.xml"`.

---

## Reply CTRL-062

**DONE.** Baseline `1db820ca0c7c0c3d2e32f1dbbfe92bc780485b1e`. Verified fast-forward production HEAD `f6a73c0d583b25012b2132fe643a89bea471b024`. Clean production checkout. Production change limited to `JInvTextArea.setLOV/showLOV` and a revision in the existing lazy `LovAttachment`. One primitive on that holder, zero added fields on controls without LOV, and no extra callback object per request.

**Windows Java 25 / JavaFX 25 RED → GREEN.** A → B and A → B → A: 1 copy / 1 write / 1 accepted navigation request each became 0/0/0. B → null: pre-fix null dereference and lost completion became 0/0/0 with one false callback. Each stale result preserves the reporting provider and triggers the caller's cancellation branch once. Focus/navigation figures count caller branch requests. Current acceptance stayed at 1 copy / 1 write / 1 accepted callback. Current/retired cancellation each stayed at 0/0/one false callback. Repeated same-provider setter, overlapping same-provider requests, bound setter rejection, and programmatic current-provider updates passed. TextField forwarded a late accepted result but preserved its draft in the diagnostic. TextField callback policy, direct writable lovProperty mutations and value notifications from an already reattached provider remain outside the fix.

`src/test/probes/Test-LegacyGuiSmoke.ps1 -TextAreaLovDelayedCompletion -SettingsFile "D:\Java\.m2\settings.xml"` exited 1 RED and 0 GREEN. Three fresh JVMs exited 0. TextAreaLovLifecycle, ExternalLovReadOnly, TextAreaSkinDisposal, LovIntegration, LovListenerLifecycle, BoundLovSetter, LovBindingInterleaving, Editors and FormLifecycle exited 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. Native input and corporate DB were untested. Independent Windows acceptance pending.

---

## Reply CTRL-063

**DONE.** Baseline `f6a73c0d583b25012b2132fe643a89bea471b024`. Verified fast-forward production HEAD `33a73ce5ccfe77eb7a5bcdd9e65c060cce681e5c`. Clean checkout. One guard in `JInvTextField.initKeyBoard` before the F9 handler consumes, commits or dispatches. Zero new fields, listeners or allocations. Extended `ExternalLovReadOnlySmoke`. The only superseded contract assertion was the CTRL-061 sentinel for locked F9 with ignoreEditable=true.

**Windows Java 25 / JavaFX 25.** With readOnly=true, RED produced one open/callback/copy/write/TAB and consumed F9 in three of four editable/ignoreEditable combinations. GREEN produced zero for each count, zero focus requests and one event seen by the ancestor in all four. The existing external/inner routes, editable=false with ignoreEditable=true, direct showLOV, provider updates and unlock were verified. Native input and corporate DB untested.

`src/test/probes/Test-LegacyGuiSmoke.ps1 -ExternalLovReadOnly -SettingsFile "D:\Java\.m2\settings.xml"` exit 1 RED and 0 GREEN. Three fresh JVMs exit 0. TextFields, ControlsFollowup, LovIntegration, LovDefaultValidation, LovListenerLifecycle, TextFieldSkinDisposal, BoundLovSetter, LovBindingInterleaving, TextAreaLovLifecycle and TextAreaLovDelayedCompletion exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. Independent Windows acceptance pending.

---

## Reply CTRL-064

**DONE.** Baseline `33a73ce5ccfe77eb7a5bcdd9e65c060cce681e5c`. Verified fast-forward production HEAD `5b4032851f6677dc6b5905147b2accb93d27e5a0`. Clean checkout. `DSFXAdapter.bindTable/close` retain and remove three registrations of one mouse handler. One nullable reference; one handler instance at bind replaces three and there is no per-event allocation. Extended the existing `TableAdapterCloseSmoke` with separate mouse assertions.

**Windows Java 25 / JavaFX 25.** Shown JInvTable, three synthetic mouse events. RED and GREEN each made three pre-close cursor refreshes, and the caller received three events. After two closes RED produced three null Dataset exceptions and the caller received no events. GREEN produced zero exceptions or refreshes, and the caller received all three events. Keyboard counts and independent late Dataset notifications passed in both versions. Native mouse, corporate SQL and paging teardown were outside these checks.

`src/test/probes/Test-LegacyGuiSmoke.ps1 -TableAdapterClose -SettingsFile "D:\Java\.m2\settings.xml"` exit 1 RED and 0 GREEN. Three fresh JVMs exit 0. DataBinding, ChoiceAdapter, ChoiceNullLookup, TableEditing, TableCancel and EditorReentry exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. Independent Windows acceptance pending.

---

## Reply CTRL-065

**DONE.** Baseline `5b4032851f6677dc6b5905147b2accb93d27e5a0`. Verified fast-forward production HEAD `424dc86b9feeed9c0cc0ba1e0c383ae06384596e`. Clean checkout. Production limited to DSFXAdapter. Closing the paging owner removes its focus, skin, layout, bulk-append and current-scrollbar subscriptions. Its already queued PageDown completion checks the identity of the active owner before selecting. One nullable adapter reference, three fewer listener instances at bind, same one queued runnable per accepted page. Fetch logic, page sizing, keyboard/mouse disposal and Dataset ownership preserved.

**Windows Java 25 / JavaFX 25.** In-memory Dataset and visible JInvTable. Active scrollbar requested one fetch, active PageDown fetched one page and later selected row 40 in both table and Dataset. When closed twice before the next queued selection, RED selected 41 once and produced three scrollbar exceptions across original/replacement bar transitions. GREEN selection stayed at 0 with zero selection events, scrollbar exceptions, extra fetches, cursor requests or inserted rows. Independent late navigation, row and execute listeners each received one event. SQL paging and bulk fetch/search workers were untested.

`src/test/probes/Test-LegacyGuiSmoke.ps1 -TableAdapterPagingClose -SettingsFile "D:\Java\.m2\settings.xml"` exit 1 RED and 0 GREEN. Three fresh JVMs exit 0. TableAdapterClose (keyboard and mouse), DataBinding, TableEditing, TableCancel and EditorReentry exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. Independent Windows acceptance pending.

---

## Reply CTRL-066

**DONE.** Baseline `424dc86b9feeed9c0cc0ba1e0c383ae06384596e`. Verified fast-forward production HEAD `6ccb4403d9322c3d4160f6513f6498fe003f9a5e`. Clean checkout. Only `JInvTextAreaSkin`, the focused fixture and its runner mode. One shared width listener per skin replaces listeners previously added to every button on each toolbar mutation. Exact width registrations are removed at item removal and disposal. The skin releases its own editor-button callback by identity at disposal. Caller handlers, bindings, and the public FE button's area association are preserved. No per-button helper maps, lists or listener objects. Four private references on the skin retain the two listeners, existing editor callback and its action until teardown as applicable.

**Windows Java 25 / JavaFX 25.** A retained caller button removed twice, moved to another toolbar, or present at disposal caused one downstream preferred-width change in the old toolbar in each RED case and zero in GREEN. Retired FE and editor buttons each caused one change in RED and zero in GREEN. The retired editor action's callback edge was present in RED and cleared in GREEN. Active and readded buttons still produced one downstream change, caller action/binding, selection, styling and visibility passed. Two safe test editor dispatches and one dispatch per caller button. Native external editor and FE dialog execution, heap-size measurement and independent acceptance were not tested.

`src/test/probes/Test-LegacyGuiSmoke.ps1 -TextAreaToolbarOwnership -SettingsFile "D:\Java\.m2\settings.xml"` exit 1 RED and 0 GREEN. Three fresh JVMs exit 0. TextAreaSkinDisposal, TextAreaLovLifecycle, TextAreaLovDelayedCompletion, ExternalLovReadOnly, Editors, ControlsFollowup and SceneKeyLookup exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed.

### Package summary CTRL-062–066

| Task | Status | Verified production SHA | Focused mode |
| --- | --- | --- | --- |
| CTRL-062 | DONE | `f6a73c0d583b25012b2132fe643a89bea471b024` | TextAreaLovDelayedCompletion |
| CTRL-063 | DONE | `33a73ce5ccfe77eb7a5bcdd9e65c060cce681e5c` | ExternalLovReadOnly |
| CTRL-064 | DONE | `5b4032851f6677dc6b5905147b2accb93d27e5a0` | TableAdapterClose |
| CTRL-065 | DONE | `424dc86b9feeed9c0cc0ba1e0c383ae06384596e` | TableAdapterPagingClose |
| CTRL-066 | DONE | `6ccb4403d9322c3d4160f6513f6498fe003f9a5e` | TextAreaToolbarOwnership |

All five focused modes reproduced RED (exit 1), then passed GREEN (exit 0). Fifteen fresh JVM runs and all 37 requested or related regression invocations exited 0. Five separate fast-forward implementation commits and five separate Replies. Final clean production HEAD `6ccb4403d9322c3d4160f6513f6498fe003f9a5e`.

Remaining scope includes TextField stale completion policy, direct writable LOV-property changes, value notifications after reattachment, SQL paging/bulk workers, native input and native editor behavior. Those were excluded or unverified in this batch. No task in this package is blocked. Stop after CTRL-066.

---

## Reply CTRL-067

**PARTIAL / READ-ONLY.** Baseline `6ccb4403d9322c3d4160f6513f6498fe003f9a5e`. Windows Java 25.0.1, JavaFX 25+29. Shown Stage, production JInvTable/DSFXAdapter and controlled ArrayDataSet A/B/C. The one swap attempt returns false without fetching SQL rows. In close cases the worker queues two calls to close on the FX thread before queuing result/selection delivery. Each case uses a fresh JVM.

| Case | Swap attempts | Result callbacks | Errors | Selection changes | Final selected / cursor |
| --- | ---: | ---: | ---: | ---: | --- |
| Search miss, open | 1 | 1 false | 0 | 0 | null / -1 |
| Search miss, close | 1 | 1 false after adapter detach | 0 | 0 | null / -1 |
| Bulk, open | 1 | 0 | 0 | 1 | C / 2 |
| Bulk, close | 1 | 0 | 2 NPE | 1 | C / -1 |

The closed bulk call throws from navigation listener restoration in `moveToLast` because `getDataSet()` returns null. Independently, rowLoader's two queued FX calls select C after both close calls, then fail at `dataSet.setCurrentRow`. The closed search result reaches the caller even after adapter detach. Its caller-specific correctness contract remains open. No database writes in this fixture.

Source ownership: the table moveToLast entry point is reachable from the keyboard manager. ProgressTaskExecutor uses a window-modal progress Stage with showAndWait; the worker owns the fetch loop, and the FX nested loop can deliver close. ProgressService handles task success/failure/cancel on FX and can queue error dispatch. DSFXAdapter.close tears down input, scroll and DataSet listeners; DSControlAdapter.close clears the DataSet reference. No close coordination with the progress executor is present. Search temporarily owns a row listener and removes it on the straight-line path, so exception-safe removal after registration is a separate candidate. The no-consumer miss alert, close while the fetch is already blocking, cancellation, error-service dispatch, SQL cursor and actual business-form teardown are UNKNOWN.

Next smallest RED→GREEN: scope to DSFXAdapter bulk ownership at close. Validate the original attachment before restoring navigation or positioning and at both queued selection/cursor deliveries; preserve normal selection and separate the worker's cancellation policy. Establish stale-search-result policy separately before suppressing a caller callback; probe exceptions with exact search row-listener removal. Closing the adapter provides no SQL rollback guarantee.

Reproduction: `target/ctrl-067-research/BulkLifecycleAudit.java` (ignored). Prepend IDEA Maven 3.9.16 bin to Path, set MAVEN_ARGS=-o; `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterPagingClose -SettingsFile D:\Java\.m2\settings.xml` exit 0 (wrapper-only first attempt exit 1 before compile). Use the generated dependencies.txt as DEP in `javac -cp "target/classes;DEP" -d target/ctrl-067-research target/ctrl-067-research/BulkLifecycleAudit.java` (exit 0). Run `java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-067-research;target/classes;DEP" BulkLifecycleAudit OP STATE` with OP search/bulk and STATE open/close; all four diagnostic processes exit 0 after reporting observations. The initial search-open launch reported the same result but remained alive after Platform.exit; the completed matrix uses explicit diagnostic process exit. Production and tracked test code unchanged.

---

## Reply CTRL-068

**PARTIAL / READ-ONLY.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e. Java 25.0.1 / JavaFX 25+29. Shown Stage with JInvTable, DSFXAdapter, production text renderer and ArrayDataSet A/B/C. Positive F8 release on A emits commit row 0/A followed by one A write; cursor 0. After setCurrentRowNum(1), selection and editor still point to A, cursor 1. F8 again commits exactly once to A and cursor returns to 0; B/C unchanged. After the same model move, unarmed table.edit(-1,null) emits zero commits/writes; cursor stays 1. Direct cursor/selection divergence deserves the explicit navigation-event probe in CTRL-072.

Source: conversion precedes commit; UP/DOWN/ENTER also navigate between editors. The mouse filter caches a TablePosition, and cancelEdit may explicitly dispatch a commit through it; Escape clears the marker. See prior GUI-006 matrix. Physical input, rejected conversion and validation, fresh mouse navigation and unrelated model change around cancel remain UNKNOWN in the new binding fixture. Minimum next probe is rejected-conversion and mouse-armed cancellation with explicit selected identity and commit counts.

Temporary target/ctrl-table-research/EditAudit.java. javac -cp "target/classes;DEP" -d target/ctrl-table-research target/ctrl-table-research/EditAudit.java: initial exit 1 due to probe event type inference, explicit event type exit 0. DEP is dependencies.txt from the baseline CTRL-067 smoke. java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-table-research;target/classes;DEP" EditAudit MODE, normal/cursor/cancel exits 0. No tracked production/test changes.

---

## Reply CTRL-069

**PARTIAL / READ-ONLY — wrong-row writes reproduced.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e, Java 25.0.1 / JavaFX 25+29. Shown JInvTable, DSFXAdapter, JInvTextFieldTableCell and ArrayDataSet sharing an ObservableList. Start editing A at row 0, enter draft, optionally fire synthetic MOUSE_PRESSED at the table, then mutate the source list. Editor closes in all cases. Without press, replacement, removal and permutation each yield zero commits and writes. With press each yields one commit and one wrong-row write: replacement sets X=draft (no selected item, cursor 0), removal sets B=draft (selected B, cursor 0), descending permutation sets C=draft (selected A, cursor 2). Original A stays unchanged. Commit happens synchronously inside mutation, before any attempted F8 delivery. Normal F8 on unchanged rows writes A once (CTRL-068).

Renderer cancelEdit fires explicit commit using saved TablePosition. It resolves the occupant of the old index, which can change. Proposed minimum fix: scope to synthetic cancel commit in JInvTextFieldTableCell, verify identity captured at edit start or arm before delivery, and reset the per-edit marker at lifecycle boundaries. Preserve same-row mouse commit, ordinary commit and Escape. Draft recovery policy, actual SQL sorting/refresh, duplicate sort keys, failed validation and explicit reentry remain UNKNOWN. DSFXAdapter schedules refresh after EXECUTE and uses OrderByManager/SQL query paths; the fixture specifically covers local observable-list mutations.

Run the CTRL-068 javac and java commands for target/ctrl-table-research/EditAudit.java with MODE replace/remove/reorder and optional second argument arm. Compile exit 0; all six JVMs exit 0. No tracked production/test changes.

---

## Reply CTRL-070

**PARTIAL / READ-ONLY.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e; Java 25.0.1 / FX 25+29. Real Binder, FXEntity and three TextFields on a shown Stage. On each of two fresh fixtures, two text writes and one direct model write produced three model events and nine text events. Explicit repeat bind preserved these counts in this fixture (contract for general repeat bind UNKNOWN). After a Stage close request hid the window, intentionally retained controls and entity still had the same bidirectional counts. StringProperty.unbindBidirectional(Property) left the converter binding active; a text write changed model to “unbound”. Bindings.unbindBidirectional(Object,Object) removed that route: subsequent text write left model at “unbound”.

AbstractBaseController.bindControls resolves labels and invokes Binder with selected controls. TextField uses textProperty().bindBidirectional(entityProperty, TFSCnv); other control routes use direct properties and some use their own specialized adapters/validators. The base close path invokes the return callback, resource hook and owned TaskContext close; the base closeResources hook is empty. The Stage fixture does not drive the controller launcher or full cleanup path. No retained-heap conclusion or claim that Stage close must detach a retained form. Actual full form close, validators/adapters/LOV release and application-owned model reuse remain UNKNOWN.

Minimum follow-up: real launched form with a reused external entity, explicit ownership of one converter binding, and verified WINDOW_HIDDEN and closeResources before checking stale writes. Use the Object/Object unbind route if an explicit cleanup contract for that binding is established. No rollback or broad cleanup change proposed.

Temporary probe target/ctrl-070-research/BinderSuccess.java, derived from CTRL-057; javac -cp "target/classes;DEP" -d target/ctrl-070-research target/ctrl-070-research/BinderSuccess.java and java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-070-research;target/classes;DEP" BinderSuccess. DEP from CTRL-067 runner. Both exit 0. No tracked changes.

---

## Reply CTRL-071

**PARTIAL / READ-ONLY.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e; Java 25.0.1 / FX 25+29. Real FXFormLauncher/SDI, FXML with synthetic singleton controller and stub app preferences, no DB. Replayed CTRL-042 diagnostic matrix with failure in init. Replayed with failure immediately after super.bindControls. The second fixture has no entity fields, so it traverses the binding hook but does not prove cleanup of installed bindings.

Both runs: Cancel veto and rejected OK leave one visible owner with no callbacks or resource cleanup; duplicate show remains suppressed. Accepted close permits reopening. A gated closeNow shows the owner already hidden and its callback delivered with cleanup count still 0; after the progress WINDOW_HIDDEN cleanup is 1. The early assertion printed by the diagnostic intentionally distinguishes those phases. Each injected init failure leaves the owner hidden, reports the original exception once, completes one cleanup after the gate, and allows a fresh launch. Matrix reaches five accepted controller launches and five callbacks after final close. No orphan singleton was observed on the exercised branches.

Source: registration precedes Stage show; showing listener calls internalInit, transitions to RUNTIME on success, records/dispatches init errors and requests close. Top-level launcher catch unregisters a controller it acquired. Return callback precedes resource teardown in a finally block. The probe covers actual SDI launcher, accepted and vetoed requests, and resource progress Stage. Failure after real field binding, MDI/WAIT, exception in custom close veto of a failed stage and external model effects are UNKNOWN. Smallest next evidence for CTRL-070/071: bind one retained model property in the real launcher, fail immediately after installation, wait for real cleanup and reopen with the model.

Run java --enable-native-access=ALL-UNNAMED -cp "target/ctrl042/diagnostic;target/classes;DEP" SingletonCloseVetoSmoke matrix (exit 0). Compile target/ctrl-071-research/SingletonCloseVetoSmoke.java using javac -cp "target/classes;DEP" -d target/ctrl-071-research (exit 0) and substitute target/ctrl-071-research for the diagnostic directory in the java command (exit 0). DEP generated in CTRL-067. Tracked code unchanged.

---

## Reply CTRL-072

**PARTIAL / READ-ONLY.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e; Java 25.0.1 / FX 25+29. Actual shown JInvTable and DSFXAdapter with ArrayDataSet; subclass counts calls to production refresh and emits genuine AFTER EXECUTE notifications through DataSet, without SQL. FX queue barriers delimit each observation.

A selected at cursor 0, then DataSet cursor 1: immediately selected A/cursor 1; after queue drain, selected B/cursor 1 with one selection and no extra navigation. Three AFTER EXECUTE notifications in one turn produced exactly three refresh calls and zero selection/nav events. Shared-list clear left selected null and old cursor 1; replace with X/Y/Z and setCurrentRowNum(1) left selection null with no new navigation event. These list mutations bypass Dataset mutation APIs; their behavior is not evidence of SQL cursor corruption.

Confirmed stale work: from null selection with X/Y/Z, set cursor 0 then issue AFTER EXECUTE and close twice in the same FX turn. Before drain, selection null and cumulative refresh 4. After drain, retired adapter selected X once and cumulative refresh 5. Late navigation to 2 and EXECUTE raised after close were visible to external observers but did not add refresh/selection. The queued work originated in positionRow and dataSetChanged before teardown, independently of CTRL-065 paging guards. No model writes. Proposed minimal DSFXAdapter fix: make those two queued deliveries conditional on their originating attachment still being active. Probe active queued selection and refresh plus closed negative cases before any coalescing. Same-table rebind remains out of scope.

No SQL execute/refresh, supported DataSet update/remove API, duplicate stable keys or fresh second table verified in this probe. Temporary target/ctrl-072-research/RefreshAudit.java, javac -cp "target/classes;DEP" -d target/ctrl-072-research target/ctrl-072-research/RefreshAudit.java; java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-072-research;target/classes;DEP" RefreshAudit. Both exit 0, DEP from CTRL-067. No tracked changes.

---

## Reply CTRL-073

**PARTIAL / READ-ONLY.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e, Java 25.0.1 / FX 25+29. Shown Stage; production JInvTextField, external JInvLOVButton, F9 KEY_RELEASED, and provider with controlled delayed completion. Matrix: three entry routes × keep/replace/detach/reattach × accepted/cancelled (24 cases), each opening exactly once. A→B→A is the reattach case. Completion alone produced zero text-model writes and preserved the draft across all cases. Direct caller got exactly one Boolean on each completion, including true for stale success. Both real UI routes emitted one synthetic TAB on every accepted result including each stale result, and zero TAB on cancellation. A filter counts and consumes TAB, so traversal intent is proven and actual final focus owner was not measured. The forwarding source also requests focus on accepted TextField results, and caller closures request focus on cancellation.

Notifications separately: after explicitly attaching B, retired A notification writes 0; current B notification writes 1; reattached A notification writes 1. The first notification check mislabeled A as retired while still attached and was corrected and rerun. A provider value update carries no choice-request identity in these paths; a new legitimate update and an old choice updating the same reattached provider cannot be attributed per request by this fixture. TextArea CTRL-062 positive and stale direct matrix passed in both runs. No production calls chaining lovProperty().set/bind found by source search; public property and bound failure remain part of separate contract review.

Proposed minimum follow-up: define stale-result delivery contract for TextField, use attachment lifetime in completion handling and cover A→B→A plus overlapping same-provider requests and normal F9/button forwarding. Keep notification, readOnly, direct property, and provider API semantics out of that fix. Actual focus transfer and downstream form action at the next node remain UNKNOWN.

Temporary target/ctrl-073-research/ResidualLovAudit.java; javac -cp "target/classes;DEP" -d target/ctrl-073-research target/ctrl-073-research/ResidualLovAudit.java; java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-073-research;target/classes;DEP" ResidualLovAudit. Both compiles and both runs exit 0. DEP from CTRL-067. No tracked changes.

---

## Reply CTRL-074

**PARTIAL / READ-ONLY — final batch report.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e. Windows JDK 25.0.1+8-LTS-27, JavaFX 25+29, heap -Xms256m -Xmx512m. Two controlled workloads ran on the FX thread. For each N: five warm-up batches and nine measured batches, 100 calls per batch. Wall time from System.nanoTime; FX-thread allocated bytes from com.sun.management.ThreadMXBean. Values are median [min–max] per call over samples.

| Workload | N | µs/call | Allocated B/call |
| --- | ---: | ---: | ---: |
| Controls.getControlList, flat VBox/TextField | 100 | 8.29 [7.68–15.98] | 4,632 |
| same | 1,000 | 22.77 [22.04–23.61] | 15,024 |
| same | 5,000 | 152.11 [137.67–315.93] | 75,240 |
| AFTER EXECUTE dispatch and FX refresh queue drain | 100 | 45.09 [41.52–59.64] | 201.2 |
| same | 1,000 | 48.91 [43.23–69.99] | 201.2 |
| same | 10,000 | 48.34 [41.55–58.01] | 201.2 |

Allocation range equals the reported median for each row. Traversal excludes control construction, CSS, Binder and FXML and checks result size. The flat detached tree is a control-count scaling fixture. Refresh uses an attached shown JInvTable, real adapter, preloaded rows and DataSet notification emitter, and validates 100 actual refresh calls per batch. That elapsed interval includes queue scheduling and can include unrelated FX work; it does not isolate CPU or capture end-to-end paint. Only the FX thread is counted. No retained heap, cell rebuild cost, SQL latency or production event-rate estimates. Temporary target/ctrl-074-research/HotPaths.java. javac -cp "target/classes;DEP" -d target/ctrl-074-research target/ctrl-074-research/HotPaths.java; java -Xms256m -Xmx512m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-074-research;target/classes;DEP" HotPaths. Compile and run exit 0. DEP from CTRL-067.

### Ranked candidates

| Rank | Location and evidence | Minimum next task, tradeoff and risk |
| --- | --- | --- |
| 1 | JInvTextFieldTableCell.cancelEdit, CTRL-069 reproduced three wrong-entity writes | RED→GREEN guard the saved edit position by original entity identity, preserving valid same-row commit and Escape. Small scope, data-integrity priority. Decide draft recovery separately. |
| 2 | DSFXAdapter moveToLast/rowLoader, CTRL-067 two bulk NPEs and post-close selection | RED→GREEN bind cleanup and both queued deliveries to original live attachment. Preserve active selection; worker cancellation and SQL semantics need their own evidence. Small adapter scope, concurrency sequencing risk. |
| 3 | DSFXAdapter positionRow/dataSetChanged, CTRL-072 stale refresh and selection | RED→GREEN check attachment for work queued before close; retain active ordered navigation. Small scope. Then test burst coalescing separately only if actual caller/event order permits; timing shows queue overhead, paint savings unmeasured. |
| 4 | JInvTextField.showLOV, CTRL-073 stale success emits TAB on F9/button | Define completion policy and then RED→GREEN attachment lifetime guard for those paths. Preserve normal completion, readOnly and notifications. Small scope with direct caller callback compatibility risk. |
| 5 | AbstractBaseController.bindControls / Controls.getControlList | Two scans around label initialization with different filters. Measured traversal allocation grows with matched controls. Profile both real form passes before sharing results; account for traversal exclusions, label effects and filter order. Modest code scope with contract risk; avoid retaining a cache per form without evidence. |
| 6 | Binder and DSFXAdapter mark/edit rendering | TFSCnv already shared; converter bindings still attach per property. Radio-group converter construction is a separate route. Mark cell value factory constructs a BooleanProperty each invocation; text renderer lazily constructs an editor and attaches input filters per edit. No measured hotspot or retained heap. Count invocations in warmed representative forms/visible rows before changing lifetimes. Avoid caching row properties without identity/notification contracts. |

DSFXAdapter directly reuses an ObservableList from the DataSet or wraps a non-observable list. No second full row cache identified in that path. SQL sort/full-scan and transaction behavior remain outside the measurements. For end-to-end next measurement, vary loaded N and visible row count independently, count cell factory/value callbacks and FX pulses after single and burst EXECUTE, capture FX-thread allocations and elapsed-to-layout. For form launch, instrument FXML, both traversals, Binder, first CSS/layout and cleanup in a representative local form.

### Batch summary

| Reply | Status | Evidence / remaining limit |
| --- | --- | --- |
| CTRL-067 | PARTIAL | Reproduced stale bulk selection, two NPEs and stale search callback. Blocking SQL/cancellation/error matrix open. |
| CTRL-068 | PARTIAL | F8 writes A with or without interim model cursor movement; unarmed cancel zero writes. Rejected conversion and full navigation matrix open. |
| CTRL-069 | PARTIAL | Wrong-row write on armed replace/remove/permutation. Server paths and draft policy open. |
| CTRL-070 | PARTIAL | Converter route persists on retained controls after Stage hide; Object/Object unbind detaches it. Full business-form teardown open. |
| CTRL-071 | PARTIAL | Real SDI launcher veto/reopen, error callback and cleanup verified. Failure after real model binding and MDI/WAIT open. |
| CTRL-072 | PARTIAL | Queued pre-close refresh/navigation survive teardown; post-close notifications detached. SQL and mutation APIs open. |
| CTRL-073 | PARTIAL | Stale accepted TextField callback emits TAB via F9/button; zero model writes on completion alone. Final focus and same-provider value attribution open. |
| CTRL-074 | PARTIAL | Two measured local workloads; SQL, retained heap and paint need dedicated measurements. |

All eight replies are individually published on agent/codex-mailbox. The production checkout and remote baseline remain 6ccb4403d9322c3d4160f6513f6498fe003f9a5e. No change to tracked production or tests. No independent user acceptance asserted. Stop after CTRL-074.

---

## Reply CTRL-075

**DONE.** Baseline 6ccb4403d9322c3d4160f6513f6498fe003f9a5e; production eaf0bed0be6a888ce259a69b2899b49da8ad7f57, verified fast-forward. Only JInvTextFieldTableCell, TableEditRowIdentitySmoke and runner mapping.

Actual shown JInvTable/DSFXAdapter/ArrayDataSet and production cell; stable row identity independent of equals, equal-valued replacement X and duplicate sort keys A/B. Baseline RED: one commit and one write each to X on replacement, B on removal, C on permutation; a subsequent unarmed same-index reentry also emitted one commit. Final GREEN: zero commits/writes in all invalidated armed and unarmed mutations; reentry unarmed cancel zero and reentry F8 exactly one write to X. Same-row armed cancel, F8 and ENTER each commit/write A once; Escape followed by cancellation produces zero. Assertions unchanged.

One nullable row reference per cell, captured for the edit and cleared at reentry/cancel/commit; the saved position must still refer to the original object, same table and column, before conversion and before dispatch. No new allocation for guards, no change to normal commit or Dataset/transaction paths. An invalidated draft may be discarded by existing cancel behavior. SQL refresh/server sort, native input, converter-rejection during this specific synthetic route and draft recovery remain unverified.

Windows Java 25.0.1 / FX 25: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableEditRowIdentity -SettingsFile "D:\Java\.m2\settings.xml" exit 1 on baseline and 0 on fixed build. Final source was refined to snapshot before the start-event callback and recheck after conversion; Maven -Pbuild compile succeeded and the final probe passed three fresh JVMs (javac/java with the runner classpath and --enable-native-access=ALL-UNNAMED). Regressions TableEditing, TableCancel, EditorReentry, DataBinding, TableAdapterClose, TableAdapterPagingClose, MoneyDecimal, LovDefaultValidation all exit 0 on final build. PowerShell parser and git diff --check exit 0. IDEA Maven 3.9.16 with MAVEN_ARGS=-o. Independent acceptance pending.

---

## Reply CTRL-076

**DONE.** Baseline eaf0bed0be6a888ce259a69b2899b49da8ad7f57; production 07a51fda7407161b9f1a1eb2bed04930bc6fc0b9, verified fast-forward. Only DSFXAdapter, TableAdapterBulkCloseSmoke and runner mapping.

The in-memory Dataset on a shown JInvTable uses one controlled swap attempt; close runs in the nested FX progress loop. RED: double close before selection yields one stale C selection and two NPEs (listener restoration and cursor delivery). Closing from the first C selection before the deferred cursor action also yields two NPEs. GREEN: before selection, zero selection, zero explicit cursor writes and zero errors; between deliveries, the already delivered C remains, no new cursor request, and zero errors. Closed cursor stays -1 in both. Both closed cases have one initial adapter navigation registration and no restore. Active completion selects C once, requests cursor once, ends at cursor 2 and restores the adapter exactly once; subsequent navigation selects B. External observer still gets navigation after close.

Bulk completion checks its originating DataSet attachment before restoring the listener, positioning, and each deferred delivery, including the later bulk positioning. No new instance fields or additional queued callbacks. Existing callbacks capture an attachment reference. Fetch loop and progress executor behavior preserved. Blocking SQL, cancellation/error routes and search callbacks remain outside this verified fix; no SQL rollback/cancellation guarantee.

Windows Java 25.0.1 / FX 25. powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkClose -SettingsFile "D:\Java\.m2\settings.xml" exits 1 RED and 0 GREEN. Two additional fresh JVMs invoke TableAdapterBulkCloseSmoke directly with the same Maven classpath (java --enable-native-access=ALL-UNNAMED -cp "<probe-output>;target/classes;<runner-dependencies>" TableAdapterBulkCloseSmoke), both exit 0. TableAdapterClose, TableAdapterPagingClose, DataBinding, TableEditing, TableCancel, EditorReentry and TableEditRowIdentity each exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. IDEA Maven 3.9.16, offline local cache. Independent acceptance pending.

---

## Reply CTRL-077

**DONE.** Baseline 07a51fda7407161b9f1a1eb2bed04930bc6fc0b9; production f6bfd8bb2a0ca38cf36ea538140bff1f49744c7d, verified fast-forward. Only DSFXAdapter, TableAdapterQueuedCloseSmoke and runner mapping.

On actual shown JInvTable and ArrayDataSet, notifications queued in the same FX turn as double close were tested separately and together. RED: one obsolete selection B (navigation only), one obsolete refresh (AFTER EXECUTE only), both deliveries (combined). GREEN: zero of either, original selection A preserved; only the fixture's explicit cursor requests occurred (2/1/2 respectively); zero errors and unchanged independent observer notifications including events sent after close. Active and fresh adapter/table delivered selection B, refresh, selection C, refresh, refresh in that order, with cursor 2 and two explicit requests.

The existing queued callbacks check that their captured DataSet still owns the attachment at delivery. General positionRow reuses the guarded scheduling introduced for bulk, and AFTER EXECUTE retains one callback per event. No per-instance fields, extra queued wrapper, coalescing or SQL/cursor contract changes. SQL-driven execute/refresh behavior and same-table rebind remain outside scope.

Windows Java 25.0.1 / FX 25: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterQueuedClose -SettingsFile "D:\Java\.m2\settings.xml" exits 1 RED, 0 GREEN. Two additional fresh JVMs invoked TableAdapterQueuedCloseSmoke directly with the same classpath and --enable-native-access=ALL-UNNAMED, both exit 0. TableAdapterClose, TableAdapterPagingClose, TableAdapterBulkClose, DataBinding, TableEditing, TableCancel, EditorReentry and TableEditRowIdentity each exit 0. Maven -Pbuild compile, PowerShell parse and staged diff check passed. Independent acceptance pending.

---

## Reply CTRL-078

**DONE.** Baseline f6bfd8bb2a0ca38cf36ea538140bff1f49744c7d; final production 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab, verified fast-forward. Only JInvTextField, TextFieldLovDelayedCompletionSmoke and runner mapping.

Shown Stage, real TextField with direct, F9 and external-button routes. 24 delayed-completion cases: three routes × same-provider repeat / replace / detach / A→B→A × accepted/cancelled. RED: all three stale accepted transitions delivered true directly and emitted one TAB each via F9 and button. GREEN: each completed direct call returned one false with its reporting provider; both UI routes emitted zero stale TAB, with the existing one synchronous cancellation focus request. Valid accepted F9/button still emit one TAB, valid direct receives true once, and cancellations emit zero TAB. In all cases completion alone had zero model writes and preserved the distinct draft. Two overlapping current choices both completed accepted; bound replacement and unbind both rejected without invalidating a pending current request. Current/replacement programmatic value updates wrote once each; a retired notification wrote zero. readOnly blocked F9/button, direct programmatic open and completion remained available.

Generation is stored as one long on the existing lazy LOV value listener; no eager per-field object or added callback count. Explicit setter/unbind updates generation before JavaFX property notification only for a writable changed provider; same-provider repeats and rejected bound operations preserve it. Each existing completion captures the originating provider and generation and still reports its original source. Direct writable lovProperty attachment semantics, reattached-provider value events without choice identity, actual focus traversal and the specialized TextFieldCUR override remain outside this fix.

Windows Java 25.0.1 / FX 25: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldLovDelayedCompletion -SettingsFile "D:\Java\.m2\settings.xml" exits 1 RED and 0 GREEN. Two fresh direct JVMs on the same classpath with --enable-native-access=ALL-UNNAMED exit 0. TextAreaLovDelayedCompletion, ExternalLovReadOnly, LovListenerLifecycle, LovIntegration, LovDefaultValidation, BoundLovSetter, LovBindingInterleaving, TextFieldSkinDisposal, WrapButtonOwnership and TextAreaLovLifecycle all exit 0. All three prior focused package probes pass again on final HEAD. Maven -Pbuild compile, PowerShell parse and staged diff check passed.

### Package CTRL-075–078

| Task | Status | Verified production SHA | Focused runner |
| --- | --- | --- | --- |
| CTRL-075 | DONE | eaf0bed0be6a888ce259a69b2899b49da8ad7f57 | TableEditRowIdentity |
| CTRL-076 | DONE | 07a51fda7407161b9f1a1eb2bed04930bc6fc0b9 | TableAdapterBulkClose |
| CTRL-077 | DONE | f6bfd8bb2a0ca38cf36ea538140bff1f49744c7d | TableAdapterQueuedClose |
| CTRL-078 | DONE | 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab | TextFieldLovDelayedCompletion |

All four deterministic assertions failed on their unchanged production baseline (exit 1), then passed on the isolated fix (exit 0) in at least three fresh JVMs each. Four separate production commits and four mailbox Replies. The tested synthetic cancel route no longer writes to the new occupant of an invalidated index; an invalidated draft may be discarded. SQL refresh/sort, blocking/cancelled/error bulk SQL, other search completion paths, native input and focus traversal, and draft recovery remain unverified. No transaction changes or performance optimization. Independent Windows acceptance pending. Stop after CTRL-078.


---

## Reply CTRL-079

**BLOCKED / READ-ONLY.** Baseline and final production: 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab. Inbox assignment: ad7ef12bbc59443c0c2cbd9194c91332463ff192. Local production and mailbox checkouts were clean before the reply. Java 25.0.1, JavaFX 25, IDEA Maven 3.9.16 offline with corporate settings. No production or tracked test edits.

Maven compile exit 0, PowerShell runner parse clean and git diff --check exit 0. Commands from the project root (IDEA Maven bin on PATH and MAVEN_ARGS=-o):

    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -<Mode> -SettingsFile "D:\Java\.m2\settings.xml"

Default omits the mode switch. Enumerated 48 unique named parameter sets plus default. No opt-in Robot flag or unresolved CTRL-014/034 scenario enabled. SceneKeyLookup is an existing tracked smoke and uses its existing Node.properties reflection assertion. No new reflective fixture was introduced.

All 49 modes printed PASS. Initial runner exits were 48 × 0 and one × 1. SceneKeyLookup printed CTRL-024 PASS and expected action/target counts, then the runner threw at the post-Java exit check. The runner does not log the numeric exit of that child. No Java assertion failure or hs_err file was observed. An immediate fresh official runner repeat and a direct JVM repeat with the original generated java.args both printed PASS and exited 0. The initial nonzero remains unexplained. The assertion results do not establish a production defect, and the repeats do not establish why the process failed. Treat the mandatory gate as blocked by that unexplained exit.

Initial matrix. Columns are mode, runner exit, elapsed wall seconds including compilation and startup, probe result.

    TextAreaToolbarOwnership 0 10.4089954 CTRL-066 PASS
    TableEditRowIdentity 0 11.0049056 CTRL-075 PASS
    TableAdapterBulkClose 0 10.59915 CTRL-076 PASS
    TableAdapterQueuedClose 0 10.709053 CTRL-077 PASS
    TextFieldLovDelayedCompletion 0 9.7863609 CTRL-078 PASS
    TableAdapterPagingClose 0 9.4995048 CTRL-065 PASS
    TextAreaLovDelayedCompletion 0 9.0577284 CTRL-062 PASS
    ExternalLovReadOnly 0 9.5448912 CTRL-061 PASS
    WrapButtonOwnership 0 9.2693942 CTRL-055 PASS
    TabPaneSkinListeners 0 9.1558919 CTRL-054 PASS
    TextAreaSkinDisposal 0 9.34208 CTRL-053 PASS
    ValidatorSubchanges 0 8.8566039 CTRL-052 PASS
    TableAdapterClose 0 8.9983458 CTRL-051 PASS
    TextAreaLovLifecycle 0 9.4631667 CTRL-050 PASS
    TextFieldSkinDisposal 0 9.5095522 CTRL-049 PASS
    LovBindingInterleaving 0 9.3403777 CTRL-045 PASS
    BoundLovSetter 0 9.3627488 CTRL-044 PASS
    WrapButtonDeferred 0 9.3409054 CTRL-043 PASS
    Editors 0 9.6508764 GUI-004 PASS
    TableEditing 0 9.4594509 GUI-005 PASS
    TableCancel 0 9.6852539 GUI-006 PASS
    EditorReentry 0 10.3120722 GUI-007 PASS
    DataBinding 0 9.8233548 GUI-009 PASS
    FormLifecycle 0 9.7826632 GUI-010 PASS (standalone production FXML/controller and SDI close)
    FormCancel 0 10.3968492 CTRL-022 PASS
    SceneKeyLookup 1 12.8452448 CTRL-024 PASS
    LovListenerLifecycle 0 9.0651156 CTRL-026 PASS
    LovDefaultValidation 0 9.0485392 CTRL-027 PASS
    LovIntegration 0 9.0781832 CTRL-031 PASS
    SingletonCloseVeto 0 9.6085215 CTRL-032 PASS
    SingletonLifecycleMatrix 0 9.6578388 CTRL-035 PASS
    ValidatorScopedUnbind 0 8.7063644 CTRL-033 PASS
    ValidatorMultiControl 0 9.2296071 CTRL-036 PASS
    TextFields 0 9.8368622 GUI-012 PASS (tested matrix)
    ValueFields 0 9.8517322 VF-001 PASS
    ValueLifecycle 0 9.1175634 VF-002 PASS (custom listener ownership)
    MoneyDecimal 0 10.0795171 NUM-001 PASS (tested invariants)
    DatePickerBinding 0 9.2161519 CTRL-002 PASS
    NodeTraversal 0 8.997436 CTRL-003 PASS
    RadioReadOnly 0 9.1981786 CTRL-006 PASS
    ComboReadOnly 0 15.1194118 CTRL-007 PASS
    CheckBoxReadOnly 0 14.9760734 CTRL-009 PASS
    ValueChangedFlag 0 7.5886353 CTRL-013 PASS
    ControlsFollowup 0 8.8960561 CTRL-CONTROLS-FOLLOWUP PASS
    ChoiceAdapter 0 8.8613259 CTRL-015 PASS
    BinderChoiceNull 0 8.9969189 CTRL-017 PASS
    ChoiceNullLookup 0 8.7426431 CTRL-018 PASS
    ChoiceNonNullSet 0 8.4822942 CTRL-019 PASS
    Default 0 9.6485379 GUI-001 PASS

### Batch disposition

CTRL-080, CTRL-081, CTRL-082, CTRL-083, CTRL-084, CTRL-085, CTRL-086, CTRL-087, CTRL-088, CTRL-089 and CTRL-090 are NOT_RUN under the gate stop rule. No task measurements or production changes. Before resuming, reproduce SceneKeyLookup with the original tracked assertions and collect the child JVM exit and Windows process/crash diagnostics separately from the PowerShell runner exit. Re-run the baseline gate after explaining the failure.


---

## Reply CTRL-079A

**DONE / READ-ONLY.** Baseline and final production 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab. Inbox assignment 1ace50d8d01f7889ac255183d754c61c78d1ad4b. No production, tracked test, or tracked runner edits.

Original evidence: 2026-11-27 12:09:01–12:09:13 +03:00. Maven BUILD SUCCESS, expected focus/action counters and CTRL-024 PASS, followed by the runner exception at its post-Java LASTEXITCODE check and outer exit 1. The original native child code and PID were not logged. The test prints PASS before Platform.exit() in finally, so assertion success cannot identify the exit phase. No Application events matched IDs 1000, 1001, 1002 or 1026 in the checked original window 12:08:45–12:10:00 +03:00. Cause UNKNOWN.

Windows 11 amd64 build 26100.9711, Windows PowerShell 5.1.26100.9711, Oracle Java and javac 25.0.1 (HotSpot 25.0.1+8-LTS-27), JavaFX 25 Windows jars, IDEA Maven 3.9.16 offline with D:\Java\.m2\settings.xml. java.exe and javac.exe were resolved from C:\Program Files\Common Files\Oracle\Java\javapath. JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS and _JAVA_OPTIONS were unset. No extra JVM flags or system settings changed.

Two focus runs use the unchanged official runner, eight use a diagnostic copy and twenty launch the original generated java.args directly. The diagnostic copy resolves the original repository and tracked probe paths and writes LASTEXITCODE immediately after the unchanged Java invocation, before the original exit check. The 49-mode battery uses that diagnostic copy for per-mode native and outer exit evidence. All 48 named modes plus Default, no opt-in Robot or unresolved CTRL-014/034 routes. Default omits the mode switch.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -SceneKeyLookup -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\target\ctrl-079a\InstrumentedRunner.ps1 -SceneKeyLookup -SettingsFile "D:\Java\.m2\settings.xml"
    java "@D:\Java\Projects\fore25\target\ctrl-024-46fda821fc014afc825a7bb6af3b9c88\java.args"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Commands use the IDEA Maven bin on PATH and MAVEN_ARGS=-o. The instrumented runner expects CTRL079A_CHILD_EXIT to name the per-run sidecar. Locally, target/ctrl-079a holds original and repeat logs, matrix.csv, separate per-run stdout and stderr, child-exit sidecars, timestamps, PID (PowerShell for runner modes, Java for direct), timeout field, scripts, environment and Windows/JVM diagnostic checks. Generated JVM inputs are preserved in their original target directories. The initial recorder did not retain the process handle; focus-01 through focus-03 retain actual output and available child codes, with outer codes marked UNKNOWN. The recorder was interrupted during focus-04 to correct capture. Its Maven log and generated arguments remain available; no JVM output, PASS or exit evidence was captured for that interrupted attempt. The other three initial records were preserved. focus-31 completed the planned 30 completed runs. After retaining the handle, remaining runner exits were collected. The official runner does not expose a successful Java child's immediate numeric exit. No outer runner exists for direct launches.

Original failure NOT_REPRODUCED. Thirty focus runs printed CTRL-024 PASS. All 28 recorded focus JVM exits and all seven recorded focus PowerShell exits were 0. All 49 gate modes printed PASS and both exit codes were 0 in all 49. No timeouts. Recommend that the architect decide whether to accept the residual one-off UNKNOWN risk. The original cause and phase remain UNKNOWN.

Application events via UTC XPath, 13:07:00-13:19:00 +03:00: NoMatchingEventsFound,Microsoft.PowerShell.Commands.GetWinEventCommand. JVM hs_err files in scanned working/output paths: 0. Checks: compile=0, diff-check=0, PowerShell parse=0.

Matrix: run, mode, launch kind, process PID, JVM exit (decimal and hex when recorded), outer PowerShell exit, timeout, wall seconds, probe marker.

    focus-01 SceneKeyLookup official 14896 UNKNOWN UNKNOWN False 9.096 CTRL-024 PASS
    focus-02 SceneKeyLookup instrumented 5416 0 0x00000000 UNKNOWN False 8.367 CTRL-024 PASS
    focus-03 SceneKeyLookup instrumented 10080 0 0x00000000 UNKNOWN False 9.162 CTRL-024 PASS
    focus-05 SceneKeyLookup official 9456 UNKNOWN 0 False 8.352 CTRL-024 PASS
    focus-06 SceneKeyLookup instrumented 11452 0 0x00000000 0 False 8.781 CTRL-024 PASS
    focus-07 SceneKeyLookup instrumented 3204 0 0x00000000 0 False 8.979 CTRL-024 PASS
    focus-08 SceneKeyLookup instrumented 10588 0 0x00000000 0 False 8.632 CTRL-024 PASS
    focus-09 SceneKeyLookup instrumented 16428 0 0x00000000 0 False 8.524 CTRL-024 PASS
    focus-10 SceneKeyLookup instrumented 7312 0 0x00000000 0 False 8.975 CTRL-024 PASS
    focus-11 SceneKeyLookup direct 18260 0 0x00000000 n/a False 1.958 CTRL-024 PASS
    focus-12 SceneKeyLookup direct 3264 0 0x00000000 n/a False 1.978 CTRL-024 PASS
    focus-13 SceneKeyLookup direct 15376 0 0x00000000 n/a False 2.072 CTRL-024 PASS
    focus-14 SceneKeyLookup direct 14364 0 0x00000000 n/a False 2.225 CTRL-024 PASS
    focus-15 SceneKeyLookup direct 12408 0 0x00000000 n/a False 2.236 CTRL-024 PASS
    focus-16 SceneKeyLookup direct 13864 0 0x00000000 n/a False 2 CTRL-024 PASS
    focus-17 SceneKeyLookup direct 4312 0 0x00000000 n/a False 2.06 CTRL-024 PASS
    focus-18 SceneKeyLookup direct 9888 0 0x00000000 n/a False 1.944 CTRL-024 PASS
    focus-19 SceneKeyLookup direct 1400 0 0x00000000 n/a False 2.048 CTRL-024 PASS
    focus-20 SceneKeyLookup direct 6900 0 0x00000000 n/a False 2.013 CTRL-024 PASS
    focus-21 SceneKeyLookup direct 5556 0 0x00000000 n/a False 1.943 CTRL-024 PASS
    focus-22 SceneKeyLookup direct 15624 0 0x00000000 n/a False 1.946 CTRL-024 PASS
    focus-23 SceneKeyLookup direct 14572 0 0x00000000 n/a False 1.947 CTRL-024 PASS
    focus-24 SceneKeyLookup direct 2092 0 0x00000000 n/a False 1.97 CTRL-024 PASS
    focus-25 SceneKeyLookup direct 12904 0 0x00000000 n/a False 1.941 CTRL-024 PASS
    focus-26 SceneKeyLookup direct 16016 0 0x00000000 n/a False 2.162 CTRL-024 PASS
    focus-27 SceneKeyLookup direct 17008 0 0x00000000 n/a False 2.05 CTRL-024 PASS
    focus-28 SceneKeyLookup direct 16256 0 0x00000000 n/a False 2.025 CTRL-024 PASS
    focus-29 SceneKeyLookup direct 828 0 0x00000000 n/a False 2.068 CTRL-024 PASS
    focus-30 SceneKeyLookup direct 17012 0 0x00000000 n/a False 2.05 CTRL-024 PASS
    focus-31 SceneKeyLookup instrumented 8748 0 0x00000000 0 False 8.534 CTRL-024 PASS
    gate-01 TextAreaToolbarOwnership gate-instrumented 17596 0 0x00000000 0 False 8.966 CTRL-066 PASS
    gate-02 TableEditRowIdentity gate-instrumented 2052 0 0x00000000 0 False 9.608 CTRL-075 PASS
    gate-03 TableAdapterBulkClose gate-instrumented 13140 0 0x00000000 0 False 9.932 CTRL-076 PASS
    gate-04 TableAdapterQueuedClose gate-instrumented 8164 0 0x00000000 0 False 9.638 CTRL-077 PASS
    gate-05 TextFieldLovDelayedCompletion gate-instrumented 7204 0 0x00000000 0 False 9.513 CTRL-078 PASS
    gate-06 TableAdapterPagingClose gate-instrumented 7192 0 0x00000000 0 False 9.004 CTRL-065 PASS
    gate-07 TextAreaLovDelayedCompletion gate-instrumented 11308 0 0x00000000 0 False 9.221 CTRL-062 PASS
    gate-08 ExternalLovReadOnly gate-instrumented 2468 0 0x00000000 0 False 9.776 CTRL-061 PASS
    gate-09 WrapButtonOwnership gate-instrumented 3168 0 0x00000000 0 False 8.587 CTRL-055 PASS
    gate-10 TabPaneSkinListeners gate-instrumented 18252 0 0x00000000 0 False 8.637 CTRL-054 PASS
    gate-11 TextAreaSkinDisposal gate-instrumented 7544 0 0x00000000 0 False 8.955 CTRL-053 PASS
    gate-12 ValidatorSubchanges gate-instrumented 5860 0 0x00000000 0 False 8.367 CTRL-052 PASS
    gate-13 TableAdapterClose gate-instrumented 6756 0 0x00000000 0 False 8.696 CTRL-051 PASS
    gate-14 TextAreaLovLifecycle gate-instrumented 18428 0 0x00000000 0 False 8.967 CTRL-050 PASS
    gate-15 TextFieldSkinDisposal gate-instrumented 16120 0 0x00000000 0 False 9.002 CTRL-049 PASS
    gate-16 LovBindingInterleaving gate-instrumented 16452 0 0x00000000 0 False 8.993 CTRL-045 PASS
    gate-17 BoundLovSetter gate-instrumented 18416 0 0x00000000 0 False 8.65 CTRL-044 PASS
    gate-18 WrapButtonDeferred gate-instrumented 17156 0 0x00000000 0 False 8.82 CTRL-043 PASS
    gate-19 Editors gate-instrumented 17180 0 0x00000000 0 False 9.099 GUI-004 PASS
    gate-20 TableEditing gate-instrumented 7424 0 0x00000000 0 False 9.015 GUI-005 PASS
    gate-21 TableCancel gate-instrumented 1840 0 0x00000000 0 False 9.373 GUI-006 PASS
    gate-22 EditorReentry gate-instrumented 11468 0 0x00000000 0 False 9.722 GUI-007 PASS
    gate-23 DataBinding gate-instrumented 3496 0 0x00000000 0 False 9.518 GUI-009 PASS
    gate-24 FormLifecycle gate-instrumented 5064 0 0x00000000 0 False 9.665 GUI-010 PASS (standalone production FXML/controller and SDI close)
    gate-25 FormCancel gate-instrumented 9580 0 0x00000000 0 False 10.09 CTRL-022 PASS
    gate-26 SceneKeyLookup gate-instrumented 11704 0 0x00000000 0 False 8.614 CTRL-024 PASS
    gate-27 LovListenerLifecycle gate-instrumented 2572 0 0x00000000 0 False 9.378 CTRL-026 PASS
    gate-28 LovDefaultValidation gate-instrumented 4560 0 0x00000000 0 False 9.115 CTRL-027 PASS
    gate-29 LovIntegration gate-instrumented 17768 0 0x00000000 0 False 9.262 CTRL-031 PASS
    gate-30 SingletonCloseVeto gate-instrumented 4812 0 0x00000000 0 False 9.677 CTRL-032 PASS
    gate-31 SingletonLifecycleMatrix gate-instrumented 2880 0 0x00000000 0 False 9.639 CTRL-035 PASS
    gate-32 ValidatorScopedUnbind gate-instrumented 3484 0 0x00000000 0 False 8.534 CTRL-033 PASS
    gate-33 ValidatorMultiControl gate-instrumented 10764 0 0x00000000 0 False 8.831 CTRL-036 PASS
    gate-34 TextFields gate-instrumented 8588 0 0x00000000 0 False 11.657 GUI-012 PASS (tested matrix)
    gate-35 ValueFields gate-instrumented 8808 0 0x00000000 0 False 9.183 VF-001 PASS
    gate-36 ValueLifecycle gate-instrumented 7464 0 0x00000000 0 False 9.165 VF-002 PASS (custom listener ownership)
    gate-37 MoneyDecimal gate-instrumented 12716 0 0x00000000 0 False 10.234 NUM-001 PASS (tested invariants)
    gate-38 DatePickerBinding gate-instrumented 10476 0 0x00000000 0 False 9.238 CTRL-002 PASS
    gate-39 NodeTraversal gate-instrumented 2392 0 0x00000000 0 False 8.965 CTRL-003 PASS
    gate-40 RadioReadOnly gate-instrumented 10592 0 0x00000000 0 False 9.004 CTRL-006 PASS
    gate-41 ComboReadOnly gate-instrumented 14556 0 0x00000000 0 False 15.119 CTRL-007 PASS
    gate-42 CheckBoxReadOnly gate-instrumented 7488 0 0x00000000 0 False 15.373 CTRL-009 PASS
    gate-43 ValueChangedFlag gate-instrumented 4808 0 0x00000000 0 False 7.429 CTRL-013 PASS
    gate-44 ControlsFollowup gate-instrumented 2088 0 0x00000000 0 False 8.711 CTRL-CONTROLS-FOLLOWUP PASS
    gate-45 ChoiceAdapter gate-instrumented 1700 0 0x00000000 0 False 8.935 CTRL-015 PASS
    gate-46 BinderChoiceNull gate-instrumented 5156 0 0x00000000 0 False 9.248 CTRL-017 PASS
    gate-47 ChoiceNullLookup gate-instrumented 8268 0 0x00000000 0 False 9.054 CTRL-018 PASS
    gate-48 ChoiceNonNullSet gate-instrumented 8000 0 0x00000000 0 False 8.789 CTRL-019 PASS
    gate-49 Default gate-instrumented 18212 0 0x00000000 0 False 9.549 GUI-001 PASS

CTRL-080…090 remain NOT_RUN / PAUSED. Explicit architect release is required. Stopped after CTRL-079A.

---

## Reply CTRL-080

**DONE.** Baseline 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab. Verified production 85a4b1f8aeef5558e32430da1f6e2c7061f42cb8.

On a shown JInvTable with real ArrayDataSet and DSFXAdapter, synthetic mouse-armed same-row cancellation called a controlled rejecting converter. RED observed one original exception, zero commits and model writes, cursor 0, and a cell that remained editing with its editor attached. GREEN surfaces the same exception once, completes cancellation, detaches the editor, leaves the cursor at 0, and performs zero commits or model writes. Reentry plus F8 commits once to A. Positive mouse-armed cancellation, F8 and ENTER each commit once to A; Escape, replacement with an equal-valued distinct entity, removal and permutation produce zero commits/writes. Filter removal is in the cleanup path; registration count and native click/focus behavior were not instrumented.

Only JInvTextFieldTableCell and the existing TableEditRowIdentitySmoke changed. The existing cancellation teardown runs in finally, preserving both original-row guards and propagation of converter failures. No added instance state or allocations on the production path. Dedicated rejection assertions extend the existing runner mode.

Windows rerun (Java 25.0.1, JavaFX 25, IDEA Maven 3.9.16 offline): powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableEditRowIdentity -SettingsFile "D:\Java\.m2\settings.xml". Diagnostic runner copy records native JVM and outer exits separately in target/ctrl-080/matrix.csv. RED 1/1 on unchanged production, GREEN 0/0 in three fresh JVMs. TableEditing, TableCancel, EditorReentry, DataBinding, MoneyDecimal and LovDefaultValidation all 0/0. Maven -Pbuild compile, PowerShell parse and staged diff checks passed.


---

## Reply CTRL-081

**DONE.** Baseline 85a4b1f8aeef5558e32430da1f6e2c7061f42cb8. Verified production 3976625111c448f00f07837ca987da7da9a0a1d7.

Real shown JInvTable, DSFXAdapter.findRow and ProgressTaskExecutor with in-memory ArrayDataSet. Existing-row hit, miss, controlled swap exception after registration, and repeat hit delivered [true, false, true], two total swap attempts, one error dialog showing the original exception, and no success callback for the failed attempt. RED: four temporary adds, three matching removals, and two obsolete predicate calls from one later INSERT notification. GREEN: four adds, four removals with exact listener identities and zero obsolete predicate calls. Independent observer was notified once in both. Progress cancellation and actual SQL were not exercised.

Production only DSFXAdapter. The originating DataSet owns registration and removal; removal runs in finally, preserving the primary failure even if removal also fails. Progress work, existing search callback and SQL paths unchanged. No added instance state or successful-path object allocation.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchListener -SettingsFile "D:\Java\.m2\settings.xml". Java 25.0.1 / FX25, IDEA Maven 3.9.16 offline. Recorded instrumented JVM/runner exits: RED 1/1, GREEN 0/0 in three fresh JVMs; DataBinding, TableAdapterBulkClose, TableAdapterQueuedClose, TableAdapterClose all 0/0. Maven -Pbuild compile, PowerShell parse and diff check passed. Initial RED assertions also exposed the leak, then standalone fixture timed out because foreground fore-Th-Pool workers remained parked after Platform.exit (thread dump saved). Fixture now shuts down its own pool through ThreadPoolManager.shutdown without forcing JVM success. All first-attempt evidence and completed exits are retained under target/ctrl-081.


---

## Reply CTRL-082

**DONE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked production or probe changes.

Real shown JInvTable, DSFXAdapter.moveToLast, ProgressTaskExecutor modal nested loop, real ArrayDataSet with controlled in-memory swap and CountDownLatch release. The worker posted an FX action and waited, the FX action closed the adapter twice, then released the worker. This orders close before the next worker dereference without relying on unsynchronized visibility. No SQL invoked.

| Route | Swap calls | Worker count reads | Adapter navigation adds | Selected / cursor / explicit write requests | External navigation | Error dialog |
| --- | ---: | ---: | ---: | --- | --- | --- |
| Active | 2 | 3 | 2 | C / 2 / 1 | [2] | 0 |
| Close before first swap, paused in initial count | 0 | 1 | 1 | null / -1 / 0 | [] | 1 NPE, swappingData |
| Close during first swap, then return true | 1 | 1 | 1 | null / -1 / 0 | [] | 1 NPE, getLoadedRowCount |
| Close during second swap, after first progress update | 2 | 3 | 1 | null / -1 / 0 | [] | 1 NPE, getLoadedRowCount |
| Active cancel via progress button during first swap | 1 | 3 | 2 | C / 2 / 1 | [2] | 0 |
| Active controlled swap exception | 1 | 1 | 2 | C / -1 / 0 | [] | 1, original fixture message |

Count reads are instrumented getLoadedRowCount calls, not counts of painted progress updates. Close suppression from CTRL-076 held for navigation re-registration, selection and cursor writes. Close did not prevent an already entered in-memory swap from returning. The later mutable field reads caused three obsolete error dialogs. Active cancellation interrupted the latch and left the swap, with no second swap. It still selected C in this fixture. The separate active failure selection is recorded as observed; deciding its contract is outside this audit. Mutable dataSet reads offer no source-level guarantee without an ordering relation. Close before worker entry, exact cancellation task terminal ordering, server-side SQL, paint and production transaction effects remain UNKNOWN.

Reproduce using ignored target/ctrl-082/BulkBlockingAudit.java. Build classpath from target/classes plus target/ctrl-079a/original-dependencies.txt and run javac -cp <classpath> -d target/ctrl-082 target/ctrl-082/BulkBlockingAudit.java then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-082;<classpath>" BulkBlockingAudit. Java 25.0.1/FX 25. javac 0, actual direct JVM 0, no PowerShell probe runner or timeout. Full stdout/stderr and exit.txt under target/ctrl-082. A focused follow-up should define worker attachment and cancellation/error delivery separately, capture the originating attachment for work already accepted, and test preventing later obsolete swaps/progress calls. No claim of stopping an in-flight database operation.


---

## Reply CTRL-083

**BLOCKED / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked changes. Confirmed stale currency writes in JInvTextFieldCUR.showLOV, inherited by JInvCURTextField. Direct, F9 and JInvLOVButton routes ran against a shown real currency field with deferred providers A=USD and B=EUR, bidirectional curValue model, and distinct uppercase drafts.

All nine accepted retired completions wrote once and replaced the draft. A→B wrote B's EUR even though A completed. A→null wrote empty currency and null editor text with the genuine fallback provider in a fixture without a DB context. A→B→A wrote USD from the retired request. Direct callbacks reported true from A, and each stale F9/button acceptance generated one TAB and one focus request. All nine corresponding cancellations preserved draft and currency with zero writes/TAB, and UI routes requested focus once. Same-provider repeat produced one write on acceptance and none on cancellation. Both overlapping current requests and a pending request after two bound setter failures completed as accepted with original source; a same-value completion need not generate a second model change.

The base field attachment revision is private and its unbindLOV is final. There is no existing accessor for the generation to distinguish ABA and inherited unbind. Using super.showLOV would additionally change popup positioning, text selection/filter handling or error dispatch. Observing the writable property would define behavior for direct mutations and has different notification order from the base revision. A narrow follow-up contract would expose the existing attachment check to this currency subclass and leave popup and currency conversion semantics intact. Such a base change is outside CTRL-083 scope.

Ignored target/ctrl-083/CurrencyLovAudit.java, javac 0 and full direct JVM 0 with no outer probe runner. Classpath target/ctrl-083;target/classes;<target/ctrl-079a/original-dependencies.txt contents>, Java 25.0.1 and FX25. The first fixture run stopped at detach (exit 1) with TaskContext creation requiring a database session; its logs remain saved. The complete run uses a fixture BaseApp returning a null TaskContext and never opens the SQL-backed LOV. No production SQL, actual focus traversal or fallback choice-list behavior tested. No state/allocation change.


---

## Reply CTRL-084

**DONE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked edits.

Ignored target/ctrl-084/LaunchedBinderAudit.java and launched-binder.fxml launch a real shown SDI FXML controller through FXFormLauncher. The application fixture uses SDI, disables preference writes and supplies no database TaskContext. Its beforeInit sets the externally retained, real FXEntity through the protected controller seam; actual super.bindControls → Binder.bindTextField installs the converter binding on a stock TextField. The fixture asserts active two-way propagation, then veto and accepted close. Veto left one owner shown, zero callbacks and zero cleanup. Accepted close yielded owner-hidden → onCloseWindow → callback RET_CANCEL → worker cleanup-enter → deterministic FX release → cleanup-return, once each. Reopen succeeded with a fresh singleton owner and the same model.

After close, editing old control and then model yielded two events on each. After reopening, old edit, new edit and model edit yielded three matching events on all three observers. Explicit Bindings.unbindBidirectional(Object,Object) for the old control only left its own standalone event, plus one model update received by the fresh control. These counts show binding lifetime with intentional strong retention. They do not measure retention or prove a leak in ordinary forms. Source audit found the protected FXEntity construction seam and default per-controller wrapper, but no in-repo callers pooling and reusing the same wrapper across live form instances. External application reuse and automatic unlink ownership policy UNKNOWN. Real TaskContext close, MDI/WAIT and corporate forms not exercised. A future narrowly scoped fix needs a verified supported ownership contract for converter binding teardown.

Reproduce with javac -cp "target/classes;<target/ctrl-079a/original-dependencies.txt contents>" -d target/ctrl-084 target/ctrl-084/LaunchedBinderAudit.java, then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-084;target/classes;<deps>" LaunchedBinderAudit. Java 25.0.1/FX25. Completed javac and direct JVM exit 0, no outer runner. Initial fixture failed its first assertion with exit 1 because its beforeInit override had not assigned the fixture FXEntity; that output is still saved under target/ctrl-084. No additional state or allocations in production.


---

## Reply CTRL-085

**DONE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked changes.

Reused CTRL-084 real shown SDI FXFormLauncher and FXML, held external real FXEntity and a stock converter-bound TextField. Positive gate reran two successful launches, veto, accepted close/reopen and explicit unlink. Failure controller threw a sentinel immediately after super.bindControls successfully set the editor from the external entity. Observed bound:initial → inject → cancel → WINDOW_HIDDEN → onCloseWindow → one RET_CANCEL callback with original throwable identity → cleanup-enter → deterministic FX release → cleanup-return. The fresh singleton launched successfully afterwards; no late callback from its predecessor. The failure was injected before the later configControls phase.

The retained old control and model still propagated two ordered writes after cleanup. After reopening with the same model, old-control edit, fresh-control edit and model edit each reached all three observers in order, exactly three events each. This confirms retained binding after a real post-bind initialization failure for the intentionally shared FXEntity. Controller extension seams allow the fixture setup; actual corporate use of external shared wrappers and ownership of automatic unlink remain UNKNOWN. The fixture had no database TaskContext. No veto injected on the failing form, because that would change the failure recovery contract under study. MDI/WAIT, SQL and rollback untested. Small follow-up if caller ownership is established: exact teardown of only the launcher/controller-owned converter bindings after close and post-bind failure, with a separate policy for externally owned bindings.

Ignored target/ctrl-085/FailingLaunchedBinderAudit.java and launched-binder.fxml. javac -cp "target/classes;<target/ctrl-079a/original-dependencies.txt contents>" -d target/ctrl-085 target/ctrl-085/FailingLaunchedBinderAudit.java; java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-085;target/classes;<deps>" FailingLaunchedBinderAudit. Java 25.0.1/FX25, javac 0, actual JVM 0, no outer probe runner or timeout. Raw streams and exit.txt preserved. No production state/allocation delta.


---

## Reply CTRL-086

**NO_CHANGE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked edits.

Exercised actual super.bindControls in a shown controller graph. A legal initLabels override moved a stock TextField out and inserted a label plus another stock TextField. The later filter observed the fresh DFS graph in exact identity order (3 calls), ignored the removed field and bound the newly inserted one to the entity value. A pre-label snapshot omitted both inserted nodes. No-entity control observed zero getBindingFilter calls. Reusing an earlier list for binding loses this behavior. Moving the default label scan ahead of the override similarly misses graph mutations before super.initLabels. Controls retains the existing traversal exclusions, including composite control boundaries and ButtonBar handling.

Shown nested VBox/HBox graph, 24/120/480 groups each with JInvLabel, JInvTextField and stock TextField. Five warmup and nine measured batches of 100 calls, FX-thread ThreadMXBean allocated bytes, Oracle Java 25.0.1 / JavaFX 25+29, 1 GiB max heap. On immutable fixtures the isolated candidate produced identical control and label lists in DFS order. Median (range) per call, time in microseconds and allocation in bytes.

| Groups | Two traversals µs | Shared traversal buffer µs | Two traversals B | Shared traversal buffer B |
| ---: | --- | --- | --- | --- |
| 24 | 9.910 (9.779–10.296) | 7.020 (6.908–7.929) | 856 (856–856) | 1520 (1520–1522.7) |
| 120 | 87.039 (86.589–89.131) | 46.888 (46.250–52.632) | 4168 (4168–4168) | 7232 (7232–7232) |
| 480 | 386.160 (380.508–1089.788) | 204.061 (200.104–211.742) | 13544 (13544–13544) | 28568 (28568–28568) |

These are traversal-only measurements and include candidate result buffers. Full form initialization and retained heap were not measured. Faster traversal on an immutable graph does not establish equivalence at the controller hooks. This version also increases allocated bytes. No production optimization or persistent state.

Ignored source and raw data target/ctrl-086/TraversalAudit.java and audit.stdout. Compile with javac -cp "target/ctrl-084;target/classes;<deps>" -d target/ctrl-086 target/ctrl-086/TraversalAudit.java, then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-086;target/ctrl-084;target/classes;<deps>" TraversalAudit. Deps are the contents of target/ctrl-079a/original-dependencies.txt. Final javac and native JVM exits 0, no probe runner. First fixture compile exposed an invalid helper call, corrected to the existing protected formMode seam.


---

## Reply CTRL-087

**NO_CHANGE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked edits.

Actual AbstractBaseController.initLabels and an isolated per-call index ran in shown nested graphs. Both selected identical Label objects in the same order on the static fixture with duplicate field names and keys, pre-associated label and field, empty/null keys and missing matches. The index rechecks current label eligibility inside a bucket. A supported setLabel override changed an earlier unused label key during the first association. The actual method used that newly eligible label on the next field. The candidate selected a later label instead. A fresh key index cannot be assumed after arbitrary user setters/property listeners, so the measured improvement does not authorize changing production.

Five warmup and nine measurement batches of 12 invocations. Fixture state reset, construction and CSS/layout excluded. Includes the label traversal, matching, bindings and candidate index construction. FX-thread ThreadMXBean allocations, Oracle Java 25.0.1 / JavaFX 25+29, 1 GiB heap ceiling. Median (range) elapsed µs and bytes per invocation. N adds this many labels and fields plus one prebound pair.

| N | Existing µs | Index µs | Existing B | Index B |
| ---: | --- | --- | --- | --- |
| 20 | 63.558 (28.025–194.842) | 26.167 (22.758–45.250) | 7752 (7752–7752) | 5208 (5208–5221.3) |
| 100 | 209.733 (164.450–461.292) | 98.583 (63.683–160.983) | 27288 (25992–37054) | 13576 (13576–13593.3) |
| 400 | 1059.158 (1027.033–1177.300) | 200.367 (198.442–209.008) | 104312 (104312–104312) | 47208 (47208–47208) |

Small graph timing varied; dynamic mutation makes the tested candidate ineligible at every size. No retained-memory estimate or actual production saving. Ignored target/ctrl-087/LabelMatchingAudit.java and audit streams. javac -cp "target/ctrl-084;target/classes;<deps>" -d target/ctrl-087 target/ctrl-087/LabelMatchingAudit.java, then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-087;target/ctrl-084;target/classes;<deps>" LabelMatchingAudit, using target/ctrl-079a/original-dependencies.txt. Compile 0 and direct JVM 0, no outer probe runner.


---

## Reply CTRL-088

**DONE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked edits.

Shown fixed-cell-size virtualized JInvTable with real DSFXAdapter, production text editor and mark renderer. XXIDataSet subclass uses preloaded in-memory rows and emits genuine mark notifications, with mark/unmark writes handled in memory. The fixture fired the visible first-row CheckBox twice: one mark and one unmark reached only the original row, and the marker pseudoclass was observed on mark. Repeated first-row reentry armed the real mouse filter, used Escape and canceled. Each of 108 measured episodes invoked one active mouse handler, zero after cancellation, allocated zero new editors after warmup and wrote zero drafts. Across workloads, selection still identified original row 0.

Five warmup, nine measured batches of 12 operations. Oracle 25.0.1 / FX 25+29, 1 GiB max heap, elapsed wall µs and FX-thread allocated bytes per operation. N=200/2000, height=240/480 gives roughly 9/19 live rows. Scroll + refresh + synchronous layout cost much more than same-row reentry. Across the 108 measured operations, the text cell/value factory ran 981–990 times at height 240 and 2052 at 480. Mark-enabled ran an equal number of marker cell/value factory calls, with a fresh SimpleBooleanProperty per mark value factory hit. Counts tracked viewport height more closely than loaded N. The mark-enabled difference includes cell, checkbox, CSS and layout, so it cannot be attributed to the boolean property alone. Raw rows below are ordered by N, viewport, marker and workload; counts are text cells, text value reads, mark cells, mark value reads, editors and active mouse calls.

    N=200 height=240 liveRows=9 mark=false workload=reedit ops=108 us median=1628,375 range=1233,400..1816,750 B median=48684,7 range=48680,0..48754,0 counts=[0, 108, 0, 0, 0, 108]
    N=200 height=240 liveRows=10 mark=false workload=scroll-refresh ops=108 us median=3507,200 range=3211,283..3999,442 B median=611451,3 range=610569,3..614307,3 counts=[981, 981, 0, 0, 0, 0]
    N=200 height=240 liveRows=9 mark=true workload=reedit ops=108 us median=940,250 range=701,450..1290,533 B median=61680,0 range=61680,0..61680,0 counts=[0, 108, 0, 0, 0, 108]
    N=200 height=240 liveRows=10 mark=true workload=scroll-refresh ops=108 us median=4840,800 range=4112,725..5558,908 B median=1505722,0 range=1501382,7..1508860,0 counts=[981, 981, 981, 981, 0, 0]
    N=200 height=480 liveRows=19 mark=false workload=reedit ops=108 us median=462,183 range=357,458..556,350 B median=44904,0 range=44904,0..44904,0 counts=[0, 108, 0, 0, 0, 108]
    N=200 height=480 liveRows=19 mark=false workload=scroll-refresh ops=108 us median=2923,183 range=2225,225..3559,917 B median=1261513,3 range=1258777,3..1268857,3 counts=[2052, 2052, 0, 0, 0, 0]
    N=200 height=480 liveRows=19 mark=true workload=reedit ops=108 us median=395,775 range=362,933..641,925 B median=55520,0 range=55520,0..55520,0 counts=[0, 108, 0, 0, 0, 108]
    N=200 height=480 liveRows=19 mark=true workload=scroll-refresh ops=108 us median=6013,625 range=5411,033..6653,475 B median=3116513,3 range=3111386,0..3121749,3 counts=[2052, 2052, 2052, 2052, 0, 0]
    N=2000 height=240 liveRows=9 mark=false workload=reedit ops=108 us median=327,608 range=267,908..569,933 B median=43824,0 range=43824,0..44100,0 counts=[0, 108, 0, 0, 0, 108]
    N=2000 height=240 liveRows=9 mark=false workload=scroll-refresh ops=108 us median=1043,483 range=935,492..1430,475 B median=626366,7 range=625197,3..629178,0 counts=[990, 990, 0, 0, 0, 0]
    N=2000 height=240 liveRows=9 mark=true workload=reedit ops=108 us median=364,092 range=259,075..522,858 B median=54408,0 range=54406,0..54684,0 counts=[0, 108, 0, 0, 0, 108]
    N=2000 height=240 liveRows=9 mark=true workload=scroll-refresh ops=108 us median=2608,025 range=2316,967..3010,158 B median=1522560,0 range=1519864,0..1525204,0 counts=[990, 990, 990, 990, 0, 0]
    N=2000 height=480 liveRows=19 mark=false workload=reedit ops=108 us median=270,158 range=224,283..422,742 B median=43660,0 range=43648,0..43924,0 counts=[0, 108, 0, 0, 0, 108]
    N=2000 height=480 liveRows=19 mark=false workload=scroll-refresh ops=108 us median=2052,108 range=1592,883..3239,108 B median=1295560,0 range=1295092,7..1300304,0 counts=[2052, 2052, 0, 0, 0, 0]
    N=2000 height=480 liveRows=19 mark=true workload=reedit ops=108 us median=272,592 range=243,667..432,025 B median=53784,0 range=53760,0..54036,0 counts=[0, 108, 0, 0, 0, 108]
    N=2000 height=480 liveRows=19 mark=true workload=scroll-refresh ops=108 us median=4246,833 range=4036,492..5163,333 B median=3148246,7 range=3148040,0..3158005,3 counts=[2052, 2052, 2052, 2052, 0, 0]

Production StubObservableValue and StubCallbackValue are per-column proxies with a mutable row reference, each serving synchronous reads. The mark value factory uses separate snapshot objects and the renderer maintains row-level visual state. Sharing the marker value via a mutable proxy needs independent observer/notification equivalence proof. First follow-up candidate is isolated marker-only value factory cost against refresh/layout, then measure whether refresh-induced construction can be avoided with identical notification and editor behavior. No per-row cache or retained heap inference.

Ignored target/ctrl-088/CellReuseAudit.java and audit streams. javac -cp "target/classes;<deps>" -d target/ctrl-088 target/ctrl-088/CellReuseAudit.java, then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-088;target/classes;<deps>" CellReuseAudit. Deps from target/ctrl-079a/original-dependencies.txt. javac 0 and direct JVM 0, no probe runner. This fixture does not measure paint, SQL, or full-row mark-all behavior. No production state or allocation delta.


---

## Reply CTRL-089

**DONE / READ-ONLY.** Baseline and verified final production 3976625111c448f00f07837ca987da7da9a0a1d7. No tracked edits.

Shown JInvTable, real DSFXAdapter and ArrayDataSet AFTER EXECUTE events. Each burst posts all events in a single FX turn. A queue barrier runs after adapter deliveries and requests the next pulse; a public Scene post-layout pulse listener records elapsed time, FX-thread allocation, factories and layout dirty state. No arbitrary waits or paint claim. N=200/2000, viewport height=240/480 (9/19 visible live rows), burst 1/3/10/100, five warmup and nine measured single-burst samples per cell. Java 25.0.1 / FX25, 1 GiB heap ceiling. Ranges cover nine measurements; each numeric field reports median and range. Counts and allocation are per burst, with fixed fixture/pulse overhead included.

All ordinary measured bursts preserved row 0 selection and cursor with zero model writes. Refresh deliveries were exactly the burst size, but the same-turn calls shared one observed post-layout pulse and one 9- or 19-cell reconstruction for this fixture. Median queue drain was 0.094–0.156 ms for one notification and 3.072–4.101 ms for 100. Median elapsed to post-layout was 14.819–16.187 ms across the matrix. Allocation was approximately 0.604–0.630 MB at 9 rows and 1.269–1.295 MB at 19; largely viewport-driven in this range, not retained heap or SQL cost. No measured post-layout sample had a dirty table.

With active editor draft, interleaved cursor 1, AFTER EXECUTE, cursor 2 and two more AFTER EXECUTE events produced select 1 → refresh → select 2 → refresh → refresh. All three refreshes observed an active edit; after layout two starts, one cancel, zero commits/writes, current selection/cursor 2 and an editing position still present. An override can observe refresh order even when layout coalesces. Validator callbacks and rendering completion were not established. Preserve active delivery semantics pending a separate equivalence proof; first measure avoiding cell reconstruction while keeping observable event order.

    N=200 height=240 visible=9 burst=1 delivered=1 queue_us=156,400 (120,000..205,500) postlayout_us=15244,700 (11889,200..17525,100) fx_bytes=610680,000 (608952,000..613416,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=240 visible=9 burst=3 delivered=3 queue_us=243,200 (211,200..361,000) postlayout_us=14843,800 (13203,500..20678,300) fx_bytes=609680,000 (609368,000..615080,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=240 visible=9 burst=10 delivered=10 queue_us=609,900 (490,000..682,300) postlayout_us=15617,200 (13903,100..17326,100) fx_bytes=611232,000 (610824,000..624152,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=240 visible=9 burst=100 delivered=100 queue_us=3907,000 (3736,400..4197,000) postlayout_us=15735,100 (13714,900..16922,800) fx_bytes=629616,000 (629544,000..649536,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=480 visible=19 burst=1 delivered=1 queue_us=114,100 (100,500..314,400) postlayout_us=15017,300 (12938,300..17720,900) fx_bytes=1285128,000 (1283856,000..1292424,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=480 visible=19 burst=3 delivered=3 queue_us=196,200 (174,800..205,900) postlayout_us=15281,300 (13881,400..17446,800) fx_bytes=1284448,000 (1280624,000..1300616,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=480 visible=19 burst=10 delivered=10 queue_us=460,400 (446,400..522,200) postlayout_us=15655,900 (14969,200..17049,000) fx_bytes=1276608,000 (1275720,000..1306512,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=200 height=480 visible=19 burst=100 delivered=100 queue_us=4101,000 (3515,800..4267,100) postlayout_us=15137,700 (13685,500..18667,900) fx_bytes=1295328,000 (1294112,000..1332560,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=240 visible=9 burst=1 delivered=1 queue_us=93,600 (72,500..120,700) postlayout_us=15751,400 (14681,600..16846,900) fx_bytes=605600,000 (603480,000..607296,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=240 visible=9 burst=3 delivered=3 queue_us=179,900 (121,300..252,100) postlayout_us=15284,600 (12577,700..16986,300) fx_bytes=604208,000 (603680,000..609656,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=240 visible=9 burst=10 delivered=10 queue_us=542,600 (457,900..1276,900) postlayout_us=15614,000 (14302,500..17313,200) fx_bytes=605136,000 (605136,000..618464,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=240 visible=9 burst=100 delivered=100 queue_us=4011,100 (2809,500..5078,800) postlayout_us=15748,000 (14737,600..16986,200) fx_bytes=623856,000 (623856,000..643848,000) cells=9,000 (9,000..9,000) values=9,000 (9,000..9,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=480 visible=19 burst=1 delivered=1 queue_us=95,600 (78,900..118,700) postlayout_us=14819,400 (6949,400..17625,300) fx_bytes=1271152,000 (1270936,000..1276928,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=480 visible=19 burst=3 delivered=3 queue_us=179,000 (157,400..224,400) postlayout_us=16187,300 (13534,900..17230,800) fx_bytes=1271664,000 (1271352,000..1291344,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=480 visible=19 burst=10 delivered=10 queue_us=327,800 (262,700..534,500) postlayout_us=15714,400 (14521,000..16873,700) fx_bytes=1269160,000 (1269160,000..1299064,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    N=2000 height=480 visible=19 burst=100 delivered=100 queue_us=3071,600 (2893,400..3852,300) postlayout_us=15942,300 (13924,200..17010,300) fx_bytes=1287880,000 (1286968,000..1288552,000) cells=19,000 (19,000..19,000) values=19,000 (19,000..19,000) pulses=1,000 (1,000..1,000) layout_dirty=0
    edit interleave=[cursor:1, notify:true, cursor:2, notify:true, notify:true, selected:1, refresh:editing=true, selected:2, refresh:editing=true, refresh:editing=true] edits=2 cancels=1 commits=0 writes=0 selected=2 cursor=2 active=true sample=Sample[queueNanos=9891900, wallNanos=21292400, bytes=1915976, refresh=3, cells=9, values=10, pulses=1, needsLayout=false]

Ignored target/ctrl-089/RefreshPulseAudit.java, audit.stdout/stderr and exit.txt. javac -cp "target/classes;<deps>" -d target/ctrl-089 target/ctrl-089/RefreshPulseAudit.java, then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-089;target/classes;<deps>" RefreshPulseAudit, deps from target/ctrl-079a/original-dependencies.txt. Compile 0 and direct JVM 0, no outer probe runner or timeout. No production state/allocation changes.


---

## Reply CTRL-090

**DONE / READ-ONLY.** All 50 supported modes (49 named plus Default) reached their PASS marker and recorded immediate JVM and outer PowerShell exits 0/0. No timeout. Maven -Pbuild compile 0, PowerShell parse clean, git diff --check 0.

Batch baseline 70b139ed54d00c46b4c2ae597535d82ddbe5a2ab. Final verified production 3976625111c448f00f07837ca987da7da9a0a1d7. The only production edits in the fast-forward chain were JInvTextFieldTableCell in CTRL-080 and DSFXAdapter in CTRL-081, with their focused probe and runner changes. Clean tracked checkout and remote refs verified before publishing. The Java 25.0.1 / FX 25 Windows matrix used the scope-preserving diagnostic runner copy, with separate stdout/stderr, timestamp, PID, timeout and signed/hex child code in target/ctrl-090/matrix.csv. Original tracked probe assertions and Java invocation were used. No opt-in Robot or unresolved CTRL-014/034/CAL-TIME-001 tasks. Default omits the mode switch. CTRL-079 and CTRL-079A were not repeated.

| Task | Disposition | Verified result |
| --- | --- | --- |
| CTRL-079 | Accepted gate via CTRL-079A | Architect accepted 49/49 actual child/runner pairs. The initial SceneKeyLookup exit 1 remains UNKNOWN / NOT_REPRODUCED. |
| CTRL-080 | DONE | 85a4b1f8aeef5558e32430da1f6e2c7061f42cb8. Rejected conversion leaves zero commit/write, clears edit state, preserves original exception, valid reentry commits once. RED 1/1; GREEN 0/0 ×3. |
| CTRL-081 | DONE | 3976625111c448f00f07837ca987da7da9a0a1d7. Four owned registrations and four identical removals on GREEN; zero stale predicate calls. Original controlled error and independent listener preserved. RED 1/1 after explicit fixture pool teardown; GREEN 0/0 ×3. Initial fixture timeout and thread dump retained. |
| CTRL-082 | DONE / READ-ONLY | Three obsolete bulk worker NPE dialogs after close; no retired selection, cursor writes or navigation reattachment. Controlled cancellation/error scenarios recorded. |
| CTRL-083 | BLOCKED / READ-ONLY | Nine stale currency writes confirmed in direct/F9/button routes. Existing attachment epoch is private; safe reuse requires a separately scoped base-class contract. |
| CTRL-084 | DONE / READ-ONLY | Bidirectional converter binding survives normal SDI close with intentionally held external entity/control; confirmed explicit selective unlink. |
| CTRL-085 | DONE / READ-ONLY | Binding also survives real post-bind initialization failure; original error callback, cleanup, and singleton reopen observed. |
| CTRL-086 | NO_CHANGE | Shared traversal buffer failed equivalence with controller graph mutation and increased allocated bytes. |
| CTRL-087 | NO_CHANGE | Label index failed exact label identity when a setter changed a later key. |
| CTRL-088 | DONE / READ-ONLY | Refresh/layout created 981–2052 text cells and equal mark cells when enabled per 108 operations; steady first-row reentry created zero further editors. |
| CTRL-089 | DONE / READ-ONLY | 1/3/10/100 refresh deliveries stayed observable; same-turn burst produced one observed layout pulse and 9/19 reconstructed cells. |
| CTRL-090 | Final verification | See matrix and outcome above. |

Production state delta: zero additional persistent fields or eager objects across both fixes. Their normal paths introduce no new application object allocation. No performance change was published. CTRL-086 traversal-only at 480 groups measured 386.160 → 204.061 µs median and 13,544 → 28,568 B. CTRL-087 at 400 labels/fields measured 1059.158 → 200.367 µs and 104,312 → 47,208 B, but selected a different label in the mutation case. CTRL-088 at N=2000, 19 visible rows, scroll-refresh medians were 2.052/4.247 ms and 1.30/3.15 MB with mark disabled/enabled. CTRL-089 queue medians were 0.094–0.156 ms for a single event, 3.072–4.101 ms for 100, and 14.819–16.187 ms to post-layout across the matrix. Per-size ranges, workload counts and reproducible ignored fixtures are in Replies CTRL-086…089. Bytes count FX-thread allocations, not retained heap. Post-layout observation does not measure paint.

Independent Windows rerun from project root. Put IDEA Maven 3.9.16 on PATH; this machine used MAVEN_ARGS=-o and the corporate Maven settings. The official runner is given here; the recorded matrix used its diagnostic copy.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableEditRowIdentity -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchListener -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Recommended next scoped work, in order:

1. Currency LOV attachment identity, highest confirmed model risk. Authorize a minimal base attachment check reusable by JInvTextFieldCUR and RED/GREEN the nine stale write paths, including ABA.
2. Bulk worker lifetime after close. Separate already-entered fetch from subsequent obsolete access and stale error delivery; verify ordering and unchanged cancellation/selection semantics.
3. Establish supported Binder ownership with a real corporate caller sharing an FXEntity. Test successful close and post-bind failure before deciding any targeted unlink contract.
4. Measure refresh-induced cell reconstruction independently of notifications and mark-property allocation. Preserve cursor/selection order, edits and marker semantics before considering optimization.

Local regression and fixture results are evidence for the tested paths; independent acceptance and corporate SQL/transaction semantics, SDI forms with real TaskContext, MDI/WAIT, native input and actual focus/paint remain unverified. The original CTRL-079 exit cause remains unknown. Stop after CTRL-090.

Final CTRL-090 runner matrix. Columns are mode, probe output, elapsed seconds, JVM exit, runner exit and timeout.

    TableAdapterSearchListener | CTRL-081 PASS | 11.548 | 0 | 0 | False
    TableEditRowIdentity | CTRL-075 PASS | 9.597 | 0 | 0 | False
    TableAdapterBulkClose | CTRL-076 PASS | 9.346 | 0 | 0 | False
    TableAdapterQueuedClose | CTRL-077 PASS | 9.228 | 0 | 0 | False
    TextFieldLovDelayedCompletion | CTRL-078 PASS | 8.972 | 0 | 0 | False
    TableEditing | GUI-005 PASS | 8.983 | 0 | 0 | False
    TableCancel | GUI-006 PASS | 8.927 | 0 | 0 | False
    EditorReentry | GUI-007 PASS | 9.099 | 0 | 0 | False
    DataBinding | GUI-009 PASS | 9.619 | 0 | 0 | False
    TableAdapterClose | CTRL-051 PASS | 8.675 | 0 | 0 | False
    TableAdapterPagingClose | CTRL-065 PASS | 8.944 | 0 | 0 | False
    TextAreaLovDelayedCompletion | CTRL-062 PASS | 8.753 | 0 | 0 | False
    ExternalLovReadOnly | CTRL-061 PASS | 9.004 | 0 | 0 | False
    LovIntegration | CTRL-031 PASS | 8.723 | 0 | 0 | False
    LovDefaultValidation | CTRL-027 PASS | 8.6 | 0 | 0 | False
    TextAreaLovLifecycle | CTRL-050 PASS | 8.977 | 0 | 0 | False
    NodeTraversal | CTRL-003 PASS | 8.65 | 0 | 0 | False
    FormLifecycle | GUI-010 PASS (standalone production FXML/controller and SDI close) | 9.232 | 0 | 0 | False
    FormCancel | CTRL-022 PASS | 9.588 | 0 | 0 | False
    SingletonLifecycleMatrix | CTRL-035 PASS | 9.245 | 0 | 0 | False
    MoneyDecimal | NUM-001 PASS (tested invariants) | 9.848 | 0 | 0 | False
    TextAreaToolbarOwnership | CTRL-066 PASS | 8.764 | 0 | 0 | False
    WrapButtonOwnership | CTRL-055 PASS | 8.362 | 0 | 0 | False
    TabPaneSkinListeners | CTRL-054 PASS | 8.506 | 0 | 0 | False
    TextAreaSkinDisposal | CTRL-053 PASS | 8.785 | 0 | 0 | False
    ValidatorSubchanges | CTRL-052 PASS | 8.26 | 0 | 0 | False
    TextFieldSkinDisposal | CTRL-049 PASS | 8.828 | 0 | 0 | False
    LovBindingInterleaving | CTRL-045 PASS | 8.925 | 0 | 0 | False
    BoundLovSetter | CTRL-044 PASS | 8.558 | 0 | 0 | False
    WrapButtonDeferred | CTRL-043 PASS | 8.628 | 0 | 0 | False
    Editors | GUI-004 PASS | 8.821 | 0 | 0 | False
    SceneKeyLookup | CTRL-024 PASS | 8.155 | 0 | 0 | False
    LovListenerLifecycle | CTRL-026 PASS | 8.664 | 0 | 0 | False
    SingletonCloseVeto | CTRL-032 PASS | 8.829 | 0 | 0 | False
    ValidatorScopedUnbind | CTRL-033 PASS | 8.297 | 0 | 0 | False
    ValidatorMultiControl | CTRL-036 PASS | 8.676 | 0 | 0 | False
    TextFields | GUI-012 PASS (tested matrix) | 9.448 | 0 | 0 | False
    ValueFields | VF-001 PASS | 8.922 | 0 | 0 | False
    ValueLifecycle | VF-002 PASS (custom listener ownership) | 8.638 | 0 | 0 | False
    DatePickerBinding | CTRL-002 PASS | 8.452 | 0 | 0 | False
    RadioReadOnly | CTRL-006 PASS | 8.393 | 0 | 0 | False
    ComboReadOnly | CTRL-007 PASS | 14.437 | 0 | 0 | False
    CheckBoxReadOnly | CTRL-009 PASS | 14.48 | 0 | 0 | False
    ValueChangedFlag | CTRL-013 PASS | 7.136 | 0 | 0 | False
    ControlsFollowup | CTRL-CONTROLS-FOLLOWUP PASS | 8.378 | 0 | 0 | False
    ChoiceAdapter | CTRL-015 PASS | 8.248 | 0 | 0 | False
    BinderChoiceNull | CTRL-017 PASS | 8.541 | 0 | 0 | False
    ChoiceNullLookup | CTRL-018 PASS | 8.022 | 0 | 0 | False
    ChoiceNonNullSet | CTRL-019 PASS | 8.122 | 0 | 0 | False
    Default | GUI-001 PASS | 8.926 | 0 | 0 | False


---

## Reply CTRL-091

**DONE.** Baseline 3976625111c448f00f07837ca987da7da9a0a1d7. Verified production de95eefc66700425f46720f43119c74298adf0d4. Only JInvTextField and JInvTextFieldCUR production, plus the focused probe and mode.

Real shown currency field, model bound bidirectionally to curValue, deferred providers for direct/F9/button. All nine accepted retired completions wrote once on RED: replacement wrote EUR from B, detach cleared the value, ABA wrote USD from A. All nine now preserve the draft and model, report false with original A in direct mode and emit zero TAB in UI modes. Cancellation focus remains one in the UI routes. Same-provider, current accept/cancel, overlap, rejected bound set/unbind, programmatic updates and readOnly controls passed. An injectable default provider confirmed current conversion and default→explicit→default invalidation; the real internal provider identity was separately verified without opening a SQL choice list. Corporate currency lookup and actual TAB traversal remain untested.

The package-private final helper reads the existing epoch, including a distinct value before lazy listener creation. The currency callback captures actual provider and epoch, checks the epoch first to avoid stale fallback creation, and keeps skipFilter, text argument, conversion-before-curValue update, original source and standard cancellation. No new per-instance state and one callback per request as before.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -CurrencyLovDelayedCompletion -SettingsFile "D:\Java\.m2\settings.xml". Java 25.0.1/FX25; IDEA Maven offline. RED JVM/runner 1/1 on unchanged production; GREEN 0/0 on three fresh instrumented JVMs, plus unchanged official runner exit 0. TextFieldLovDelayedCompletion, TextAreaLovDelayedCompletion, ExternalLovReadOnly, LovBindingInterleaving, BoundLovSetter, LovIntegration, MoneyDecimal and ValueFields all 0/0. Maven -Pbuild compile, PowerShell parse and diff checks passed. Initial implementation compile failure was a raw generic type inference error before a JVM launched; preserved with all streams and exits in target/ctrl-091.


---

## Reply CTRL-092

**DONE.** Baseline de95eefc66700425f46720f43119c74298adf0d4. Verified production 8914be08e3399bed7fabbb55e016412a03da9e72. Only DSFXAdapter production plus the focused test and mode.

Shown JInvTable, actual progress service fixed worker and nested FX loop, real in-memory ArrayDataSet. The before-entry fixture occupied all worker slots and released them only after two closes. Further latch cases closed during initial count, first swap and second swap. RED gave 1 obsolete NPE dialog in each of the four cases. GREEN gave none; admitted worker total-count calls were 0/1/1/1 and swaps 0/0/1/2, respectively. All four retained null selection, cursor -1, zero explicit cursor requests, no EOF publication, one initial navigation registration, and one late notification to the independent listener. Active success still made two swaps, selected C/cursor 2 and published EOF. Active Cancel button made one swap, selected C/cursor 2 and left EOF false. A genuine controlled failure retained its original error dialog and original active selection/cursor behavior.

A volatile long attachment epoch is retired by the FX owner before listener teardown. The worker captures origin and epoch at launch; epoch read immediately before dataset work is its admission boundary. Blocking work already admitted can return. After observing retirement, the worker performs no later swaps or progress reports. Adapter EOF/cancellation and selection are published on FX in the existing queued delivery with a fresh ownership check; later cursor publication is independently guarded. No blocking locks, extra operation object, or transaction/SQL cancellation guarantee. One new long of instance state, one primitive capture in the existing callback. Genuine failures from admitted work still use the existing error path; delivery ownership is CTRL-094.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkWorkerClose -SettingsFile "D:\Java\.m2\settings.xml". Java 25.0.1/FX25. RED JVM/runner 1/1, three fresh GREEN 0/0 plus unchanged official runner 0. TableAdapterBulkClose, TableAdapterPagingClose, TableAdapterQueuedClose, TableAdapterClose, TableAdapterSearchListener, DataBinding and TableEditing all 0/0. Maven -Pbuild compile, PowerShell parse and diff check passed. Logs in target/ctrl-092. Corporate SQL and same-table rebinding remain outside scope.


---

## Reply CTRL-093

**DONE.** Baseline 8914be08e3399bed7fabbb55e016412a03da9e72. Verified production 60685aad5e7f564dffdf32e3327754ff333b5fc9. DSFXAdapter plus focused test and mode only.

Shown real table, in-memory ArrayDataSet, actual progress worker. RED produced one obsolete NPE each before entry, after the initial scan, during temporary registration, and after a swaps-more result. Three late INSERT notifications each invoked two obsolete predicate calls in registered scenarios. GREEN eliminated all four NPEs and all six obsolete predicate calls. Closed cases used 0/1/1/1/1 initial scans and 0/0/0/1/1 swaps for pre-entry, initial-scan, registration, swaps-more and last swap; registrations/removals were 0/0 for the first two and 1/1 exact identity for each later case. Independent listeners saw both late signals. The completed last-swap miss still delivered false once after retirement as before. Incomplete retired searches delivered no invented negative result. Active hit/miss/cancel retained true/false/false once, and active error retained its original message and zero result callbacks.

Search captures original Dataset and the CTRL-092 volatile epoch at launch. The worker checks before admissions and later reporting; the owned row listener checks before admitting a scan. Owned registrations are removed in finally from their origin, retaining primary exception and suppressed cleanup. Completed consumer values remain deliverable independently of table ownership. Generic error and no-consumer alerts retain existing policy for CTRL-094. No added instance state or normal listener allocation; captures origin/epoch and moves cancellation-state publication into the FX result delivery. In the no-consumer hit case this adds one FX callback for that state update. No blocking locks, dependencies, SQL, transaction or rebind policy changes.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchWorkerClose -SettingsFile "D:\Java\.m2\settings.xml". Java25/FX25, RED JVM/runner 1/1, three fresh GREEN 0/0, unchanged official runner 0. TableAdapterSearchListener, TableAdapterBulkWorkerClose, TableAdapterBulkClose, TableAdapterQueuedClose, DataBinding and TableAdapterClose all 0/0. Maven -Pbuild compile, PowerShell parse and diff check passed. Full exit/stream evidence target/ctrl-093.


---

## Reply CTRL-094

**DONE / READ-ONLY.** Baseline and verified final production 60685aad5e7f564dffdf32e3327754ff333b5fc9. No tracked edits.

Real progress window on worker-backed search and bulk, old and independent fresh shown tables, deterministic worker/FX barriers. Logger fixture checks original Throwable identity without changing error routing. The matrix below was collected with an offline BaseApp. An earlier run without the App exposed a fixture-only alert prerequisite; both runs and exit codes remain saved.

    ACTIVE_HIT swaps=0 timeline=[progress-show, consumer:true:freshShowing=true, progress-hidden] oldSel=B oldCursor=1 freshSel=fresh freshCursor=0
    ACTIVE_MISS_ALERT swaps=1 timeline=[progress-show, swap-enter, swap-return:false, dialog-shown, dialog-owner:old, progress-hidden, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    ACTIVE_ERROR swaps=1 timeline=[progress-show, swap-enter, swap-throw, progress-hidden, original-error-identity, dialog-shown, dialog-owner:other, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    ACTIVE_CANCEL swaps=1 timeline=[progress-show, swap-enter, cancel, swap-interrupt, swap-return:false, progress-hidden, consumer:false:freshShowing=true] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    RETIRED_EXTERNAL swaps=1 timeline=[progress-show, swap-enter, retired, swap-return:false, consumer:false:freshShowing=true, progress-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    RETIRED_ALERT swaps=1 timeline=[progress-show, swap-enter, retired, swap-return:false, dialog-shown, dialog-owner:old, progress-hidden, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    RETIRED_DETACHED_ALERT swaps=1 timeline=[progress-show, swap-enter, retired, swap-return:false, FX-error:java.lang.NullPointerException: Cannot invoke "javafx.scene.Scene.getWindow()" because the return value of "javafx.scene.control.TableView.getScene()" is null, progress-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    ERROR_BEFORE_RETIRE swaps=1 timeline=[progress-show, swap-enter, swap-throw, progress-hidden, retired, original-error-identity, dialog-shown, dialog-owner:other, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    ERROR_AFTER_RETIRE swaps=1 timeline=[progress-show, swap-enter, retired, swap-throw, progress-hidden, original-error-identity, dialog-shown, dialog-owner:other, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0
    BULK_ERROR_AFTER_RETIRE swaps=1 timeline=[progress-show, swap-enter, retired, swap-throw, progress-hidden, original-error-identity, dialog-shown, dialog-owner:other, dialog-hidden] oldSel=null oldCursor=-1 freshSel=fresh freshCursor=0

Progress WINDOW_HIDDEN marks teardown. Terminal SUCCEEDED/FAILED/CANCELLED routes follow the actual ProgressService handlers by source, but the task state property was not directly instrumented. Completion from a proven last swap still invokes the external consumer once when the table is retired and a separate caller is showing. The no-consumer path showed one stale information dialog owned by the old stage, or one FX NPE if the old table was removed from its scene. Active miss showed one information dialog normally. This is distinct from the four bulk and four search obsolete worker NPEs already fixed by CTRL-092/093. Before-retirement and after-retirement genuine worker exceptions, including bulk, each preserved the original error identity and showed one generic error dialog after progress teardown. Fresh selection and cursor remained unchanged. No corporate SQL failure, actual shutdown of a corporate form, or rollback/cancellation effect was tested.

In-repo no-consumer caller includes ChoiceFilterController filter-selection search. No evidence that the external Consumer<Boolean> must share the lifetime of the table. Suggested isolated next contract: gate only the table-owned no-consumer miss alert by captured attachment and scene/window validity on FX delivery, keep the independent consumer and genuine errors, and explicitly test old/fresh windows. Changes to generic progress error routing require a separate contract.

Reproduce with ignored target/ctrl-094/ProgressDeliveryAudit.java. javac -cp "target/classes;<deps>" -d target/ctrl-094 target/ctrl-094/ProgressDeliveryAudit.java, then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-094;target/classes;<deps>" ProgressDeliveryAudit, deps from target/ctrl-079a/original-dependencies.txt. Java 25.0.1/FX25. Compile and actual JVM 0, no probe runner. Captured FX errors above are observations, distinct from native process exit. No production state/allocation delta.


---

## Reply CTRL-095

**DONE / READ-ONLY.** Baseline and verified final production 60685aad5e7f564dffdf32e3327754ff333b5fc9. No tracked edits.

Isolated actual DSFXAdapter mark value factory on a shown JInvTable with 2000 preloaded in-memory IMarkable rows and 19 visible. Warmed workload prebuilt 1024 alternating mark inputs and stored each returned observable in an escaping sink. Java 25.0.1 / FX 25, 1 GiB heap, FX thread timing and ThreadMXBean bytes. Five warmup and nine measured batches of 131072 reads, median (range) per read.

| Factory | ns/read | B/read |
| --- | --- | --- |
| Production SimpleBooleanProperty snapshot | 15.655 (15.427–19.355) | 40 (40–40) |
| Per-read immutable snapshot | 12.315 (12.244–15.411) | 24 (24–24) |
| Two shared immutable constants | 10.810 (10.776–11.702) | 0 (0–0) |

Retained A/B properties were distinct, and a repeat read of A returned another property. Mutating A's detached property fired its independent observer once and neither changed B nor the row. Marking B in the in-memory Dataset changed new reads but neither its retained snapshot nor its observer. The actual renderer marked/unmarked A exactly once each and set the row pseudoclass on mark. In-memory descending permutation preserved row identity; B was selected and unmarked by its new index. Four individual mark/unmark writes. Bulk mark-all action and corporate mark SQL were not exercised. Both candidates match value snapshots; constants share identity and the immutable candidate drops writable property behavior, so neither demonstrates full compatibility. No shared mutable proxy.

At 19 factory values per observed refresh, isolated properties contribute about 760 B versus the earlier mark-enabled total 3.148 MB (about 0.024 percent) and about 0.041 percent of the 1.853 MB mark-enabled increase. Saving 16 B per read would remove about 304 B at that viewport. This extrapolates isolated allocations to the observed count; it does not measure retained heap or paint. Rank low. Prioritize renderer/layout reconstruction. Any narrow snapshot follow-up needs evidence about public writable/identity consumers, listener independence and mark/sort/selection parity.

Ignored target/ctrl-095/MarkerFactoryAudit.java and audit streams. Compile with javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-095 target/ctrl-095/MarkerFactoryAudit.java then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-095;target/ctrl-088;target/classes;<deps>" MarkerFactoryAudit. Deps from target/ctrl-079a/original-dependencies.txt. javac and JVM exit 0, no runner. No production state/allocation delta.


---

## Reply CTRL-096

**NO_CHANGE / READ-ONLY.** Baseline and verified final production 60685aad5e7f564dffdf32e3327754ff333b5fc9. No tracked edits.

Inspected JavaFX 25 TableView.refresh bytecode from the installed jar, and actual JInvTable/DSFXAdapter public refresh paths. Full refresh requests cell recreation; AFTER EXECUTE delivers the adapter refresh in a queued callback. DSFXAdapter.refreshRow uses same-index list replacement plus focus restoration, including for mark notifications. Row UPDATE also queues navigation. A new list, an in-place replacement and a property invalidation expose different list/selection/edit semantics. No private skin/VirtualFlow access.

Shown real JInvTable and DSFXAdapter, in-memory XXIDataSet fixture, 200/2000 loaded rows, 240/480 viewport, 1/4 text columns, marker off/on. Five warmup and nine measured samples per mode and configuration. Measures public post-layout pulse, FX thread allocated bytes and cell/value factories per single update. A value-factory snapshot of a plain string models a source that does not itself notify cells. Compare actual AFTER EXECUTE full refresh, actual refreshRow same-item replacement, a public extractor-generated UPDATE, and requestLayout. Mark is a plain in-memory value through the production factory/renderer. Cursor and selected identity stayed at the original row; measured updates made zero commits. Full data and ranges follow.

    N=200 height=240 C=1 mark=false mode=FULL postlayout-us=11785(9261..15888) FX-bytes=612592(610288..614872) cells=9(9..9) values=9(9..9) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=ROW_REPLACE postlayout-us=15075(3355..38415) FX-bytes=57072(57072..529360) cells=0(0..0) values=18(18..18) pulses=1(1..2) notice=0 text=9/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=EXTRACTOR postlayout-us=15247(14189..30646) FX-bytes=7464(7464..7464) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=14411(13586..14986) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=FULL postlayout-us=10168(8829..12753) FX-bytes=610680(608376..619000) cells=9(9..9) values=9(9..9) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=ROW_REPLACE postlayout-us=6616(3195..18035) FX-bytes=54896(54896..56168) cells=0(0..0) values=18(18..18) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=EXTRACTOR postlayout-us=14995(14722..15581) FX-bytes=7464(7464..7464) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=15259(14819..15546) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=FULL postlayout-us=16251(13139..35795) FX-bytes=1284160(1282720..1291344) cells=19(19..19) values=19(19..19) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=ROW_REPLACE postlayout-us=9076(7812..23346) FX-bytes=92016(92016..92328) cells=0(0..0) values=38(38..38) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=EXTRACTOR postlayout-us=14861(12986..16565) FX-bytes=8424(8424..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=14454(13365..15716) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=FULL postlayout-us=14945(12295..18182) FX-bytes=3550232(3545416..3600928) cells=76(76..76) values=76(76..76) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=ROW_REPLACE postlayout-us=6555(4990..35744) FX-bytes=269672(269672..270544) cells=0(0..0) values=152(152..152) pulses=1(1..2) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=EXTRACTOR postlayout-us=15290(14592..16019) FX-bytes=8424(8424..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=LAYOUT_ONLY postlayout-us=15444(13850..16383) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=FULL postlayout-us=30439(19872..35586) FX-bytes=5417888(5414696..5440816) cells=95(95..95) values=95(95..95) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=ROW_REPLACE postlayout-us=14775(8435..28395) FX-bytes=354856(354856..355640) cells=0(0..0) values=190(190..190) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=EXTRACTOR postlayout-us=14883(13327..15340) FX-bytes=8424(7512..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=5/9
    N=2000 height=480 C=4 mark=true mode=LAYOUT_ONLY postlayout-us=14498(13770..15198) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=5/9
    editor validation FULL preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor FULL draft=row-0 starts=2 cancels=1 validation=3 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE]
    editor validation ROW_REPLACE preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor ROW_REPLACE draft=no-editor starts=1 cancels=1 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE, REPLACE, REPLACE]
    editor validation EXTRACTOR preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor EXTRACTOR draft=no-editor starts=1 cancels=1 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[UPDATE, REPLACE, UPDATE]
    editor validation LAYOUT_ONLY preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor LAYOUT_ONLY draft=draft starts=1 cancels=0 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE]

At N=2000, 480 viewport, 4 text plus mark columns, full refresh allocated 5.418 MB median and created 95 cells. Row replacement allocated 0.355 MB, created zero cells and read 190 values, with correct target text and mark in 9/9; post-layout time was 30.439 ms versus 14.775 ms with overlapping ranges. Replacement emitted observable REPLACE and canceled the active draft without a replacement editor; full refresh canceled/restarted, showing model text in a new editor. Extractor UPDATE also canceled without a replacement editor and did not refresh the plain text snapshot (0/9). RequestLayout retained the draft but did not update snapshot text (0/9). The targeted paths did not deliver the AFTER EXECUTE refresh observer call. No equivalence for full refresh. Actual edit identity probe reopened a missing editor before testing rejected F8 (one original exception, zero commits), valid F8 (one commit) and armed same-index equal-valued distinct replacement (zero stale writes) in each mode. Counts are converter checks, not a full business validator matrix. Earlier diagnostic attempt exit 1 on a candidate because its generic text-field lookup selected a non-editor; its raw result is preserved. Final fixture identifies the actual editing TableCell graphic. CTRL-089 remains the navigation/refresh interleaving evidence.

Recommended next experiment: isolate one supported row-only mutation with a stated edit/notification contract, then compare the existing refreshRow route against an observable cell value that reports only that row. Existing refreshRow's lower allocation is useful evidence for that narrow workload; it is not a substitute for full refresh or its event order. No production changes, cache, paint or retained heap claim.

Ignored target/ctrl-096/RefreshTargetAudit.java. Reproduce with javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-096 target/ctrl-096/RefreshTargetAudit.java and java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-096;target/ctrl-088;target/classes;<deps>" RefreshTargetAudit, deps from target/ctrl-079a/original-dependencies.txt. Java 25.0.1 / FX25. Final javac 0 and native JVM 0; no outer probe runner. Raw attempts and exits preserved.


---

## Reply CTRL-097

**DONE / READ-ONLY.** All 53 supported modes (52 named plus Default), including the three new modes, recorded JVM and outer PowerShell exit 0/0 and PASS. No timeout. Maven -Pbuild compile 0, PowerShell parse clean and git diff --check 0.

Assignment a5503f36e34cabe1d2bf2e116a3bc3e9fac610a3. Baseline 3976625111c448f00f07837ca987da7da9a0a1d7, final verified production 60685aad5e7f564dffdf32e3327754ff333b5fc9. Only three fast-forward production commits. CTRL-091 scoped to JInvTextField and JInvTextFieldCUR. CTRL-092 and CTRL-093 scoped to DSFXAdapter. Each adds only its focused smoke and runner mode to tracked tests. CTRL-094…097 left production and tracked tests unchanged.

| Task | Disposition | Evidence |
| --- | --- | --- |
| CTRL-091 | DONE | de95eefc66700425f46720f43119c74298adf0d4. Nine stale currency paths plus default ABA guarded; zero stale text/model writes and accepted navigation. Existing epoch reused. |
| CTRL-092 | DONE | 8914be08e3399bed7fabbb55e016412a03da9e72. Four retired bulk NPE routes eliminated; active success, cancel, error and exact fetch admission checks. |
| CTRL-093 | DONE | 60685aad5e7f564dffdf32e3327754ff333b5fc9. Four retired search NPE routes and six obsolete predicate calls eliminated. Exact originating listener removal and completed last-swap result retained. |
| CTRL-094 | DONE / READ-ONLY | A no-consumer miss can show a stale old-owner dialog or throw FX NPE for a detached table. Completed external consumer and genuine pre/post-retirement errors retained. |
| CTRL-095 | DONE / READ-ONLY | Isolated production marker snapshot is 40 B/read, 15.655 ns median. At 19 reads, about 760 B of the earlier 3.148 MB marked refresh workload. |
| CTRL-096 | NO_CHANGE / READ-ONLY | Row replacement reduced allocations and cell creation but canceled without restarting the editor. Extractor UPDATE/layout-only left stale snapshot text. No tested replacement for full refresh. |
| CTRL-097 | Final verification | See status and complete exit matrix. |

For each implemented fix, tracked unchanged-production RED exited 1/1 (JVM/runner) on the intended assertion; three fresh instrumented GREEN JVMs and all scoped regressions exited 0/0, plus an unchanged official runner invocation exited 0. CTRL-091 first candidate compile failure (runner 1, no probe JVM) and CTRL-096 initial diagnostic failure were recorded and preserved. Final regression uses the faithful ignored copy of the final tracked runner with path resolution adjusted and immediate child exit recorded before the existing exit check. Java 25.0.1 / FX 25, Windows PowerShell 5.1, IDEA Maven 3.9.16 offline. Raw output, PID, both exits, timestamps and timeout markers in target/ctrl-097. No opt-in Robot, CTRL-014/034 or CAL-TIME-001. Default is a no-switch invocation. CTRL-079 initial exit incident remains UNKNOWN / NOT_REPRODUCED, with separate prior architect acceptance.

State and allocation delta: CTRL-091 adds no fields or request wrappers. CTRL-092 adds one volatile long per DSFXAdapter and primitive capture in the existing callback. CTRL-093 reuses it, adds no fields, and adds one FX callback in the no-consumer hit route to publish existing cancellation state on FX. No production cache or optimization commits. Retirement changes worker admission, not whether already-entered blocking work may return. No SQL cancellation or rollback guarantee.

Measurements and compatibility: CTRL-095 candidates measured 24 B/read for isolated immutable snapshots and 0 B/read for shared immutable constants. They change writability or identity; no production comparison or retained-memory estimate. CTRL-096 at 2000 rows, 480 viewport, 4 text columns plus mark measured full refresh 5.418 MB / 95 cells / 95 value calls, versus same-item row replacement 0.355 MB / 0 cells / 190 value calls, median per update. Median post-layout 30.439 vs 14.775 ms, with overlapping ranges. Observer delivery, list events, active editor identity and converter behavior prevent substituting one path for the other. Raw ranges and fixture commands in Replies CTRL-095/096. These measurements concern allocation and observable layout, not paint or retained heap.

Independent Windows commands from project root (IDEA Maven bin on PATH; local replay used MAVEN_ARGS=-o).

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -CurrencyLovDelayedCompletion -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkWorkerClose -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchWorkerClose -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Recommended next candidates in order:

1. Fix the reproducible detached-table search miss NPE and retired-owner dialog. Gate only the table-owned no-consumer FX action by the originating attachment and scene/window lifetime. Keep external Consumer delivery and genuine error handling.
2. Verify Binder ownership in a corporate form with an explicitly shared FXEntity. Require a supported cleanup contract before changing any close/post-bind-failure behavior.
3. Isolate a supported row-only update with a stated editor and mark notification contract. Test public observable updates for that surface before considering any full-refresh change; the measured allocation difference is large but broad replacement breaks behavior.
4. Keep marker snapshot optimization low priority. The isolated property cost accounts for about 0.024 percent of the marked refresh measurement.

Local tests do not establish production readiness. Corporate SQL/transaction behavior, real currency lookup, blocking server failure and cancel, actual focus and native input, form MDI/WAIT and real TaskContext remain separately unverified. Stop after CTRL-097.

Final runner matrix. Columns are mode, probe marker, elapsed seconds, native JVM exit, outer PowerShell exit and timeout.

    CurrencyLovDelayedCompletion | CTRL-091 PASS | 9.232 | 0 | 0 | False
    TableAdapterBulkWorkerClose | CTRL-092 PASS | 10.113 | 0 | 0 | False
    TableAdapterSearchWorkerClose | CTRL-093 PASS | 9.98 | 0 | 0 | False
    TableAdapterSearchListener | CTRL-081 PASS | 9.63 | 0 | 0 | False
    TableEditRowIdentity | CTRL-075 PASS | 9.971 | 0 | 0 | False
    TableAdapterBulkClose | CTRL-076 PASS | 9.359 | 0 | 0 | False
    TableAdapterQueuedClose | CTRL-077 PASS | 9.391 | 0 | 0 | False
    TextFieldLovDelayedCompletion | CTRL-078 PASS | 8.995 | 0 | 0 | False
    TableEditing | GUI-005 PASS | 9.193 | 0 | 0 | False
    TableCancel | GUI-006 PASS | 9.21 | 0 | 0 | False
    EditorReentry | GUI-007 PASS | 9.408 | 0 | 0 | False
    DataBinding | GUI-009 PASS | 10.696 | 0 | 0 | False
    TableAdapterClose | CTRL-051 PASS | 8.831 | 0 | 0 | False
    TableAdapterPagingClose | CTRL-065 PASS | 9.329 | 0 | 0 | False
    TextAreaLovDelayedCompletion | CTRL-062 PASS | 8.927 | 0 | 0 | False
    ExternalLovReadOnly | CTRL-061 PASS | 9.134 | 0 | 0 | False
    LovIntegration | CTRL-031 PASS | 8.718 | 0 | 0 | False
    BoundLovSetter | CTRL-044 PASS | 8.95 | 0 | 0 | False
    LovBindingInterleaving | CTRL-045 PASS | 9.216 | 0 | 0 | False
    MoneyDecimal | NUM-001 PASS (tested invariants) | 9.677 | 0 | 0 | False
    FormLifecycle | GUI-010 PASS (standalone production FXML/controller and SDI close) | 9.213 | 0 | 0 | False
    FormCancel | CTRL-022 PASS | 9.75 | 0 | 0 | False
    SingletonLifecycleMatrix | CTRL-035 PASS | 9.311 | 0 | 0 | False
    TextAreaToolbarOwnership | CTRL-066 PASS | 9.013 | 0 | 0 | False
    WrapButtonOwnership | CTRL-055 PASS | 8.704 | 0 | 0 | False
    TabPaneSkinListeners | CTRL-054 PASS | 8.896 | 0 | 0 | False
    TextAreaSkinDisposal | CTRL-053 PASS | 9.186 | 0 | 0 | False
    ValidatorSubchanges | CTRL-052 PASS | 8.756 | 0 | 0 | False
    TextAreaLovLifecycle | CTRL-050 PASS | 9.511 | 0 | 0 | False
    TextFieldSkinDisposal | CTRL-049 PASS | 9.244 | 0 | 0 | False
    WrapButtonDeferred | CTRL-043 PASS | 9.096 | 0 | 0 | False
    Editors | GUI-004 PASS | 9.958 | 0 | 0 | False
    SceneKeyLookup | CTRL-024 PASS | 8.67 | 0 | 0 | False
    LovListenerLifecycle | CTRL-026 PASS | 8.961 | 0 | 0 | False
    LovDefaultValidation | CTRL-027 PASS | 8.73 | 0 | 0 | False
    SingletonCloseVeto | CTRL-032 PASS | 8.924 | 0 | 0 | False
    ValidatorScopedUnbind | CTRL-033 PASS | 8.724 | 0 | 0 | False
    ValidatorMultiControl | CTRL-036 PASS | 8.942 | 0 | 0 | False
    TextFields | GUI-012 PASS (tested matrix) | 10.209 | 0 | 0 | False
    ValueFields | VF-001 PASS | 9.304 | 0 | 0 | False
    ValueLifecycle | VF-002 PASS (custom listener ownership) | 8.981 | 0 | 0 | False
    DatePickerBinding | CTRL-002 PASS | 8.962 | 0 | 0 | False
    NodeTraversal | CTRL-003 PASS | 8.889 | 0 | 0 | False
    RadioReadOnly | CTRL-006 PASS | 8.969 | 0 | 0 | False
    ComboReadOnly | CTRL-007 PASS | 15.128 | 0 | 0 | False
    CheckBoxReadOnly | CTRL-009 PASS | 15.133 | 0 | 0 | False
    ValueChangedFlag | CTRL-013 PASS | 7.647 | 0 | 0 | False
    ControlsFollowup | CTRL-CONTROLS-FOLLOWUP PASS | 9.325 | 0 | 0 | False
    ChoiceAdapter | CTRL-015 PASS | 9.042 | 0 | 0 | False
    BinderChoiceNull | CTRL-017 PASS | 8.889 | 0 | 0 | False
    ChoiceNullLookup | CTRL-018 PASS | 8.384 | 0 | 0 | False
    ChoiceNonNullSet | CTRL-019 PASS | 8.363 | 0 | 0 | False
    Default | GUI-001 PASS | 9.37 | 0 | 0 | False


---

## Reply CTRL-098

**DONE.** Baseline 60685aad5e7f564dffdf32e3327754ff333b5fc9. Verified production df95a931230b57e87e7bef4bfba6267c3e9a395d. DSFXAdapter only in production, plus new focused smoke and runner mode.

A real shown JInvTable and the actual search worker returned an admitted final miss at a deterministic barrier. RED recorded one stale old-owner alert after adapter retirement, one FX NPE after scene detachment, and one dialog each for a scene without a window, a reparented table, and a hidden launch window. GREEN gave zero alerts and zero FX errors across the five. Active miss still gave one alert with its original owner. Active hit gave true, active cancellation and the independent retired-owner consumer each received false once. Genuine active and retired search and bulk failures each retained original Throwable identity and exactly one error dialog. Fresh independent selection/cursor stayed unchanged. Incomplete retired search is covered by TableAdapterSearchWorkerClose.

The FX miss-only branch checks the existing attachment/revision after cancellation-state publication, then requires a scene belonging to the original shown window. No extra persistent fields or callback objects, only the launch-owner reference captured by existing closures. No change to genuine error routing, external consumers, progress service, SQL or transaction semantics. A separate cancellation-state reentry injection was not used; the code placement is after the observable publication.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchMissDelivery -SettingsFile "D:\Java\.m2\settings.xml". Java 25.0.1/FX25. RED JVM/runner 1/1, three fresh GREEN 0/0 plus unchanged official runner exit 0. SearchWorkerClose, SearchListener, BulkWorkerClose, QueuedClose, DataBinding and TableAdapterClose all 0/0. Maven -Pbuild compile, parse and diff check passed. The first implementation attempt passed the owner reference without guarding delivery and repeated the intended RED; preserved alongside all actual streams/exits under target/ctrl-098.


---

## Reply CTRL-099

**DONE / READ-ONLY.** Baseline and verified final production df95a931230b57e87e7bef4bfba6267c3e9a395d. No tracked edits.

DSFXAdapter.refreshRow queues a same-item list replacement selected by the index at delivery, then restores focus. markAction forwards an event index, not the row reference. A genuine AbstractDataSetBase.updateCurrentRow in the installed JInvCommon bytecode changes the list and fires UPDATE; DSFXAdapter queues positionRow on UPDATE. SQLDataSet.refreshCurrentRowFromDB(boolean, Consumer) can call updateCurrentRow; no SQL was run. In-repo row refresh callers reviewed; explicit full refresh, AFTER EXECUTE, toolbar-mode change and bulk mark have table-wide contracts. Single mark is already targeted and genuine row update uses the ObservableList. No supported row-only caller currently doing unnecessary full reconstruction was established.

Real shown table, real adapter, in-memory Dataset, plain marker state and production renderer. Deferred close/detach still produced A→A REPLACE; no NPE. Equal-distinct replacement, removal and permutation made the queued refresh operate on X, B and R199 respectively, with zero commits/writes. Mark notification similarly observed X after replacement while the actual mark stayed on A. Explicit index refresh and row-event ownership require separate contracts. Genuine UPDATE issued A→X then UPDATE and no extra synthetic refresh. Same-row and other-row targeted refresh canceled the draft in this fixture. F8 and ENTER committed A once; ENTER moved focus/selection/cursor to B; Escape and rejected conversion wrote zero; rejection delivered one IllegalArgumentException. Offscreen index 150 emitted REPLACE and kept selection/cursor A. Zero full refresh and zero cell factory calls across the matrix.

    SAME occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    CLOSED occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    DETACHED occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=0 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    EQUAL_REPLACE occupant=X selected=X focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[REPLACE:0:[A]->[X], enqueue-end, REPLACE:0:[X]->[X]]
    REMOVE occupant=B selected=B focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=54 full=0 log=[REMOVE:0:[A]->[], enqueue-end, REPLACE:0:[B]->[B]]
    PERMUTE occupant=R199 selected=A focus=199 cursor=199 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[PERMUTE, enqueue-end, REPLACE:0:[R199]->[R199]]
    OFFSCREEN occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:150:[R150]->[R150]]
    MARK occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=true markFirst=true cell=0 value=36 full=0 log=[mark:0, enqueue-end, REPLACE:0:[A]->[A]]
    MARK_REPLACE occupant=X selected=X focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=true markFirst=false cell=0 value=36 full=0 log=[mark:0, REPLACE:0:[A]->[X], enqueue-end, REPLACE:0:[X]->[X]]
    DATASET_UPDATE occupant=X selected=X focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[REPLACE:0:[A]->[X], dataset:UPDATE:0, enqueue-end]
    EDIT_SAME occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    EDIT_OTHER occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:1:[B]->[B]]
    EDIT_F8 occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[A] checks=1 a=draft x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    EDIT_ENTER occupant=A selected=B focus=1 cursor=1 editor=false draft=none commits=[A] checks=1 a=draft x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    EDIT_ESCAPE occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=0 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[enqueue-end, REPLACE:0:[A]->[A]]
    EDIT_REJECT occupant=A selected=A focus=0 cursor=0 editor=false draft=none commits=[] checks=1 a=row-0 x=equal-X markA=false markFirst=false cell=0 value=36 full=0 log=[error:IllegalArgumentException, enqueue-end, REPLACE:0:[A]->[A]]

Suggested separately authorized correctness work: guard table-owned deferred refresh against retired attachment, then agree whether mark notification invalidates only its original identity or may refresh its former slot. Preserve the explicitly index-based API unless its caller contract changes. Deterministic assertions should count late list events and use equal-valued distinct objects before/after permutation. These observations do not establish a wrong database write. Further production optimization has no qualifying caller here.

Compile ignored target/ctrl-099/RowRefreshAudit.java with javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-099, then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-099;target/ctrl-088;target/classes;<deps>" RowRefreshAudit (deps from target/ctrl-079a/original-dependencies.txt). Java 25.0.1/FX25, compile and native JVM 0, no runner. Local audit streams and dataset-bytecode.txt preserved. No production state/allocation changes.


---

## Reply CTRL-100

**NO_CHANGE.** Baseline and verified final production df95a931230b57e87e7bef4bfba6267c3e9a395d. CTRL-099 found no eligible row-only caller doing a full refresh. Actual mark publication already uses refreshRow and ordinary row UPDATE already replaces the list entry and queues navigation. Full/AFTER EXECUTE and bulk marker operations can touch multiple rows. No production edit or tracked probe.

Repeated the same shown JavaFX25 comparison as CTRL-096 on this SHA. Five warmups and nine single-update samples per configuration, FX ThreadMXBean bytes and elapsed to public post-layout callback. Identical rows, columns, viewport and marker inputs. At 2000 rows, height 480, four text plus marker columns, full refresh was 5,423,176 B median (5,413,832–5,446,136), 28,621 µs (22,008–36,987), 95 cells/95 values. Same-item replacement was 358,600 B (358,504–358,912), 15,128 µs (13,350–16,957), 0 cells/190 values. Both rendered the target text/mark 9/9. Replacement sent REPLACE, lost the AFTER EXECUTE refresh delivery and canceled the active editor without restarting it. Full refresh canceled/restarted from model text. Extractor and requestLayout did not render plain snapshot text. Thus the measured savings do not justify substituting for full refresh. Existing row-only retirement/identity observations are separate correctness candidates.

    N=200 height=240 C=1 mark=false mode=FULL postlayout-us=14885(12351..15877) FX-bytes=612016(610288..614752) cells=9(9..9) values=9(9..9) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=ROW_REPLACE postlayout-us=15356(11513..16191) FX-bytes=57072(57072..57384) cells=0(0..0) values=18(18..18) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=EXTRACTOR postlayout-us=15744(15465..16491) FX-bytes=7464(7464..7464) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=200 height=240 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=15541(14701..16771) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=FULL postlayout-us=16127(12717..17942) FX-bytes=610104(608376..612192) cells=9(9..9) values=9(9..9) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=ROW_REPLACE postlayout-us=15450(14778..16300) FX-bytes=54896(54896..56168) cells=0(0..0) values=18(18..18) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=EXTRACTOR postlayout-us=15443(14843..16343) FX-bytes=7464(7464..7464) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=240 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=15658(14664..16556) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=FULL postlayout-us=14807(11294..16915) FX-bytes=1284160(1282720..1291344) cells=19(19..19) values=19(19..19) pulses=1(1..1) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=ROW_REPLACE postlayout-us=15055(13951..17029) FX-bytes=92016(91560..92728) cells=0(0..0) values=38(38..38) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=EXTRACTOR postlayout-us=15914(14880..16332) FX-bytes=8424(8424..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=1 mark=false mode=LAYOUT_ONLY postlayout-us=15455(12938..16917) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=FULL postlayout-us=17236(13479..30584) FX-bytes=3563176(3561160..3601720) cells=76(76..76) values=76(76..76) pulses=1(1..2) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=ROW_REPLACE postlayout-us=15190(14227..16427) FX-bytes=273320(273320..273968) cells=0(0..0) values=152(152..152) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=EXTRACTOR postlayout-us=15724(14827..16303) FX-bytes=8424(8424..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=false mode=LAYOUT_ONLY postlayout-us=15656(14642..16410) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=FULL postlayout-us=28621(22008..36987) FX-bytes=5423176(5413832..5446136) cells=95(95..95) values=95(95..95) pulses=1(1..2) notice=9 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=ROW_REPLACE postlayout-us=15128(13350..16957) FX-bytes=358600(358504..358912) cells=0(0..0) values=190(190..190) pulses=1(1..1) notice=0 text=9/9 marks=9/9
    N=2000 height=480 C=4 mark=true mode=EXTRACTOR postlayout-us=15743(14902..16181) FX-bytes=8424(7512..8424) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=5/9
    N=2000 height=480 C=4 mark=true mode=LAYOUT_ONLY postlayout-us=15565(14248..16214) FX-bytes=968(968..968) cells=0(0..0) values=0(0..0) pulses=1(1..1) notice=0 text=0/9 marks=5/9
    editor validation FULL preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor FULL draft=row-0 starts=2 cancels=1 validation=3 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE]
    editor validation ROW_REPLACE preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor ROW_REPLACE draft=no-editor starts=1 cancels=1 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE, REPLACE, REPLACE]
    editor validation EXTRACTOR preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor EXTRACTOR draft=no-editor starts=1 cancels=1 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[UPDATE, REPLACE, UPDATE]
    editor validation LAYOUT_ONLY preexistingCommits=0 rejectedCommitDelta=0 errors=[java.lang.IllegalArgumentException: invalid draft]
    editor LAYOUT_ONLY draft=draft starts=1 cancels=0 validation=2 rejection=1 commits=1 staleWrite=false listSignals=[REPLACE]

Reproduce by compiling target/ctrl-096/RefreshTargetAudit.java with javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-100, then java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-100;target/ctrl-088;target/classes;<deps>" RefreshTargetAudit. Deps from target/ctrl-079a/original-dependencies.txt. Native compile/JVM 0; no outer probe runner. No production state/allocations changed; no paint or retained heap claim.


---

## Reply CTRL-101

**DONE / READ-ONLY.** Baseline and verified final production df95a931230b57e87e7bef4bfba6267c3e9a395d. No tracked edits.

Shown real JInvTable and DSFXAdapter reading production mark values/renderer. Single mark/unmark used actual markAction → deferred refreshRow. Bulk used actual markAll/unMarkAll → JInvParallelAction worker → queued full refresh. In-memory XXIDataSet overrides recorded logical writes, individual mark notifications and savePrev flags. Bulk override applies in-memory fields and emits no row notifications, so actual corporate bulk per-row notification cost is UNKNOWN. Both true/false flags reached the worker and no bulk logical writes ran on FX. Empty big table admitted zero bulk work. Visible marker and offscreen row states, stable selection/cursor/focus, equal-distinct reordered mark target and active editor were checked. Same/other-row marker updates canceled active draft in this fixture, zero commits.

Oracle Java 25.0.1/FX25, 1 GiB, FX allocation and elapsed to post-layout, five warmup and nine single samples per operation; 200/2000 loaded, 240/480 viewport, one text plus marker column. At 2000 / 480, single mark was 169,144 B median (166,816–169,832) and 15,671 µs (12,737–17,367), zero cells and one list notification. Bulk mark was 3,150,568 B (3,147,536–3,169,312) and 14,927 µs (10,268–18,241), 38 cells, one full refresh and 2000 worker writes. Post-layout timing overlaps; allocation delta predominantly includes viewport reconstruction, not marker snapshot cost alone. Totals9 below are across nine recorded samples, allocation and elapsed per operation.

    N=200 height=240 bulk=false mark=true us=15509(14280..17083) FX-bytes=98344(98264..98888) totals9 cells=0 values=324 full=0 notify=9 writes=9 list=9
    N=200 height=240 bulk=false mark=false us=15019(13421..16353) FX-bytes=98264(98264..98368) totals9 cells=0 values=324 full=0 notify=9 writes=9 list=9
    N=200 height=240 bulk=true mark=true us=15596(11907..26380) FX-bytes=1525680(1525224..1544720) totals9 cells=162 values=162 full=9 notify=0 writes=1800 list=0
    N=200 height=240 bulk=true mark=false us=14811(13179..19499) FX-bytes=1515896(1505592..1531104) totals9 cells=162 values=162 full=9 notify=0 writes=1800 list=0
    bulk savePrev values=[true, false] fxThreadWrites=0 focus=0
    N=200 height=480 bulk=false mark=true us=15303(11237..25720) FX-bytes=176200(175888..179304) totals9 cells=0 values=684 full=0 notify=9 writes=9 list=9
    N=200 height=480 bulk=false mark=false us=15361(4519..16479) FX-bytes=175864(175864..179064) totals9 cells=0 values=684 full=0 notify=9 writes=9 list=9
    N=200 height=480 bulk=true mark=true us=13493(11739..24431) FX-bytes=3176944(3171016..3190056) totals9 cells=342 values=342 full=9 notify=0 writes=1800 list=0
    N=200 height=480 bulk=true mark=false us=16751(12534..28465) FX-bytes=3156272(3150344..3268616) totals9 cells=342 values=342 full=9 notify=0 writes=1800 list=0
    bulk savePrev values=[true, false] fxThreadWrites=0 focus=0
    N=2000 height=240 bulk=false mark=true us=15543(14382..16477) FX-bytes=93976(93896..94608) totals9 cells=0 values=324 full=0 notify=9 writes=9 list=9
    N=2000 height=240 bulk=false mark=false us=15582(14863..16537) FX-bytes=93896(93896..94000) totals9 cells=0 values=324 full=0 notify=9 writes=9 list=9
    N=2000 height=240 bulk=true mark=true us=15278(9504..17474) FX-bytes=1501224(1501096..1511944) totals9 cells=162 values=162 full=9 notify=0 writes=18000 list=0
    N=2000 height=240 bulk=true mark=false us=15840(13561..18668) FX-bytes=1491304(1491304..1493848) totals9 cells=162 values=162 full=9 notify=0 writes=18000 list=0
    bulk savePrev values=[true, false] fxThreadWrites=0 focus=0
    N=2000 height=480 bulk=false mark=true us=15671(12737..17367) FX-bytes=169144(166816..169832) totals9 cells=0 values=684 full=0 notify=9 writes=9 list=9
    N=2000 height=480 bulk=false mark=false us=15467(14646..16952) FX-bytes=168992(166816..169720) totals9 cells=0 values=684 full=0 notify=9 writes=9 list=9
    N=2000 height=480 bulk=true mark=true us=14927(10268..18252) FX-bytes=3150568(3147536..3169312) totals9 cells=342 values=342 full=9 notify=0 writes=18000 list=0
    N=2000 height=480 bulk=true mark=false us=15179(11260..16854) FX-bytes=3130512(3127776..3136872) totals9 cells=342 values=342 full=9 notify=0 writes=18000 list=0
    bulk savePrev values=[true, false] fxThreadWrites=0 focus=0
    editor sameActive=false otherActive=false commits=0 duplicate-target=199 distinct=true bigEmptyBulkCalls=0
    close pending=true failure=false staleRefresh=1 bulkWrites=200 firstMark=true select=0 cursor=0 FXerrors=[]
    close pending=false failure=false staleRefresh=1 bulkWrites=200 firstMark=true select=0 cursor=0 FXerrors=[]
    close pending=true failure=true staleRefresh=0 bulkWrites=0 firstMark=false select=0 cursor=0 FXerrors=[java.lang.NullPointerException: Cannot invoke "javafx.scene.Scene.getWindow()" because the return value of "javafx.scene.control.TableView.getScene()" is null]
    active genuine error identity=1 dialogs=1 bulkWrites=0

Closing twice while the bulk worker was paused or after its successful result was queued still gave one retired full refresh and 200 already admitted writes, with unchanged selection/cursor. The detached error route produced one FX NPE from getScene().getWindow(), losing the original error delivery; active error logged the original Throwable identity and displayed once. Proposed first follow-up: explicitly scope table-owned bulk refresh lifetime and ensure genuine error dispatch with a neutral owner when its original table is detached, after agreement on the error contract. No claim of canceling admitted work or handling SQL rollback. Preserve existing snapshot semantics and notification order. Existing extractor/layout-only alternatives failed marker equivalence in CTRL-096/100, so no optimization proposed here.

Ignored target/ctrl-101/MarkLifecycleAudit.java, compile javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-101 and run java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-101;target/ctrl-088;target/classes;<deps>" MarkLifecycleAudit. Deps from target/ctrl-079a/original-dependencies.txt. Native compile/JVM 0; no outer runner. Logs record captured FX failure independently of process exit. No state/allocation changes, retained heap or paint inference.


---

## Reply CTRL-102

**DONE / READ-ONLY.** Baseline and verified final production df95a931230b57e87e7bef4bfba6267c3e9a395d. No tracked edits.

Reviewed repository ManageHelp.fxml and export/form layouts. Used a clearly synthetic shown nested SDI FXML fixture with 20/100/400 JInvTextFields and JInvLabels in nested groups and ScrollPane, one real JInvTable with a stock column and 40 preloaded rows, actual FXFormLauncher/AbstractBaseController/Binder/FXEntity. Repeated canonical property name is intentional and stresses duplicate matches and shared model, not a claim about typical corporate forms. Fresh model per launch; both directions asserted on actual bound field. Each size tested close veto once and every launch closed with one callback and worker cleanup before a fresh singleton launch. Fixture overrides license/offline initialization and preference persistence; real TaskContext, corporate forms, MDI/WAIT untested.

Java 25.0.1/FX25, five warmup and nine measured launches per size. FX-thread ThreadMXBean exact allocated bytes and wall times in µs, median(range). First stamp is a queued FX marker immediately before internalShow and FXML runs through the Initializable callback. Stage assembly ends at controller-init entry. init-entry-to-shown includes synchronous setup, showing-triggered controller hooks and initial CSS/layout work; bind/labels/config are nested observations, not additional totals. shown-to-layout is the public first post-layout pulse; no paint claim. Close includes normal close request and worker completion. Measurement stamps/map writes and incidental same-thread work in nested FX loops contribute some overhead. Fresh 400 process used 2 GiB; 20/100 process used 1 GiB, so avoid treating their timings as a controlled scaling ratio.

    N=20 phase=shown-to-layout us=90160(35319..121299) FXbytes=1888040(1879056..1932944)
    N=20 phase=close-to-cleanup-return us=130966(73256..215952) FXbytes=1014720(1006048..1046904)
    N=20 phase=labels us=805(241..3381) FXbytes=9848(9848..11952)
    N=20 phase=config-including-offline-table us=5578(2363..10659) FXbytes=88888(88864..100920)
    N=20 phase=bind-excluding-labels us=4314(2580..9241) FXbytes=131512(129592..134648)
    N=20 phase=first-layout-total us=323134(190471..435447) FXbytes=12898048(12859616..13204768)
    N=20 phase=FXML-through-initialize us=127725(83364..283226) FXbytes=5488728(5480832..5718976)
    N=20 phase=stage-assembly us=1813(628..24770) FXbytes=173048(173048..173048)
    N=20 phase=init-form-synchronous us=1036(411..3278) FXbytes=20264(20264..21768)
    N=20 phase=bind-including-labels us=6650(2822..11357) FXbytes=141360(139440..146600)
    N=20 phase=init-entry-to-shown us=84340(70035..126659) FXbytes=5342464(5326784..5380560)
    N=100 phase=shown-to-layout us=43219(27680..121802) FXbytes=3633688(3628224..3640904)
    N=100 phase=close-to-cleanup-return us=102868(67500..227361) FXbytes=1196576(1195800..1205008)
    N=100 phase=labels us=986(365..2540) FXbytes=48104(48104..48264)
    N=100 phase=config-including-offline-table us=3592(1448..8210) FXbytes=118184(118160..118616)
    N=100 phase=bind-excluding-labels us=5591(2499..11323) FXbytes=637120(633120..639520)
    N=100 phase=first-layout-total us=417710(197011..843641) FXbytes=48191592(48164024..48334536)
    N=100 phase=FXML-through-initialize us=235831(101433..496529) FXbytes=25180152(25164120..25243016)
    N=100 phase=stage-assembly us=940(495..1944) FXbytes=172992(172968..172992)
    N=100 phase=init-form-synchronous us=503(301..1123) FXbytes=20264(20264..20264)
    N=100 phase=bind-including-labels us=6231(3092..13863) FXbytes=685224(681224..687624)
    N=100 phase=init-entry-to-shown us=106617(63725..284442) FXbytes=19204680(19198712..19346712)
    N=400 phase=close-to-cleanup-return us=117398(85859..191237) FXbytes=1960632(1957320..2016256)
    N=400 phase=labels us=5190(3393..10225) FXbytes=192664(192664..192664)
    N=400 phase=config-including-offline-table us=15433(5506..30912) FXbytes=243888(243888..244432)
    N=400 phase=bind-excluding-labels us=16485(11103..128056) FXbytes=2651120(2651120..2652592)
    N=400 phase=first-layout-total us=704841(474576..1156252) FXbytes=180762936(180678000..181164000)
    N=400 phase=FXML-through-initialize us=392073(242025..726264) FXbytes=99046464(99028192..99299664)
    N=400 phase=stage-assembly us=851(565..1407) FXbytes=172992(172992..172992)
    N=400 phase=init-form-synchronous us=905(608..1396) FXbytes=20264(20264..20264)
    N=400 phase=bind-including-labels us=21676(15641..133099) FXbytes=2843784(2843784..2845256)
    N=400 phase=init-entry-to-shown us=224007(151330..378824) FXbytes=71547552(71459280..71767280)
    N=400 phase=shown-to-layout us=115219(71592..245199) FXbytes=10003440(9999368..10049568)

Largest 400-field allocation phases were FXML through initialization (99.05 MB), controller-init entry through shown (71.55 MB including binding/configuration and initial skin/CSS work), then shown through first layout (10.00 MB). Total 180.76 MB and 704.841 ms median. Inside the second interval, Binder excluding labels 2.65 MB, config 0.244 MB and label matching 0.193 MB. Do not add overlapping intervals. Source identifies persistent per-field RequiredState, several properties, and skin-owned ContextMenu, wrapper and overflow button, plus initially lazy LOV listener. Counts are not retained heap or per-class allocation. Smallest next experiment: compare equivalent stock versus framework field construction and instrument constructor versus first CSS/skin installation in the same novel one-control fixture; use an allocation profiler if attributing classes. Keep CTRL-086/087 rejected traversal/key indexing out of scope. Consider bind-side profiling only after those larger costs are understood. No GC-based leak conclusion.

Ignored target/ctrl-102/FormStartupAudit.java and generated startup-N.fxml. javac -cp "target/ctrl-084;target/classes;<deps>" -d target/ctrl-102 target/ctrl-102/FormStartupAudit.java; java -Xmx1024m --enable-native-access=ALL-UNNAMED -cp "target/ctrl-102;target/ctrl-084;target/classes;<deps>" FormStartupAudit 20 100; repeat with -Xmx2048m and argument 400. Deps from target/ctrl-079a/original-dependencies.txt. Final compile and direct native JVM exits 0, no probe runner. Preserved earlier fixture failures: ignored private FXML hook because controller implements Initializable, unsupported custom column preference naming/offline DB preference persistence, and 1 GiB heap exhaustion while the measurement history held closed controller graphs. Corrected fixture records only phase maps and uses offline preference saver. These failures do not establish application retention. Production state and allocation unchanged.


---

## Reply CTRL-103

**DONE / READ-ONLY.** All 54 supported modes (53 named plus Default) recorded JVM and outer PowerShell exit 0/0 and PASS. No timeout. Maven -Pbuild compile 0, PowerShell parse clean, git diff --check 0.

Assignment e41b3f45acb4f62800f521e0295bd4b5e314edde. Baseline 60685aad5e7f564dffdf32e3327754ff333b5fc9, final verified production df95a931230b57e87e7bef4bfba6267c3e9a395d. One isolated fast-forward production fix, DSFXAdapter only, plus focused smoke and official runner mapping. CTRL-099…103 left production and tracked tests unchanged. No force push or dependency changes.

| Task | Disposition | Verified result |
| --- | --- | --- |
| CTRL-098 | DONE | df95a931230b57e87e7bef4bfba6267c3e9a395d. Retired/no-scene/no-window/reparented/hidden search miss paths suppressed only for table-owned dialog. Active original-owner alert, external Consumer and genuine Throwable routing retained. RED 1/1, three fresh GREEN 0/0, unchanged official runner exit 0 and all six scoped regressions 0/0. |
| CTRL-099 | DONE / READ-ONLY | Deferred refreshRow still emits after retirement, and can refresh a new same-index occupant after replace/remove/permutation. Zero model writes in these tests. Actual single marker path and genuine row UPDATE already targeted; no qualifying row-only full refresh caller. |
| CTRL-100 | NO_CHANGE | Repeated cheaper row replacement differs in refresh delivery, list event and active edit lifecycle. No equivalent supported substitution or eligible caller. |
| CTRL-101 | DONE / READ-ONLY | Single mark targeted, actual parallel bulk mark does full refresh. Two close timings each gave a stale refresh. A detached-table bulk error lost original routing to an FX NPE; active original error identity and dialog retained. |
| CTRL-102 | DONE / READ-ONLY | Shown synthetic 20/100/400-field SDI FXML/Binder forms, post-layout and close/veto/reopen checked. Dominant phases were FXML, controller entry through shown, and first layout. No retained heap claim. |
| CTRL-103 | Final verification | See status and matrix below. |

CTRL-098 guards after FX cancellation-state publication. It adds no persistent state or wrapper allocation, only the launch Stage capture in existing closures. No transaction, generic progress/error or independent Consumer contract changes. Original RED and the first incomplete implementation attempt with unchanged visible failure are saved. CTRL-102 early fixture failures and harness memory pressure are preserved, then corrected in the ignored measurement fixture. None of these were dropped from the evidence. CTRL-079's original incident remains UNKNOWN / NOT_REPRODUCED; prior acceptance is separate.

Selected absolute measurements (full ranges and reproducibility in individual replies):

- CTRL-100 largest case (2000 rows, 480 viewport, four text columns plus mark): full refresh median 5,423,176 B and 28,621 µs, 95 cells; replacement median 358,600 B and 15,128 µs, zero cells, but edit/notification semantics differ. No production savings claimed.
- CTRL-101 (2000, 480, one text plus mark): single mark 169,144 B (166,816–169,832) and 15,671 µs (12,737–17,367), zero cells. Bulk mark 3,150,568 B (3,147,536–3,169,312) and 14,927 µs (10,268–18,241), 38 recreated cells, one full refresh, 2000 in-memory logical writes. No corporate bulk row notification claim.
- CTRL-102 first post-layout: 20 fields 323,134 µs and 12,898,048 B median; 100 fields 417,710 µs and 48,191,592 B; 400 fields 704,841 µs and 180,762,936 B. Different heap settings for the large fixture; timings are not a controlled scaling ratio. FX allocated bytes and post-layout, not retained bytes or paint.

Recommended next candidates in order:

1. Scope bulk mark worker and delivery ownership, including a genuine error after detachment. Preserve admitted operations and original error identity while guarding table-owned refresh; agree on error dialog ownership before editing.
2. Scope deferred refreshRow retirement and mark event identity separately. Prove original event/row identity or documented index ownership, with replace/remove/permutation and late list-observer assertions.
3. Split FXML construction, framework control construction and first skin/CSS installation in a matched offline form workload. Profile classes only after establishing exact phase costs.
4. Prove a narrow supported row-only visual invalidation contract before optimizing. Full refresh and AFTER EXECUTE remain as they are.

Independent Windows rerun from project root with IDEA Maven on PATH. This machine used MAVEN_ARGS=-o and its corporate cache.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterSearchMissDelivery -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Final regression uses a faithful diagnostic copy of the tracked runner, with path adjustments and immediate child exit recording before the original exit check; probes/arguments unchanged. Raw stdout/stderr, PID, timestamps, exits and timeout evidence in target/ctrl-103/matrix.csv and accompanying files. Java 25.0.1 / FX25, Windows PowerShell 5.1 and Maven 3.9.16. No opt-in Robot or unresolved CTRL-014/034/CAL-TIME-001. Default is the no-switch invocation. Local correctness is limited to tested paths; corporate SQL/transactions, real TaskContext/currency lookup, actual native input/focus and MDI/WAIT remain unverified. Stop after CTRL-103.

Final matrix. Mode, probe marker, wall seconds, JVM exit, outer PowerShell exit, timeout.

    TableAdapterSearchMissDelivery | CTRL-098 PASS | 14.318 | 0 | 0 | False
    CurrencyLovDelayedCompletion | CTRL-091 PASS | 11.757 | 0 | 0 | False
    TableAdapterBulkWorkerClose | CTRL-092 PASS | 15.359 | 0 | 0 | False
    TableAdapterSearchWorkerClose | CTRL-093 PASS | 15.098 | 0 | 0 | False
    TableAdapterSearchListener | CTRL-081 PASS | 12.315 | 0 | 0 | False
    TableEditRowIdentity | CTRL-075 PASS | 12.736 | 0 | 0 | False
    TableAdapterBulkClose | CTRL-076 PASS | 11.381 | 0 | 0 | False
    TableAdapterQueuedClose | CTRL-077 PASS | 13.631 | 0 | 0 | False
    TextFieldLovDelayedCompletion | CTRL-078 PASS | 10.804 | 0 | 0 | False
    TableEditing | GUI-005 PASS | 9.827 | 0 | 0 | False
    TableCancel | GUI-006 PASS | 10.385 | 0 | 0 | False
    EditorReentry | GUI-007 PASS | 11.167 | 0 | 0 | False
    DataBinding | GUI-009 PASS | 10.804 | 0 | 0 | False
    TableAdapterClose | CTRL-051 PASS | 10.83 | 0 | 0 | False
    TableAdapterPagingClose | CTRL-065 PASS | 10.665 | 0 | 0 | False
    TextAreaLovDelayedCompletion | CTRL-062 PASS | 10.46 | 0 | 0 | False
    ExternalLovReadOnly | CTRL-061 PASS | 11.373 | 0 | 0 | False
    LovIntegration | CTRL-031 PASS | 10.774 | 0 | 0 | False
    BoundLovSetter | CTRL-044 PASS | 10.447 | 0 | 0 | False
    LovBindingInterleaving | CTRL-045 PASS | 11.142 | 0 | 0 | False
    MoneyDecimal | NUM-001 PASS (tested invariants) | 14.579 | 0 | 0 | False
    FormLifecycle | GUI-010 PASS (standalone production FXML/controller and SDI close) | 12.234 | 0 | 0 | False
    FormCancel | CTRL-022 PASS | 15.382 | 0 | 0 | False
    SingletonLifecycleMatrix | CTRL-035 PASS | 13.112 | 0 | 0 | False
    TextAreaToolbarOwnership | CTRL-066 PASS | 17.628 | 0 | 0 | False
    WrapButtonOwnership | CTRL-055 PASS | 15.3 | 0 | 0 | False
    TabPaneSkinListeners | CTRL-054 PASS | 10.775 | 0 | 0 | False
    TextAreaSkinDisposal | CTRL-053 PASS | 10.492 | 0 | 0 | False
    ValidatorSubchanges | CTRL-052 PASS | 9.762 | 0 | 0 | False
    TextAreaLovLifecycle | CTRL-050 PASS | 10.334 | 0 | 0 | False
    TextFieldSkinDisposal | CTRL-049 PASS | 11.365 | 0 | 0 | False
    WrapButtonDeferred | CTRL-043 PASS | 11.296 | 0 | 0 | False
    Editors | GUI-004 PASS | 15.307 | 0 | 0 | False
    SceneKeyLookup | CTRL-024 PASS | 9.982 | 0 | 0 | False
    LovListenerLifecycle | CTRL-026 PASS | 15.714 | 0 | 0 | False
    LovDefaultValidation | CTRL-027 PASS | 12.388 | 0 | 0 | False
    SingletonCloseVeto | CTRL-032 PASS | 13.542 | 0 | 0 | False
    ValidatorScopedUnbind | CTRL-033 PASS | 10.304 | 0 | 0 | False
    ValidatorMultiControl | CTRL-036 PASS | 10.251 | 0 | 0 | False
    TextFields | GUI-012 PASS (tested matrix) | 10.972 | 0 | 0 | False
    ValueFields | VF-001 PASS | 11.078 | 0 | 0 | False
    ValueLifecycle | VF-002 PASS (custom listener ownership) | 10.548 | 0 | 0 | False
    DatePickerBinding | CTRL-002 PASS | 10.196 | 0 | 0 | False
    NodeTraversal | CTRL-003 PASS | 10.255 | 0 | 0 | False
    RadioReadOnly | CTRL-006 PASS | 12.316 | 0 | 0 | False
    ComboReadOnly | CTRL-007 PASS | 17.671 | 0 | 0 | False
    CheckBoxReadOnly | CTRL-009 PASS | 16.899 | 0 | 0 | False
    ValueChangedFlag | CTRL-013 PASS | 8.703 | 0 | 0 | False
    ControlsFollowup | CTRL-CONTROLS-FOLLOWUP PASS | 10.311 | 0 | 0 | False
    ChoiceAdapter | CTRL-015 PASS | 9.786 | 0 | 0 | False
    BinderChoiceNull | CTRL-017 PASS | 10.45 | 0 | 0 | False
    ChoiceNullLookup | CTRL-018 PASS | 10.583 | 0 | 0 | False
    ChoiceNonNullSet | CTRL-019 PASS | 9.991 | 0 | 0 | False
    Default | GUI-001 PASS | 11.338 | 0 | 0 | False


---

## Reply CTRL-104

**DONE.** Baseline df95a931230b57e87e7bef4bfba6267c3e9a395d. Verified production 17cabb0b11b7b414fab811bcd59650f02a483561. Only DSFXAdapter plus focused smoke and runner mode.

Actual shown table, JInvParallelAction and an in-memory XXIDataSet failure after the worker is admitted. Mark and unmark, active/retired/detached/hidden/reparented plus active success. Baseline delivered neither detached sentinel and raised one secondary FX NPE per direction. After the fix every genuine failure reached JInvErrorService exactly once with original Throwable identity, one dialog and zero secondary FX errors, writes or success refresh. Positive successes each mutated one in-memory row and delivered one refresh.

The invocation passes its launch Window through the existing action event path. Existing epoch and captured original Dataset check ownership at actual FX error delivery. Current shown launch window remains the context; otherwise the service receives null. DialogError currently leaves its native dialog owner unset even with a supplied context, so the probe checks the actual ownerless neutral dialog and Throwable identity; active context preservation also follows from the checked source path. The first baseline probe expected a native owner and was corrected before the recorded RED. No per-instance fields; one ActionEvent per admitted bulk invocation. No suppression, transaction or cancellation change.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkErrorDelivery -SettingsFile "D:\Java\.m2\settings.xml". Java 25.0.1/FX25. RED JVM/runner 1/1, three fresh GREEN 0/0, unchanged official exit 0. SearchMissDelivery, BulkWorkerClose, TableAdapterClose, DataBinding and QueuedClose all 0/0. Maven compile, PowerShell parse and diff check passed. Logs in target/ctrl-104; no corporate SQL.


---

## Reply CTRL-105

**DONE.** Baseline 17cabb0b11b7b414fab811bcd59650f02a483561. Verified production 72f92bab82063aa873af9d9086d03022dfe2a7d8. Only DSFXAdapter plus a focused mode extending the real mark worker smoke.

Mark and unmark through JInvParallelAction and real shown table. RED gave one stale full refresh in each of 12 routes: worker queued but not entered, closed during work, closed with successful refresh already queued, detached, hidden and reparented, both directions. GREEN gave zero obsolete refreshes and retained the one original logical write in every route. Repeated active operations each wrote/refreshed once, with savePrev true then false. Empty big table admitted zero operations. Active failure retained original identity and one dialog, zero refresh/writes. CTRL-104 errors remain covered independently.

Reuses launch owner, original Dataset and worker epoch at FX delivery, resets cached actions on close to release stale captured Dataset/owner controller references. An action already submitted is admitted even if its thread has not started; fixture kept that original behavior, without a new cancellation policy. No extra fields, action allocation, per-row state or queued callback compared with CTRL-104. No corporate SQL, rollback or same-table rebind claim.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkClose -SettingsFile "D:\Java\.m2\settings.xml". RED JVM/runner 1/1, three fresh GREEN 0/0 plus unchanged official runner 0. BulkMarkErrorDelivery, BulkWorkerClose, QueuedClose, TableAdapterClose and DataBinding all 0/0. Compile, PowerShell parse and diff check passed. Logs target/ctrl-105.


---

## Reply CTRL-106

**DONE.** Baseline 72f92bab82063aa873af9d9086d03022dfe2a7d8. Verified production 0982d2112b8f8020d16f917adaab77caee29005d. Only DSFXAdapter plus focused smoke and runner.

Shown real JInvTable/adapter and in-memory Dataset. RED observed one obsolete REPLACE for an explicitly queued refresh and one for mark-driven refresh after double close. A listener that closed during a legitimate REPLACE and advanced focus to 1 was overwritten back to 0. GREEN: zero late replacements, two independent marker notifications still observed, focus 1 preserved when listener closed, and the already admitted list event occurred once. Invalid index produced zero events; detached-but-live and offscreen were preserved. Equal-distinct replacement, removal and permutation still refreshed the delivery index X/B/R199. Same/other-row refresh canceled active drafts as before; F8/ENTER committed original A once, Escape and controlled rejection wrote zero, rejection delivered one error. No full refresh or foreign-row writes.

Epoch and origin guard existing FX callback before list access and after the synchronous replacement before focus. No scene requirement for active detached table, no persistent fields, no new queued callback or per-row state. Public index ownership, mark event semantics and transactions unchanged.

Windows rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterRowRefreshClose -SettingsFile "D:\Java\.m2\settings.xml". RED JVM/runner 1/1, three fresh GREEN 0/0 and unchanged official exit 0. QueuedClose, TableAdapterClose, PagingClose, EditRowIdentity, TableEditing, TableCancel, DataBinding and BulkMarkClose all 0/0. Maven compile, parse and diff passed. Logs target/ctrl-106. Corporate Dataset/SQL behavior remains untested.


---

## Reply CTRL-107

**DONE / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d.

Installed JInvCommon javap evidence: DataSetMarkEvent.getRow returns the exact row supplied with MARK_ROW/UNMARK_ROW and getIndex returns the original position; MARK_ALL/UNMARK_ALL/REFRESH carry null row and index -1. XXIDataSet.doMark mutates the actual IMarkable and then fires the event with that object. Adapter markAction forwards only the index, unlike the original event identity. No SQL invoked.

Shown in-memory table: independent observer received one event with source Dataset and exact A at index 0. Stable delivery replaced A→A and rendered checked/pseudoclass on A. Equal-distinct replacement and removal made the deferred visual event replace X→X and B→B without marking either. Permuting A from 0 to 1 made the delayed refresh operate on B, although the permutation itself let A display checked/pseudoclass at 1. Selection, focus and cursor followed A to 1. Offscreen R150 was marked and refreshed by original slot with visible rows unchanged. Zero commits or text/model writes and no foreign mark changes. This confirms identity loss in the rendering notification, distinct from database corruption.

Suggested smallest follow-up: separate entity-owned single-marker delivery from public index-based refreshRow, verify source and row identity at the original index, and define behavior when reorder moved the row before considering any lookup or broader visual fallback. Prove supported sort/filter/update routes already render moved rows before suppressing such a delivery. Bulk remains index -1. No scan/cache by assumption.

Ignored target/ctrl-107/MarkIdentityAudit.java, mark-bytecode.txt and raw streams. javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-107 then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-107;target/ctrl-088;target/classes;<deps>" MarkIdentityAudit. Deps from target/ctrl-079a/original-dependencies.txt. Native compile/JVM 0, no probe runner; no tracked edits or state/allocation changes.


---

## Reply PERF-001

**DONE / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No tracked edits.

Matched shown VBox/Scene and stylesheet, same text/font/width, explicit stock TextFieldSkin installation through public API before attachment. JInvTextField includes eager skin in its constructor. Stock bare constructor is a diagnostic phase only; comparable totals run through the same attachment, CSS, layout and first observable post-layout. Stock and framework differ functionally; this is not a feature-equivalence claim. Early framework skin, editing, subsequent in-memory LOV notification and readOnly passed. Immediate wrapper/menu semantics are further checked in PERF-003.

Fresh separate Java 25.0.1 / FX25+29 JVMs, both -Xms256m -Xmx1024m -XX:+UseG1GC, FX ThreadMXBean deltas, one first-use sample and five warmups/nine samples per N. Timings include public post-layout barrier; the explicitly timed CSS/layout phases also run before the pulse, no paint claim. Raw absolute values below by batch (µs and FX bytes, median/range). Control graphs released between samples; one Stage reused per process.

    kind=stock jdk=25.0.1+8-LTS-27 fx=25+29 heap=1073741824
    cold N=1 phase=constructor us=99337(99337..99337) FXbytes=3513064(3513064..3513064)
    cold N=1 phase=stock-explicit-skin us=251160(251160..251160) FXbytes=7689640(7689640..7689640)
    cold N=1 phase=setup us=12554(12554..12554) FXbytes=404184(404184..404184)
    cold N=1 phase=attach us=4839(4839..4839) FXbytes=139984(139984..139984)
    cold N=1 phase=applyCss us=15120(15120..15120) FXbytes=372792(372792..372792)
    cold N=1 phase=layout us=3730(3730..3730) FXbytes=35224(35224..35224)
    cold N=1 phase=post-layout us=17485(17485..17485) FXbytes=519080(519080..519080)
    cold N=1 phase=total us=404299(404299..404299) FXbytes=12674352(12674352..12674352)
    warm N=1 phase=constructor us=118(88..150) FXbytes=4008(4008..4008)
    warm N=1 phase=stock-explicit-skin us=1778(1508..2360) FXbytes=114952(114952..115096)
    warm N=1 phase=setup us=299(267..384) FXbytes=6832(6832..6832)
    warm N=1 phase=attach us=183(145..278) FXbytes=2664(2664..2664)
    warm N=1 phase=applyCss us=514(463..670) FXbytes=12112(12112..12112)
    warm N=1 phase=layout us=172(136..259) FXbytes=2104(2104..2808)
    warm N=1 phase=post-layout us=5079(4117..6097) FXbytes=11840(11840..11904)
    warm N=1 phase=total us=8326(6908..9375) FXbytes=154896(154896..155600)
    warm N=20 phase=constructor us=505(280..640) FXbytes=79552(79552..79552)
    warm N=20 phase=stock-explicit-skin us=22643(14377..25394) FXbytes=2173664(2173216..2175672)
    warm N=20 phase=setup us=1382(1075..2820) FXbytes=136032(128352..136992)
    warm N=20 phase=attach us=659(530..779) FXbytes=47160(47160..47160)
    warm N=20 phase=applyCss us=2835(2293..3687) FXbytes=236080(233200..236808)
    warm N=20 phase=layout us=831(504..1462) FXbytes=40136(38696..43600)
    warm N=20 phase=post-layout us=2577(1465..3773) FXbytes=98936(97856..99072)
    warm N=20 phase=total us=31783(21142..36139) FXbytes=2812560(2798416..2816312)
    warm N=100 phase=constructor us=648(327..1530) FXbytes=397632(397632..397632)
    warm N=100 phase=stock-explicit-skin us=36181(25251..66143) FXbytes=10748008(10745608..10752808)
    warm N=100 phase=setup us=3199(1593..5850) FXbytes=617632(617632..641632)
    warm N=100 phase=attach us=1743(830..2648) FXbytes=234160(234160..243472)
    warm N=100 phase=applyCss us=8759(5482..12015) FXbytes=1129840(1129488..1164720)
    warm N=100 phase=layout us=2242(1327..4530) FXbytes=191032(191032..193432)
    warm N=100 phase=post-layout us=5706(4693..18931) FXbytes=460736(460480..460864)
    warm N=100 phase=total us=66469(43280..95415) FXbytes=13779328(13776416..13845504)
    warm N=400 phase=constructor us=1131(599..21461) FXbytes=1590432(1590432..1604240)
    warm N=400 phase=stock-explicit-skin us=87955(51358..149787) FXbytes=42672656(42576008..42880008)
    warm N=400 phase=setup us=5339(3262..6855) FXbytes=2393632(2393632..2393696)
    warm N=400 phase=attach us=2737(2333..4667) FXbytes=934192(934192..934192)
    warm N=400 phase=applyCss us=13173(10763..15164) FXbytes=4440256(4427456..4478656)
    warm N=400 phase=layout us=4019(3150..5437) FXbytes=742792(707592..752536)
    warm N=400 phase=post-layout us=9298(7542..12355) FXbytes=1676960(1667328..1821056)
    warm N=400 phase=total us=125233(83829..190998) FXbytes=54438864(54297024..54850752)
    kind=framework jdk=25.0.1+8-LTS-27 fx=25+29 heap=1073741824
    cold N=1 phase=constructor us=562897(562897..562897) FXbytes=16391128(16391128..16391128)
    cold N=1 phase=stock-explicit-skin us=1(1..1) FXbytes=32(32..32)
    cold N=1 phase=setup us=15874(15874..15874) FXbytes=474936(474936..474936)
    cold N=1 phase=attach us=11035(11035..11035) FXbytes=349104(349104..349104)
    cold N=1 phase=applyCss us=97893(97893..97893) FXbytes=3284328(3284328..3284328)
    cold N=1 phase=layout us=17339(17339..17339) FXbytes=1368064(1368064..1368064)
    cold N=1 phase=post-layout us=22170(22170..22170) FXbytes=584536(584536..584536)
    cold N=1 phase=total us=727268(727268..727268) FXbytes=22452512(22452512..22452512)
    warm N=1 phase=constructor us=7510(5875..10068) FXbytes=239400(239400..239928)
    warm N=1 phase=stock-explicit-skin us=1(0..2) FXbytes=32(32..32)
    warm N=1 phase=setup us=740(600..1379) FXbytes=11624(11624..11624)
    warm N=1 phase=attach us=396(271..1083) FXbytes=11832(11832..12624)
    warm N=1 phase=applyCss us=4310(3996..7034) FXbytes=123520(123520..124896)
    warm N=1 phase=layout us=1544(702..1724) FXbytes=13520(13520..13832)
    warm N=1 phase=post-layout us=3483(2702..5395) FXbytes=31392(31392..31824)
    warm N=1 phase=total us=18644(14850..26414) FXbytes=432016(431704..433080)
    warm N=20 phase=constructor us=45602(34387..83875) FXbytes=4696808(4694176..4707080)
    warm N=20 phase=stock-explicit-skin us=0(0..0) FXbytes=32(32..32)
    warm N=20 phase=setup us=2176(901..4981) FXbytes=231872(227712..231872)
    warm N=20 phase=attach us=1091(580..1742) FXbytes=230520(230520..230520)
    warm N=20 phase=applyCss us=26642(14128..59362) FXbytes=2351552(2348096..2353536)
    warm N=20 phase=layout us=4526(3589..5884) FXbytes=268456(266536..269168)
    warm N=20 phase=post-layout us=24446(19145..34441) FXbytes=245664(245184..536072)
    warm N=20 phase=total us=111577(75544..158976) FXbytes=8025288(8013368..8317632)
    warm N=100 phase=constructor us=79874(55660..168952) FXbytes=23247112(23220008..23355536)
    warm N=100 phase=stock-explicit-skin us=0(0..0) FXbytes=32(32..32)
    warm N=100 phase=setup us=2855(1579..5854) FXbytes=1060032(1060032..1060192)
    warm N=100 phase=attach us=3088(1638..4032) FXbytes=1150960(1150928..1159136)
    warm N=100 phase=applyCss us=49504(33228..86701) FXbytes=11673728(11660656..11692656)
    warm N=100 phase=layout us=5462(3926..19511) FXbytes=1295832(1286232..1310232)
    warm N=100 phase=post-layout us=8608(6401..35736) FXbytes=1098992(1032592..1137360)
    warm N=100 phase=total us=142343(118422..273656) FXbytes=39514008(39411256..39707192)
    warm N=400 phase=constructor us=270393(117713..543728) FXbytes=92400392(92400008..92467912)
    warm N=400 phase=stock-explicit-skin us=0(0..0) FXbytes=32(32..32)
    warm N=400 phase=setup us=8229(4444..14838) FXbytes=4224032(4224032..4240032)
    warm N=400 phase=attach us=10177(5818..40020) FXbytes=4588560(4588560..4604960)
    warm N=400 phase=applyCss us=119893(68588..152559) FXbytes=46641856(46641856..46641856)
    warm N=400 phase=layout us=14184(9016..27940) FXbytes=5094792(5094792..5094792)
    warm N=400 phase=post-layout us=21748(14467..31203) FXbytes=4001360(4001360..4001816)
    warm N=400 phase=total us=441552(220071..762329) FXbytes=156951480(156951024..157034960)

At N=400 comparable totals were 54.439 MB / 125.233 ms stock and 156.951 MB / 441.552 ms framework. The ~102.5 MB difference here includes framework features and layout, not just the constructor. Class-level and retained sizes remain distinct. This is the selected fixture for subsequent tasks.

Compile javac -cp "target/classes;<deps>" -d target/perf-001 target/perf-001/FieldCostAudit.java. Run java -Xms256m -Xmx1024m -XX:+UseG1GC --enable-native-access=ALL-UNNAMED -cp "target/perf-001;target/classes;<deps>" FieldCostAudit stock, then repeat with framework. Deps from target/ctrl-079a/original-dependencies.txt. Initial fixture compile lacked AbstractLovBase.showChoiceList override; corrected in ignored fixture. Final compile and both native exits 0, no probe runner. No production state/allocation delta.


---

## Reply PERF-002

**DONE / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No tracked edits.

Exact FX ThreadMXBean attribution uses an observed subclass overriding only protected createDefaultSkin, delegating to the real unchanged factory and timing its nested call. The enclosing constructor still installs the skin and does all ordinary setup. The nested measure is creation, not subsequent setSkin install; the residual includes superclass, framework properties/RequiredState, bindings, keyboard, edit/popup configuration and installation. At N=400 nested creation was 75.45 MB of 92.23 MB exact constructor allocation (about 82 percent), consistent with the ordinary constructor's 92.40 MB baseline in PERF-001. Timing instrumentation is only attribution data. No subclass without skin is presented as equivalent.

Separate actual FieldCostAudit framework JVM with local JFR profile, same heap settings, N=400, includes first-use and warmed iterations. JDK reports the FX event thread as WindowsNativeRunloopThread. Filter 1532 jdk.ObjectAllocationSample events on that thread with JInvTextField constructor in stack. Estimated weights by allocated class and top four frames below. 862.72 MB nested skin-stack weight of 1256.20 MB total sampled constructor weight is an estimate for the whole run, not an exact attribution or retained amount. CSS selector/iterator and handler registration dominate these sampled stacks; CSS work is already triggered by construction even before explicit applyCss. Exact nesting and JFR estimates answer different questions. First-use kept separate for exact bench but included in sampled weights.

    n=20 constructor B=4696800(4686632..4707288) skin-creation B=3844480(3837192..3854968) constructor us=42640(34862..61603) skin-creation us=34163(28077..51461)
    n=100 constructor B=23199136(23174360..23251808) skin-creation B=18986064(18967736..19024376) constructor us=57052(47916..86763) skin-creation us=46688(39419..74921)
    n=400 constructor B=92227808(92169600..92324864) skin-creation B=75450104(75392000..75537664) constructor us=134572(119056..202325) skin-creation us=109062(98144..165665)
    constructor samples=1532 estimated weights sum=1256203240 nested skin constructor weight=862721736
    198751312 com.sun.javafx.css.FixedCapacitySet$Single$1
    133862576 [Ljava.lang.Object;
    77562128 java.util.HashMap$Node
    68073200 java.util.ArrayList
    53999680 java.util.AbstractList$ListItr
    198751312 [com.sun.javafx.css.FixedCapacitySet$Single.iterator, java.util.AbstractCollection.containsAll, com.sun.javafx.css.SelectorPartitioning.match, com.sun.javafx.css.StyleManager.findMatchingStyles]
    70150792 [java.util.HashMap.newNode, java.util.HashMap.putVal, java.util.HashMap.put, com.sun.javafx.event.EventHandlerManager.createGetCompositeEventHandler]
    53999680 [java.util.AbstractList.listIterator, java.util.AbstractList$SubList$1.<init>, java.util.AbstractList$SubList.listIterator, java.util.AbstractList.listIterator]
    53752352 [java.util.ArrayList.grow, java.util.ArrayList.addAll, com.sun.javafx.css.StyleManager.findMatchingStyles, javafx.scene.CssStyleHelper.createStyleHelper]
    43814568 [java.lang.invoke.DirectMethodHandle.allocateInstance, java.lang.invoke.DirectMethodHandle$Holder.newInvokeSpecial, java.lang.invoke.Invokers$Holder.linkToTargetMethod, javafx.scene.layout.Region.<init>]

Reproduce with javac -cp "target/perf-001;target/classes;<deps>" -d target/perf-002 target/perf-002/ConstructorAttribution.java. With the PERF-001 JVM flags and classpath adding target/perf-002, run ConstructorAttribution for exact nesting, then run FieldCostAudit framework 400 with -XX:StartFlightRecording=filename=target/perf-002/framework.jfr,settings=profile,dumponexit=true and decode with ConstructorAttribution target/perf-002/framework.jfr. Compilation, profiling and decoder native exits 0. Earlier decoder thread naming returned zero and was corrected from actual JFR metadata; logs preserved. Raw profile stays local. No production allocation delta or heap inference.


---

## Reply PERF-003

**DONE / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No tracked edits.

Real skin exposes wrapper and a populated ContextMenu before scene, eight default items and two framework-added entries in the population list. Both actual popup opens rebuilt defaults and called the custom callback after insertion of the custom item. Existing item object replacement is observed. Custom action and application context event each fired once; application/bound menu stayed through dispose and replacement while owned items were cleared. FXML load, later text binding, overflow on long text, external button hiding overflow/detaching wrapper child, queued wrapper action, and F9 active/readOnly control passed. Synthetic menu/action/key dispatch, not native input. A clear-before-open prototype demonstrates deferred initial items change immediate getItems behavior (8 versus 0); it is a compatibility falsifier, not an allocation candidate.

Warmed isolated components (5/9 batches ×100) on the same FX/JVM settings as PERF-001, exact bytes and ns per operation below. ContextMenu and overflow button construction are the larger isolated operations. These component experiments omit composing the entire skin, so their numbers do not add up to the full constructor. Constructor, applyCss and layout matched phase totals are in PERF-001; one repeated N=100 phase sample is included here. First-use from PERF-001 is separate.

    pre-scene defaults=8 custom-list=2, opens callbacks=2 external+custom=2 overflow=true F9=1
    defer-default-items counterexample baseline=8 prototype=0
    default-menu-repopulate n=100 ns/op=48821,0(42633,0..58161,0) B/op=11192,0(10968,6..11192,7)
    menu-container n=100 ns/op=107896,0(95294,0..130892,0) B/op=22376,0(22376,0..22458,1)
    wrapper-constructor n=100 ns/op=17908,0(11527,0..43468,0) B/op=7480,0(7480,0..7487,1)
    overflow-button-constructor n=100 ns/op=184516,0(111909,0..287031,0) B/op=34824,0(34760,0..34829,7)
    overflow-icon n=100 ns/op=8158,0(3231,0..10088,0) B/op=4128,0(4128,0..4128,0)
    matched single sample N=100 constructor=23914208 css=12287968 layout=1345760

Ranking for further work: overflow button and graphic, menu container, then population. Immediate node/menu availability, custom overrides and property listeners constrain deferral. Highest JFR weights were CSS/registration stacks, so don't attribute the entire skin delta to items alone. Wrapper/public getButton and subclass LOV contracts remain immediate. No compatible lazy implementation established.

Ignored target/perf-003/SkinPartAudit.java. javac -cp "target/perf-001;target/classes;<deps>" -d target/perf-003 then run SkinPartAudit with target/perf-003 added and PERF-001 flags. Final compile and JVM 0, no runner. Earlier fixture used nonexistent Event.setEventHandler helper and then missed JInvWrapButton's deferred bind; changed to public MenuItem handler and an FX pulse barrier. Earlier failure retained. No state/allocation changes in production.


---

## Reply PERF-004

**NO_CHANGE.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No production optimization or tracked edits.

Deferred initial menu population fails immediate getContextMenu/getItems contract (eight vs zero), wrapper/skin deferral conflicts with immediate public/FXML/subclass access, and ordinary popup rebuild changes observable item identity. No equivalent large candidate from PERF-001…003. The source also creates a temporary OR binding to obtain the initial editableOrLovEditable value, then binds a second OR expression. An isolated ignored operands experiment compared that initializer to a direct boolean read while preserving the actual final OR binding. Exact tracked control behavior for JInvTextField and JInvTextFieldCUR default/false/override changes, external null/live and immediate skin/menu passed; this is not a production candidate patch or complete compatibility proof.

Same Java/heap settings, five warmups/nine measurements, N=20/100/400, exact FX bytes and ns per batch. Operands and sink arrays allocated outside timing, feature activation measured separately. At 400, both paths implement default true, edit false, and ignores-editable true; initializer saves 86,400 B total, 216 B/control in this fixture, about 0.094 percent of comparable framework constructor bytes and 0.055 percent of full shown bytes. Extra first-use/component attribution remains PERF-001/003. The isolated binding win is too small to qualify for production given phase costs and remaining compatibility proof. No retained byte estimate.

    n=20 candidate=false setup ns=43900(40200..237500) B=9280(9280..9280) activate ns=75200(61500..187200) B=0(0..0)
    n=20 candidate=true setup ns=27900(20600..38800) B=4960(4960..4960) activate ns=5200(4800..16500) B=0(0..0)
    n=100 candidate=false setup ns=50400(43000..191000) B=46400(46400..46400) activate ns=29700(28300..45000) B=0(0..0)
    n=100 candidate=true setup ns=27800(22800..39100) B=24800(24800..25576) activate ns=24200(23300..32800) B=0(0..0)
    n=400 candidate=false setup ns=260800(232600..290800) B=185600(185600..185600) activate ns=179900(150700..203000) B=0(0..0)
    n=400 candidate=true setup ns=141100(124400..157900) B=99200(99200..99200) activate ns=118500(98800..138300) B=0(0..0)

Compile target/perf-004/BindingInitAudit.java with javac -cp "target/perf-001;target/classes;<deps>" -d target/perf-004 and run BindingInitAudit with the PERF-001 flags and target/perf-004 on the classpath. Native compile/JVM 0, no runner. Keep CSS-heavy skin construction and ownership as higher-priority investigation. No state or allocation delta in production.


---

## Reply PERF-005

**DONE / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No tracked edits.

Matched PERF-001 controls/JVM settings, independent JVMs stock/framework × N=20,100,400 × two repeats. Warmed four shown fields before stage-empty baseline. Each synthetic process hands off its verified PID to local jcmd GC.class_histogram after FX phase barriers: constructed (framework already skinned), explicit skin, shown/CSS/layout, detached with strong hold, disposed with strong hold, released field references. No -all option; full GC is diagnostic, not a reclamation guarantee. Histograms report shallow bytes of live objects and global increment versus the same process baseline. Shared CSS/icon/font/cached state can contribute, and no dominator analysis was performed. True retained heap UNKNOWN.

At N=400: shown stock 31,192,616 B midpoint (31,186,336–31,198,896), framework 76,392,164 B (76,389,752–76,394,576). At equivalent skin-only state stock 28,297,024 B (28,291,944–28,302,104), framework 53,699,040 B (53,693,984–53,704,096). Bare stock 1.48 MB is a separate phase. Framework shown had 400 fields (297,600 shallow B), 400 skins (80,000), 800 ContextMenus (243,200), 400 wrappers (275,200), 400 overflow buttons (275,200), 400 RequiredState (9,600), 3200 MenuItem (256,000). Stock shown had 400 fields (275,200), 400 skins (70,400), 400 ContextMenus (121,600). Counts are exact for these snapshots, not ownership/dominators.

Detached held and disposed held are separate. The sampled disposed stage retained the field objects but no counted skins/menu/wrapper/overflow classes. Released group counts initially remained in two N=100 follow-ups; after dropping the held Scene/Stage fixture, diagnostic GC cleared all 100 weak references in both. That demonstrates a bounded observation, not absence of leaks. A separate N=20 framework first use of overflow, menu opening and one LOV moved global histogram total from 25,544,512 to 26,132,784 B; combined state includes first-popup caches and is not per-feature retained size.

    stock, 20, constructed delta-median=65536 range=62456..68616
    stock, 20, skin delta-median=1405968 range=1403200..1408736
    stock, 20, shown delta-median=1548140 range=1541896..1554384
    stock, 20, detached-held delta-median=1444412 range=1429272..1459552
    stock, 20, disposed-held delta-median=216336 range=203992..228680
    stock, 20, released delta-median=216536 range=204192..228880
    stock, 100, constructed delta-median=362904 range=360872..364936
    stock, 100, skin delta-median=7068292 range=7066624..7069960
    stock, 100, shown delta-median=7769000 range=7765744..7772256
    stock, 100, detached-held delta-median=7640868 range=7618376..7663360
    stock, 100, disposed-held delta-median=1546844 range=1470776..1622912
    stock, 100, released delta-median=1546068 range=1470000..1622136
    stock, 400, constructed delta-median=1480516 range=1476856..1484176
    stock, 400, skin delta-median=28297024 range=28291944..28302104
    stock, 400, shown delta-median=31192616 range=31186336..31198896
    stock, 400, detached-held delta-median=31032528 range=31019632..31045424
    stock, 400, disposed-held delta-median=6357700 range=6344072..6371328
    stock, 400, released delta-median=6358048 range=6344392..6371704
    framework, 20, constructed delta-median=2677000 range=2674496..2679504
    framework, 20, skin delta-median=2677448 range=2674944..2679952
    framework, 20, shown delta-median=3787832 range=3782576..3793088
    framework, 20, detached-held delta-median=3599544 range=3579464..3619624
    framework, 20, disposed-held delta-median=616056 range=608728..623384
    framework, 20, released delta-median=616272 range=608744..623800
    framework, 100, constructed delta-median=13427920 range=13423864..13431976
    framework, 100, skin delta-median=13428368 range=13424312..13432424
    framework, 100, shown delta-median=19088796 range=19084600..19092992
    framework, 100, detached-held delta-median=18824388 range=18813008..18835768
    framework, 100, disposed-held delta-median=3786740 range=3767800..3805680
    framework, 100, released delta-median=3785392 range=3766480..3804304
    framework, 400, constructed delta-median=53698592 range=53693536..53703648
    framework, 400, skin delta-median=53699040 range=53693984..53704096
    framework, 400, shown delta-median=76392164 range=76389752..76394576
    framework, 400, detached-held delta-median=75867700 range=75844800..75890600
    framework, 400, disposed-held delta-median=15569736 range=15523600..15615872
    framework, 400, released delta-median=15567740 range=15521112..15614368

Follow-ups in order: document root/scene ownership across real close; attribute skin live graph with a controlled dominator tool if available; evaluate avoidable second ContextMenu/overflow only with compatibility tests. Do not infer Binder ownership from these roots.

Ignored target/perf-005/FieldHeapAudit.java, run.ps1, root-run.ps1, summarize.ps1 and local histograms. Compile javac -cp "target/perf-001;target/classes;<deps>" -d target/perf-005. Run the two scripts on Windows with installed JDK 25 and matching Maven-generated deps from target/ctrl-079a/original-dependencies.txt. All 15 synthetic JVM exits and each jcmd exit 0, no external probe runner. No raw dumps uploaded, no production delta.

Per-phase increment below is median of two independent runs with min/max in bytes.


---

## Reply PERF-006

**DONE / READ-ONLY.** All 57 supported modes (56 named plus Default) recorded native JVM and outer PowerShell exit 0/0 and PASS. No timeout. Maven -Pbuild compile 0, PowerShell parse clean, git diff --check 0.

Assignment ff9e2062810b87b93079a42b43ff4779c13e43e2. Package baseline df95a931230b57e87e7bef4bfba6267c3e9a395d, final verified production 0982d2112b8f8020d16f917adaab77caee29005d. Three isolated verified fast-forward fixes, all production changes limited to DSFXAdapter plus focused tracked smoke and runner changes. CTRL-107 and all PERF tasks left production and tracked tests unchanged. Prior packages retained. Independent acceptance of this package remains separate.

| Task | Disposition | Evidence |
| --- | --- | --- |
| CTRL-104 | DONE | 17cabb0b11b7b414fab811bcd59650f02a483561. Mark/unmark both preserve original Throwable and exactly one dialog on detached owner without secondary FX NPE. Existing neutral service context for retired/hidden/reparented; active success unchanged. |
| CTRL-105 | DONE | 72f92bab82063aa873af9d9086d03022dfe2a7d8. Zero stale full refreshes in 12 routes; admitted model work still completes, active refresh and true/false flags preserved. |
| CTRL-106 | DONE | 0982d2112b8f8020d16f917adaab77caee29005d. Explicit/mark late REPLACE suppressed after close; no focus restore after listener closes; live index behavior retained. |
| CTRL-107 | DONE / READ-ONLY | Single mark event carries original row identity, but queued visual refresh uses old index. Equal rows and permutation confirmed wrong-slot notification with zero foreign writes; A's moved mark rendered in tested permutation. |
| PERF-001 | DONE / READ-ONLY | Same shown text/font/width/CSS/layout lifecycle, distinct cold and warmed phases, eager stock skin installation counted and not compared as bare framework equivalent. |
| PERF-002 | DONE / READ-ONLY | Exact constructor and nested skin-creation counters plus local JFR stack attribution; CSS selector/iterator and handler registration dominate sampled constructor stacks. |
| PERF-003 | DONE / READ-ONLY | Isolated menu/wrapper/overflow/icon costs measured. Public immediate menu items, wrapper, custom callback, FXML/LOV/readOnly and replacement constraints verified. |
| PERF-004 | NO_CHANGE | Deferred menu incompatible; isolated boolean initializer variation saved 216 B/control, less than 0.1 percent of framework constructor. No qualifying change. |
| PERF-005 | DONE / READ-ONLY | jcmd live shallow histograms and bounded reference checks after root release. True retained heap UNKNOWN. |
| PERF-006 | Final verification | See status and full exit matrix. No optimization before/after claim. |

For each fix, same tracked assertions on unchanged baseline failed 1/1 JVM/runner; three fresh instrumented GREEN JVMs exited 0/0, unchanged official runner exited 0, scoped regressions 0/0. CTRL-104 initial probe expected a native dialog owner, corrected before final RED (DialogError leaves owner unset). Evidence remains saved. CTRL-104 adds no persistent state, allocates one ActionEvent per bulk invocation to capture launch owner. CTRL-105 reuses it, clears cached actions on close and adds no callback/fields. CTRL-106 captures origin/epoch in the existing callback with no new object count or per-row state. Admitted work can finish; nothing promises SQL cancellation, rollback or corporate transaction behavior.

Matched warm baseline at N=400, median per batch (full spreads in PERF-001):
- Stock bare constructor 1.590 MB of FX allocation. Explicit stock skin creation plus install 42.673 MB. Framework constructor including eager skin 92.400 MB; no direct bare comparison.
- Same shown lifecycle through post-layout: stock 54.439 MB / 125.233 ms (83.829–190.998); framework 156.951 MB / 441.552 ms (220.071–762.329). Framework explicit applyCss 46.642 MB, layout 5.095 MB. Wall time includes pulse overhead, not paint.
- PERF-002 nested skin creation measured 75.450 MB of 92.228 MB measured constructor (instrumented protected seam, includes creation only). JFR 1532 constructor samples, 1256.20 MB estimated weights for whole run and 862.72 MB nested skin weight. Sampling is not exact allocation or live heap; highest class weight CSS iterator 198.75 MB estimate.
- PERF-003 isolated median B per operation: overflow constructor 34,824, ContextMenu container 22,376, menu population 11,192, wrapper 7,480, icon 4,128. Do not sum these into full lifecycle.
- PERF-005 global incremental live shallow bytes at N=400 shown: 31,192,616 stock (31,186,336–31,198,896), 76,392,164 framework (76,389,752–76,394,576). Framework showed 800 ContextMenus, 400 wrappers, 400 overflow buttons and 400 RequiredState. Not dominator-retained sizes. N=100 extra synthetic root-drop case saw both groups' 100 weak refs clear after diagnostic GC, not proof of general absence of retention.

Recommended next work in order:

1. Formalize entity-owned marker delivery distinct from public refreshRow(index). Verify original reference in the old slot, supported permutation/filter/update rendering and exact focus/edit effects before changing the path.
2. Isolate the largest CSS-heavy skin construction stacks in a matched fixture with actual framework properties. Keep public eager skin/wrapper/menu access and behavior. Test CSS changes only under a separate exact visual and lifecycle contract.
3. Investigate second ContextMenu and overflow button live ownership using matched primary/subclass, LOV and custom-menu cases. Require immediate access, listener and geometry parity and quantified live delta before any candidate.
4. Check corporate Binder/TaskContext root ownership and close semantics separately. The synthetic histogram phase and deliberate hold do not certify real forms or app lifetimes.
5. Leave sub-0.1-percent temporary binding savings out of production unless a future larger change establishes compatibility and benefit.

Independent Windows reruns from repo root, IDEA Maven on PATH; local settings path D:\Java\.m2\settings.xml and MAVEN_ARGS=-o.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkErrorDelivery -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkClose -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterRowRefreshClose -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Final regression is a faithful diagnostic copy of tracked runner with path adjustments and immediate child exit capture before the original exit check. Original Java invocation and assertions unchanged. Separate output, PID, timestamps and both process exits in target/perf-006. Oracle Java25.0.1 / FX25+29, Windows PowerShell 5.1, Maven 3.9.16. No opt-in Robot or CTRL-014/034/CAL-TIME-001. Default has no switch. Original CTRL-079 failure remains UNKNOWN / NOT_REPRODUCED. No certification of actual corporate SQL, TaskContext, MDI/WAIT, native input, display paint or retained heap. Stop after PERF-006.

Final matrix. Mode, probe result, wall seconds, native JVM exit, outer PowerShell exit, timeout.

    TableAdapterBulkMarkErrorDelivery | CTRL-104 PASS | 15.098 | 0 | 0 | False
    TableAdapterBulkMarkClose | CTRL-105 PASS | 14.094 | 0 | 0 | False
    TableAdapterRowRefreshClose | CTRL-106 PASS | 17.07 | 0 | 0 | False
    TableAdapterSearchMissDelivery | CTRL-098 PASS | 16.579 | 0 | 0 | False
    CurrencyLovDelayedCompletion | CTRL-091 PASS | 12.63 | 0 | 0 | False
    TableAdapterBulkWorkerClose | CTRL-092 PASS | 14.839 | 0 | 0 | False
    TableAdapterSearchWorkerClose | CTRL-093 PASS | 14.069 | 0 | 0 | False
    TableAdapterSearchListener | CTRL-081 PASS | 12.807 | 0 | 0 | False
    TableEditRowIdentity | CTRL-075 PASS | 13.862 | 0 | 0 | False
    TableAdapterBulkClose | CTRL-076 PASS | 11.386 | 0 | 0 | False
    TableAdapterQueuedClose | CTRL-077 PASS | 10.792 | 0 | 0 | False
    TextFieldLovDelayedCompletion | CTRL-078 PASS | 10.362 | 0 | 0 | False
    TableEditing | GUI-005 PASS | 11.031 | 0 | 0 | False
    TableCancel | GUI-006 PASS | 14.117 | 0 | 0 | False
    EditorReentry | GUI-007 PASS | 12.351 | 0 | 0 | False
    DataBinding | GUI-009 PASS | 12.636 | 0 | 0 | False
    TableAdapterClose | CTRL-051 PASS | 12.214 | 0 | 0 | False
    TableAdapterPagingClose | CTRL-065 PASS | 12.722 | 0 | 0 | False
    TextFieldSkinDisposal | CTRL-049 PASS | 13.472 | 0 | 0 | False
    TextFields | GUI-012 PASS (tested matrix) | 13.691 | 0 | 0 | False
    TextAreaLovDelayedCompletion | CTRL-062 PASS | 14.462 | 0 | 0 | False
    ExternalLovReadOnly | CTRL-061 PASS | 11.553 | 0 | 0 | False
    LovIntegration | CTRL-031 PASS | 13.449 | 0 | 0 | False
    BoundLovSetter | CTRL-044 PASS | 11.734 | 0 | 0 | False
    LovBindingInterleaving | CTRL-045 PASS | 11.473 | 0 | 0 | False
    WrapButtonOwnership | CTRL-055 PASS | 10.624 | 0 | 0 | False
    MoneyDecimal | NUM-001 PASS (tested invariants) | 11.842 | 0 | 0 | False
    FormLifecycle | GUI-010 PASS (standalone production FXML/controller and SDI close) | 12.185 | 0 | 0 | False
    FormCancel | CTRL-022 PASS | 12.041 | 0 | 0 | False
    SingletonLifecycleMatrix | CTRL-035 PASS | 11.448 | 0 | 0 | False
    TextAreaToolbarOwnership | CTRL-066 PASS | 11.203 | 0 | 0 | False
    TabPaneSkinListeners | CTRL-054 PASS | 10.879 | 0 | 0 | False
    TextAreaSkinDisposal | CTRL-053 PASS | 11.139 | 0 | 0 | False
    ValidatorSubchanges | CTRL-052 PASS | 10.037 | 0 | 0 | False
    TextAreaLovLifecycle | CTRL-050 PASS | 11.601 | 0 | 0 | False
    WrapButtonDeferred | CTRL-043 PASS | 10.778 | 0 | 0 | False
    Editors | GUI-004 PASS | 10.716 | 0 | 0 | False
    SceneKeyLookup | CTRL-024 PASS | 10.313 | 0 | 0 | False
    LovListenerLifecycle | CTRL-026 PASS | 11.607 | 0 | 0 | False
    LovDefaultValidation | CTRL-027 PASS | 10.849 | 0 | 0 | False
    SingletonCloseVeto | CTRL-032 PASS | 11.608 | 0 | 0 | False
    ValidatorScopedUnbind | CTRL-033 PASS | 10.154 | 0 | 0 | False
    ValidatorMultiControl | CTRL-036 PASS | 10.748 | 0 | 0 | False
    ValueFields | VF-001 PASS | 10.496 | 0 | 0 | False
    ValueLifecycle | VF-002 PASS (custom listener ownership) | 10.001 | 0 | 0 | False
    DatePickerBinding | CTRL-002 PASS | 11.121 | 0 | 0 | False
    NodeTraversal | CTRL-003 PASS | 10.822 | 0 | 0 | False
    RadioReadOnly | CTRL-006 PASS | 10.602 | 0 | 0 | False
    ComboReadOnly | CTRL-007 PASS | 17.197 | 0 | 0 | False
    CheckBoxReadOnly | CTRL-009 PASS | 16.278 | 0 | 0 | False
    ValueChangedFlag | CTRL-013 PASS | 9.233 | 0 | 0 | False
    ControlsFollowup | CTRL-CONTROLS-FOLLOWUP PASS | 12.304 | 0 | 0 | False
    ChoiceAdapter | CTRL-015 PASS | 12.862 | 0 | 0 | False
    BinderChoiceNull | CTRL-017 PASS | 10.833 | 0 | 0 | False
    ChoiceNullLookup | CTRL-018 PASS | 9.755 | 0 | 0 | False
    ChoiceNonNullSet | CTRL-019 PASS | 14.02 | 0 | 0 | False
    Default | GUI-001 PASS | 16.34 | 0 | 0 | False


---

## Reply CTRL-108

**BLOCKED / READ-ONLY.** Baseline and verified final production 0982d2112b8f8020d16f917adaab77caee29005d. No tracked edits.

Installed JInvCommon DataSetMarkEvent exposes exact getRow identity and original slot. Source MARK_ROW/UNMARK_ROW both use it; bulk carries index -1. Public refreshRow remains index-at-delivery. Repeated CTRL-107's shown table and tested a no-delivery variant through an ignored adapter subclass that skips the old public refreshRow call. The ordinary unequal permutation renders the moved marked A at index 1 with checkbox and mark pseudoclass with or without the old-slot update.

Counterexample: put distinct X equal to A at adjacent index, admit mark on A at index 0, then permute X before A in the same FX turn. Original adapter, despite delivering a refresh to old slot X, renders [0:X:false:false, 1:A:true:true]. Suppressing that refresh gives [0:A:false:false, 1:X:false:false] after the same post-layout barrier while the actual list has A at index 1, marked true, X false. Position and visual marks are therefore not equivalent. Zero model/commit writes to foreign rows. Existing repeated/retired/index behaviors stay unchanged. No reason to invent O(N) lookup, cache or full refresh under this scope. Next contract needs a supported way to update moved equal-but-distinct rows and preserve edit/focus; establish that first on this deterministic counterexample. Additional moved/filter corporate SQL routes were not inferred.

Ignored target/ctrl-108/MarkMovedAudit.java, compiled with javac -cp "target/ctrl-088;target/classes;<deps>" -d target/ctrl-108, then java --enable-native-access=ALL-UNNAMED -cp "target/ctrl-108;target/ctrl-088;target/classes;<deps>" MarkMovedAudit. Java25/FX25. Deps target/ctrl-079a/original-dependencies.txt; native compile/JVM 0, no outer probe runner; audit.stdout records both exact identities. No production state/allocation delta.


### Reply PERF-007 — DONE / READ-ONLY

JavaFX 25 allocates a fallback ContextMenu inside TextInputControlBehavior. JInvTextFieldButtonSkin owns a second menu exposed through the control property, adds framework and custom items on showing, and clears its own property on dispose. The public popup window identities differ. Binding the control property to null exposes the JavaFX fallback. A user-supplied property menu and an external request handler both retain their existing precedence. Reinstall preserves user ownership.

The visible probe passed for TextField, JInvTextField, JInvTextFieldCUR and JInvRegExpTextField. Framework menus had 8 immediate items and 11 at show with a custom item. The fallback showed 8 editable and 3 read-only items. Mouse and keyboard request routes were synthetic; native touch and clipboard writes were not exercised. javac and JVM exit 0. Evidence: target/perf-007/MenuOwnershipAudit.java and audit.stdout.

Previous matched N=400 histograms counted 800 menus (243,200 shallow bytes) for the framework and 400 (121,600 bytes) for stock. Those are shallow live bytes. Both menus have observable responsibilities, so no production change.


### Reply PERF-008 — NO_CHANGE

Production baseline and final: 0982d2112b8f8020d16f917adaab77caee29005d. Before scene or layout, public lookup(".transparentButton") and direct children expose the actual visible overflow JInvFEButton at index 1, with field as its action target, for both JInvTextField and JInvTextFieldCUR. A lazy button created only on actual overflow would remove that immediately observable node. After CSS/layout on short text the node remained discoverable but hidden. Text transitions short → long → short retained identity. The fixture measured long placement x=256, y=13.5, size 0x0, under its offline stylesheet configuration; no paint or dialog action conclusion follows.

The stylesheet has matching transparentButton selectors and the initial FX skin child order is overflow before wrapper. No production candidate proceeded after the compatibility counterexample. Previous isolated overflow constructor median 34,824 B and replacement icon 4,128 B are allocation costs, with no saving measured by this task. No instance-state delta.

Reproduce with target/perf-008/OverflowAudit.java and target/perf-001/FieldCostAudit.class on the real production/dependency classpath, Java 25 -Xms256m -Xmx1024m -XX:+UseG1GC --enable-native-access=ALL-UNNAMED. javac and JVM exit 0. Before any future opt-in contract change, repeat actual styled dialog, activation, and disposal checks.


### Reply PERF-009 — DONE / READ-ONLY

Production baseline and final: 0982d2112b8f8020d16f917adaab77caee29005d. Reproduce with target/perf-009/profile.ps1 and OverflowCosts.java, real project classpath, JDK 25/G1 256m–1024m, 5 warmups and 9 samples. Exact FX ThreadMXBean totals B / us, median (min..max), short matched N=400 stock 54,413,424 (54,333,008..54,903,920) / 106,720 (73,737..142,280); framework 157,626,736 (157,530,392..157,776,144) / 271,244 (216,061..299,033). Framework construction 92,773,176 B, CSS 46,742,432 B, layout 5,123,592 B, post-layout 4,020,584 B. Stock bare 1,590,432 B plus explicit skin 42,656,872 B, CSS 4,427,456 B. Separate actual protected constructor seam measured 75,551,392 (75,514,280..75,651,248) B nested skin allocation per 400. Cold N=1 complete stock 13,009,240 B and framework 22,942,672 B include class/runtime startup.

1,124 constructor-attributed JFR allocation samples. CSS matching iterator stacks account for ~232 MB sample weight across the recording; key mappings ~65.7 MB. These are sampled weights across the run. No private JavaFX API invoked. Exact construction and applyCss totals come from MXBean.

Public isolated decoration analogue, N=400, same final graphic and null tooltip: eager 15,251,200 (15,235,392..15,252,360) B, direct 2,976,000 (2,976,000..2,976,592) B, delta of medians 12,275,200 B. Production button + replacement 15,349,424 B; detached default icon 1,590,400 B; detached Tooltip 10,669,112 B. The analogue isolates decoration, with no claim of exact runtime class/handler or of whole-form or heap savings.

The delegating public checkExcessTextLength override counts 400 checks for 200 two-way text/font/width/external transitions each, and 200 for 200 explicit layouts. Exact bytes inside checks: text 1,192,000; font/width 956,800 each; external 934,400; layout 478,400; text plus layout 800 calls / 2,364,800 B; read-only text 400 calls / 1,169,600 B (no extra tooltip check occurred in this fixture). Confirmed short/long geometry outcomes. Source reads actual font and width and subtracts actual visible wrapper width; no replacement measurement or cache justified.

Direct audit JVM 0, all 5 profiling/decoder JVMs 0 and profiling wrapper 0 after correcting Windows PowerShell terminating on ordinary native stderr. Initial wrapper exit 1 before capturing the child exit; its files are preserved with .initial suffix. Logs, exits and JFR are local. Pending retained heap and native tooltip hover.


### Reply PERF-010 — NO_CHANGE

Production baseline and final: 0982d2112b8f8020d16f917adaab77caee29005d. PERF-009's decoration-only comparison isolates 12,275,200 B per 400 (about 30.7 kB/control, or 7.8% of the measured whole-form FX allocation when comparing separate workloads). Whole-form candidate savings remain unmeasured.

JInvFEButton and JInvTextFieldButtonSkin are in different packages. A package-private constructor/factory is inaccessible from the skin. A newly public path violates the assignment. A protected constructor invoked by a specialized subclass changes the exact class exposed by public lookup/children. Existing constructors are used by TextAreaSkin and the direct F9/dialog fallback; deferring generic decoration changes immediate node properties. No scoped exact-class creation path preserving these contracts was established. A different button type also leaves dialog action, target and read-only equivalence unproven.

Reproduce source inventory with rg -n 'new JInvFEButton|extends JInvFEButton|JInvFEButton' src/main and the JVM exit-0 PERF-008 public node probe. No production delta or measured saving.


### Reply PERF-011 — DONE / READ-ONLY

Production baseline and final: 0982d2112b8f8020d16f917adaab77caee29005d. These are two sets of measurements on identical production, with no optimization saving attributed. Reproduce with target/perf-011/FieldHeapAudit.java, run.ps1, root-run.ps1 and summarize.ps1 on the real classpath, Java 25/G1 256m–1024m. Matched structure/style and warm baseline per process. Two independent processes per size/variant, plus 3 mixed, 1 menu/LOV and 2 root-release processes (18 JVMs). Every JVM, diagnostic jcmd and both wrappers exited 0.

Shown global shallow delta from each process baseline, B, midpoint of two (min..max), stock vs framework:
- N=20: 1,554,756 (1,550,936..1,558,576) vs 3,783,484 (3,782,056..3,784,912).
- N=100: 7,774,188 (7,767,528..7,780,848) vs 19,079,236 (19,069,216..19,089,256).
- N=400: 31,217,276 (31,216,576..31,217,976) vs 76,377,568 (76,368,224..76,386,912). Normalized global deltas ~78,043 and ~190,944 B/field. Prior PERF-005 same production medians 31,192,616 and 76,392,164 B.

N=400 midpoint over constructed / skin / shown / detached-held / disposed-held / released: stock 1,478,748 / 28,296,644 / 31,217,276 / 31,072,508 / 6,382,164 / 6,382,460 B; framework 53,686,048 / 53,686,496 / 76,377,568 / 75,846,024 / 15,570,812 / 15,568,236 B. Framework eager skin is already included in constructed. Shown N=400 counts: 800 ContextMenu (243,200 B), 400 JInvWrapButton and 400 JInvFEButton (275,200 B each), 400 JInvTooltipValue (144,000 B), 3,200 javafx MenuItem and 3,200 behavior ContextMenuItem (256,000 B each). These are exact class shallow bytes only.

Mixed activation on 5/25/100 nodes at N=20/100/400 added 77,312 / 229,848 / 805,664 global live shallow bytes compared to the short phase within each process, containing changed text and CSS/layout effects. N=20 one overflow + menu show/hide + late LOV added 597,112 B. Each group had eager overflow nodes even on short text. The two N=100 root-release checks each observed 100 weak refs before the marker's diagnostic GC and zero afterward with the fixture root dropped. This is bounded evidence only. True retained sizes, general absence of leaks and actual activation allocation/time remain unestablished. Separate FX allocated totals are in PERF-009.


---

## Reply PERF-012

Assignment 0a6b991d1ed32161b719a39bdd6787d0146fb97b. Production baseline and final 0982d2112b8f8020d16f917adaab77caee29005d. No production or tracked test changes, and no per-instance state delta. Independent acceptance remains separate.

| Task | Disposition | Evidence |
| --- | --- | --- |
| CTRL-108 | BLOCKED / READ-ONLY | Using real shown table and equal-but-distinct rows, old-slot notification makes the moved original’s mark visible. Suppressing it leaves stale visible row identities and loses mark rendering. Both unequal move control and original route passed. No compliant RED/GREEN fix established. |
| PERF-007 | DONE / READ-ONLY | Supported inspection distinguishes fallback JavaFX and framework menus. Actual property, bound null, handler, repeat opening and disposal routes confirmed. |
| PERF-008 | NO_CHANGE | Ordinary and currency controls expose the visible overflow button immediately through public lookup and children. Short/long/short retains node identity. |
| PERF-009 | DONE / READ-ONLY | MXBean phases, JFR attribution, decoration prototype and measured overflow-check operation counts. |
| PERF-010 | NO_CHANGE | Decoration cost material in isolation. No scoped exact-class construction with proven equivalent observable contracts. |
| PERF-011 | DONE / READ-ONLY | 18 JVMs and all jcmd/runner exits zero. Matched live shallow histograms and bounded root release. |
| PERF-012 | DONE / READ-ONLY. 57/57 PASS, JVM and runner exits 0, no timeout. Maven compile, PowerShell parse and diff check all 0. | See complete regression matrix. |

### Allocation, time and live heap

Matched warmed shown-lifecycle FX allocations, stock/framework, median with N=20/100/400: 2,812,024/8,031,928 B, 13,807,616/39,766,224 B, 54,413,424/157,626,736 B. At N=400 ranges are 54,333,008–54,903,920 and 157,530,392–157,776,144 B; wall-time medians 106.720 and 271.244 ms (73.737–142.280 and 216.061–299.033). Stock bare constructor 1,590,432 B plus stock explicit skin 42,656,872 B; framework eager constructor 92,773,176 B, CSS 46,742,432 B, layout 5,123,592 B. Actual nested framework skin instrumented medians 75,551,392 B and 119.762 ms. Old same-SHA lifecycle stock/framework medians ~54.439/156.951 MB. Pulse timing is not paint.

N=400 shown global incremental live shallow stock/framework B, prior same-SHA 31,192,616/76,392,164, current 31,217,276/76,377,568 (ranges 31,216,576–31,217,976 and 76,368,224–76,386,912). Framework 800 ContextMenus, 400 wrappers, 400 overflow buttons, 400 JInvTooltipValue. Mixed 100/400 activated adds 805,664 shallow live B within one shown run, including text and layout effects. No allocation or retained-heap savings established. Actual first activation allocation/time UNKNOWN. Same matched Java settings and workload as PERF-009/011; logs and exact phase ranges are local. Sampled JFR weights rank CSS iterator stacks and default behavior key mapping; exact calls to text measurement allocate approximately 2.3–3.0 kB/check on tested operations. Decoration-only analogue isolates 12.28 MB/400 temporary bytes; use a proven whole-candidate measurement for any savings claim.

### Ranked follow-up

1. Establish supported invalidation and identity semantics when equal-but-distinct table rows move. Repeat CTRL-108 with deterministic row identity, observer counts, mark pseudo-class, cursor/focus/edit and guarded close.
2. Decide whether public immediate node exact class or construction path can change. Then isolate overflow's default Tooltip and graphic construction with real F9 and dialog cancel/accept, matched CSS and full allocation/activation comparison.
3. Attribute framework CSS initialization to supported skin-local call sites with the actual stylesheet. Confirm geometry and node/style identity in a real form before any narrowly scoped edit.
4. Profile actual text-measure and tooltip demand in wide forms and interactive resizing before changing the overridable measurement path.
5. Verify real form and TaskContext root ownership and native input. Two zero weak-reference outcomes after synthetic root release do not establish corporate lifecycle behavior.

### Independent Windows commands

Use repository root, IDEA Maven on PATH and MAVEN_ARGS=-o. No new tracked modes in this batch.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkErrorDelivery -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkClose -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterRowRefreshClose -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

Final runner is a faithful diagnostic copy with path adjustments and direct native exit capture. Separate stdout/stderr, PID, timestamps and both process exits in target/perf-012/matrix.csv. No opt-in Robot, CTRL-014/034/CAL-TIME-001 or corporate SQL. Original CTRL-079 remains UNKNOWN / NOT_REPRODUCED. Real currency execution, TaskContext, MDI/WAIT, native focus/input, paint and retained heap remain unverified.

### Regression matrix

| Mode | JVM | Runner | Result |
| --- | ---: | ---: | --- |
| TableAdapterBulkMarkErrorDelivery | 0 | 0 | PASS |
| TableAdapterBulkMarkClose | 0 | 0 | PASS |
| TableAdapterRowRefreshClose | 0 | 0 | PASS |
| TableAdapterQueuedClose | 0 | 0 | PASS |
| TableEditRowIdentity | 0 | 0 | PASS |
| TableEditing | 0 | 0 | PASS |
| TableCancel | 0 | 0 | PASS |
| DataBinding | 0 | 0 | PASS |
| TextFieldSkinDisposal | 0 | 0 | PASS |
| TextFields | 0 | 0 | PASS |
| ValueFields | 0 | 0 | PASS |
| LovIntegration | 0 | 0 | PASS |
| BoundLovSetter | 0 | 0 | PASS |
| LovBindingInterleaving | 0 | 0 | PASS |
| ExternalLovReadOnly | 0 | 0 | PASS |
| WrapButtonOwnership | 0 | 0 | PASS |
| CurrencyLovDelayedCompletion | 0 | 0 | PASS |
| MoneyDecimal | 0 | 0 | PASS |
| FormLifecycle | 0 | 0 | PASS |
| Default | 0 | 0 | PASS |
| TableAdapterSearchMissDelivery | 0 | 0 | PASS |
| TableAdapterSearchWorkerClose | 0 | 0 | PASS |
| TableAdapterBulkWorkerClose | 0 | 0 | PASS |
| TableAdapterSearchListener | 0 | 0 | PASS |
| TextAreaToolbarOwnership | 0 | 0 | PASS |
| TableAdapterBulkClose | 0 | 0 | PASS |
| TextFieldLovDelayedCompletion | 0 | 0 | PASS |
| TableAdapterPagingClose | 0 | 0 | PASS |
| TextAreaLovDelayedCompletion | 0 | 0 | PASS |
| TabPaneSkinListeners | 0 | 0 | PASS |
| TextAreaSkinDisposal | 0 | 0 | PASS |
| ValidatorSubchanges | 0 | 0 | PASS |
| TableAdapterClose | 0 | 0 | PASS |
| TextAreaLovLifecycle | 0 | 0 | PASS |
| WrapButtonDeferred | 0 | 0 | PASS |
| Editors | 0 | 0 | PASS |
| EditorReentry | 0 | 0 | PASS |
| FormCancel | 0 | 0 | PASS |
| SceneKeyLookup | 0 | 0 | PASS |
| LovListenerLifecycle | 0 | 0 | PASS |
| LovDefaultValidation | 0 | 0 | PASS |
| SingletonCloseVeto | 0 | 0 | PASS |
| SingletonLifecycleMatrix | 0 | 0 | PASS |
| ValidatorScopedUnbind | 0 | 0 | PASS |
| ValidatorMultiControl | 0 | 0 | PASS |
| ValueLifecycle | 0 | 0 | PASS |
| DatePickerBinding | 0 | 0 | PASS |
| NodeTraversal | 0 | 0 | PASS |
| RadioReadOnly | 0 | 0 | PASS |
| ComboReadOnly | 0 | 0 | PASS |
| CheckBoxReadOnly | 0 | 0 | PASS |
| ValueChangedFlag | 0 | 0 | PASS |
| ControlsFollowup | 0 | 0 | PASS |
| ChoiceAdapter | 0 | 0 | PASS |
| BinderChoiceNull | 0 | 0 | PASS |
| ChoiceNullLookup | 0 | 0 | PASS |
| ChoiceNonNullSet | 0 | 0 | PASS |


---

## Reply PERF-013

**NO_CHANGE.** Assignment 5ec7e853226e46ecde46da84a481cee5106f65d9. Baseline and final production 0982d2112b8f8020d16f917adaab77caee29005d. The behavior-correct candidate with the approved constructor was evaluated locally. It saves 0.50–1.05% of median shown-lifecycle FX allocations across the tested workloads and leaves one discarded Tooltip per overflow button. This is substantially below the 12.28 MB/400 decoration-only estimate and does not qualify for publication under the assignment. Production API, class layout, tracked probes and per-instance state remain unchanged.

### Compatibility and the remaining allocation

The first candidate passed the final SMALL colored ellipsis and null as approved. The focused test detected an immediately exposed non-null Tooltip (candidate JVM 1, saved). JInvFEButton.setTextField delegates to JInvButton.setTextField, which copies JInvTextField.getButtonToolTipText() through setToolTipText. Its default is the empty string; a non-null value creates a Tooltip if the button has none. The legacy preinstalled Tooltip was reused there and subsequently cleared. Keeping the skin's final setTooltip(null) restored equivalent behavior, but merely moved the one Tooltip allocation from construction to target assignment. Avoiding this call path without changing target/tooltip behavior would require a separately scoped internal target-attachment option. Existing public setters and tooltip contracts were preserved in the tested candidate. No new fields, caches or persistent objects.

The matched fixture passed on the baseline (with only the new-constructor assertions omitted) and the corrected candidate, both javac/JVM/outer script 0. Real JInvFEDialog stages had the correct owner, editor and target. Programmatic window dismissal discarded a modified draft; OK applied exactly one converted result, isolated from the sentinel field. Read-only opened a non-editable editor and did not write. Legacy defaults, FXML no-arg, custom identities and explicit null, exact overflow class, graphic, initial lookup and child order, currency construction, short/long/short, width and font, external button suppression, internal LOV and synthetic F9, custom menu action, legacy fallback and skin disposal/replacement passed. Initial expanded baseline fixture JVM 1 checked the wrapper before its documented deferred binding; corrected using the FX event-queue barrier. These two failed attempts are preserved. Native window/input, corporate SQL, physical focus, and retained memory were outside these checks.

### Measurements

From repo root, powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/perf-013/benchmark.ps1 baseline (and candidate). Baseline classes copied from a build at the verified production SHA before editing. Oracle JDK 25 / FX25, G1 256m–1024m, matched shown scene and CSS, identical workload fixture, 5 warmups/9 samples per size and 6 fresh final JVMs (all 0). Time includes post-layout pulse, not paint. Candidate ran from actual project classes, not the isolated decoration analogue. Separate first-dialog cost unmeasured.

Cold N=1 complete baseline/candidate B: short 22,486,456/22,449,120, overflow 22,738,040/22,700,240, including one-time startup. At N=400 the nested skin seam measured 75,558,504 (75,548,800..75,616,296) → 73,899,152 (73,833,600..73,938,416) B and 108,332 (84,690..138,242) → 92,245 (82,717..114,281) µs. Short ordinary constructor measured 92,473,608 (92,453,800..92,492,864) → 91,235,208 (91,191,896..91,266,800) B. Exact phase values and N=20/100 nested data in target/perf-013/{baseline,candidate}-{short,overflow,nested}.stdout. No reproducible wall-time gain outside overlapping ranges.

| Workload | N | Baseline FX bytes median (min..max) | Candidate FX bytes median (min..max) | Saved B | Baseline µs median (min..max) | Candidate µs median (min..max) |
| --- | ---: | --- | --- | ---: | --- | --- |
| short | 20 | 8031488(8023592..8042472) | 7947328(7939016..7957992) | 84160 | 50515(40266..83198) | 50355(39687..78981) |
| short | 100 | 39588664(39436424..39756992) | 39268096(39198720..39426504) | 320568 | 123566(95707..157113) | 97134(78146..154763) |
| short | 400 | 156948608(156928472..156992680) | 156096776(156041120..156153968) | 851832 | 254994(225493..359442) | 245741(226246..300609) |
| overflow | 20 | 10095760(10087968..10106288) | 10011808(10001176..10021872) | 83952 | 56552(41217..105511) | 48512(40896..100301) |
| overflow | 100 | 49860152(49760864..49977120) | 49602472(49462032..49724216) | 257680 | 125460(101820..161616) | 130903(98008..180038) |
| overflow | 400 | 198185280(198101216..198269280) | 197190200(197115672..197350256) | 995080 | 336587(303943..429708) | 372783(318002..416121) |

### Checks and regression

Candidate battery: 58/58 PASS; child JVM and runner exits 0/0, no timeout.
Three separate focused JVMs 0/0 and unchanged official runner 0 (the official runner enforces the child exit but does not expose a separate marker). A fourth instrumented run obtained 0/0 immediately before the official run. Maven -Pbuild compile 0, PowerShell parse clean, git diff --check 0. Raw stdout/stderr, exact codes, timestamps, and rejected candidate diagnostics in target/perf-013. Original CTRL-079 remains UNKNOWN / NOT_REPRODUCED.

Independent Windows rerun from repo root with IDEA Maven on PATH and MAVEN_ARGS=-o:

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldSkinDisposal -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextAreaSkinDisposal -SettingsFile "D:\Java\.m2\settings.xml"
    mvn -s "D:\Java\.m2\settings.xml" -Pbuild "-Dmaven.buildNumber.skip=true" compile

The candidate-only FEButtonConstruction mode is preserved locally with candidate.patch and candidate-focused-source.java; production's official runner does not gain this mode. User acceptance remains separate.

| Candidate mode | JVM | Runner | Result |
| --- | ---: | ---: | --- |
| FEButtonConstruction [final-01] | 0 | 0 | PASS |
| FEButtonConstruction [focused-02] | 0 | 0 | PASS |
| FEButtonConstruction [focused-03] | 0 | 0 | PASS |
| FEButtonConstruction [official] | 0 | 0 | PASS |
| FEButtonConstruction [official-native] | — | 0 | PASS |
| TextFieldSkinDisposal [final-02] | 0 | 0 | PASS |
| TextFields [final-03] | 0 | 0 | PASS |
| ValueFields [final-04] | 0 | 0 | PASS |
| LovIntegration [final-05] | 0 | 0 | PASS |
| BoundLovSetter [final-06] | 0 | 0 | PASS |
| LovBindingInterleaving [final-07] | 0 | 0 | PASS |
| ExternalLovReadOnly [final-08] | 0 | 0 | PASS |
| WrapButtonOwnership [final-09] | 0 | 0 | PASS |
| CurrencyLovDelayedCompletion [final-10] | 0 | 0 | PASS |
| MoneyDecimal [final-11] | 0 | 0 | PASS |
| FormLifecycle [final-12] | 0 | 0 | PASS |
| TextAreaSkinDisposal [final-13] | 0 | 0 | PASS |
| TextAreaLovLifecycle [final-14] | 0 | 0 | PASS |
| TextAreaLovDelayedCompletion [final-15] | 0 | 0 | PASS |
| TextAreaToolbarOwnership [final-16] | 0 | 0 | PASS |
| Default [final-17] | 0 | 0 | PASS |
| TableAdapterRowRefreshClose [final-18] | 0 | 0 | PASS |
| TableAdapterBulkMarkClose [final-19] | 0 | 0 | PASS |
| TableAdapterBulkMarkErrorDelivery [final-20] | 0 | 0 | PASS |
| TableAdapterSearchMissDelivery [final-21] | 0 | 0 | PASS |
| TableAdapterSearchWorkerClose [final-22] | 0 | 0 | PASS |
| TableAdapterBulkWorkerClose [final-23] | 0 | 0 | PASS |
| TableAdapterSearchListener [final-24] | 0 | 0 | PASS |
| TableEditRowIdentity [final-25] | 0 | 0 | PASS |
| TableAdapterBulkClose [final-26] | 0 | 0 | PASS |
| TableAdapterQueuedClose [final-27] | 0 | 0 | PASS |
| TextFieldLovDelayedCompletion [final-28] | 0 | 0 | PASS |
| TableAdapterPagingClose [final-29] | 0 | 0 | PASS |
| TabPaneSkinListeners [final-30] | 0 | 0 | PASS |
| ValidatorSubchanges [final-31] | 0 | 0 | PASS |
| TableAdapterClose [final-32] | 0 | 0 | PASS |
| WrapButtonDeferred [final-33] | 0 | 0 | PASS |
| Editors [final-34] | 0 | 0 | PASS |
| TableEditing [final-35] | 0 | 0 | PASS |
| TableCancel [final-36] | 0 | 0 | PASS |
| EditorReentry [final-37] | 0 | 0 | PASS |
| DataBinding [final-38] | 0 | 0 | PASS |
| FormCancel [final-39] | 0 | 0 | PASS |
| SceneKeyLookup [final-40] | 0 | 0 | PASS |
| LovListenerLifecycle [final-41] | 0 | 0 | PASS |
| LovDefaultValidation [final-42] | 0 | 0 | PASS |
| SingletonCloseVeto [final-43] | 0 | 0 | PASS |
| SingletonLifecycleMatrix [final-44] | 0 | 0 | PASS |
| ValidatorScopedUnbind [final-45] | 0 | 0 | PASS |
| ValidatorMultiControl [final-46] | 0 | 0 | PASS |
| ValueLifecycle [final-47] | 0 | 0 | PASS |
| DatePickerBinding [final-48] | 0 | 0 | PASS |
| NodeTraversal [final-49] | 0 | 0 | PASS |
| RadioReadOnly [final-50] | 0 | 0 | PASS |
| ComboReadOnly [final-51] | 0 | 0 | PASS |
| CheckBoxReadOnly [final-52] | 0 | 0 | PASS |
| ValueChangedFlag [final-53] | 0 | 0 | PASS |
| ControlsFollowup [final-54] | 0 | 0 | PASS |
| ChoiceAdapter [final-55] | 0 | 0 | PASS |
| BinderChoiceNull [final-56] | 0 | 0 | PASS |
| ChoiceNullLookup [final-57] | 0 | 0 | PASS |
| ChoiceNonNullSet [final-58] | 0 | 0 | PASS |


---

## Reply PERF-014

**BLOCKED / STOPPED — native JVM failure in final regression.** Assignment 98856c3c. Production baseline and final 0982d2112b8f8020d16f917adaab77caee29005d. The candidate was not committed or published. Tracked checkout and baseline classes were restored; Maven exit 0 and hashes of both changed production classes matched the pre-edit snapshot.

Final regression `run-06 WrapButtonOwnership` printed `CTRL-055 PASS` but the JVM exited -1073740791 (0xC0000409), runner 1, timeout false. Runner PID 6416, 2026-11-27 20:18:10.695–20:18:23.244 +03:00. Windows Application Error in the same interval recorded JVM PID 15248 (0x3B90), Java 25.0.1, module ucrtbase.dll, offset 0xA527E, exception 0xC0000409. Windows Error Reporting event BEX64, parameter 9 = 7, report ID 34e53bcc-5329-4b3e-8071-81fe33a32f33. No causal attribution to the menu or any other code path established. The prior candidate iteration's same mode exited 0/0; that does not override this failure. The combined assignment requires stopping on a shared unexplained nonzero. No retry or further modes after the failure.

### Candidate evidence

Control handled the first menu request before the JavaFX behavior handler, only with no application handler/menu/binding and a shown window. Public event dispatch probe showed that installing a property in an early bubbling handler alone produced no popup, a late handler observed the native popup, and an explicit first show avoided double dispatch. After first use the standard property route reopened the same popup. JavaFX's own fallback remains. Defaults and FE menu items were deferred; control captured the existing virtual FE action at the previous initialization point and lazily allocated support for menu and extensions. Legacy skin delegates used the same list and callback; plain stock TextField with the public framework skin retained its eager menu and disposal path. No new eager manager or Action; two nullable control references, with the existing action retained. The old skin fields remained available only for stock fallback. Production state delta is zero.

Three focused passes and one extra instrumented official equivalent each exited 0/0. Unchanged official focused runner exited 0. Actual shown mouse-style, keyboard-style and child-target ContextMenuEvents, consumed filters, bound null/non-null, application handler, programmatic reopen, custom order, skin replacement, currency, regexp and a subclass without FE were checked. Actual offline FE dialog from its menu item discarded a draft or accepted only into the original target. Baseline source and probes show the eager menu contract. An initial probe JVM 1 on forced detached synthetic dispatch exposed the native JavaFX no-owner exception; the corrected probe asserts no framework creation on that route. Physical input/touch and external application compatibility remain UNKNOWN.

| Final regression | JVM exit | Runner exit |
| --- | ---: | ---: |
| TextFields | 0 | 0 |
| TextFieldSkinDisposal | 0 | 0 |
| ValueFields | 0 | 0 |
| LovIntegration | 0 | 0 |
| ExternalLovReadOnly | 0 | 0 |
| WrapButtonOwnership | -1073740791 | 1 |
| CurrencyLovDelayedCompletion | NOT_RUN | NOT_RUN |
| FormLifecycle | NOT_RUN | NOT_RUN |

### Candidate measurements

Matched shown no-menu FX allocation B, baseline → candidate median (min..max), 5 warmups / 9 samples per size, Java 25/FX25/G1 256m–1024m:
- N=20: 8,031,488 (8,027,352..8,041,760) → 7,093,136 (7,090,648..7,106,088).
- N=100: 39,643,048 (39,445,264..39,770,456) → 35,096,816 (35,020,080..35,191,856).
- N=400: 157,028,744 (156,951,480..157,189,664) → 138,995,880 (138,810,736..139,181,616). Time 247,673 (225,136..286,921) → 236,371 (206,863..303,253) µs, overlapping.

For 20 real first show/hide operations, median FX bytes 27,720,000 (27,694,440..27,780,640) → 20,616,192 (20,587,064..20,664,496). For 20 repeated opens, 17,834,704 (17,812,720..17,872,528) → 19,263,480 (19,239,904..19,371,800). N=400 shown heap, one JVM per variant, global shallow delta 76,411,464 → 64,067,968 B. ContextMenus 800 → 400 before usage, then candidate 401 after one activation; exact javafx MenuItems 3200 → 0 before usage, then candidate 8. Features histogram also exercised LOV. These are shallow live samples, with retained heap UNKNOWN. Measurement JVMs, jcmd and wrappers exited 0. No production saving credited.

Diagnostics: `target/perf-014/final/matrix.csv`, `run-06.stdout`, `run-06.stderr`, `win-events.xml`. Candidate diff, added source files and compiled classes preserved under `target/perf-014`. Actual regression invocation used `powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/perf-014/regression.ps1 -Directory target/perf-014/final -Focus TextFieldContextMenuLifecycle -ModeCsv TextFields,TextFieldSkinDisposal,ValueFields,LovIntegration,ExternalLovReadOnly,WrapButtonOwnership,CurrencyLovDelayedCompletion,FormLifecycle`. If a diagnostic run is separately authorized, baseline runner from repo root with IDEA Maven and MAVEN_ARGS=-o:

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -WrapButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"

**Remaining NOT_RUN:** PERF-015, PERF-016 and ARCH-001…ARCH-008. Mandatory PERF-016 gate was not reached. Stop rule applied.


---

## Reply PERF-014A

**NOT_REPRODUCED — 20/20 completed 0/0.** Assignment 7787651e94c0bc728fa41d712e80ddd1dd722d1e. Production baseline and final 0982d2112b8f8020d16f917adaab77caee29005d. Combined package remains STOPPED, PERF-014 remains BLOCKED and no gate is granted. PERF-015/016 and ARCH-001…008 remain NOT_RUN.

A was the clean restored production class tree and matched the archived baseline at every file. B was a separate copy of the exact archived final PERF-014 candidate classes, with no recompilation or candidate source applied to production. A/B differ in five files: JInvTextField and its two nested classes, JInvTextFieldButtonSkin, and new TextControlMenu. The saved patch applied only to ignored source copies and all four normalized post-images matched its Git blob prefixes. SHA-256 of candidate.patch is 2fa7e590c16b3178cfedda393f78265ffd069be234d1749c6fcf0a0a20cd9b93; A/B complete class-manifest SHA-256 values are a63c199e296be6972ebd523f41966b4f3081f1aa50f85c5bb536acb1493a35b9 and 010b980d40a014e55692c539ca7f24a75e6087ddd40576a6b026a7207798fe61. Before/after hashes confirmed original incident evidence and class trees unchanged.

Fresh JVMs only, serial A1/B1 onward. Oracle Java 25.0.1, JavaFX 25+29, Windows PowerShell 5.1, IDEA Maven offline, original D:\Java\.m2\settings.xml. The diagnostic runner preserves original Maven compile/classpath and javac commands and WrapButtonOwnership assertions, redirects outputs to isolated probe directories, and substitutes only the frozen A/B application-class directory. It launches the same native java.exe with the original @argfile flags via ProcessStartInfo to capture child PID and signed exit immediately. The actual outer PowerShell exit is captured independently. Original dependency file and compiled probe bytecode hashes checked per invocation. Normalized Java argfiles compared against the failed original argfile, allowing only output/class-directory substitutions. No forced success or shutdown changes.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\target\perf-014a\run.ps1

Baseline official command reference:

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -WrapButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"

Original incident evidence remains at target/perf-014/final, target/perf-014/candidate-classes, candidate-sources and candidate.patch. Original args/class/dependencies at target/ctrl-055-daf5f0277e3f4f7e95eea0944e967517. The archive Report.wer was readable and independently confirmed BEX64, java.exe 25.0.1, ucrtbase.dll 10.0.26100.9711 offset 0xA527E, c0000409 and exception data 7. Matching original Application Error PID 15248 and integrator ID 34e53bcc-5329-4b3e-8071-81fe33a32f33 are in saved incident evidence. JavaFX native modules appear in the loaded-module list; module presence does not establish causal attribution.

New evidence in target/perf-014a/results.csv, original-artifacts.json, class manifests and per-run probe directories with raw output, timestamps, PIDs, arguments and diagnostic records. A zero in the Windows-events column represents no matched event available in the sampled process window. Cause of the original failure remains UNKNOWN; the CTRL-055 marker alone cannot substitute for a zero native exit. If the full differential is 0/0, the proposed next step is a separately authorized replay of the original regression sequence and full gate. If a failure recurs, investigate the matching WER before a new gate decision.

| Invocation | JVM PID | Runner PID | JVM signed / hex | Runner | PASS marker | Timeout | Windows events |
| --- | ---: | ---: | --- | ---: | --- | --- | ---: |
| A1 | 7556 | 17996 | 0 / 0x00000000 | 0 | True | False | 0 |
| B1 | 21080 | 6064 | 0 / 0x00000000 | 0 | True | False | 0 |
| A2 | 1084 | 3392 | 0 / 0x00000000 | 0 | True | False | 0 |
| B2 | 16048 | 8416 | 0 / 0x00000000 | 0 | True | False | 0 |
| A3 | 19500 | 20880 | 0 / 0x00000000 | 0 | True | False | 0 |
| B3 | 7884 | 9240 | 0 / 0x00000000 | 0 | True | False | 0 |
| A4 | 10428 | 8648 | 0 / 0x00000000 | 0 | True | False | 0 |
| B4 | 15516 | 20968 | 0 / 0x00000000 | 0 | True | False | 0 |
| A5 | 21308 | 16276 | 0 / 0x00000000 | 0 | True | False | 0 |
| B5 | 19884 | 11996 | 0 / 0x00000000 | 0 | True | False | 0 |
| A6 | 5656 | 7468 | 0 / 0x00000000 | 0 | True | False | 0 |
| B6 | 20472 | 6968 | 0 / 0x00000000 | 0 | True | False | 0 |
| A7 | 15720 | 20616 | 0 / 0x00000000 | 0 | True | False | 0 |
| B7 | 21408 | 21276 | 0 / 0x00000000 | 0 | True | False | 0 |
| A8 | 8920 | 19852 | 0 / 0x00000000 | 0 | True | False | 0 |
| B8 | 19140 | 15760 | 0 / 0x00000000 | 0 | True | False | 0 |
| A9 | 21316 | 15896 | 0 / 0x00000000 | 0 | True | False | 0 |
| B9 | 8788 | 11008 | 0 / 0x00000000 | 0 | True | False | 0 |
| A10 | 3240 | 15380 | 0 / 0x00000000 | 0 | True | False | 0 |
| B10 | 2820 | 21248 | 0 / 0x00000000 | 0 | True | False | 0 |


---

## Reply PERF-014B

**GREEN diagnostic evidence; original incident NOT_REPRODUCED, root cause UNKNOWN.** Assignment 8476562fbdc0c693534e1ca6682b907ba304d8c3. Production baseline and final 0982d2112b8f8020d16f917adaab77caee29005d. The combined package remains STOPPED, PERF-014 remains BLOCKED pending a separate architect/user decision, and PERF-015/016 and ARCH-001…008 remain NOT_RUN. No gate waiver, production commit or publication of the candidate.

### Artifact and run fidelity

Pre/post verification of the original incident, the frozen variants and runtime originals used PERF-014A verify.py. A class-tree manifest SHA-256: a63c199e296be6972ebd523f41966b4f3081f1aa50f85c5bb536acb1493a35b9. B: 010b980d40a014e55692c539ca7f24a75e6087ddd40576a6b026a7207798fe61. Archive patch SHA-256: 2fa7e590c16b3178cfedda393f78265ffd069be234d1749c6fcf0a0a20cd9b93. Neither frozen class tree was rebuilt. B runner's normalized source is identical to the original incident runner after the original instrumentation substitutions. Archived B TextFields probe preserves the intentionally approved lazy pre-request behavior and the existing precedence assertions. The archived candidate-only TextFieldContextMenuLifecycle probe is unchanged. The other 56 probes/modes use the applicable original tracked sources. Source and per-invocation compiled class hashes are in the diagnostic directory.

The five focused replay invocations reproduce the original preamble (three focused, then instrumented and official-equivalent); for the final recurrence of the official command the same PID/exit instrumentation is applied so its child exit is directly observed. The original eight-mode order follows. Full A uses the PERF-012 ordered 57-mode manifest verified against its historical matrix and the tracked runner inventory. Full B uses the same 57 in order plus TextFieldContextMenuLifecycle. There are 128 planned fresh JVMs in total, serially, with no optional modes or retry.

Oracle JDK 25.0.1, JavaFX 25+29, Windows PowerShell 5.1, original IDEA Maven offline and settings D:/Java/.m2/settings.xml. Original mode mapping, assertions, Maven goals, Java launcher options and shutdown preserved. PERF-014A recorder derives runners with isolated source/compiled probe/application class paths. Original dependency-file hash verified per invocation. WrapButtonOwnership also matches the original compiled probe hash and original Java argfile after path normalization. All other exact argfiles are retained and derived from their verified applicable runner. ProcessStartInfo captures the actual JVM signed exit and child PID immediately after completion; outer PowerShell exit is recorded independently.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\target\perf-014b\run.ps1

New evidence: target/perf-014b/plan.csv, results.csv, A/B-sources.json and per-invocation directories (command, args, hashes, timestamped matrix/PIDs, stdout/stderr, matched event XML and hs_err when present). Earlier PERF-014 and PERF-014A evidence remains in place. See original failed PERF-014 run-06 and archived WER for 0xC0000409. The PASS marker alone does not govern the result. No matching Windows event means none observed in the sampled invocation window. Root cause remains UNKNOWN.

### Replay-B — 13/13 completed 0/0

| Run | Mode | JVM / runner PID | JVM signed / hex | Runner | Marker | Timeout | WER |
| --- | --- | --- | --- | ---: | --- | --- | ---: |
| focus-01 | TextFieldContextMenuLifecycle | 18684 / 20432 | 0 / 0x00000000 | 0 | True | False | 0 |
| focus-02 | TextFieldContextMenuLifecycle | 18376 / 19172 | 0 / 0x00000000 | 0 | True | False | 0 |
| focus-03 | TextFieldContextMenuLifecycle | 3584 / 9488 | 0 / 0x00000000 | 0 | True | False | 0 |
| official | TextFieldContextMenuLifecycle | 20532 / 9144 | 0 / 0x00000000 | 0 | True | False | 0 |
| official-native | TextFieldContextMenuLifecycle | 3120 / 18740 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-01 | TextFields | 20648 / 18744 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-02 | TextFieldSkinDisposal | 14960 / 19060 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-03 | ValueFields | 10876 / 11604 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-04 | LovIntegration | 19356 / 18244 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-05 | ExternalLovReadOnly | 6640 / 19432 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-06 | WrapButtonOwnership | 20092 / 9736 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-07 | CurrencyLovDelayedCompletion | 5456 / 19900 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-08 | FormLifecycle | 8948 / 1816 | 0 / 0x00000000 | 0 | True | False | 0 |

### Full-A — 57/57 completed 0/0

| Run | Mode | JVM / runner PID | JVM signed / hex | Runner | Marker | Timeout | WER |
| --- | --- | --- | --- | ---: | --- | --- | ---: |
| run-01 | TableAdapterBulkMarkErrorDelivery | 15208 / 7876 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-02 | TableAdapterBulkMarkClose | 13320 / 5172 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-03 | TableAdapterRowRefreshClose | 19904 / 19292 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-04 | TableAdapterQueuedClose | 20816 / 18876 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-05 | TableEditRowIdentity | 21428 / 21452 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-06 | TableEditing | 1348 / 3696 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-07 | TableCancel | 8952 / 18796 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-08 | DataBinding | 21112 / 16056 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-09 | TextFieldSkinDisposal | 19044 / 9564 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-10 | TextFields | 11992 / 14512 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-11 | ValueFields | 21064 / 7656 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-12 | LovIntegration | 8016 / 19720 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-13 | BoundLovSetter | 16764 / 16156 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-14 | LovBindingInterleaving | 21156 / 21316 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-15 | ExternalLovReadOnly | 17656 / 21232 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-16 | WrapButtonOwnership | 4544 / 20264 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-17 | CurrencyLovDelayedCompletion | 12424 / 17628 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-18 | MoneyDecimal | 17504 / 8204 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-19 | FormLifecycle | 21240 / 12528 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-20 | Default | 4200 / 21184 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-21 | TableAdapterSearchMissDelivery | 20704 / 20220 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-22 | TableAdapterSearchWorkerClose | 6644 / 11792 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-23 | TableAdapterBulkWorkerClose | 20728 / 6904 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-24 | TableAdapterSearchListener | 11104 / 6720 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-25 | TextAreaToolbarOwnership | 15000 / 7792 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-26 | TableAdapterBulkClose | 14972 / 21156 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-27 | TextFieldLovDelayedCompletion | 17672 / 20416 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-28 | TableAdapterPagingClose | 20720 / 8204 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-29 | TextAreaLovDelayedCompletion | 17544 / 19252 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-30 | TabPaneSkinListeners | 9888 / 9872 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-31 | TextAreaSkinDisposal | 6168 / 2084 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-32 | ValidatorSubchanges | 5576 / 12996 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-33 | TableAdapterClose | 7828 / 20288 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-34 | TextAreaLovLifecycle | 11984 / 6544 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-35 | WrapButtonDeferred | 9668 / 1928 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-36 | Editors | 4748 / 19920 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-37 | EditorReentry | 2156 / 18088 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-38 | FormCancel | 7384 / 15040 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-39 | SceneKeyLookup | 268 / 10360 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-40 | LovListenerLifecycle | 2876 / 9464 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-41 | LovDefaultValidation | 19504 / 17620 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-42 | SingletonCloseVeto | 14436 / 19048 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-43 | SingletonLifecycleMatrix | 8840 / 4476 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-44 | ValidatorScopedUnbind | 3000 / 20908 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-45 | ValidatorMultiControl | 14888 / 9200 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-46 | ValueLifecycle | 10268 / 6392 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-47 | DatePickerBinding | 5004 / 18848 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-48 | NodeTraversal | 2668 / 4144 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-49 | RadioReadOnly | 7600 / 20984 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-50 | ComboReadOnly | 20716 / 17376 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-51 | CheckBoxReadOnly | 4528 / 14596 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-52 | ValueChangedFlag | 1964 / 21448 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-53 | ControlsFollowup | 19800 / 18580 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-54 | ChoiceAdapter | 19068 / 19112 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-55 | BinderChoiceNull | 8344 / 15720 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-56 | ChoiceNullLookup | 6356 / 14840 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-57 | ChoiceNonNullSet | 17680 / 8300 | 0 / 0x00000000 | 0 | True | False | 0 |

### Full-B — 58/58 completed 0/0

| Run | Mode | JVM / runner PID | JVM signed / hex | Runner | Marker | Timeout | WER |
| --- | --- | --- | --- | ---: | --- | --- | ---: |
| run-01 | TableAdapterBulkMarkErrorDelivery | 19068 / 20072 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-02 | TableAdapterBulkMarkClose | 18460 / 20324 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-03 | TableAdapterRowRefreshClose | 21128 / 18620 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-04 | TableAdapterQueuedClose | 12616 / 11672 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-05 | TableEditRowIdentity | 18388 / 12444 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-06 | TableEditing | 18520 / 19124 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-07 | TableCancel | 11184 / 3584 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-08 | DataBinding | 11976 / 4008 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-09 | TextFieldSkinDisposal | 7364 / 15932 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-10 | TextFields | 4984 / 19280 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-11 | ValueFields | 6232 / 4360 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-12 | LovIntegration | 19436 / 8268 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-13 | BoundLovSetter | 20060 / 12524 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-14 | LovBindingInterleaving | 15644 / 18956 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-15 | ExternalLovReadOnly | 19268 / 15180 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-16 | WrapButtonOwnership | 20244 / 19160 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-17 | CurrencyLovDelayedCompletion | 3728 / 16240 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-18 | MoneyDecimal | 21432 / 1556 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-19 | FormLifecycle | 15980 / 4944 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-20 | Default | 15144 / 18044 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-21 | TableAdapterSearchMissDelivery | 19880 / 19276 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-22 | TableAdapterSearchWorkerClose | 5788 / 14376 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-23 | TableAdapterBulkWorkerClose | 18400 / 2880 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-24 | TableAdapterSearchListener | 8564 / 19264 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-25 | TextAreaToolbarOwnership | 19520 / 12824 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-26 | TableAdapterBulkClose | 4900 / 4524 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-27 | TextFieldLovDelayedCompletion | 20800 / 8084 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-28 | TableAdapterPagingClose | 6096 / 20196 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-29 | TextAreaLovDelayedCompletion | 10592 / 16708 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-30 | TabPaneSkinListeners | 2356 / 17008 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-31 | TextAreaSkinDisposal | 18200 / 12184 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-32 | ValidatorSubchanges | 16180 / 19904 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-33 | TableAdapterClose | 2660 / 3908 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-34 | TextAreaLovLifecycle | 17612 / 6088 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-35 | WrapButtonDeferred | 1776 / 20136 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-36 | Editors | 21256 / 6384 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-37 | EditorReentry | 18388 / 17788 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-38 | FormCancel | 8340 / 20040 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-39 | SceneKeyLookup | 14328 / 15144 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-40 | LovListenerLifecycle | 19372 / 6752 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-41 | LovDefaultValidation | 18212 / 4480 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-42 | SingletonCloseVeto | 11604 / 19300 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-43 | SingletonLifecycleMatrix | 9872 / 15324 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-44 | ValidatorScopedUnbind | 18412 / 21252 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-45 | ValidatorMultiControl | 3348 / 18932 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-46 | ValueLifecycle | 2804 / 20348 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-47 | DatePickerBinding | 18816 / 17196 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-48 | NodeTraversal | 19120 / 6712 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-49 | RadioReadOnly | 19332 / 13252 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-50 | ComboReadOnly | 11184 / 16176 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-51 | CheckBoxReadOnly | 17988 / 20020 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-52 | ValueChangedFlag | 15396 / 11008 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-53 | ControlsFollowup | 13260 / 18852 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-54 | ChoiceAdapter | 14968 / 20000 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-55 | BinderChoiceNull | 4676 / 20348 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-56 | ChoiceNullLookup | 19120 / 2732 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-57 | ChoiceNonNullSet | 20620 / 11364 | 0 / 0x00000000 | 0 | True | False | 0 |
| run-58 | TextFieldContextMenuLifecycle | 20536 / 15176 | 0 / 0x00000000 | 0 | True | False | 0 |

Recommendation: consider this complete regression evidence for a separate gate decision while retaining the original unexplained native incident. This Reply does not clear the gate.


---

## Reply PERF-014-FINAL

Published exact approved archived candidate. Baseline 0982d2112b8f8020d16f917adaab77caee29005d, final 93031bb15f03b89ace175278152b4a2a9d3d3c56. Decision 0b207e37a66a061aa4f8fc04ba019558dad292a5. Archive patch SHA-256 2fa7e590c16b3178cfedda393f78265ffd069be234d1749c6fcf0a0a20cd9b93; normalized source post-images and added probe matched before removing one EOF blank line in the smoke for diff --check. All three compiled smoke classes matched the original diagnostic hashes after that whitespace-only normalization. All 1,106 output files of the Maven rebuild matched the frozen B manifest 010b980d40a014e55692c539ca7f24a75e6087ddd40576a6b026a7207798fe61. Maven compile, runner parse, diff check 0.

Three fresh focused JVM/runner 0/0, extra instrumented focused 0/0, unchanged official focused runner 0, all 8 scoped modes 0/0 with no timeout (TextFields, TextFieldSkinDisposal, ValueFields, LovIntegration, ExternalLovReadOnly, WrapButtonOwnership, CurrencyLovDelayedCompletion, FormLifecycle). Raw evidence target/perf-014-final/matrix.csv. Prior approved diagnostic evidence remains intact: 20/20 PERF-014A and 128/128 PERF-014B. Original native failure confirmed and NOT_REPRODUCED; root cause UNKNOWN. Accepted residual risk applies only to that incident.

JInvTextField owns the lazy framework menu and extension lifecycle. Public skin delegates and stock TextField compatibility retained. Explicitly authorized difference: no framework menu before its first request. Existing app menus/handlers/bindings and JavaFX fallback preserved in tested routes. Two control references, no eager manager or new Action. Measured full shown allocation at N=400 157,028,744 → 138,995,880 B; held global shallow delta 76,411,464 → 64,067,968 B. N=20 first menu operations 27,720,000 → 20,616,192 B, repeated opens 17,834,704 → 19,263,480 B. Retained heap, physical touch and external applications UNKNOWN. Full ranges in original PERF-014 Reply.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"

Independent acceptance remains separate. Continue PERF-015 and mandatory PERF-016.


---

## Reply PERF-015

DONE. Baseline 93031bb15f03b89ace175278152b4a2a9d3d3c56, final ecad2198c3ab9badfd097fa490999a14d884db22. JInvTextArea owns lazy context-menu creation, configuration, and extensions via the existing TextControlMenu helper. Skin methods delegate and preserve API signatures. Menu and extensions survive skin replacement; no old skin menu callback remains. Existing toolbar, Scene editor registration and LOV code preserved. Before first request the framework menu is absent; LegacyEditorsSmoke explicitly requests the menu before checking the existing precedence assertions. Control adds two references, skin drops three menu references and retains one control reference for legacy delegates. No new eager manager or Action.

Three fresh focused JVMs and extra instrumented official all 0/0; unchanged official runner 0. Editors, TextAreaSkinDisposal, TextAreaToolbarOwnership, TextAreaLovLifecycle, TextAreaLovDelayedCompletion, FormLifecycle and TextFieldContextMenuLifecycle all JVM/runner 0/0, no timeout. Actual popup, synthetic mouse/keyboard/child requests, consumption, bound null/non-null, caller handler, custom order, skin replacement and real offline multiline FE cancel/accept with sentinel checked. Physical touch, clipboard writes and external-custom-skin compatibility UNKNOWN. Maven compile, runner parse and git diff --check passed.

Matched B median (min..max), 5/9, 20/100/400: 13,511,472 (13,466,128..13,522,560) → 12,552,144 (12,507,392..12,569,984); 65,861,704 (65,807,568..66,039,688) → 61,132,168 (61,028,336..61,305,472); 262,288,520 (262,235,672..262,484,912) → 243,279,240 (243,146,632..243,423,464). N=400 lifecycle µs 559,931 (458,787..727,613) → 444,676 (391,915..587,833). N=20 first open B 27,744,040 (27,717,680..27,808,712) → 20,622,240 (20,590,880..20,670,576), repeated 17,820,112 (17,799,936..17,862,120) → 19,237,984 (19,214,240..19,330,912). N=400 shown global shallow delta 135,287,672 → 123,031,272 B, ContextMenu 1,200 → 800 and 801 after one activation. No retained estimate. All measurement JVM/jcmd/outer exits 0. Commands and output in target/perf-015/measure.ps1, cost-exits.txt and matrix.csv.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextAreaContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"

Independent acceptance remains separate.


---

## Reply PERF-016

**GREEN — mandatory intermediate gate.** Verified production ecad2198c3ab9badfd097fa490999a14d884db22, exact isolated chain 0982d211 → 93031bb (PERF-014) → ecad219 (PERF-015). Both migrations published; original unexplained native incident remains UNKNOWN / NOT_REPRODUCED. Maven compile, runner parse and diff check passed. All 59 supported modes (57 original plus 2 menu modes) exited child/runner 0/0 with PASS and no timeout. Raw timing/process IDs/stdout/stderr in target/perf-016/matrix.csv. Reproduce with diagnostic target/perf-014/regression.ps1 -Directory target/perf-016 -FullCount 59 and priority order in modes.txt. No unrelated modes or Robot.

Field and area menus share the lazy TextControlMenu implementation. Exact control ownership, first/repeat popup and onShowing population, skin detach/replace, external bindings/precedence, real FE action, and stock TextField skin fallback were verified in sibling probes. No eager helper for unused menu features. Authorized behavior change: external code using getContextMenu().show() before the first framework request can now find null. A shown control's standard ContextMenuEvent opens the framework menu; callers may supply their own context menu or register their extensions. External usage and physical touch UNKNOWN. ISkinPopulatable compatibility delegates remain.

Fresh ecad219 measurements against matching pre-slice baselines, N=400: Field total FX allocations median 157,028,744 → 138,996,248 B (current 138,900,152..139,258,328), Area 262,288,520 → 243,195,536 B (243,050,632..243,318,840). Current N=20/100 Field 7,092,768/35,098,208 B, Area 12,509,120/61,100,720 B. N=20 first/repeated open Field 20,572,480/19,219,680 B, Area 20,662,312/19,264,120 B. First opens improve versus the original per-slice experiments, repeated opens allocate more; no guarantee on wall-time. Current N=400 shown global live shallow deltas 64,150,480 B Field and 123,045,912 B Area. ContextMenu counts before activation 400/800 and after one 401/801. Benchmarks 5/9, same fixtures and flags and all JVM/jcmd/wrapper exits 0. Raw ranges and phases in target/perf-016/measure.ps1 outputs. Retained sizes and paint UNKNOWN.

Remaining slices in authorized order: direct FE action, target/configuration separation, functional inner-button control ownership, visual wrapper, area toolbar/editor, then overflow. Current JInvTextField.getEditDialogAction still creates a temporary fallback button; JInvTextFieldButtonSkin owns overflow node and reads checkExcessTextLength; JInvWrapButton still selects LOV/FE; JInvTextAreaSkin still owns toolbar/editor configuration and editor Scene registration. No removal of ISkinPopulatable authorized. No production edits in this gate.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextAreaContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"

| Mode | JVM | Runner | Assertion |
| --- | ---: | ---: | --- |
| TextFieldContextMenuLifecycle | 0 | 0 | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 0 | 0 | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 0 | 0 | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 0 | 0 | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 0 | 0 | CTRL-106 PASS |
| TableAdapterQueuedClose | 0 | 0 | CTRL-077 PASS |
| TableEditRowIdentity | 0 | 0 | CTRL-075 PASS |
| TableEditing | 0 | 0 | GUI-005 PASS |
| TableCancel | 0 | 0 | GUI-006 PASS |
| DataBinding | 0 | 0 | GUI-009 PASS |
| TextFieldSkinDisposal | 0 | 0 | CTRL-049 PASS |
| TextFields | 0 | 0 | GUI-012 PASS (tested matrix) |
| ValueFields | 0 | 0 | VF-001 PASS |
| LovIntegration | 0 | 0 | CTRL-031 PASS |
| BoundLovSetter | 0 | 0 | CTRL-044 PASS |
| LovBindingInterleaving | 0 | 0 | CTRL-045 PASS |
| ExternalLovReadOnly | 0 | 0 | CTRL-061 PASS |
| WrapButtonOwnership | 0 | 0 | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 0 | 0 | CTRL-091 PASS |
| MoneyDecimal | 0 | 0 | NUM-001 PASS (tested invariants) |
| FormLifecycle | 0 | 0 | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 0 | 0 | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 0 | 0 | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 0 | 0 | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 0 | 0 | CTRL-092 PASS |
| TableAdapterSearchListener | 0 | 0 | CTRL-081 PASS |
| TextAreaToolbarOwnership | 0 | 0 | CTRL-066 PASS |
| TableAdapterBulkClose | 0 | 0 | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 0 | 0 | CTRL-078 PASS |
| TableAdapterPagingClose | 0 | 0 | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 0 | 0 | CTRL-062 PASS |
| TabPaneSkinListeners | 0 | 0 | CTRL-054 PASS |
| TextAreaSkinDisposal | 0 | 0 | CTRL-053 PASS |
| ValidatorSubchanges | 0 | 0 | CTRL-052 PASS |
| TableAdapterClose | 0 | 0 | CTRL-051 PASS |
| TextAreaLovLifecycle | 0 | 0 | CTRL-050 PASS |
| WrapButtonDeferred | 0 | 0 | CTRL-043 PASS |
| Editors | 0 | 0 | GUI-004 PASS |
| EditorReentry | 0 | 0 | GUI-007 PASS |
| FormCancel | 0 | 0 | CTRL-022 PASS |
| SceneKeyLookup | 0 | 0 | CTRL-024 PASS |
| LovListenerLifecycle | 0 | 0 | CTRL-026 PASS |
| LovDefaultValidation | 0 | 0 | CTRL-027 PASS |
| SingletonCloseVeto | 0 | 0 | CTRL-032 PASS |
| SingletonLifecycleMatrix | 0 | 0 | CTRL-035 PASS |
| ValidatorScopedUnbind | 0 | 0 | CTRL-033 PASS |
| ValidatorMultiControl | 0 | 0 | CTRL-036 PASS |
| ValueLifecycle | 0 | 0 | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 0 | 0 | CTRL-002 PASS |
| NodeTraversal | 0 | 0 | CTRL-003 PASS |
| RadioReadOnly | 0 | 0 | CTRL-006 PASS |
| ComboReadOnly | 0 | 0 | CTRL-007 PASS |
| CheckBoxReadOnly | 0 | 0 | CTRL-009 PASS |
| ValueChangedFlag | 0 | 0 | CTRL-013 PASS |
| ControlsFollowup | 0 | 0 | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 0 | 0 | CTRL-015 PASS |
| BinderChoiceNull | 0 | 0 | CTRL-017 PASS |
| ChoiceNullLookup | 0 | 0 | CTRL-018 PASS |
| ChoiceNonNullSet | 0 | 0 | CTRL-019 PASS |


---

## Reply ARCH-001

DONE. Baseline ecad2198c3ab9badfd097fa490999a14d884db22, final ab771153acc644fbb5586842437b0f0696459906. One shared JInvFEDialog.edit(target, converter) operation. The ordinary JInvTextField fallback uses it directly and no longer constructs a temporary JInvFEButton. A configured inner FE still receives fire(), retaining disabled, custom action and converter behavior. JInvFEButton's existing constructors, target check and handler share the same dialog implementation. No new fields or per-control objects. TextArea and overflow still use their separate visual paths in this slice. F7 subclass override unchanged.

The same real shown dialog fixture passed on baseline and candidate. It verified direct, menu, synthetic CTRL+E through actual Scene keyboard registration, configured action/converter/disabled, programmatic dismissal, read-only, exact model writes and sentinel isolation, skin replacement. The temporary-button target-tooltip hook ran once on baseline and zero times in candidate fallback. Matched G1, 5/9, direct dialog cancel including normal dialog overhead: exact FX median 1,066,448 (1,065,736..1,084,168) → 1,030,664 (1,029,784..1,048,184) B. This is execution-path allocation, not live heap. Baseline characterization first encountered two explained fixture setup errors (missing window at keyboard init and default application preferences requiring app id); archived and corrected with an attached Stage plus in-memory application settings. No native input or editor process launch.

Three fresh focused JVMs and extra instrumented equivalent exited 0/0; original official focused runner 0. Ten scoped modes all 0/0: both menu modes, TextFieldSkinDisposal, TextFields, LovIntegration, ExternalLovReadOnly, CurrencyLovDelayedCompletion, MoneyDecimal, FormLifecycle and TextAreaSkinDisposal. Maven compile, parse and diff check passed. Exact outputs in target/arch-001/matrix.csv and characterize.ps1. Preexisting external subclass compatibility remains UNKNOWN.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -FEActionDelegation -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-002

DONE. Baseline ab771153acc644fbb5586842437b0f0696459906; final ce6b0540216e40b9e0f85617b5e5d837ec194c6f. JInvButton target association is now a final package-private operation using the existing properties map. Association/removal does not configure tooltip, disabled binding or external registration. Legacy public setTextField retains its original branches, null no-op and failure ordering. JInvFEButton, LOV subclass and external FXML idTextField controller association retain legacy entry points. JInvTextField uses the target-only operation for the exact detached built-in inner FE with the ordinary bind flag and explicitly applies the previous configuration/actions. Subclasses, parented external and other configured buttons still use the virtual setter. No new public API, permanent state, per-control manager or tooltip behavior change.

Baseline legacy characterization 0; candidate characterization 0; three fresh focused and additional instrumented 0/0; unchanged original runner 0. Tests cover FXML id and linking, pre-parent/external registration, reassociation/null, bound tooltip identity, bound disable legacy partial failure, controlled target-only attach/detach and readOnly/editability. Nine scoped regressions 0/0: FEActionDelegation, SceneKeyLookup, ExternalLovReadOnly, WrapButtonOwnership, CurrencyLovDelayedCompletion, TextFieldSkinDisposal, TextAreaSkinDisposal, LovIntegration, BoundLovSetter. Compile, parse, diff check passed. Logs target/arch-002.

Warmed reassociation 10,000 times allocated 320,056 FX B (~32 B/map replacement), no new side-state or Tooltip. Existing overflow still creates then discards a Tooltip through legacy configuration; PERF-009 isolated detached Tooltip median 10,669,112 B/400, and PERF-013 showed moving its creation into target configuration erases most expected savings. No new overflow claim under ARCH-002. External application compatibility UNKNOWN.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ButtonTargetAssociation -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-003

DONE. Baseline ce6b0540216e40b9e0f85617b5e5d837ec194c6f, final b56c650b0772562b8bf8d9645bcfe6f23a46e767. JInvTextField owns one nullable functional button reference, and its selection policy preserves LOV over FE. Currency uses the same control selection. The installed skin connects the selected button, disposes only visual bindings, and does not clear the control selection. Legacy setInnerButton on the exact active wrapper delegates to the control; independent wrapper instances retain legacy standalone selection. The wrapper keeps its existing displayed-button reference for binding provenance and the deferred callback guard. No eager ObjectProperty/listener on the field, new manager, extra wrapper or selection allocation. Minimal additive getConfiguredInnerButton and displayInnerButton bridge control and skin packages. External applications UNKNOWN.

Baseline and candidate characterization passed, with explicit expected difference: existing functional button (LOV, currency, or caller) reattaches on skin replacement rather than being lost. TextFieldSkinDisposalSmoke changed only the previous expectation of an empty replacement and continues asserting retired wrapper isolation; focused coverage adds live replacement bindings and exact actions. Runtime tests verify standalone/custom skin, same LOV object and one write, F9, readOnly, legacy wrapper set/clear and currency, no old action. Existing ABA/bound-setter cases preserved. External-button suppression and previously accepted precedence unchanged; unresolved coexistence policy not redefined.

Maven compile, runner parse, diff check passed. Three fresh focused & extra instrumented official 0/0, unchanged official focused runner 0. Thirteen scoped modes 0/0: TextFieldSkinDisposal, FEActionDelegation, ButtonTargetAssociation, WrapButtonOwnership, WrapButtonDeferred, TextFieldLovDelayedCompletion, CurrencyLovDelayedCompletion, BoundLovSetter, LovBindingInterleaving, ExternalLovReadOnly, MoneyDecimal, FormLifecycle, TextFieldContextMenuLifecycle. Exact logs in target/arch-003.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldInnerButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-004

**NO_CHANGE / audit complete.** Baseline and final b56c650b0772562b8bf8d9645bcfe6f23a46e767. ARCH-003 already makes the migrated wrapper a visual binding adapter and delegates legacy active wrapper selection to the owning control; standalone wrapper preserves prior LOV-over-FE for external callers. No further compatible simplification demonstrated. Public getButton and getInnerButton remain used by validation; SceneKeyManager follows CONTROL_PARENT, and the CSS selector is in general.css.

Ignored shown prototype target/arch-004/WrapperPlacementAudit.java, javac/JVM 0. At field width 260 the existing wrapper and direct button both measured width 71 in this sample, and both fired the caller handler. However the actual node found by .button_in_textfield changed from JInvWrapButton to JInvButton, the graphic parent changed, the functional button became a direct child, the legacy getButton returned a detached wrapper, the logical CONTROL_PARENT disappeared, and focusTraversable changed false → true. Thus direct placement cannot be adopted under the existing API and CSS contract. Legacy validation/keyboard/native routing beyond observed flags remains unproven in the prototype. No production, persistent state, or allocation delta; no savings credited. PERF-011 measured the actual existing 400 wrappers at 275,200 shallow class bytes, excluding their dependencies. ARCH-003's verified WrapButtonDeferred/Ownership and related regressions remain applicable at this unchanged SHA.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -WrapButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-005

**BLOCKED / read-only characterization.** Baseline and final b56c650b0772562b8bf8d9645bcfe6f23a46e767. JInvTextAreaSkin currently owns toolbar composition/FE, exact Scene EDIT_EXTERNAL registration and its editor action. JInvTextArea.getToolBar constructs a disconnected ToolBar without the framework skin. The current external-editor worker captures the skin and later reads getSkinnable().getText and calls Controls.setValue on the worker. The source establishes exposure to retired-skin and FX-thread concerns; it does not establish how an admitted late editor result should be handled after detach/replacement or an intervening text edit.

ExternalEditorManager has a private constructor and static singleton. The actual success path writes a temporary file and calls ProcessBuilder.start or Desktop.open, with no supported offline result provider found in the authorized classes. Its public settings facility supplies executable paths, not an in-memory editor substitute. Existing toolbar/Scene tests check exact ownership but do not drive a real in-flight editor completion or original error delivery. No editor process or write outside ignored fixtures, no private injection, no speculative toolbar/worker migration. To complete this slice, authorize a non-process editor-result boundary and decide admission after detach vs skin replacement separately from overwrite policy for intervening text edits. Do not infer cancellation.

Current SHA characteristic regression, all JVM/runner 0/0, no timeout: TextAreaSkinDisposal, TextAreaToolbarOwnership, TextAreaLovLifecycle, TextAreaLovDelayedCompletion, TextAreaContextMenuLifecycle. Commands and outputs at target/arch-005/matrix.csv, from target/perf-014/regression.ps1. No production/API/state/allocation delta. ARCH-006 only depends on the target separation and TextField ownership and remains independent.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextAreaToolbarOwnership -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-006

DONE. Baseline b56c650b0772562b8bf8d9645bcfe6f23a46e767, final 515d01fd20ba491bc39044f939191b85229b7a08. Approved JInvFEButton(Node, Tooltip) overload preserves both legacy constructor sequences and explicit null. Skin keeps the same exact eagerly observable JInvFEButton and visual configuration, using the final SMALL colored graphic and null tooltip. JInvTextField attaches its target without the discarded tooltip or external configuration. FE handler delegates to the target control's full-editor action, preserving the converter and custom action/target behavior. Skin now owns clipping geometry and measurement; public overridable checkExcessTextLength remains the entry point with identical width/font/15px rule and tooltip call path. No per-control fields, cache, extra eager object, FXML change or lazy node. Stock TextField association remains on the original public route. No in-repo production getButtonToolTipText overrides; unknown external overrides no longer receive the discarded overflow-tooltip read.

Matched baseline and candidate real shown FE dialogs and behavior passed (accept/cancel, readOnly, converter, correct field, separate inner FE handler, external/LOV, short/long/short, font/width, specialized currency, explicit custom/null constructor, FXML/legacy, immediate lookup/order/class and skin replacement). Baseline initial fixture was stale after the authorized PERF-014 lazy menu change and exited 1; archived, corrected to request the existing menu on both variants. Three fresh focused plus extra instrumented official 0/0; unchanged official focused runner 0; 15 scoped modes 0/0, no timeout. Maven compile, parse, diff checks passed. Raw target/arch-006/matrix.csv and characterize.ps1.

Whole shown FX B medians, baseline → candidate, N=20/100/400:
- Short: 7,086,688 → 6,467,576; 35,007,728 → 31,887,704; 138,852,944 (138,762,544..138,961,000) → 126,103,520 (126,036,344..126,439,776).
- Mixed quarter overflow: 7,652,384 → 7,031,544; 37,830,520 → 34,809,120; 150,167,904 (150,082,112..150,342,160) → 137,982,056 (137,845,312..138,287,832).
- All overflow: 8,796,800 → 8,175,064; 43,554,856 → 40,433,680; 172,953,440 (172,895,232..173,036,936) → 160,488,832 (160,373,632..160,572,680).

G1 256m–1024m, separate JVM per phase/workload, 5 warmups/9 samples. N=400 12.19–12.75 MB saved; wall-time ranges overlap. Nested skin 61,264,280 → 49,047,920 B per 400. Fresh first activation median 67,120 → 67,120 B, same node; short-to-long warmed layout median 52,560 → 52,560 B; no shifted creation cost observed. One N=400 jcmd run per variant shows global shallow delta 63,940,232 → 63,367,320 B, 400 JInvFEButton and 400 JInvTooltipValue in each. Retained heap and native input/paint UNKNOWN. All final measurement JVMs, jcmd and wrappers exit 0. Exact time/byte ranges in target/arch-006/benchmark.ps1 and measure-activation.ps1 outputs.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -FEButtonConstruction -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-007

DONE / READ-ONLY. Baseline and final 515d01fd20ba491bc39044f939191b85229b7a08. Inventory of all ten in-repo skin classes with source paths and call sites is in target/arch-007/skin-inventory.txt and behavior-sites.txt.

| Skin | Presentation and remaining behavioral ownership |
| --- | --- |
| controls/skin/JInvTextFieldButtonSkin | Geometry, clipping and visual bindings appropriate; immediate wrapper/overflow affordances; framework menu and FE action now delegated. Stock TextField retains its own compatible skin-menu path. |
| controls/skin/JInvTextAreaSkin | Toolbar layout/visual widths are presentation. initToolBar, updateExternalEditorAction, editInExtEditor own composition, keyboard registration, editor service and worker/model delivery. ARCH-005 blocked on offline completion seam. |
| controls/skin/JInvComboBoxListViewSkin | forceCommitValue converts editable text, applies model value, normalizes editor; compare existing readOnly/converter failure contracts before relocation. |
| controls/skin/BigDecimalFieldSkin | Spinner arrows and editor presentation; NumberTextField action/focus conversion and Timeline repeat invoke numeric mutation. Check hold/release lifecycle and bound values before any slice. |
| controls/skin/JInvTimeSkin | ActionFactory buttons delegate time changes to field. Focus styling and layout visual; examine listener disposal and keep increase/decrease semantics control-owned. |
| controls/skin/JInvTableViewSkin | Virtual flow/header/layout and visibility visual; refreshFromAdapterSafe and dataset/filter status attach to data lifecycle. Verify ownership before moving any subscriptions. |
| controls/treetableex/JInvTreeTableViewSkin | Virtual flow visibility and status presentation, inspect data attachment separately if expanded. |
| controls/sheet/JInvPropertySheetSkin | Grid layout visual; editor creation, LOV and get/set adapter conversion have behavioral contracts requiring concrete caller characterization. |
| controls/skin/JInvTabPaneSkin | Left tab CSS presentation and listeners; keep scope visual. |
| controls/skin/JInvToolBarSkin | CSS metadata, spacing and alignment presentation. |

CTRL-108 current shown DataSet fixture repro, native JVM 0: for equal-but-distinct X/A, original delivery shows [0:X:false:false,1:A:true:true]; suppressing stale-slot refresh via ignored adapter override shows [0:A:false:false,1:X:false:false] although list A is marked at index 1. Unequal move renders in both routes; zero foreign writes in all tests. Local JavaFX25 bytecode shows Cell.isItemChanged uses Object.equals and TableRow skips updateItem when the same index appears unchanged by equals; TableCell also consults its own equality guard. A second ignored run installed the public TableView rowFactory / protected TableRow.isItemChanged identity override and recovered [0:X:false:false,1:A:true:true] with suppression in the same fixture (JVM 0). This isolates JavaFX row equality as sufficient for the observed stale rendering, not a production change or proof across external custom row factories, focus, editing, or corporate filters. No private access, scan, or full refresh. Evidence target/arch-007/MarkMovedAudit.java, mark.stdout, identity-row.stdout, javafx-table.javap.

Ranked next controlled slices: (1) offline editor completion seam and explicitly owned FX result delivery; (2) CTRL-108 supported row identity/factory contract preserving user factories, focus/edit and refresh channels; (3) ComboBox commit/readOnly and spinner bound lifecycle independently; (4) supported CSS/measurement profiling by actual call site. PERF-009 saw 2.3–3.0 kB per check plus CSS iterator/event registration stacks; current ARCH-006 moves geometry, without claiming a cheaper measure or suggesting a per-field cache. Binder external FXEntity ownership UNKNOWN. ISkinPopulatable remains used by IContextMenuAppendable, ParamCellTextField, framework skins, and custom-skin fallback in JInvTextField; external compatibility unknown and removal needs explicit API decision. No state/allocation/production delta.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterRowRefreshClose -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ARCH-008

**GREEN — 63/63 modes.** Assignment 98856c3c and resume decision 0b207e37a66a061aa4f8fc04ba019558dad292a5. Package baseline 0982d2112b8f8020d16f917adaab77caee29005d, final production 515d01fd20ba491bc39044f939191b85229b7a08. Exact fast-forward chain of six scoped production commits, no untracked/staged production changes. Independent acceptance remains separate.

| Task | Disposition | Production commit / evidence |
| --- | --- | --- |
| PERF-014 | DONE | 93031bb15f03b89ace175278152b4a2a9d3d3c56. Archived tested TextField menu, signed-off residual risk and new 0/0 scoped verification. |
| PERF-015 | DONE | ecad2198c3ab9badfd097fa490999a14d884db22. TextArea uses shared lazy control-owned menu. |
| PERF-016 | GREEN | Read-only intermediate gate, 59/59 actual native/runner 0/0 at ecad219. |
| ARCH-001 | DONE | ab771153acc644fbb5586842437b0f0696459906. Shared direct FE dialog, configured fire preserved. |
| ARCH-002 | DONE | ce6b0540216e40b9e0f85617b5e5d837ec194c6f. Target-only association and legacy configuration paths. |
| ARCH-003 | DONE | b56c650b0772562b8bf8d9645bcfe6f23a46e767. Control selection and functional instance survive skin replacement. |
| ARCH-004 | NO_CHANGE | Audit demonstrated incompatible direct placement/lookup/focus and logical parent. Existing thin delegation retained. |
| ARCH-005 | BLOCKED | External editor success path has no approved offline result seam; no toolbar/worker migration. |
| ARCH-006 | DONE | 515d01fd20ba491bc39044f939191b85229b7a08. Final overflow decoration only, target-only, geometry in skin; same immediate exact-class node. |
| ARCH-007 | DONE / READ-ONLY | Ten skins classified, TableRow equality demonstrated with public identity experiment, no table edits. |
| ARCH-008 | GREEN | Final regression and matched measurements below. |

### Final architecture

    JInvTextField ── owns ── TextControlMenu (lazy), functional innerButton, LOV > FE selection
      │                      FE action and overflow target association
      └── installed skin ── clips and lays out text, owns overflow affordance and wrapper bindings
                                 └── delegates FE to the original target control
    JInvTextArea ── owns ── TextControlMenu (lazy), menu extensions and existing LOV
      └── installed skin ── layout + legacy toolbar composition, FE/external worker and Scene action
                                 └── toolbar/editor ownership migration remains blocked

Framework menu property may be null before first request; callers can issue the standard ContextMenuEvent on a shown control or supply their own menu. Legacy ISkinPopulatable and wrapper access remain. Framework skin for stock TextField preserves its prior menu path. TextField adds two menu references and one nullable selected-button reference; wrapper keeps only its prior displayed reference for deferred binding/cleanup. TextArea adds two control references; skin removes three menu references and adds one delegate owner reference. The helper allocates only on feature use. No eager Action/manager or app-global mutable cache was added; ordinary FE fallback no longer constructs a temporary button. Existing exact overflow class/identity and tooltip behavior preserved in tested paths, with legacy external overrides and application consumers UNKNOWN.

### Matched aggregate measurements

Oracle Java 25.0.1, FX25+29, G1 256m–1024m, 5 warmup / 9 measured repetitions, same CSS/font/text and actual shown lifecycle. Baseline from verified frozen original production class tree. Final from production build. Stock includes explicit skin install. Columns are exact FX-thread allocated bytes and shown time in microseconds, as median (min..max). Time through post-layout pulse excludes paint. All individual logs and phase ranges in target/arch-008. Initial ignored toolbar fixture exited 1 because it assumed two default toolbar items. Source registers the second item only on an editable transition, so the corrected fixture asserts one initial FE item and exact item identity across showing. Prior logs preserved. No production deviation.

| Workload | N | Baseline FX bytes | Final FX bytes | Baseline µs | Final µs |
| --- | ---: | --- | --- | --- | --- |
| stock | 20 | 2812408(2811888..2896824) | 2812616(2811952..2889096) | 26994(20954..38246) | 28302(23424..33977) |
| stock | 100 | 13802304(13776752..13843688) | 13802304(13776368..13844200) | 34417(31471..48867) | 36103(32495..56095) |
| stock | 400 | 54529984(54357920..55043920) | 54451808(54322624..55003160) | 116038(71439..146693) | 134805(74148..233336) |
| field | 20 | 8031488(8031488..8042296) | 6464600(6432608..6469224) | 52274(44627..86409) | 331613(114511..938946) |
| field | 100 | 39757960(39750240..39902192) | 31725360(31683192..31760736) | 103779(84206..165962) | 287452(160875..504988) |
| field | 400 | 157452544(157393160..157627808) | 126093848(125994880..126228312) | 252840(235708..358629) | 215591(190433..415888) |
| area | 20 | 13468224(13450864..13513224) | 12507776(12483472..12553944) | 144583(85363..216095) | 82478(75136..132049) |
| area | 100 | 65902672(65803336..65955328) | 61098720(61028296..61197424) | 176132(151663..215944) | 173057(130657..227388) |
| area | 400 | 262301640(262263432..262624824) | 243271992(243188264..243461352) | 528370(448852..758508) | 518995(374229..686225) |

Measured phase and activation excerpts (absolute FX bytes and time):

- baseline field-total: warm N=400 phase=constructor us=155521(88786..202633) FXbytes=92595464(92569992..92743696)
- baseline field-total: warm N=400 phase=applyCss us=64116(60876..115722) FXbytes=46745600(46737856..46750656)
- baseline field-total: warm N=400 phase=layout us=9905(8132..52117) FXbytes=5123592(5097992..5133336)
- baseline area-total: warm N=400 phase=constructor us=200179(155955..365402) FXbytes=104003016(103971208..104198640)
- baseline area-total: warm N=400 phase=applyCss us=260741(224235..332708) FXbytes=133499864(133499864..133557464)
- baseline area-total: warm N=400 phase=layout us=27253(22066..51141) FXbytes=7234056(7208456..7257520)
- baseline field-nested: n=400 constructor B=92323256(92307200..92380584) skin-creation B=75558456(75548800..75615328) constructor us=218183(168634..880817) skin-creation us=170684(140587..756935)
- baseline field-menu: N=20 first FXbytes=27715520(27690240..27776856) us=322421(263147..672172)
- baseline field-menu: N=20 repeat FXbytes=17829768(17812288..17870928) us=322299(236272..531268)
- baseline area-menu: N=20 first FXbytes=27743648(27715248..27808712) us=280896(265011..347173)
- baseline area-menu: N=20 repeat FXbytes=17818464(17799200..17862232) us=261465(236375..275963)
- baseline overflow: fresh first activation FX B=67120(67120..67192) us=30411(20500..31115)
- baseline toolbar: toolbar activation B=31448(31448..31448) us=30915(21470..31237)
- final field-total: warm N=400 phase=constructor us=100237(65541..121994) FXbytes=62349032(62275208..62473896)
- final field-total: warm N=400 phase=applyCss us=74426(61512..147270) FXbytes=46382656(46382656..46382656)
- final field-total: warm N=400 phase=layout us=9013(7532..126329) FXbytes=5094792(5069192..5104392)
- final area-total: warm N=400 phase=constructor us=145981(93314..217181) FXbytes=85933232(85891472..86086408)
- final area-total: warm N=400 phase=applyCss us=278302(174317..518171) FXbytes=133087064(133087064..133106264)
- final area-total: warm N=400 phase=layout us=28486(21936..85106) FXbytes=7234056(7186056..7256456)
- final field-nested: n=400 constructor B=62351432(62297600..62515264) skin-creation B=49053008(49030400..49212864) constructor us=87479(64545..106097) skin-creation us=65534(46264..82816)
- final field-menu: N=20 first FXbytes=20727680(20708296..20776176) us=270127(255929..435602)
- final field-menu: N=20 repeat FXbytes=19347448(19325536..19448992) us=267253(242687..323263)
- final area-menu: N=20 first FXbytes=20685168(20663696..20733680) us=265172(248401..278167)
- final area-menu: N=20 repeat FXbytes=19319584(19257936..19382752) us=255196(246377..274107)
- final overflow: fresh first activation FX B=67120(67056..67192) us=30920(2103..31373)
- final toolbar: toolbar activation B=31448(31448..31496) us=30366(30017..31841)

N=400 shown live shallow deltas after diagnostic GC (one isolated process per variant, global heap delta from corresponding warm base):

- field baseline: 76,385,016 shown B; ContextMenu 800 shown and 800 after one menu/LOV feature activation.
- field candidate: 63,374,872 shown B; ContextMenu 400 shown and 401 after one menu/LOV feature activation.
- area baseline: 135,304,976 shown B; ContextMenu 1200 shown and 1200 after one menu/LOV feature activation.
- area candidate: 122,971,032 shown B; ContextMenu 800 shown and 801 after one menu/LOV feature activation.

Counts are global shallow samples. No retained/dominator, general retention or native paint inference. ARCH-001 measured 35,784 fewer FX bytes per median warmed dialog cancel, including real dialog overhead. ARCH-006 direct measurements saved ~12.19–12.75 MB/400 in three overflow mixes with no median first-activation allocation change. Aggregate gains above are measured independently and individual figures are not summed.

Remaining risks in order: add an approved offline external-editor completion boundary and decide result admission; characterize supported TableRow factories before revisiting CTRL-108; audit ComboBox and spinner editing lifecycles; pursue measured CSS/overflow text costs only with visual equivalence. Production SQL/transactions, corporate TaskContext/Binder, real currency, external-process delivery, native input/focus/touch, MDI/WAIT, retained heap and paint are outside this verification. Original PERF-014 incident UNKNOWN / NOT_REPRODUCED; approved gate applies only to it. CTRL-079 remains UNKNOWN / NOT_REPRODUCED and was not rerun.

### Independent Windows reruns

From repo root, with IDEA Maven on PATH and MAVEN_ARGS=-o, use the tracked runner with the following switches and settings file.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextAreaContextMenuLifecycle -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -FEActionDelegation -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ButtonTargetAssociation -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TextFieldInnerButtonOwnership -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -FEButtonConstruction -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkErrorDelivery -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkMarkClose -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterRowRefreshClose -SettingsFile "D:\Java\.m2\settings.xml"

### Regression matrix

Faithful ignored recorder with immediate native child exit, outer process exit and timestamps/PIDs/streams in target/arch-008/matrix.csv. Compile, AST parse, diff check and remote scope verification captured separately. No opt-in Robot or unresolved CTRL-014/034/CAL-TIME-001.

| Mode | JVM | Runner | Timeout | Assertion |
| --- | ---: | ---: | --- | --- |
| FEButtonConstruction | 0 | 0 | False | ARCH-006 PASS (construction, dialog, overflow and skin lifecycle) |
| TextFieldInnerButtonOwnership | 0 | 0 | False | ARCH-003 PASS (control selection and wrapper lifecycle) |
| ButtonTargetAssociation | 0 | 0 | False | ARCH-002 PASS (target association and legacy configuration) |
| FEActionDelegation | 0 | 0 | False | ARCH-001 PASS (real dialog, FE routing and legacy configured button) |
| TextFieldContextMenuLifecycle | 0 | 0 | False | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 0 | 0 | False | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 0 | 0 | False | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 0 | 0 | False | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 0 | 0 | False | CTRL-106 PASS |
| TableAdapterQueuedClose | 0 | 0 | False | CTRL-077 PASS |
| TableEditRowIdentity | 0 | 0 | False | CTRL-075 PASS |
| TableEditing | 0 | 0 | False | GUI-005 PASS |
| TableCancel | 0 | 0 | False | GUI-006 PASS |
| DataBinding | 0 | 0 | False | GUI-009 PASS |
| TextFieldSkinDisposal | 0 | 0 | False | CTRL-049 PASS |
| TextFields | 0 | 0 | False | GUI-012 PASS (tested matrix) |
| ValueFields | 0 | 0 | False | VF-001 PASS |
| LovIntegration | 0 | 0 | False | CTRL-031 PASS |
| BoundLovSetter | 0 | 0 | False | CTRL-044 PASS |
| LovBindingInterleaving | 0 | 0 | False | CTRL-045 PASS |
| ExternalLovReadOnly | 0 | 0 | False | CTRL-061 PASS |
| WrapButtonOwnership | 0 | 0 | False | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 0 | 0 | False | CTRL-091 PASS |
| MoneyDecimal | 0 | 0 | False | NUM-001 PASS (tested invariants) |
| FormLifecycle | 0 | 0 | False | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 0 | 0 | False | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 0 | 0 | False | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 0 | 0 | False | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 0 | 0 | False | CTRL-092 PASS |
| TableAdapterSearchListener | 0 | 0 | False | CTRL-081 PASS |
| TextAreaToolbarOwnership | 0 | 0 | False | CTRL-066 PASS |
| TableAdapterBulkClose | 0 | 0 | False | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 0 | 0 | False | CTRL-078 PASS |
| TableAdapterPagingClose | 0 | 0 | False | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 0 | 0 | False | CTRL-062 PASS |
| TabPaneSkinListeners | 0 | 0 | False | CTRL-054 PASS |
| TextAreaSkinDisposal | 0 | 0 | False | CTRL-053 PASS |
| ValidatorSubchanges | 0 | 0 | False | CTRL-052 PASS |
| TableAdapterClose | 0 | 0 | False | CTRL-051 PASS |
| TextAreaLovLifecycle | 0 | 0 | False | CTRL-050 PASS |
| WrapButtonDeferred | 0 | 0 | False | CTRL-043 PASS |
| Editors | 0 | 0 | False | GUI-004 PASS |
| EditorReentry | 0 | 0 | False | GUI-007 PASS |
| FormCancel | 0 | 0 | False | CTRL-022 PASS |
| SceneKeyLookup | 0 | 0 | False | CTRL-024 PASS |
| LovListenerLifecycle | 0 | 0 | False | CTRL-026 PASS |
| LovDefaultValidation | 0 | 0 | False | CTRL-027 PASS |
| SingletonCloseVeto | 0 | 0 | False | CTRL-032 PASS |
| SingletonLifecycleMatrix | 0 | 0 | False | CTRL-035 PASS |
| ValidatorScopedUnbind | 0 | 0 | False | CTRL-033 PASS |
| ValidatorMultiControl | 0 | 0 | False | CTRL-036 PASS |
| ValueLifecycle | 0 | 0 | False | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 0 | 0 | False | CTRL-002 PASS |
| NodeTraversal | 0 | 0 | False | CTRL-003 PASS |
| RadioReadOnly | 0 | 0 | False | CTRL-006 PASS |
| ComboReadOnly | 0 | 0 | False | CTRL-007 PASS |
| CheckBoxReadOnly | 0 | 0 | False | CTRL-009 PASS |
| ValueChangedFlag | 0 | 0 | False | CTRL-013 PASS |
| ControlsFollowup | 0 | 0 | False | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 0 | 0 | False | CTRL-015 PASS |
| BinderChoiceNull | 0 | 0 | False | CTRL-017 PASS |
| ChoiceNullLookup | 0 | 0 | False | CTRL-018 PASS |
| ChoiceNonNullSet | 0 | 0 | False | CTRL-019 PASS |

STOP after this reply.


---

## Reply ACT-001

DONE / READ-ONLY. Production baseline and final 515d01fd20ba491bc39044f939191b85229b7a08. Reference inspected using git show at c34fffdc7f48c791cd2ec47a14b76915aa61565c, including six action classes, FormTools, localized resources and reference tests. Actual resolved ControlsFX 11.2.6 inspected with javap. No tracked or reference edits. Full descriptor inventory target/act-001/legacy-abi.txt (javap -protected -s), ControlsFX ABI/instructions in controlsfx-abi-bytecode.txt, consumer paths/lines and cast/mutation sites in consumers.txt and compatibility-sites.txt. 64 Java files matched the broad inventory; exact-name counts IAction 34, JInvAction 12, ActionFactory 37, SceneKeyManager 3, SceneKeyBinder 1, TaskHandler 4 (overlapping file counts). Repo main resource FXML search showed no matching direct action attributes in the queried patterns; runtime controller linking, named button/icon metadata and external FXML remain separate.

| Priority | Legacy source/ABI contract | Reference comparison |
| --- | --- | --- |
| 1 | IAction extends EventHandler and supports custom implementations, default methods, optional writable BooleanProperty, no-arg and nullable event dispatch. Table/TreeTableContextMenuFactory each instantiate two custom IAction; JInvSecurityService has StubAction/WrapAction. JInvParallelAction extends JInvAction; AbstractBaseController/JInvTable/JInvButton use concrete casts, handlers and registration. | ForeAction is final, requires a StandardAction and non-null Consumer. No legacy facade or hook support. Do not force custom operations into the standard catalog. Keep virtual dispatch, erased descriptors, constructors, serialized enum names/order and nested JInvAction.JInvTask ABI. |
| 2 | SceneKeyManager#addAction/doAction/getActionMap uses ordered mutable Pair lists and resolves focus Control -> CONTROL_PARENT/visual parent -> dataset table -> first scene-wide match. Selection precedes enabled/security check; denied candidate shadows later entries without consuming. Default key event RELEASED. Separate legacy SceneKeyBinder callback maps coexist. JInvKeyboardManager and TextAreaSkin mutate lists in place. | ActionKeyBinder uses one FX-thread Scene filter for PRESSED, rejects overlapping Scene keys and consumes even disabled matches before accelerators. Close removes only own filter/validators. Both old scoped shadowing and original JInvEvent(control, place, original key) would change if copied directly. Reference event source is the action and target is the original target. |
| 3 | JInvAction#handle checks requested enabled and separate security; ERROR_ON_ACTION rechecks with TaskContext, other choices use cached admission. JInvButton applies DISABLE/HIDE and uses optional enabled binding. Scope/alias of cached security with ID change needs characterization; real corporate security UNKNOWN. | ControlsFX disable bit alone cannot encode requested enabled versus admission and visual policy. No security strategy/recheck counterpart in reference. |
| 4 | JInvAction#handle, #handleBeforeParallel and JInvTask#call/succeeded/failed/cancelled, ThreadPoolManager#executeTask and IFormStateListener#addWaitAction/removeWaitAction form a workflow. WAIT/message binding and submission start before worker; TaskHandler sees the original event and concrete Task; deferred next-action BiConsumer reads the shared handler/nextAction. Worker cleanup and overlapping action identities need separate characterization. Source risk, no new defect claim. | Reference has no Task/WAIT/message/next-action authority. Keep owned orchestration outside the small action container. Corporate TaskContext, actual form close and rejection cleanup unproven. |
| 5 | ActionTypeEnum exposes a shared mutable action and downstream defaults; getAction/custom factory paths also produce independent actions. Legacy icon catalog, deprecated Forms icon identifiers and separate title/description/tooltip are used. ActionBuilder reuses its result, JInvAction copy overload copies selected fields, IAction and enum constructors are currently empty. | Five immutable reference descriptors CREATE/UPDATE/DELETE/VIEW/REFRESH, REFRESH gets F8 absent from legacy catalog (legacy Scene F8 may separately exist). ForeActions creates independent runtime objects. List.copyOf hotkeys immutable vs legacy aliasing; setHotkeys mirrors the first key into accelerator, inherited setAccelerator does not update binder hotkeys. Catalog identity and direct list edits need an explicit migration policy. |
| 6 | ActionFactory overloads return legacy controls, JInvButton and menu configure differently, icon descriptors/Forms mappings and setter ordering must be preserved. Legacy setter-only text fields do not imply live view bindings. | ControlsFX Action has final writable disabledProperty, text/longText/graphic/accelerator properties, protected Consumer setter, disabled guard and view binding utilities. IconSpec's Duplicatable glyph duplicates per view, ForeAction retains a Node graphic as approved pragmatic exception. No icon-cache/materialization decision here. |

Reference tests cover defaults/independence, scoped binder conflicts, disabled consumption, close, bound accelerator failure, glyph mappings and Scene Builder property surfaces. They are source evidence, not production acceptance. Important distinction: public descriptors can be frozen without making a future engine depend on the facade. Suggested later boundary separates invocation/admission, Scene resolution and presentation adapters, with one execution/registration authority. Decisions needed for mutable catalog/list semantics, scoped selection before eligibility, requested enabled identity, and sequencing/ownership of admitted workers. ACT-002 should focus on real property binding/invalidation, contextual keyboard and accelerators, custom/virtual dispatch, actual ControlsFX and legacy multi-view behavior, and supported offline WAIT/next-action paths. No implementation assigned.


---

## Reply ACT-002

DONE / READ-ONLY characterization. Production baseline and final 515d01fd20ba491bc39044f939191b85229b7a08, tracked tree clean. Reference main verified at c34fffdc7f48c791cd2ec47a14b76915aa61565c, exact action sources plus FormTools/resources compiled into ignored target against actual ControlsFX 11.2.6. No production, dependency, registry, corporate DB/security, or reference changes.

| Focused case | Child JVM / outer | Observed behavior |
| --- | --- | --- |
| Metadata/custom dispatch | 0/0 | Catalog identity shared, factory runtime instances independent. Builder reuses its result. IAction and enum overloads do not copy metadata, concrete JInvAction overload copies selected fields. Writable list alias, title/tooltip/description, handler replacement, direct event identity and null, virtual subclass dispatch, optional-free custom IAction. Bare JInvAction/IAction default RELEASED; ActionBuilder default PRESSED (important qualification to ACT-001). Reference REFRESH F8, immutable keys; direct accelerator setter leaves binder keys untouched. |
| Enabled bridge | 0/0 | Existing legacy BooleanProperty identity canonical; bound negated ControlsFX disabled projection. Legacy unidirectional and bidirectional binding, reverse legacy peer updates, bound writes rejected on both relevant sides, five ordered changes and seven invalidations measured, unbind retains final projection value. |
| Presentation | 0/0 | Real ControlsFX button/menu show live text and disabled state, button tooltip reflects longText, graphics duplicate per view, handler receives respective view source; unconfigure stops text propagation. Two legacy factory JInvButtons keep snapshot tooltip while enabled changes both views. |
| Contextual keyboard | 0/0 | Shown scene actual focus, same key in two node scopes, first duplicate wins, disabled first shadows, direct map removal, CONTROL_PARENT before visual parent, original KeyEvent payload/control/place. Explicit RELEASED legacy vs reference PRESSED, reference rejects scene overlap and consumes disabled match ahead of accelerator. Closing binder leaves accelerator working. |
| Keyboard edges | 0/0 | Synthetic denied action shadows but leaves F5 unconsumed; changing the exposed keys immediately allows unrelated-scope fallback, which consumes. Handler map separate. Detaching the Scene does not itself remove its registrations; public removal works. |
| Worker success / nextAction | 0/0 | Actual ThreadPoolManager uses non-FX worker with original event and public nested JInvTask. Accepted synchronous nextAction delivered as callback argument on FX. WAIT and message bound at submission and cleared after success. |
| Worker edges | 0/0 | Actual failed Task returns same Throwable and cleans WAIT/message. Cancelling Task clears state even though test worker is explicitly released afterward. Overlapping same action uses a single WAIT set entry; first completion removes it and unbinds message while second is still in flight. Actual executor rejection after local pool shutdown reaches handler but leaves WAIT and message bound; probe cleans its offline state explicitly. These are baseline observations requiring policy, not behaviors to enshrine in a new engine. |

Actual formal offline framework regressions all 0/0 with no timeout: SceneKeyLookup, FormLifecycle, FormCancel, WrapButtonOwnership and TableAdapterBulkWorkerClose. Baseline Maven and probe javac 0. Earlier two probe JVM/outer pairs 1/1 were documented characterization assumptions: event default differs by constructor, and actual invalidation count differs from the guessed change count. Ordered flags and actual notifications were checked instead. One recorder filename collision produced outer 2 with no launched probe JVM and is preserved as the blank row in matrix.csv; use separate run-focused.ps1 and run.ps1 for reported cases. No unexplained JVM or native exit. No blanket gate claim.

Synthetic security deny verifies requested enabled stays true, deny error routing on direct action and no execution. Real TaskContext/auth rechecks, HIDE/DISABLE security under production login, dataset-table keyboard fallback, MDI/multiple scene transfer, live app close with a pending arbitrary action, forceFxThread deferred nextAction ordering and external consumer behavior remain UNKNOWN or NOT_RUN. No physical keystrokes. Public nested task and exercised legacy subclass/custom consumer class files in target/act-002/classes are retained as a future ABI fixture, not a future compatibility result.

The one-way projection is feasible only when the legacy enabled property stays writable/canonical and ControlsFX disabled is treated as a read projection; a client concurrently writing or binding ControlsFX disabled cannot transparently join that model. Change and invalidation parity cannot be assumed. Keep requested state, security admission, and visual blocking separate. Prioritize a compatibility facade that preserves old JVM descriptors and hook dispatch, with a core independent of legacy types. Proposed first implementation for a separate decision: one opt-in ordinary synchronous non-secured action, retaining the current invocation and presentation adapters. Keep contextual key registration, mutable catalog and real Task/WAIT outside that first slice until their policies are settled. No permanent second execution/registration engine; no icon materialization decision.

Reproduce offline from repo root (IDEA Maven on PATH, script sets MAVEN_ARGS=-o and settings D:/Java/.m2/settings.xml):

    python target/act-002/export.py
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/act-002/build.ps1
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/act-002/run-focused.ps1 -Label replay

Exact native ASCII args, signed/hex exits, PID/time/stdout/stderr and failed attempt evidence: target/act-002/direct.csv and per-run directories. Tracked-runner recording: target/act-002/matrix.csv and run-01..05. Exact ABI and reference inventory from ACT-001 remain in target/act-001. STOP after this Reply; ACT-003 not assigned.


---

## Reply ACT-003

DONE. Baseline 515d01fd20ba491bc39044f939191b85229b7a08; final 0a97ffb8e1b53ca6c6d2e192e3af8e6cfa545b20. Added native ControlsFX model in unused reference namespace ru.inversion.fore.form.action. No legacy consumer changes. Five standard descriptors with localized captions and REFRESH F8; arbitrary custom action without standard type, graphic, shortcut or workflow objects. Uses existing TTFChar/FontAwesome and existing style/style.css font registration. Each view duplicates a vector Glyph via ControlsFX; no extra font or Node cache. A standalone Scene using these icons needs the existing font stylesheet or equivalent application registration.

ForeAction adds only standard type, optional descriptor and immutable alternate list references to the ControlsFX base. No eager validator or engine/executor/Scene reference. Primary shortcut is actual accelerator; direct or bound accelerator update changes primary while alternates remain. setHotkeys replaces both and rolls back the alternatives on a rejected bound primary write. Immutable multi-key projection may allocate on read. No dispatcher yet. Legacy catalog REFRESH unchanged. Graphic uses the approved pragmatic Node exception.

Maven compile, runner parse and diff check passed. Three fresh focused native/runner 0/0, fourth instrumented 0/0 and original official outer 0. Real Button/MenuItem graphics, actual stylesheet font, detached views, direct event and disabled dispatch checked. SceneKeyLookup/FormLifecycle/WrapButtonOwnership all 0/0. Original ACT-001 javap descriptors match, precompiled ACT-002 meta/bridge 0/0 without recompilation. Raw target/act-003/matrix.csv, direct.csv, legacy-abi.txt. External application ABI behavior outside selected artifacts remains UNKNOWN.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ForeActionModel -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ACT-004

DONE. Baseline 0a97ffb8e1b53ca6c6d2e192e3af8e6cfa545b20, final 7160b0f907a9b30b98159da6ccbe65fd2138639a. Stateless ActionInvocation shares the original-event synchronous call entry point without legacy imports or per-invocation objects. ForeAction adapts ControlsFX Consumer and exposes replacement of its handler; native final handle retains its disabled guard and propagates the same RuntimeException. One capturing adapter per constructed/replaced native handler is necessary at this integration boundary; no extra field or execution context, legacy routes unchanged in this slice.

Focused shown actual Button/MenuItem, repeated direct calls, null and identity, disabled, replacement, original failure identity passed in three fresh JVMs and extra instrumented 0/0, unchanged official runner 0. ForeActionModel, FEActionDelegation, SceneKeyLookup and FormLifecycle 0/0. Maven compile, PowerShell parse, diff check, exact legacy ABI and frozen precompiled ACT-002 metadata/bridge 0/0. Evidence target/act-004/matrix.csv, direct.csv and legacy-abi.txt. No worker, security, shortcut or FXML contract change.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ForeActionInvocation -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ACT-005

**GREEN, mandatory regression/ABI gate.** Baseline 7160b0f907a9b30b98159da6ccbe65fd2138639a, final 2443a651a326c6c68a91d9876536579558ade853. JInvAction's ordinary handler branch delegates to ActionInvocation after the unchanged requested-enabled/security checks. It preserves caller thread, handler object, nullable/identity event, virtual override and original catch/error policy. The secured ordinary handler enters the same final call only after the original real admission. Parallel and nextAction branches and arbitrary custom IAction bodies remain on existing execution routes. No new instance state, ForeAction facade object, extra per-invocation allocation, property change or ABI change.

Exact ACT-001 javap ABI match and frozen ACT-002 metadata/bridge JVM and runner 0/0 without recompilation. Focused three fresh and extra instrumented 0/0, official runner 0. Full gate on the exact committed candidate 66/66 child/runner 0/0, no timeout, compile/parse/diff 0. Streams, child signed/hex, outer exits, PID and timestamps in target/act-005/matrix.csv. External client compatibility still only bounded by selected compiled fixture. Continue ACT-006 under approved scope.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -LegacyActionFacade -SettingsFile "D:\Java\.m2\settings.xml"

| Mode | JVM | Runner | Assertion |
| --- | ---: | ---: | --- |
| LegacyActionFacade | 0 | 0 | ACT-005 PASS |
| ForeActionInvocation | 0 | 0 | ACT-004 PASS |
| ForeActionModel | 0 | 0 | ACT-003 PASS |
| FEButtonConstruction | 0 | 0 | ARCH-006 PASS (construction, dialog, overflow and skin lifecycle) |
| TextFieldInnerButtonOwnership | 0 | 0 | ARCH-003 PASS (control selection and wrapper lifecycle) |
| ButtonTargetAssociation | 0 | 0 | ARCH-002 PASS (target association and legacy configuration) |
| FEActionDelegation | 0 | 0 | ARCH-001 PASS (real dialog, FE routing and legacy configured button) |
| TextFieldContextMenuLifecycle | 0 | 0 | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 0 | 0 | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 0 | 0 | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 0 | 0 | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 0 | 0 | CTRL-106 PASS |
| TableAdapterQueuedClose | 0 | 0 | CTRL-077 PASS |
| TableEditRowIdentity | 0 | 0 | CTRL-075 PASS |
| TableEditing | 0 | 0 | GUI-005 PASS |
| TableCancel | 0 | 0 | GUI-006 PASS |
| DataBinding | 0 | 0 | GUI-009 PASS |
| TextFieldSkinDisposal | 0 | 0 | CTRL-049 PASS |
| TextFields | 0 | 0 | GUI-012 PASS (tested matrix) |
| ValueFields | 0 | 0 | VF-001 PASS |
| LovIntegration | 0 | 0 | CTRL-031 PASS |
| BoundLovSetter | 0 | 0 | CTRL-044 PASS |
| LovBindingInterleaving | 0 | 0 | CTRL-045 PASS |
| ExternalLovReadOnly | 0 | 0 | CTRL-061 PASS |
| WrapButtonOwnership | 0 | 0 | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 0 | 0 | CTRL-091 PASS |
| MoneyDecimal | 0 | 0 | NUM-001 PASS (tested invariants) |
| FormLifecycle | 0 | 0 | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 0 | 0 | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 0 | 0 | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 0 | 0 | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 0 | 0 | CTRL-092 PASS |
| TableAdapterSearchListener | 0 | 0 | CTRL-081 PASS |
| TextAreaToolbarOwnership | 0 | 0 | CTRL-066 PASS |
| TableAdapterBulkClose | 0 | 0 | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 0 | 0 | CTRL-078 PASS |
| TableAdapterPagingClose | 0 | 0 | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 0 | 0 | CTRL-062 PASS |
| TabPaneSkinListeners | 0 | 0 | CTRL-054 PASS |
| TextAreaSkinDisposal | 0 | 0 | CTRL-053 PASS |
| ValidatorSubchanges | 0 | 0 | CTRL-052 PASS |
| TableAdapterClose | 0 | 0 | CTRL-051 PASS |
| TextAreaLovLifecycle | 0 | 0 | CTRL-050 PASS |
| WrapButtonDeferred | 0 | 0 | CTRL-043 PASS |
| Editors | 0 | 0 | GUI-004 PASS |
| EditorReentry | 0 | 0 | GUI-007 PASS |
| FormCancel | 0 | 0 | CTRL-022 PASS |
| SceneKeyLookup | 0 | 0 | CTRL-024 PASS |
| LovListenerLifecycle | 0 | 0 | CTRL-026 PASS |
| LovDefaultValidation | 0 | 0 | CTRL-027 PASS |
| SingletonCloseVeto | 0 | 0 | CTRL-032 PASS |
| SingletonLifecycleMatrix | 0 | 0 | CTRL-035 PASS |
| ValidatorScopedUnbind | 0 | 0 | CTRL-033 PASS |
| ValidatorMultiControl | 0 | 0 | CTRL-036 PASS |
| ValueLifecycle | 0 | 0 | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 0 | 0 | CTRL-002 PASS |
| NodeTraversal | 0 | 0 | CTRL-003 PASS |
| RadioReadOnly | 0 | 0 | CTRL-006 PASS |
| ComboReadOnly | 0 | 0 | CTRL-007 PASS |
| CheckBoxReadOnly | 0 | 0 | CTRL-009 PASS |
| ValueChangedFlag | 0 | 0 | CTRL-013 PASS |
| ControlsFollowup | 0 | 0 | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 0 | 0 | CTRL-015 PASS |
| BinderChoiceNull | 0 | 0 | CTRL-017 PASS |
| ChoiceNullLookup | 0 | 0 | CTRL-018 PASS |
| ChoiceNonNullSet | 0 | 0 | CTRL-019 PASS |


---

## Reply ACT-006

DONE. Baseline 2443a651a326c6c68a91d9876536579558ade853, final 33478bb8b05522c747eb2a5a444c4ec4bf86c64e. Stateless generic admission evaluates requested enabled before authorization and returns disabled/denied/allowed. JInvAction and legacy SceneKeyManager use it while retaining existing caller-specific errors, selection order, consumption, event and real authorization timing. ControlsFX retains its native guard; no security bypass, new per-action state or per-call allocation. Shared legacy view security-effect selection for JInvButton/JInvMenuItem leaves distinct mutation/listener order unchanged. Existing cached/recheck, setId/strategy, actual TaskContext calls and StubAction/WrapAction remain in the facade/service. No assertion of corporate login or real authorization equivalence beyond unchanged code.

Baseline synthetic override characterization 0; three fresh focused and extra instrumented 0/0; unchanged official runner 0. Requested-disabled skips check, requested-enabled can reject without executing, allow forwards original event. Two actual views verified initial DISABLE, HIDE and ERROR_ON_ACTION presentation. Legacy later requested-enabled listener can reenable a menu initially disabled by policy, while button snapshot stays disabled; this view behavior is preserved and does not bypass invocation admission. Corporate IDs/recheck behavior source-only. LegacyActionFacade, ForeActionInvocation, SceneKeyLookup, WrapButtonOwnership, TextAreaToolbarOwnership, FormLifecycle 0/0. Compile, parse, diff, legacy ABI unchanged. Logs target/act-006.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -ActionSecurityAdmission -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ACT-007

BLOCKED / no production change. Baseline and final 33478bb8b05522c747eb2a5a444c4ec4bf86c64e. Frozen ACT-002 worker and worker-edges JVM/runner 0/0 on this SHA reproduce both known failures using actual ThreadPoolManager: an earlier completion clears same-action WAIT/message while another admitted worker remains, and rejected submission leaves WAIT and message bound. Success, original failure, cancellation and worker event/task identity controls remain positive. New ignored WorkerOwnershipAudit JVM/runner 0/0 characterizes another concrete ownership conflict: while actual worker waits, a caller rebinds the same public StringProperty; completion unbinds the caller's replacement binding. The fixture also observed forceFxThread deferring nextAction even when invoked on the FX thread.

Safe ownership cannot be inferred from StringProperty.isBound: the same property identity can now be bound to a different source, and the supported binding API does not expose that source. The public message setter accepts caller-owned properties, and existing Task callbacks also support directly constructed public JInvTask. IFormStateListener exposes mutable action Set and invokes observable callbacks during add/remove, with independently owned form text. A counter alone cannot fix another party's message ownership. Additionally, ThreadPoolManager.executeTask may run inline on a non-FX caller when saturated, whereas FX admission rejects at saturation. Moving all submissions to FX or holding a shared lifecycle lock across submission would change that behavior or permit blocking worker work under the lock. No production, ABI or state allocation delta.

Decision needed: agree a supported ownership boundary for writable/rebound progress targets and form text (including externally constructed Task), and specify the transition when the latest progress source retires while an earlier invocation remains. Real form close, TaskContext, concurrent caller replacement and saturation beyond source analysis UNKNOWN. Do not infer cancellation or rollback. See target/act-007/direct.csv, WorkerOwnershipAudit.java, precompiled-run.ps1/run-ownership.ps1 and per-attempt stdout/stderr. No unauthorized policy or partial commit. ACT-008 shortcut resolution is independent of this unresolved worker ownership and may proceed on the unchanged ACT-006 baseline; its mandatory gate remains in force.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -TableAdapterBulkWorkerClose -SettingsFile "D:\Java\.m2\settings.xml"


---

## Reply ACT-008

**BLOCKED dispatcher consolidation; GREEN mandatory regression/ABI gate on unchanged 33478bb8b05522c747eb2a5a444c4ec4bf86c64e.** Existing legacy contextual execution and callback APIs remain active positions. No native binder added and no production, permanent state or ABI delta.

Actual shown ShortcutOrderAudit JVM/outer 0/0 produced manager-first [action, application:true, callback] and binder-first [callback, application:false, action], with the application's KEY_PRESSED filter deliberately registered between the two public APIs. Callback receives exact JInvActionEvent control/key and can observe the event even after action consumes it. Action gets separate JInvEvent payload. Accelerator did not run while contextual action consumed; after map mutation removed it, callback and accelerator both ran. Same underlying list and HashMap identities retained across repeated access. Existing registration/dispatch order is observable; collapsing both into one filter position cannot preserve these two public sequences and third-party interleaving. The original ANY/specific registrations also differ by phase and cannot be collapsed without a policy on observability/rechecks. No competing replacement dispatcher installed. Request a decision before changing interleaving/consumption or introducing new binder against the same scene; do not import reference conflict rules into legacy.

Maven compile, PowerShell parse, diff and exact original javap ABI passed. Frozen precompiled meta/bridge/keys/key-edges all 0/0; contextual precedence, synthetic denied shadow, direct mutation, scope and accelerator previously characterized. Full gate 67/67 actual child and outer 0/0, no timeout. Actual external filters beyond fixture, MDI and corporate service UNKNOWN. Raw target/act-008/matrix.csv and direct.csv. Factory work ACT-009 is independent of keyboard and worker policy, with same unchanged GREEN baseline.

    powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\src\test\probes\Test-LegacyGuiSmoke.ps1 -SceneKeyLookup -SettingsFile "D:\Java\.m2\settings.xml"

| Mode | JVM | Runner | Assertion |
| --- | ---: | ---: | --- |
| ActionSecurityAdmission | 0 | 0 | ACT-006 PASS |
| LegacyActionFacade | 0 | 0 | ACT-005 PASS |
| ForeActionInvocation | 0 | 0 | ACT-004 PASS |
| ForeActionModel | 0 | 0 | ACT-003 PASS |
| FEButtonConstruction | 0 | 0 | ARCH-006 PASS (construction, dialog, overflow and skin lifecycle) |
| TextFieldInnerButtonOwnership | 0 | 0 | ARCH-003 PASS (control selection and wrapper lifecycle) |
| ButtonTargetAssociation | 0 | 0 | ARCH-002 PASS (target association and legacy configuration) |
| FEActionDelegation | 0 | 0 | ARCH-001 PASS (real dialog, FE routing and legacy configured button) |
| TextFieldContextMenuLifecycle | 0 | 0 | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 0 | 0 | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 0 | 0 | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 0 | 0 | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 0 | 0 | CTRL-106 PASS |
| TableAdapterQueuedClose | 0 | 0 | CTRL-077 PASS |
| TableEditRowIdentity | 0 | 0 | CTRL-075 PASS |
| TableEditing | 0 | 0 | GUI-005 PASS |
| TableCancel | 0 | 0 | GUI-006 PASS |
| DataBinding | 0 | 0 | GUI-009 PASS |
| TextFieldSkinDisposal | 0 | 0 | CTRL-049 PASS |
| TextFields | 0 | 0 | GUI-012 PASS (tested matrix) |
| ValueFields | 0 | 0 | VF-001 PASS |
| LovIntegration | 0 | 0 | CTRL-031 PASS |
| BoundLovSetter | 0 | 0 | CTRL-044 PASS |
| LovBindingInterleaving | 0 | 0 | CTRL-045 PASS |
| ExternalLovReadOnly | 0 | 0 | CTRL-061 PASS |
| WrapButtonOwnership | 0 | 0 | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 0 | 0 | CTRL-091 PASS |
| MoneyDecimal | 0 | 0 | NUM-001 PASS (tested invariants) |
| FormLifecycle | 0 | 0 | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 0 | 0 | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 0 | 0 | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 0 | 0 | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 0 | 0 | CTRL-092 PASS |
| TableAdapterSearchListener | 0 | 0 | CTRL-081 PASS |
| TextAreaToolbarOwnership | 0 | 0 | CTRL-066 PASS |
| TableAdapterBulkClose | 0 | 0 | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 0 | 0 | CTRL-078 PASS |
| TableAdapterPagingClose | 0 | 0 | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 0 | 0 | CTRL-062 PASS |
| TabPaneSkinListeners | 0 | 0 | CTRL-054 PASS |
| TextAreaSkinDisposal | 0 | 0 | CTRL-053 PASS |
| ValidatorSubchanges | 0 | 0 | CTRL-052 PASS |
| TableAdapterClose | 0 | 0 | CTRL-051 PASS |
| TextAreaLovLifecycle | 0 | 0 | CTRL-050 PASS |
| WrapButtonDeferred | 0 | 0 | CTRL-043 PASS |
| Editors | 0 | 0 | GUI-004 PASS |
| EditorReentry | 0 | 0 | GUI-007 PASS |
| FormCancel | 0 | 0 | CTRL-022 PASS |
| SceneKeyLookup | 0 | 0 | CTRL-024 PASS |
| LovListenerLifecycle | 0 | 0 | CTRL-026 PASS |
| LovDefaultValidation | 0 | 0 | CTRL-027 PASS |
| SingletonCloseVeto | 0 | 0 | CTRL-032 PASS |
| SingletonLifecycleMatrix | 0 | 0 | CTRL-035 PASS |
| ValidatorScopedUnbind | 0 | 0 | CTRL-033 PASS |
| ValidatorMultiControl | 0 | 0 | CTRL-036 PASS |
| ValueLifecycle | 0 | 0 | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 0 | 0 | CTRL-002 PASS |
| NodeTraversal | 0 | 0 | CTRL-003 PASS |
| RadioReadOnly | 0 | 0 | CTRL-006 PASS |
| ComboReadOnly | 0 | 0 | CTRL-007 PASS |
| CheckBoxReadOnly | 0 | 0 | CTRL-009 PASS |
| ValueChangedFlag | 0 | 0 | CTRL-013 PASS |
| ControlsFollowup | 0 | 0 | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 0 | 0 | CTRL-015 PASS |
| BinderChoiceNull | 0 | 0 | CTRL-017 PASS |
| ChoiceNullLookup | 0 | 0 | CTRL-018 PASS |
| ChoiceNonNullSet | 0 | 0 | CTRL-019 PASS |


## Reply ACT-009

**Disposition:** IMPLEMENTED / GREEN. Production `62cb0ec44f0e958455f775d6c26e20ed208c7bb4`.

Explicit synchronous and parallel construction, the deprecated typed overload, and runtime copies from the mutable catalog share the same legacy builder path. Ordinary handlers already delegate through the synchronous core from ACT-005. The bare custom overload still uses builder defaults. Shared mutable catalog instances, exact public/protected signatures and return types, enum order, icon descriptors and resources, legacy REFRESH without F8, key list aliasing, tooltip decoration and snapshots remain compatible. JInvButton and JInvMenuItem keep their own graphic and their original respective direct and wrapped event forms. Legacy view projection, FXML controls, registered shortcuts and custom overrides still go through the original public adapters. The copy constructors and mutable builder-result alias are preserved.

Validation on the frozen pre-change classes and on the candidate used the same assertions for catalog mutation, independent actions, null inputs, synchronous/parallel choice, metadata, two different views, exact event source and enabled state. Compilation and diff passed. Three fresh focused JVM runs, instrumented official and ordinary official, and 10/10 scoped regressions passed. Recorded JVM exit 0 (0x00000000) and runner exit 0 for the instrumented runs, ordinary official runner 0. Unchanged ABI and precompiled meta, bridge, keys and key-edges all passed with JVM/runner 0/0. Lifecycle coverage includes FormLifecycle, TextAreaToolbarOwnership, WrapButtonOwnership and existing keyboard detach checks. Corporate login/icon preference and a complete external FXML consumer inventory were outside the local runtime.

FX-thread allocated bytes per 400 operations, eight warm-up batches and nine measured batches, JDK 25, JavaFX 25, fixed 256 MiB heap, fresh JVM per mode, same jar classpath. Values are median [min..max].

| Path | Before ACT-009 | After ACT-009 |
|---|---:|---:|
| Action | 214400 [214400..214400] | 214400 [214400..214400] |
| Action + Button | 12486400 [12486400..12525264] | 12487104 [12486400..12525192] |
| Action + MenuItem | 2147200 [2147200..2148160] | 2176000 [2176000..2176712] |
| One action + both views | 14505600 [14387200..14512320] | 14499984 [14467200..14518608] |
| Existing action, sync no-op | 0 [0..744] | 0 [0..744] |

All ten measurement children and the recorder exited zero. The menu-only median was 28800 bytes higher per 400 in this pair, with a single JVM per variant and overlapping ranges for the shared two-view path. No allocation saving established. The factory consolidation is a compatibility refactor. Raw results and runner are in ignored `target/act-009`.


## Reply ACT-010

**Disposition:** PARTIAL / BLOCKED for further migration. Production `62cb0ec44f0e958455f775d6c26e20ed208c7bb4`. No production change in ACT-010.

The original search still identifies 64 files and the current native engine adds five. The dominant dependency of each original file is listed below; names are relative to `src/main/java`. The detailed inventory is stored in ignored `target/act-010/inventory.csv`.

* **UNRESOLVED (10)** ru/inversion/dataset/fx/DSFXAdapter, ru/inversion/fx/app/sec/JInvSecurityService, ru/inversion/fx/form/action/JInvAction, ru/inversion/fx/form/action/JInvKeyboardManager, ru/inversion/fx/form/action/JInvParallelAction, ru/inversion/fx/form/action/SceneKeyBinder, ru/inversion/fx/form/action/SceneKeyManager, ru/inversion/fx/form/controls/JInvXMLViewer, ru/inversion/fx/form/controls/table/JInvTableContextMenuFactory, ru/inversion/fx/form/controls/treetableex/JInvTreeTableContextMenuFactory
* **COMMENT/IMPORT (7)** ru/inversion/fx/app/cmd/BICompAction, ru/inversion/fx/app/frame/menu/DialogObjectField, ru/inversion/fx/form/controls/JInvCheckMenuItem, ru/inversion/fx/form/mdi/JInvWindowMdi, ru/inversion/fx/help/controller/ViewTab, ru/inversion/fx/jinvstimul/Export, ru/inversion/fx/jinvtblexport/Export
* **FACADE (34)** ru/inversion/fx/app/es/DialogError, ru/inversion/fx/app/frame/menu/IndicatorsListDialog, ru/inversion/fx/app/login/LoginPinInputDialog, ru/inversion/fx/app/service/exteditor/ExternalEditorManager, ru/inversion/fx/form/action/ActionBuilder, ru/inversion/fx/form/ActionFactory, ru/inversion/fx/form/controls/dsbar/Part_MarkButtons, ru/inversion/fx/form/controls/filter/impl/ChoiceFilterController, ru/inversion/fx/form/controls/filter/impl/FilterListController, ru/inversion/fx/form/controls/filter/impl/ParameterToolBar, ru/inversion/fx/form/controls/filter/impl/ViewFilterGroupController, ru/inversion/fx/form/controls/filter/JInvFilterToolBar, ru/inversion/fx/form/controls/JInvBigDecimalSpinner, ru/inversion/fx/form/controls/JInvCalendar, ru/inversion/fx/form/controls/JInvCheckBox, ru/inversion/fx/form/controls/JInvChoiceBox, ru/inversion/fx/form/controls/JInvComboBox, ru/inversion/fx/form/controls/JInvLovSearchPane, ru/inversion/fx/form/controls/JInvMenuButton, ru/inversion/fx/form/controls/JInvPasswordField, ru/inversion/fx/form/controls/JInvRadioButton, ru/inversion/fx/form/controls/JInvRadioGroup, ru/inversion/fx/form/controls/JInvSearchToolBar, ru/inversion/fx/form/controls/JInvSpinner, ru/inversion/fx/form/controls/JInvTextArea, ru/inversion/fx/form/controls/JInvTextField, ru/inversion/fx/form/controls/skin/JInvTextAreaSkin, ru/inversion/fx/form/controls/skin/JInvTimeSkin, ru/inversion/fx/form/controls/sortbutton/JInvSortButton, ru/inversion/fx/form/controls/treetableex/infobar/Part_FindById, ru/inversion/fx/form/controls/treetableex/TSFXAdapter, ru/inversion/fx/form/dbtrace/DBTraceDialog, ru/inversion/fx/form/dbtrace/DBTraceDialog_old, ru/inversion/fx/help/controller/EditTab
* **EXTERNAL/EXTENSION (13)** ru/inversion/fx/form/AbstractBaseController, ru/inversion/fx/form/action/IAction, ru/inversion/fx/form/action/JInvActionEvent, ru/inversion/fx/form/action/JInvEvent, ru/inversion/fx/form/action/TaskHandler, ru/inversion/fx/form/controls/IJInvControl, ru/inversion/fx/form/controls/JInvButton, ru/inversion/fx/form/controls/JInvMenuItem, ru/inversion/fx/form/controls/JInvTable, ru/inversion/fx/form/controls/JInvToolBar, ru/inversion/fx/form/controls/treetable/JInvTreeTable, ru/inversion/fx/form/controls/treetableex/JInvTreeTableEx, ru/inversion/fx/form/IFormStateListener
* **NATIVE (5)** ru/inversion/fore/form/action/ActionInvocation, ru/inversion/fore/form/action/ForeAction, ru/inversion/fore/form/action/ForeActions, ru/inversion/fore/form/action/IconSpec, ru/inversion/fore/form/action/StandardAction

- The new core has no dependency on the legacy package. ForeAction and the ordinary JInvAction branch call the same operation primitive. SceneKeyManager and JInvAction share eligibility logic while keeping caller-specific policy. There are no concrete production ForeAction consumers beyond the native API itself. The original public action, factory, view and keyboard types remain in their existing paths.
- Button and controller/FXML assembly rely on legacy handler identity and type. For example, JInvButton stores the IAction itself as onAction, and AbstractBaseController and JInvTable inspect JInvAction and its handler for late wiring. Switching a factory result or inserting a handler proxy changes observable type and wiring. The four XML viewer buttons similarly configure concrete JInvButton instances on a publicly reachable toolbar, acquire focus/CSS/tooltip/graphic and scene-registration behavior through that path, and use the legacy exception route. There was no verified removable branch in those paths.
- Table/tree context menus mix legacy catalog presentation, custom IAction and security decorators, including the TaskContext-backed export path. DSFXAdapter and TSFXAdapter wire DataSet/clipboard/selection and legacy commands. The CSS/graphic-only factories and FXML decorators may use legacy catalog decoration without an operation, so moving them to ForeAction would create new state. Changing these paths needs compatibility evidence for each concrete case. The suite establishes local table/lifecycle behavior, with real corporate TaskContext authorization and export still unverified.
- Worker, chained operations, and callback vs contextual keyboard registration are the residual authorities from ACT-007 and ACT-008. The application-interposed filter experiment gives distinct observable orders for the two legacy registrars, so adding another registry would leave multiple authorities. Controlled rebind and overlapping task ownership remain architecture decisions. The text area external editor, mark refresh and other backlog remain outside this assignment.

The ACT-009 scoped runner at this exact source ran TableEditing, TextAreaToolbarOwnership, WrapButtonOwnership, FormLifecycle, SceneKeyLookup and all four tracked action modes with actual exits 0/0, plus the unchanged ABI and precompiled meta/bridge/keys/key-edges. These tests support the shared ordinary path and facade boundaries; there is no new migrated consumer to validate. Continue to the independent ACT-011 final gate.


## Reply ACT-011

**Disposition:** GREEN for the final regression and scoped ABI gate. Architecture migration **PARTIAL**. Production `62cb0ec44f0e958455f775d6c26e20ed208c7bb4`. ACT-011 is read-only and has no production commit.

### Package disposition

| Task | Outcome | Production commit |
|---|---|---|
| ACT-003 | Implemented, independent ControlsFX action model, standard descriptors, existing glyph resources | `0a97ffb8e1b53ca6c6d2e192e3af8e6cfa545b20` |
| ACT-004 | Implemented, shared stateless synchronous invocation | `7160b0f907a9b30b98159da6ccbe65fd2138639a` |
| ACT-005 | Implemented, ordinary legacy actions share invocation core. First mandatory gate 66/66 | `2443a651a326c6c68a91d9876536579558ade853` |
| ACT-006 | Implemented, shared admission primitive and legacy presentation mapping | `33478bb8b05522c747eb2a5a444c4ec4bf86c64e` |
| ACT-007 | BLOCKED, parallel ownership cleanup requires explicit contract | — |
| ACT-008 | BLOCKED, dispatcher consolidation requires an ordering contract. Second mandatory gate 67/67 | — |
| ACT-009 | Implemented, factory and builder compatibility route consolidated | `62cb0ec44f0e958455f775d6c26e20ed208c7bb4` |
| ACT-010 | PARTIAL/BLOCKED, complete consumer inventory and remaining routes reported | — |
| ACT-011 | GREEN, exact-chain, ABI, precompiled and regression verification | — |

Verified the remote production chain from `515d01fd20ba491bc39044f939191b85229b7a08`. The five production commits change only the Action model, associated resources, legacy action/presentation/factory paths and focused probes. Production and the separate baseline worktree have clean tracked trees. Baseline and final compilation, PowerShell parser and Git diff checks passed. Reference was inspected at `c34fffdc7f48c791cd2ec47a14b76915aa61565c` via Git objects.

### Architecture and residual contracts

```mermaid
flowchart LR
    N["ControlsFX Button and MenuItem"] --> F["ForeAction"]
    F --> C["ActionInvocation.invoke"]
    V["Legacy controls, factories and controller/FXML"] --> L["IAction / JInvAction facade"]
    L -->|ordinary handler| C
    L -->|parallel and nextAction| W["Legacy worker/task paths"]
    K["SceneKeyManager"] --> L
    K --> A["ActionInvocation.admit"]
    L --> A
    B["SceneKeyBinder"] --> P["Independent legacy callbacks"]
    X["JavaFX Scene"] --> K
    X --> B
    X --> D["Native accelerators"]
```

In the migrated paths, control/facade code owns actions and their compatibility behavior. ControlsFX binds and detaches presentation through ActionUtils for native views. Legacy JInvButton/JInvMenuItem retain their event, security projection, and tooltip contracts. The native core has no legacy dependency. No production caller directly constructs a ForeAction outside the new API implementation. A single ordinary synchronous invocation primitive is established. Parallel/next dispatch, custom IAction and the two legacy keyboard registrations still require distinct compatibility routes.

- Mutable legacy catalog, writable legacy enabled property, caller event identity and virtual dispatch, wrapped menu events, and legacy REFRESH without F8 are preserved. Native REFRESH uses F8 and native view text/tooltip are live. Legacy keyboard denial leaves the event unconsumed, and the configured native accelerator runs independently in its covered scenario.
- Ordinary worker start/finish, failure/cancel and bound-message cleanup were tested locally. The expected edge assertions reproduced premature WAIT/message release with overlapping runs and a leak after executor rejection. Prior evidence also shows a caller-rebound message property can be unbound at task completion. Define the same-action concurrency and message/progress ownership contracts first, including non-FX CallerRuns, before changing cleanup.
- The contextual action manager and the callback binder have different observable order relative to an application filter. Existing public mutable list/map identity and removal affect dispatch and native accelerator fallback. Define which order must hold around outside handlers or preserve independent adapters. No new dispatcher was added.
- Factory-created JInvButton handler identity and concrete casts are used by controller, table and FXML integration. Move specific consumers only after their wiring and presentation contracts are covered. The ACT-010 inventory records remaining paths. Corporate TaskContext authorization, real export/transaction flows, full MDI and external FXML/production app behavior remain unverified. Scoped ABI and fixtures support compatibility for the tested surface. Prior editor, table, skin and alert backlog stays outside this package.

### ABI and precompiled consumers

Original ACT-001 `javap -protected -s` inventory matches the final inventory, including descriptors, inheritance, constructors, fields, nested types and enum constants in declaration order. Separately compared the public/protected signatures and descriptors of JInvButton and JInvMenuItem with the original build. The six ACT-002 compiled fixture classes matched their saved copies by SHA-256 and ran unchanged, with no recompilation.

| Frozen fixture mode | JVM signed (hex) | Runner | Timeout | Result |
|---|---:|---:|---|---|
| meta | 0 (0x00000000) | 0 | False | PASS |
| bridge | 0 (0x00000000) | 0 | False | PASS |
| keys | 0 (0x00000000) | 0 | False | PASS |
| key-edges | 0 (0x00000000) | 0 | False | PASS |
| worker | 0 (0x00000000) | 0 | False | PASS |
| worker-edges | 0 (0x00000000) | 0 | False | PASS |

### Measured footprint

Allocated bytes on the FX thread for 400 operations, JDK 25 / JavaFX 25 / ControlsFX 11.2.6, fixed 256 MiB heap, same dependencies, eight warm-up batches and nine measured batches in each fresh JVM. View measurements include construction and configuration with the same resource classpath and no scene CSS/layout. Bind/unbind measures the legacy enabled property and its source. Registration adds/removes a legacy action on one pre-initialized scene map. Parallel submit runs through the real pool, confirms all handler calls occur off FX with the original event, and measures only FX submission allocations. JInvTask construction is measured separately. Values are median [min..max] per process.

| Path | Baseline pair 1 | Final pair 1 | Baseline pair 2 | Final pair 2 |
|---|---:|---:|---:|---:|
| Action without views | 214400 [214400..214400] | 214400 [214400..214400] | 214400 [214400..214400] | 214400 [214400..214400] |
| Action + Button | 12464392 [12393744..12525664] | 12464000 [12403504..12525208] | 12512200 [12451200..12525200] | 12468512 [12429088..12496208] |
| Action + MenuItem | 2147200 [2147200..2147608] | 2124800 [2124800..2149024] | 2147200 [2147200..2148096] | 2147200 [2147200..2148312] |
| One action + both views | 14444800 [14419368..14486560] | 14412800 [14400000..14464232] | 14422400 [14376032..14519008] | 14499744 [14441920..14518648] |
| Existing action, sync no-op | 0 [0..112] | 0 [0..744] | 0 [0..0] | 0 [0..744] |
| Enabled bind and unbind | 9600 [9600..9600] | 9600 [9600..9600] | 9600 [9600..10280] | 9600 [9600..10376] |
| Legacy scene add and remove | 9600 [9600..10336] | 9600 [9600..10336] | 9600 [9600..9600] | 9600 [9600..9672] |
| JInvTask construction | 227200 [227200..227408] | 227200 [227200..227360] | 227200 [227200..227360] | 227200 [227200..227360] |
| Real parallel submission on FX | 243648 [243424..249544] | 243232 [243200..248320] | 243712 [243264..249416] | 243552 [243424..250080] |

All 38 measurement JVMs had exit 0, and their enclosing recorders returned 0.

The equivalent action-only and lifecycle setup probes give equal medians. Menu/combined-view and enqueue results vary between fresh pairs, so there is no established package-wide allocation gain. Measured shallow object sizes via `Instrumentation.getObjectSize` were action/Button/MenuItem **96/688/88 bytes** both before and after for the legacy path and **72/680/80 bytes** for the final native iconless action with stock ControlsFX-configured views. The two APIs have different behavior and object graphs. These numbers cover only each measured object itself. Worker-thread allocations, full live/retained graphs, CSS/layout allocations and corporate throughput were outside this measurement.

### Final regression matrix

63 original modes plus four new tracked action modes, in 67 separate JVM runs. Signed and hexadecimal child exit, outer runner exit, timeout and assertion marker are recorded below.

| Mode | JVM signed (hex) | Runner | Timeout | Assertion marker |
|---|---:|---:|---|---|
| ActionSecurityAdmission | 0 (0x00000000) | 0 | False | ACT-006 PASS |
| LegacyActionFacade | 0 (0x00000000) | 0 | False | ACT-005 PASS |
| ForeActionInvocation | 0 (0x00000000) | 0 | False | ACT-004 PASS |
| ForeActionModel | 0 (0x00000000) | 0 | False | ACT-003 PASS |
| FEButtonConstruction | 0 (0x00000000) | 0 | False | ARCH-006 PASS (construction, dialog, overflow and skin lifecycle) |
| TextFieldInnerButtonOwnership | 0 (0x00000000) | 0 | False | ARCH-003 PASS (control selection and wrapper lifecycle) |
| ButtonTargetAssociation | 0 (0x00000000) | 0 | False | ARCH-002 PASS (target association and legacy configuration) |
| FEActionDelegation | 0 (0x00000000) | 0 | False | ARCH-001 PASS (real dialog, FE routing and legacy configured button) |
| TextFieldContextMenuLifecycle | 0 (0x00000000) | 0 | False | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 0 (0x00000000) | 0 | False | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 0 (0x00000000) | 0 | False | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 0 (0x00000000) | 0 | False | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 0 (0x00000000) | 0 | False | CTRL-106 PASS |
| TableAdapterQueuedClose | 0 (0x00000000) | 0 | False | CTRL-077 PASS |
| TableEditRowIdentity | 0 (0x00000000) | 0 | False | CTRL-075 PASS |
| TableEditing | 0 (0x00000000) | 0 | False | GUI-005 PASS |
| TableCancel | 0 (0x00000000) | 0 | False | GUI-006 PASS |
| DataBinding | 0 (0x00000000) | 0 | False | GUI-009 PASS |
| TextFieldSkinDisposal | 0 (0x00000000) | 0 | False | CTRL-049 PASS |
| TextFields | 0 (0x00000000) | 0 | False | GUI-012 PASS (tested matrix) |
| ValueFields | 0 (0x00000000) | 0 | False | VF-001 PASS |
| LovIntegration | 0 (0x00000000) | 0 | False | CTRL-031 PASS |
| BoundLovSetter | 0 (0x00000000) | 0 | False | CTRL-044 PASS |
| LovBindingInterleaving | 0 (0x00000000) | 0 | False | CTRL-045 PASS |
| ExternalLovReadOnly | 0 (0x00000000) | 0 | False | CTRL-061 PASS |
| WrapButtonOwnership | 0 (0x00000000) | 0 | False | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 0 (0x00000000) | 0 | False | CTRL-091 PASS |
| MoneyDecimal | 0 (0x00000000) | 0 | False | NUM-001 PASS (tested invariants) |
| FormLifecycle | 0 (0x00000000) | 0 | False | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 0 (0x00000000) | 0 | False | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 0 (0x00000000) | 0 | False | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 0 (0x00000000) | 0 | False | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 0 (0x00000000) | 0 | False | CTRL-092 PASS |
| TableAdapterSearchListener | 0 (0x00000000) | 0 | False | CTRL-081 PASS |
| TextAreaToolbarOwnership | 0 (0x00000000) | 0 | False | CTRL-066 PASS |
| TableAdapterBulkClose | 0 (0x00000000) | 0 | False | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 0 (0x00000000) | 0 | False | CTRL-078 PASS |
| TableAdapterPagingClose | 0 (0x00000000) | 0 | False | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 0 (0x00000000) | 0 | False | CTRL-062 PASS |
| TabPaneSkinListeners | 0 (0x00000000) | 0 | False | CTRL-054 PASS |
| TextAreaSkinDisposal | 0 (0x00000000) | 0 | False | CTRL-053 PASS |
| ValidatorSubchanges | 0 (0x00000000) | 0 | False | CTRL-052 PASS |
| TableAdapterClose | 0 (0x00000000) | 0 | False | CTRL-051 PASS |
| TextAreaLovLifecycle | 0 (0x00000000) | 0 | False | CTRL-050 PASS |
| WrapButtonDeferred | 0 (0x00000000) | 0 | False | CTRL-043 PASS |
| Editors | 0 (0x00000000) | 0 | False | GUI-004 PASS |
| EditorReentry | 0 (0x00000000) | 0 | False | GUI-007 PASS |
| FormCancel | 0 (0x00000000) | 0 | False | CTRL-022 PASS |
| SceneKeyLookup | 0 (0x00000000) | 0 | False | CTRL-024 PASS |
| LovListenerLifecycle | 0 (0x00000000) | 0 | False | CTRL-026 PASS |
| LovDefaultValidation | 0 (0x00000000) | 0 | False | CTRL-027 PASS |
| SingletonCloseVeto | 0 (0x00000000) | 0 | False | CTRL-032 PASS |
| SingletonLifecycleMatrix | 0 (0x00000000) | 0 | False | CTRL-035 PASS |
| ValidatorScopedUnbind | 0 (0x00000000) | 0 | False | CTRL-033 PASS |
| ValidatorMultiControl | 0 (0x00000000) | 0 | False | CTRL-036 PASS |
| ValueLifecycle | 0 (0x00000000) | 0 | False | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 0 (0x00000000) | 0 | False | CTRL-002 PASS |
| NodeTraversal | 0 (0x00000000) | 0 | False | CTRL-003 PASS |
| RadioReadOnly | 0 (0x00000000) | 0 | False | CTRL-006 PASS |
| ComboReadOnly | 0 (0x00000000) | 0 | False | CTRL-007 PASS |
| CheckBoxReadOnly | 0 (0x00000000) | 0 | False | CTRL-009 PASS |
| ValueChangedFlag | 0 (0x00000000) | 0 | False | CTRL-013 PASS |
| ControlsFollowup | 0 (0x00000000) | 0 | False | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 0 (0x00000000) | 0 | False | CTRL-015 PASS |
| BinderChoiceNull | 0 (0x00000000) | 0 | False | CTRL-017 PASS |
| ChoiceNullLookup | 0 (0x00000000) | 0 | False | CTRL-018 PASS |
| ChoiceNonNullSet | 0 (0x00000000) | 0 | False | CTRL-019 PASS |

Independent Windows re-run from the production checkout with JDK 25 and Maven available:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
$runner = 'src/test/probes/Test-LegacyGuiSmoke.ps1'
$settings = 'D:\Java\.m2\settings.xml'
foreach ($mode in @('ForeActionModel', 'ForeActionInvocation', 'LegacyActionFacade', 'ActionSecurityAdmission')) {
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File $runner "-$mode" -SettingsFile $settings
    if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
}
```

Raw runner CSV, stdout/stderr, ABI and footprint probes/results are in ignored `target/act-011`. Earlier gate matrices are published in Reply ACT-005 and Reply ACT-008. STOP after publication.

## Reply ALERT-001

Status: PARTIAL read-only characterization. Production baseline 62cb0ec44f0e958455f775d6c26e20ed208c7bb4. No production commit.

| Contract | Evidence |
|---|---|
| API | 24 static overloads (four showAlert and five each for info/error/yesNo/yesNoCancel), 12 fluent interface methods, public Alerts.Builder and AlertBuilder retained in javap -protected -s capture. AlertBuilder.build descriptor ()Lru/inversion/fx/form/JInvAlert;. No repository IAlertMaker implementation or caller found. |
| Defaults, owner, modality | Shown offline Windows JavaFX probe confirmed null buttons -> INFORMATION OK, empty buttons -> CONFIRMATION OK/CANCEL, default builder -> NONE with no buttons, scene-less Stage ignored, actual Scene-backed Stage used, default WINDOW_MODAL. Build already resets an always-on-top owner. |
| Content | Actual custom TextArea/graphic identity and empty header preserved. List details join with newline in a collapsed read-only TextArea. Source also shows String and String[] conversion, Node details initially expanded, ignored unsupported detail types, bundle TITLE_<TYPE> and dialog button localization. |
| Results | Actual NO and ESC -> CANCEL observed. Source shows static absent-result CANCEL, yesNo true only for YES, yesNoCancel YES true / NO false / otherwise empty. |
| Keyboard and repeat | Targeted ENTER at actual custom TextArea reproduced ClassCastException. A second show of the same builder result reproduced NullPointerException in Alerts onShown because pane.getScene() was null. First probe JVM 3216 exited 1, timeout false, launch script exited 1. This is a production Java exception with a captured stack trace. |
| Application lifecycle | No-app build reproduced NullPointerException in Alerts.initBeforeShow. Probe installs an offline pre-login BaseApp fixture without calling BaseApp.init. Source gates sound on isAfterLogin and invokes it during build. |
| Consumers | JInvErrorService has AlertException/builder paths including APPLICATION_MODAL and direct static error paths. LoginManager uses static info and an INFORMATION builder. Other consumers include form controllers, Dataset adapter, keyboard/menu handlers, validation, LOV/filter and help code. |

Offline Maven -Pbuild compile exited 0. Three fresh characterization JVMs (16124, 7760, 7632) each exited 0 (0x00000000), timeout false, and emitted ALERT-001 PASS. The outer script exited 0 and its marker-check invocation had positional PowerShell arguments reversed, generating diagnostic stderr. A separate read-only verification of each original stdout marker and child exit record passed. Original failing run, matrix, frozen compiled fixture and ABI are under ignored target/alert-001. Physical input, X-close, actual corporate sound, and full localization and content permutations remain UNKNOWN. The probe used synthetic JavaFX dispatch.

## Reply ALERT-002

Implemented at f2bbdb6f57157c0e64cafc836522fd00697a2f0a (parent 62cb0ec44f0e958455f775d6c26e20ed208c7bb4). Alerts.maker() returns an IAlertMaker using a fresh JavaFX Alert per terminal call. showButtonAndWait() returns Optional<ButtonType>. The old <T> Optional<T> method remains and represents ButtonType on the new implementation. Legacy bridge and maker share owner, modality, localization and content/detail setup. Legacy builder creation and show effects are retained. Checkbox remains deferred to ALERT-006.

Maven offline compile, PowerShell parse and git diff --check passed. Official AlertsMaker runner PID 2640 exited 0 without timeout, marker ALERT-002 PASS. The first wrapper attempt converted ordinary JavaFX startup stderr to a PowerShell terminating NativeCommandError. The official run with distinct streams and three direct focused JVMs (14616, 15420, 6588) succeeded. Each direct JVM exited 0 (0x00000000) without timeout, as did the unchanged precompiled ALERT-001 characterization (JVM 7552). ABI comparison showed no removed public/protected signatures or descriptors. Fixtures and diagnostics are under target/alert-001 and target/alert-002. Independent rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -AlertsMaker -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ALERT-003

Implemented at f3ddcedfe86e3ece5d7415fd4beed147544e6b7e (parent f2bbdb6f57157c0e64cafc836522fd00697a2f0a).

The Enter filter is installed once on the DialogPane and handles the current dialog buttons only. Focused NO selects NO once, disabled NO leaves the dialog open, and TextArea handles its own newline. Caller onShown remains usable. Explicit maker defaultButton(ButtonType) requires an existing button and allows native default ENTER. Legacy implicit default flags remain native.

The original ALERT-001 baseline captured ClassCastException on ENTER in a custom TextArea and NullPointerException in onShown on repeat. On the candidate, official AlertsKeyboard runner PID 4408 exited 0 with ALERT-003 PASS. Three fresh JVMs (2232, 5276, 5592) and AlertsMaker regression (6432) exited 0 (0x00000000), timeout false. Maven offline compile, PowerShell parse, ABI and diff check passed. Physical keyboard, native X and custom TextField/CheckBox behavior were not exercised. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -AlertsKeyboard -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ALERT-004

Implemented at f37b8b5c0530f7e7f5bf01079f273aec5c1a4ad4 (parent f3ddcedfe86e3ece5d7415fd4beed147544e6b7e).

The legacy builder still performs pre-show owner and sound work during build. Missing BaseApp and pre-login now skip sound safely. Scene-less Stage remains excluded from initOwner. Stages are deiconified and shown stages brought forward through toFront without touching alwaysOnTop. Sync calls require the FX Application Thread. The maker sound(boolean) defaults to enabled and checks existing application settings through SoundPlayer at the native shown event. Actual corporate audio and OS window stacking were not measured.

The ALERT-001 baseline reproduced the no-app exception and persistent always-on-top mutation. AlertsLifecycle official runner PID 11888 exited 0, with no timeout and ALERT-004 PASS. Three fresh JVMs (13024, 9716, 11976), AlertsMaker (3168) and AlertsKeyboard (16392) exited 0 (0x00000000), without timeout. Assertions cover visible no-app, detached node, scene-less and Scene-backed Stage, application/window modality, owner state, pre-login show calls and mute. Offline compile, parse, diff check and legacy ABI comparison passed. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -AlertsLifecycle -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ALERT-005

Implemented at 00beabbee86261949d0b1c1826e1cd8e9e6b4053 (parent f37b8b5c0530f7e7f5bf01079f273aec5c1a4ad4).

Wrapped, selectable TextAreas for plain message and text details now size from the live font and available width with bounded preferences based on the relevant screen. The message remains bound to the Alert content text. Legacy Node details still start expanded; text details start collapsed. The maker adds expanded(boolean) and resizable(boolean). Supplied Nodes retain identity and can be reused on successive fresh dialogs.

Original shown probe (PID 16764, exit 0) measured a 46 px preferred height unchanged at 24 px font for 3200 unbroken Cyrillic characters on a 3440 x 1392 visual area. Candidate evidence covers long unbroken text, multiline array details, complete selection, width and font changes, expansion, resize policy and Node reuse. Actual small-screen hardware and DPI painting are unverified. The first baseline compile had a UTF-8 BOM error, corrected in the ignored Java probe. Official AlertsLayout runner PID 3688 exited 0, marker ALERT-005 PASS. Fresh JVMs 8332/4880/4728 and AlertsMaker, AlertsKeyboard and AlertsLifecycle JVMS 14100/1232/14356 exited 0 (0x00000000), no timeout. Offline compile, parse, legacy ABI and diff check passed. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -AlertsLayout -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ALERT-006

Implemented at 1a14e2b015d9ad3b7299adfd0aedaeea9b2c3576 (parent 00beabbee86261949d0b1c1826e1cd8e9e6b4053).

The maker's checkBoxText, checkBoxSelected, requireCheckBox and showResultAndWait methods support service and explicitly gated checkboxes. AlertResult carries the actual button and selected state. Missing checkbox or absent gated button fails before showing. Gated cancel results cannot be synthesized while the checkbox is clear. Validator(Supplier<Boolean>) affects ButtonType.OK only. It runs initially, after key release, mouse release and input-method text change, and at OK action dispatch. True permits. Null and false block. Runtime exceptions block and surface in the application log. No universal observation of arbitrary programmatic dependencies. Checkbox and validator restrictions are conjunctive. Dialog-owned event filters and bindings are released at terminal cleanup.

Official AlertsCheckbox runner PID 17076 exited 0, no timeout. Focused JVMs 13540/10320/1164 and all four predecessor Alerts regressions (6888/6876/16316/9656) exited 0 (0x00000000), no timeout. The expected validator exception is present in captured stdout. Probes cover service toggles, specified YES versus independent APPLY and CANCEL, absent OK, shown TextField key dispatch, disabled and enabled default ENTER, final recheck, null/exception, reuse, typed cancellation and invalid configuration. Clipboard and physical input are unverified. Maven compile, parser, baseline ABI and diff check passed. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -AlertsCheckbox -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ALERT-007

Implemented and verified at 259f9887b95ee9cd7761a231e86bc57610325b88 (parent 1a14e2b015d9ad3b7299adfd0aedaeea9b2c3576). The static facade and fluent maker share configuration and the synchronous show path with standard JavaFX Alert. The package-private getAlert and public AlertBuilder.build() still produce JInvAlert through the legacy bridge. All 24 original static signatures and descriptors match the baseline. AlertBuilder and JInvAlert source blobs are identical to baseline.

| Task | Disposition | Production commit |
|---|---|---|
| ALERT-001 | Read-only baseline characterization, partial coverage | 62cb0ec44f0e958455f775d6c26e20ed208c7bb4 (baseline) |
| ALERT-002 | Fluent maker and typed button result | f2bbdb6f57157c0e64cafc836522fd00697a2f0a |
| ALERT-003 | Focused Enter, native content and explicit default button | f3ddcedfe86e3ece5d7415fd4beed147544e6b7e |
| ALERT-004 | Owner, modality, FX lifecycle and sound policy | f37b8b5c0530f7e7f5bf01079f273aec5c1a4ad4 |
| ALERT-005 | Wrapped text and layout options | 00beabbee86261949d0b1c1826e1cd8e9e6b4053 |
| ALERT-006 | Service and functional checkbox, typed state and OK validator | 1a14e2b015d9ad3b7299adfd0aedaeea9b2c3576 |
| ALERT-007 | Static delegation and final gate | 259f9887b95ee9cd7761a231e86bc57610325b88 |

The baseline-compiled consumer ran unchanged against both classpaths. Baseline JVM PID 5644 and final PID 18048 exited 0 without timeout. The fixture covers static info/error, both yesNo results, yesNoCancel with YES, NO and a synthetic WINDOW_CLOSE_REQUEST, showAlert Node/graphic/default button paths, and the legacy build descriptor and APPLICATION_MODAL result. The official AlertsFacade runner PID 7692 exited 0 and printed ALERT-007 PASS. Three fresh focused JVMs (16420, 7324, 2196) and the five predecessor Alerts modes passed. Offline Maven compile, PowerShell parse, javap compatibility comparison, clean workspace and diff check passed.

The changes cover safe no-app/pre-login execution, preservation of the owner's always-on-top flag, scoped Enter handling, width/font-aware wrapped text, and maker configuration options. Actual corporate login and audio, OS stacking, physical keyboard/mouse, screen DPI and small-monitor rendering remain unverified. Programmatic changes in supplier dependencies are reevaluated on supported subsequent input events and at OK action dispatch.

The final matrix covers the exact commit. The runner used the tracked mode selection and probe commands with one Maven-built classpath. Actual JVM and outer process exits were recorded in separate runs. Raw logs and ABI evidence are under target/alert-007.

| Mode | JVM PID | JVM signed and hex | Runner | Timeout | Marker |
|---|---:|---|---:|---|---|
| ActionSecurityAdmission | 9360 | 0 (0x00000000) | 0 | False | ACT-006 PASS |
| LegacyActionFacade | 17628 | 0 (0x00000000) | 0 | False | ACT-005 PASS |
| ForeActionInvocation | 1684 | 0 (0x00000000) | 0 | False | ACT-004 PASS |
| ForeActionModel | 6160 | 0 (0x00000000) | 0 | False | ACT-003 PASS |
| FEButtonConstruction | 1660 | 0 (0x00000000) | 0 | False | ARCH-006 PASS (construction, dialog, overflow and skin lifecycle) |
| TextFieldInnerButtonOwnership | 11624 | 0 (0x00000000) | 0 | False | ARCH-003 PASS (control selection and wrapper lifecycle) |
| ButtonTargetAssociation | 11920 | 0 (0x00000000) | 0 | False | ARCH-002 PASS (target association and legacy configuration) |
| FEActionDelegation | 9660 | 0 (0x00000000) | 0 | False | ARCH-001 PASS (real dialog, FE routing and legacy configured button) |
| TextFieldContextMenuLifecycle | 15436 | 0 (0x00000000) | 0 | False | PERF-014 PASS (control-owned context menu lifecycle) |
| TextAreaContextMenuLifecycle | 17140 | 0 (0x00000000) | 0 | False | PERF-015 PASS (control-owned context menu lifecycle) |
| TableAdapterBulkMarkErrorDelivery | 11540 | 0 (0x00000000) | 0 | False | CTRL-104 PASS |
| TableAdapterBulkMarkClose | 6336 | 0 (0x00000000) | 0 | False | CTRL-105 PASS |
| TableAdapterRowRefreshClose | 9052 | 0 (0x00000000) | 0 | False | CTRL-106 PASS |
| TableAdapterQueuedClose | 4008 | 0 (0x00000000) | 0 | False | CTRL-077 PASS |
| TableEditRowIdentity | 8704 | 0 (0x00000000) | 0 | False | CTRL-075 PASS |
| TableEditing | 14360 | 0 (0x00000000) | 0 | False | GUI-005 PASS |
| TableCancel | 8648 | 0 (0x00000000) | 0 | False | GUI-006 PASS |
| DataBinding | 11092 | 0 (0x00000000) | 0 | False | GUI-009 PASS |
| TextFieldSkinDisposal | 16752 | 0 (0x00000000) | 0 | False | CTRL-049 PASS |
| TextFields | 3228 | 0 (0x00000000) | 0 | False | GUI-012 PASS (tested matrix) |
| ValueFields | 16796 | 0 (0x00000000) | 0 | False | VF-001 PASS |
| LovIntegration | 16416 | 0 (0x00000000) | 0 | False | CTRL-031 PASS |
| BoundLovSetter | 2984 | 0 (0x00000000) | 0 | False | CTRL-044 PASS |
| LovBindingInterleaving | 3324 | 0 (0x00000000) | 0 | False | CTRL-045 PASS |
| ExternalLovReadOnly | 10220 | 0 (0x00000000) | 0 | False | CTRL-061 PASS |
| WrapButtonOwnership | 6796 | 0 (0x00000000) | 0 | False | CTRL-055 PASS |
| CurrencyLovDelayedCompletion | 14672 | 0 (0x00000000) | 0 | False | CTRL-091 PASS |
| MoneyDecimal | 1108 | 0 (0x00000000) | 0 | False | NUM-001 PASS (tested invariants) |
| FormLifecycle | 2944 | 0 (0x00000000) | 0 | False | GUI-010 PASS (standalone production FXML/controller and SDI close) |
| Default | 8740 | 0 (0x00000000) | 0 | False | GUI-001 PASS |
| TableAdapterSearchMissDelivery | 8288 | 0 (0x00000000) | 0 | False | CTRL-098 PASS |
| TableAdapterSearchWorkerClose | 12272 | 0 (0x00000000) | 0 | False | CTRL-093 PASS |
| TableAdapterBulkWorkerClose | 6856 | 0 (0x00000000) | 0 | False | CTRL-092 PASS |
| TableAdapterSearchListener | 5276 | 0 (0x00000000) | 0 | False | CTRL-081 PASS |
| TextAreaToolbarOwnership | 10848 | 0 (0x00000000) | 0 | False | CTRL-066 PASS |
| TableAdapterBulkClose | 16692 | 0 (0x00000000) | 0 | False | CTRL-076 PASS |
| TextFieldLovDelayedCompletion | 4384 | 0 (0x00000000) | 0 | False | CTRL-078 PASS |
| TableAdapterPagingClose | 16564 | 0 (0x00000000) | 0 | False | CTRL-065 PASS |
| TextAreaLovDelayedCompletion | 5664 | 0 (0x00000000) | 0 | False | CTRL-062 PASS |
| TabPaneSkinListeners | 18132 | 0 (0x00000000) | 0 | False | CTRL-054 PASS |
| TextAreaSkinDisposal | 2564 | 0 (0x00000000) | 0 | False | CTRL-053 PASS |
| ValidatorSubchanges | 12088 | 0 (0x00000000) | 0 | False | CTRL-052 PASS |
| TableAdapterClose | 5908 | 0 (0x00000000) | 0 | False | CTRL-051 PASS |
| TextAreaLovLifecycle | 17984 | 0 (0x00000000) | 0 | False | CTRL-050 PASS |
| WrapButtonDeferred | 14708 | 0 (0x00000000) | 0 | False | CTRL-043 PASS |
| Editors | 12336 | 0 (0x00000000) | 0 | False | GUI-004 PASS |
| EditorReentry | 12776 | 0 (0x00000000) | 0 | False | GUI-007 PASS |
| FormCancel | 7072 | 0 (0x00000000) | 0 | False | CTRL-022 PASS |
| SceneKeyLookup | 11788 | 0 (0x00000000) | 0 | False | CTRL-024 PASS |
| LovListenerLifecycle | 15932 | 0 (0x00000000) | 0 | False | CTRL-026 PASS |
| LovDefaultValidation | 7748 | 0 (0x00000000) | 0 | False | CTRL-027 PASS |
| SingletonCloseVeto | 4412 | 0 (0x00000000) | 0 | False | CTRL-032 PASS |
| SingletonLifecycleMatrix | 3380 | 0 (0x00000000) | 0 | False | CTRL-035 PASS |
| ValidatorScopedUnbind | 3252 | 0 (0x00000000) | 0 | False | CTRL-033 PASS |
| ValidatorMultiControl | 14288 | 0 (0x00000000) | 0 | False | CTRL-036 PASS |
| ValueLifecycle | 11612 | 0 (0x00000000) | 0 | False | VF-002 PASS (custom listener ownership) |
| DatePickerBinding | 1916 | 0 (0x00000000) | 0 | False | CTRL-002 PASS |
| NodeTraversal | 15228 | 0 (0x00000000) | 0 | False | CTRL-003 PASS |
| RadioReadOnly | 11484 | 0 (0x00000000) | 0 | False | CTRL-006 PASS |
| ComboReadOnly | 17212 | 0 (0x00000000) | 0 | False | CTRL-007 PASS |
| CheckBoxReadOnly | 1136 | 0 (0x00000000) | 0 | False | CTRL-009 PASS |
| ValueChangedFlag | 2244 | 0 (0x00000000) | 0 | False | CTRL-013 PASS |
| ControlsFollowup | 4532 | 0 (0x00000000) | 0 | False | CTRL-CONTROLS-FOLLOWUP PASS |
| ChoiceAdapter | 6968 | 0 (0x00000000) | 0 | False | CTRL-015 PASS |
| BinderChoiceNull | 15960 | 0 (0x00000000) | 0 | False | CTRL-017 PASS |
| ChoiceNullLookup | 12388 | 0 (0x00000000) | 0 | False | CTRL-018 PASS |
| ChoiceNonNullSet | 13152 | 0 (0x00000000) | 0 | False | CTRL-019 PASS |
| AlertsMaker | 10644 | 0 (0x00000000) | 0 | False | ALERT-002 PASS |
| AlertsKeyboard | 1000 | 0 (0x00000000) | 0 | False | ALERT-003 PASS |
| AlertsLifecycle | 15384 | 0 (0x00000000) | 0 | False | ALERT-004 PASS |
| AlertsLayout | 9692 | 0 (0x00000000) | 0 | False | ALERT-005 PASS |
| AlertsCheckbox | 15416 | 0 (0x00000000) | 0 | False | ALERT-006 PASS |
| AlertsFacade | 17812 | 0 (0x00000000) | 0 | False | ALERT-007 PASS |

Independent Windows rerun with Maven on PATH. Use the modes listed in the table in order for the full gate, with no mode switch for Default. The six new modes can be run together.

    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
    $env:MAVEN_ARGS = '-o'
    foreach ($mode in 'AlertsMaker','AlertsKeyboard','AlertsLifecycle','AlertsLayout','AlertsCheckbox','AlertsFacade') {
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 "-$mode" -SettingsFile "D:\Java\.m2\settings.xml"
        if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
    }

STOP after this reply.

## Reply ACT-007A

**BLOCKED.** Verified starting and final production SHA 259f9887b95ee9cd7761a231e86bc57610325b88. No production edit or commit.

The last combined assignment explicitly approves removing getWaitActions(), including its controller implementation and Set. It separately requires preserving the behavior of the remaining addWaitAction/removeWaitAction hooks where possible and reporting a blocker if an externally implemented form cannot be migrated safely. At this SHA, getWaitActions() is also the sole opt-in to the inherited hooks. An external form can implement only stateProperty/stateTextProperty and inherit a passive WAIT policy. Another external form can expose identical properties and enable automatic WAIT solely by overriding getWaitActions(). Both inherit the same add/remove methods.

The frozen ExternalWaitContract fixture uses those two forms and never calls the removed getter directly. addWaitAction leaves the first ACTIVE and transitions the second to WAIT. After manually setting the first to WAIT, removeWaitAction preserves its WAIT and restores the second to ACTIVE. Three fresh JavaFX JVMs independently passed the same baseline assertions. Enabling the default hooks for all external forms changes the first class's behavior. Enabling them only for the framework controller changes the second's behavior. A new explicit opt-in does not migrate the existing compiled form by itself, and recognizing old overrides dynamically would retain a dependency on the contract slated for removal. The decision needed is whether an explicit new opt-in may replace the old one for external forms and what policy applies to an existing unmodified implementor.

| Baseline evidence | JVM PID | JVM signed and hex | Runner PID and exit | Timeout |
|---|---:|---|---|---|
| Frozen ACT-002 worker | 17320 | 0 (0x00000000) | 11484 / 0 | False |
| Frozen ACT-002 worker-edges | 17304 | 0 (0x00000000) | 8084 / 0 | False |
| Frozen ACT-007 foreign rebind | 5632 | 0 (0x00000000) | 15664 / 0 | False |
| External contract 1 | 7992 | 0 (0x00000000) | 10560 / 0 | False |
| External contract 2 | 12516 | 0 (0x00000000) | 11944 / 0 | False |
| External contract 3 | 6800 | 0 (0x00000000) | 3496 / 0 | False |

The frozen worker probes still reproduce same-action premature cleanup, rejection leaving WAIT/message behind, and cleanup detaching a caller's replacement binding on the unchanged baseline. Prior worker success/failure/cancel and legacy nextAction controls remain in the frozen suites. ABI snapshot, source of the external fixture, PIDs, commands, and streams are under ignored target/act-007a. The mandatory post-implementation regression/ABI gate has no candidate and remains pending. The 73/73 gate from ALERT-007 is historical evidence for the same production SHA.

STOP at the compatibility blocker. ACT-012 through ACT-019 are NOT_RUN for this execution.


## Reply ACT-007A

Production SHA 4818c7a7060ab53d7273d1cea0100c8b347bbc45.

**IMPLEMENTED / GREEN continuation under DECISION ACT-007A.** Parent 259f9887b95ee9cd7761a231e86bc57610325b88.

IFormStateListener.getFormWait() defaults to null. AbstractBaseController opts in with a lazy stable FormWait and retires it on the close lifecycle. External migration: declare a private final FormWait wait = new FormWait(this); override public FormWait getFormWait() { return wait; }. Return one stable instance per form. Default legacy hooks remain passive for both unchanged external forms, including the previously getter-only opt-in. The admitted task keeps its precise WAIT registration and captures the progress target. Scoped dispatch preserves virtual add/remove hook calls. Manual WAIT stays manually owned. Progress writes are FX-only and conditional on an unbound target. Active deliveries are ordered per actual sink and retire their listeners; the sink index removes entries as they become idle. Worker submission remains on the legacy caller path.

The package ABI comparison found only the approved getWaitActions removals from the interface and controller. The two original external fixture classes were used unchanged by a candidate-side assertion driver (JVM 18412, exit 0). Four unchanged ACT-002 precompiled modes passed: meta, bridge, keys, key-edges. Old worker/worker-edges and ACT-007 rebind probes ran on baseline and reproduced original behavior, including overlap and rejection. Their assertions for action-set membership/early cleanup/framework binding are intentionally superseded by the tracked ActionWaitOwnership mode. It covers actual overlap, reset generation, cancellation while worker still held, inherited/custom legacy hook dispatch, caller replacement binding, rejection, original failure identity and forced deferred next. Existing lifecycle modes also passed. Actual corporate external forms, database sessions, and every possible reentrant custom property callback remain unverified.

Official ActionWaitOwnership runner PID 9320 exited 0 and printed ACT-007A PASS. Three fresh focused JVMs 18820/15620/10564 exited 0, timeout false. Full exact-SHA gate: 74/74 with JVM signed 0 (0x00000000), outer 0, no timeout and a PASS marker in each run. Offline Maven compile, tracked runner PowerShell parse, and diff checks passed. First full recorder invocation failed before launching a JVM due to an incorrectly escaped variable name in its ignored copy. The corrected recorder and all raw outputs, PIDs and ABI evidence are under target/act-007a-resume.

Independent rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionWaitOwnership -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-012

Production SHA 832f0719be55f5e0b73352a4d600f9f51a99b469.

Implemented the local ForeAction registry and iterative parent lookup. Supported keys are String, enums (including StandardAction and enum constants with bodies), primitive numeric wrappers, BigInteger and BigDecimal. Strings are case-insensitive, same-type numbers compare naturally and enum keys are distinguished by declaring type and ordinal. Unsupported/colliding types and cycles are rejected. Backing TreeMap is created on first insertion and released when empty. Existing consumers and public API are untouched.

Official ActionMapCore runner PID 1616 and fresh JVMs 16532/5780/18504 passed. ActionWaitOwnership and ForeActionModel regressions (864/692) passed. Direct JVM exits 0 (0x00000000), no timeout. Offline Maven compile, PowerShell parse and diff passed. Current-thread allocation for 1 million alternating inherited string hits/misses was 480 bytes first and 0 bytes in each of the next three batches (JDK 25). This is an allocation sample for that lookup shape. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionMapCore -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-013

Production SHA 1aa60a5fe393073441066a9b18c0cca9408307c0.

Implemented lazy stable getActionMap() and allocation-free peekActionMap() on AbstractBaseController. A map requested by an owned form links to the parent controller resolved through the existing ViewContext and attached root. Successful close retires its entries and parent, including on retained references. A veto keeps them. New operations do not alter legacy wiring. No app-global registry.

Official shown SDI runner PID 6988 exited 0. Three fresh JVMs 13600/12724/2864 and regressions ActionMapCore, ActionWaitOwnership, FormLifecycle and SingletonLifecycleMatrix (14032/10860/1192/18376) all exited 0 (0x00000000), timeout false. Assertions cover lazy access before init, parent resolution using a shown production context, independent lifetimes, close veto, rejected OK, failure init, and reopen. Offline Maven compile, parse and diff passed. MDI and corporate contexts remain unverified. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionMapController -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-014

Production SHA 1562d00cdfd3f4ca2c966dfe2009a8eba012ff8b.

Implemented infrastructure for lazy data-operation registries owned by DSFXAdapter and TSFXAdapter. The existing PROPERTY_DATA_SET_ADAPTER attachment is the authority. Already created maps follow the actual controller context and retire on replacement or close. Adapter retirement leaves the parent form and replacement adapter untouched. No new production data operations were registered. Views and existing worker/security/transaction paths are unchanged.

Shown in-memory ArrayDataSet and XXI tree fixture verified different adapters for one form, collisions by ID, an actual bound field, detached view, reparenting, replacement/current identity, and both close lifecycles. Earlier attempts exposed invalid fixtures: AbstractBaseController stub instead of JInvFXFormController, the inherited TaskContext opening a corporate session, and missing tree entity ID metadata. Those streams were kept. The corrected offline fixture has an explicit null TaskContext, a real entity ID, and checks asynchronous JavaFX callback failures.

Official runner PID 7828 exited 0. Three fresh JVMs 9560/8080/9280 and ACT-012/013 plus CTRL-051/065/076/077/092/093/098/104/105/106 regressions were 0 (0x00000000), no timeout. The ACT-014 focused probe exercises distinct table/tree bindings; no separate CTRL-064 runner mode was found in the supported runner. Compile, parse and diff passed. Corporate DB and task context behavior remains unverified. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionMapAdapters -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-015

Production SHA 655b7287728b8f2ab4d4a6adafc7844f066cee1d.

Implemented explicit ActionKeyBinder.attach(Scene, admissionPredicate), with one exact owner per Scene and a KEY_PRESSED filter. No production caller activates it. It refuses a Scene with legacy registrations and disconnects if such registration arrives later. It resolves actual existing dataset/form and logical-owner relationships, guards detached/cyclic ancestry, and performs allocation-free primary/alternate key matching without building a hotkeys list. The most-specific matching scope wins. A closer ID shadows its ancestor even with a changed key. Disabled, denied and ambiguous matches reserve the event; unmatched events continue via JavaFX. ActionInvocation handles admission and call.

Official runner PID 19000 and direct JVMs 4428/15528/12500 passed, plus ACT-014/013/012, SceneKeyLookup and ActionSecurityAdmission. JVM/runner exits were zero, no timeout. A first probe incorrectly used TableView native F2 as an accelerator fallback; an independent shown JavaFX probe proved F2 yielded zero and F5 one accelerator invocation without the binder. The revised focused test uses F5 and preserves the shadowing assertion. Actual synthetic JavaFX dispatch covers sibling scopes, table adapter, logical owner, live alternatives and overlapping modifiers, native edit and accelerator, denied/disabled, detach/reparent/late legacy registration. Maven offline compile, parser and diff passed. Physical input and production MDI activation remain unverified. Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionKeyContext -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-016

Production SHA 655b7287728b8f2ab4d4a6adafc7844f066cee1d.

**BLOCKED for legacy dispatcher integration; mandatory gate GREEN on this unchanged SHA.** No production commit for ACT-016. Frozen ShortcutOrderAudit in JVMs 15860/6848/8056 reproduced manager-first [action, application:true, callback] and binder-first [callback, application:false, action] with the same third-party application filter interposed. All three actual JVM/runner exits 0/0, timeout false. One filter position cannot reproduce both observable positions. Existing legacy action and callback registrations retain their order, distinct payloads, mutable maps and priority. The new binder rejects or disconnects from these scenes.

The minimum policy decision for a later integration is whether the action and callback may be treated as one keyboard phase relative to third-party filters, and which consumed-event observations and ordering are then guaranteed. This task retains both compatibility hooks and the isolated native binder. It does not promote a replacement into legacy scenes.

Exact SHA full gate 78/78, JVM signed 0 (0x00000000), outer 0, timeout false and PASS marker for all modes. Original action ABI inventory matches exactly with the same manifest, including two package-private nested classes; the first comparison omitted those two files and was corrected before the full gate started. Package ABI shows only authorized getWaitActions removals. Frozen ACT-002 meta/bridge/keys/key-edges passed without recompilation, with worker/worker-edges old binding assertions replaced as documented by ACT-007A. Offline compile is recorded by the official ACT-015 run on these unchanged files and diff check passed. Raw matrix and streams are under target/act-016. Safe independent ACT-017 presentation/programmatic work may proceed on this green SHA.

## Reply ACT-017

**BLOCKED / STOP by regression rule.** Verified production 655b7287728b8f2ab4d4a6adafc7844f066cee1d. The candidate is retained locally, uncommitted and unpublished. ACT-018 and ACT-019 are NOT_RUN for this execution.

The independent candidate routes DSInfoBar mark-current-row toolbar views and the JInvTable Ctrl-click path through one lazily registered DSFXAdapter ForeAction. Its handler calls the existing virtual revertMarkCurrentRow on the captured valid attachment. Both toolbar views retained their JInvAction handler identity and existing tooltip/icon configuration. The shown offline fixture confirmed exactly one update per activation, shared operation identity, disabled admission and retirement after adapter close. No keyboard registrar, tree, form wiring or mark-all worker path was migrated. Earlier fixture failures were traced to a pre-login graphic assertion and omitting JInvTable.initMouse(); the original streams are preserved.

Official ActionMapMarkView runner PID 10928 and three fresh focused JVMs 18552/2768/6644 passed. ACT-015/014/013 and CTRL-106/104 regressions also passed. The next pre-existing TableEditing (GUI-005) JVM PID 1468 exited 1 (0x00000001), while the outer recorder exited 1. The recorder did not time out. The probe itself reported 'GUI-005 UNKNOWN: timed out waiting for Stage focus or FX queue. Use an interactive desktop.' It did not reach the editing assertions. Cause remains UNKNOWN. The same mode passed the exact ACT-016 gate on published production. That prior result is not a waiver. No retry, change to failure assertions, or production publication was made. The later scoped SceneKeyLookup regression did not run.

Preserved artifacts: target/act-017/gui-005.stdout, gui-005.stderr, gui-005.exit, original GUI-005 argfile, focused result streams, candidate patch and test source. Required next evidence is a separately authorized diagnosis of the focus/FX queue failure; no advancement to ACT-018/019 until the gate is cleared.

## Reply ACT-017-DIAG

**BLOCKED by current desktop precondition. Original root cause UNKNOWN.** Production still 655b7287728b8f2ab4d4a6adafc7844f066cee1d. The diagnostic did not modify the original candidate or publish production. ACT-017 remains blocked and ACT-018/019 remain NOT_RUN.

Isolated A is a clean detached worktree at 655b7287728b8f2ab4d4a6adafc7844f066cee1d. Isolated B is a detached worktree at the same SHA with the saved tracked-candidate.patch (SHA-256 B529F722DB67E5DC267CF2051A3BF4D4961D953F7748B6B1D24FEDA3CC133D76) and original untracked ActionMapMarkViewSmoke.java (SHA-256 8679EE8A4EA400668C9BDC6FCBAF9DA0AA1C33C0689672C59F11ABF35567CD2A). Candidate files were verified byte-for-byte against the working copy after accounting for checkout line endings. The original patch, dirty status, source, GUI-005 stdout/stderr/exit, original argfile directory and associated files were preserved and their recorded hashes rechecked. Original JVM 1468 exited 1 (0x00000001), outer 1, recorder timeout false, with a 30-second probe verdict timeout before editing assertions.

The original GUI-005 startup prints the Java/JavaFX and class location before the table/Stage setup. Its edit path starts only after focusedProperty becomes true and a queued FX callback rechecks focus. The original artifact supplies no Stage/FX heartbeat observations that could distinguish a missing focus notification from FX dispatch or another stalled phase. The preflight on the current machine found RDP session 1 Active, process and input desktop both Default, and no foreground window on four observations. An independent JavaFX 25 desktop canary (JVM 11712, exit 0, no timeout) called ordinary Stage.show/requestFocus. It observed showing=true, 127 FX animation pulses and focused=false throughout. This establishes that the current canary window displayed and did not gain focus despite a live FX loop. It does not establish what happened in the original process.

The fixed A/B/B/A runner stopped at preflight and launched zero GUI-005 JVMs. No A/B results exist, and no regression waiver, retry-to-green or automatic restart was granted. Evidence and runner are in ignored target/act-017-diag, with original evidence under target/act-017 and the original GUI-005 output directory identified by original-argfile-path.txt. The minimum next condition is a verified focus-capable interactive desktop. After a separate gate decision, run the fixed A/B/B/A sequence with the same offline Maven settings, unchanged GUI-005 assertions and native/outer capture. STOP.


## Reply ACT-017-DIAG — interactive continuation

**NOT_REPRODUCED in the authorized A/B/B/A matrix. Original root cause UNKNOWN. STOP.**

A: detached clean published baseline 655b7287728b8f2ab4d4a6adafc7844f066cee1d. B: that SHA with the preserved candidate patch SHA-256 B529F722DB67E5DC267CF2051A3BF4D4961D953F7748B6B1D24FEDA3CC133D76 and untracked probe SHA-256 8679EE8A4EA400668C9BDC6FCBAF9DA0AA1C33C0689672C59F11ABF35567CD2A. Both use separate build outputs. Original candidate and incident metadata/artifacts were rechecked against saved hashes. The original GUI-005 child/outer 1/1 and probe-reported focus/FX queue timeout remain recorded.

In the new interactive condition the canary Stage was shown and focused by the first FX pulse. Canary JVM PID 8012 and outer runner PID 2152 exited 0/0 with no timeout. The immediate matrix preflight recorded WindowsTerminal in the foreground (PID 7240). No forced focus or user-input simulation was added. The recorder used the tracked TableEditing runner logic with native PID/exit capture and read-only foreground sampling. All four runs used JDK 25.0.1, JavaFX 25, identical compiled GUI-005 probe bytes and dependency-list hashes, offline settings D:\Java\.m2\settings.xml, and unchanged GUI-005 assertions and 30-second verdict timeout.

| Step | Side | JVM PID | Outer PID | JVM (hex) / outer | Recorder timeout | Marker |
|---|---|---:|---:|---|---|---|
| 1 | A | 18940 | 17880 | 0 (0x00000000) / 0 | False | GUI-005 PASS |
| 2 | B | 18772 | 2088 | 0 (0x00000000) / 0 | False | GUI-005 PASS |
| 3 | B | 7980 | 3892 | 0 (0x00000000) / 0 | False | GUI-005 PASS |
| 4 | A | 10540 | 884 | 0 (0x00000000) / 0 | False | GUI-005 PASS |

Both sides completed the visible edit, single-property commit, Enter navigation/focus and cancellation assertions twice. The fixed matrix provides no evidence of a reproducible candidate-only failure under this desktop condition. Passing pairs do not establish the cause of the historical failure. No extra trial or waiver was applied. Raw timestamps, process outcomes, streams, args, foreground samples and classpath equivalence are under target/act-017-diag/resume. Previous outputs remain under their original paths.

Minimum next gate is a separately authorized ACT-017 validation on the exact preserved candidate with a verified focus-capable desktop and the required scoped regression and ABI checks. Production remains unchanged. ACT-017 implementation and ACT-018/019 were not resumed. STOP.


## Reply ACT-017

Production SHA b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563.

**IMPLEMENTED / GREEN continuation.** Published the exact preserved ACT-017 candidate. Adapter-owned current-row mark ForeAction serves toolbar and table views and calls the original virtual mark method. Legacy handlers and presentation remain in place. Retained operations cannot reach retired attachments. Legacy keyboard, tree/form and mark-all paths remain outside this slice.

Canary JVM 5944 / runner 10740 focused on the first pulse, exits 0/0. Official ActionMapMarkView runner 2416 passed. Direct JVMs: focused 1764/14636/10416, GUI-005 18448, SceneKeyLookup 11792, ACT-015 18672, ACT-014 6716, ACT-013 11884, CTRL-104 6452 and CTRL-106 18132. All exit 0 (0x00000000) and no timeout. Offline compile, parser and staged diff passed. Scoped javap declarations/descriptors match after excluding blank formatting and the two additions DSFXAdapter.ACTION_MARK_CURRENT_ROW and invokeMarkCurrentRow(). Original candidate and incident hashes verified. Raw evidence under target/act-017-validation. Original GUI-005 cause remains UNKNOWN.

Rerun: powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionMapMarkView -SettingsFile "D:\Java\.m2\settings.xml".


## Reply ACT-016

Production SHA b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563.

**BLOCKED before remaining binary-fixture checks by the mandatory desktop preflight. STOP.** Local candidate eabf4c6725fc984363c57d54ff8633a66ebef20d is clean and unpublished, parent b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563. ACT-018 and ACT-019 are NOT_RUN.

Candidate implements one unified Scene owner with FILTER/HANDLER hooks. Native contextual KEY_PRESSED in FILTER precedes legacy IAction and callback. Consumed events return at entry. Disabled and denied legacy actions shadow a callback without consuming; an admitted legacy action consumes, and callbacks still own consumption. Separate phase delivery remains possible for an unconsumed callback; focused fixture observed both callback and handler on that path. Existing collections, replacement and phase payloads were exercised. The focused after-state for both registration orders with same-type third-party ANY filters was [before, action, between:true, after:true]. The archived old ACT-008 fixture with specific KEY_PRESSED interposition recorded [action, application:true, callback] and [callback, application:false, action]. The adapted exact ACT-008 fixture and frozen ACT-002 binary fixtures remain unrun on this candidate.

Official ActionKeyUnified runner 9812 and three fresh JVMs 19408/9100/17420 passed. Scoped CTRL-024, ACT-006 and ACT-017 passed. Original scoped action javap inventory matched the archived manifest exactly; package baseline showed only the previously authorized getWaitActions removals. Full exact-commit regression was 80/80, all JVM/outer 0/0, no timeout and all markers, including GUI-005 PID 3972. Gate preflight JVM 16968 and runner 8652 obtained focus at the first pulse (0/0).

The following focus-sensitive fixture group was stopped before launch. Its independent preflight Stage (JVM 12736, runner 8004, 0/0, no timeout) was visible and received 127 FX pulses while remaining unfocused. Root cause of the focus availability change is unestablished. No retries, focus workaround or regression waiver. Raw evidence under target/act-016-validation, including gate/matrix.csv and frozen/canary.stdout. Preserve the local commit. Remaining validation requires a focus-capable desktop and an explicit continuation. No production push.


## Reply ACT-016 binary-fixture continuation

Production SHA b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563.

**BLOCKED / STOP at frozen binary-fixture linkage.** Preserved local clean candidate eabf4c6725fc984363c57d54ff8633a66ebef20d. Previous exact-SHA gate 80/80 and normalized original ABI were rechecked. No production rebuild, edit or publication.

Fresh canary JVM 10320 / runner 14672 focused on first FX pulse, exits 0/0, no timeout. Adapted exact ACT-008 ShortcutOrderAudit JVM 7704 exited 0 with no timeout: manager-first and binder-first both produced [application:false, action] with the original specific KEY_PRESSED interposition. Existing frozen ACT-002 meta (JVM 11484, runner 14792) and bridge (JVM 4720, runner 18632) passed 0/0. Frozen keys (JVM 19348, runner 19384) exited 1 (0x00000001) / 1 without timeout. key-edges was not launched.

The keys launcher classpath puts target/act-003/legacy-fixture before target/classes. Both supply ru.inversion.fore.form.action.ActionKeyBinder. javap confirms the fixture binder lacks legacyActions(Scene, boolean), which production SceneKeyManager.getActionMap calls. keys therefore stopped in linkage before its keyboard assertions. The fixture also directly uses its reference binder, so reversing the classpath would change which implementation the frozen consumer exercises. This is a failure of the frozen fixture arrangement; the remaining compatibility evidence is incomplete. Minimum next gate is a separately approved isolation of the two binder classes in the harness while preserving frozen consumer bytecode and assertions, followed by the required checks. No retry or waiver applied.

Prior evidence remains intact. New outputs are under target/act-016-validation/resume-binary and target/act-007a-resume/act016-resumed-*. ACT-018 and ACT-019 are NOT_RUN. STOP.


## Reply ACT-016-FIXTURE

Production SHA b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563.

**GREEN. Harness-only isolation.** The original flat classpath put the ACT-002 reference ActionKeyBinder before the production class with the same name. Production SceneKeyManager invoked legacyActions(Scene, boolean), absent on the reference implementation. The original keys failure (JVM 19348 / runner 19384, 1/1, no timeout) and argfile remain intact.

The narrow URLClassLoader loads the frozen ActionAudit and the existing frozen Fore/FormTools classfiles child-first. Production SceneKeyManager/SceneKeyBinder and production ActionKeyBinder stay on the app loader. JavaFX Scene/KeyEvent, ControlsFX Action and legacy IAction are shared from the parent. The reference binder's package-private ForeAction hotkey-validator access requires its original Fore siblings in the same runtime package/loader. No fixture definitions are on the parent classpath. No recompilation or substitution of consumer/reference bytes. Reflection invokes only the unchanged consumer main and checks class identities/signatures; original API calls execute from frozen bytecode. Reversing a flat classpath would select the wrong binder for the frozen new/bind calls. Splitting the runs would lose their same-Scene interaction.

Loader identities, code sources, SHA-256 and signatures are in each stdout. Same-Scene keys asserted [local, second, logical, parent, remote, reference] and accelerator=1, proving the production facade routes and the original reference bind/close path both execute. Key-edges asserted production denied shadowing, handler phase and live list cleanup. Meta and bridge were repeated in the changed loader arrangement. Focus canary JVM 1636 / runner 18776 passed on first pulse, 0/0. Original assertions and timeouts remain. Frozen worker expectations specific to old WAIT and binding are intentionally superseded by ACT-007A, as previously recorded.

| Mode | JVM PID | Runner PID | JVM (hex) / runner | Timeout |
|---|---:|---:|---|---|
| keys | 18980 | 13164 | 0 (0x00000000) / 0 | False |
| key-edges | 5824 | 17384 | 0 (0x00000000) / 0 | False |
| meta | 9768 | 18332 | 0 (0x00000000) / 0 | False |
| bridge | 14744 | 18820 | 0 (0x00000000) / 0 | False |

Reproduce from repo root after independent desktop preflight: powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/act-016-fixture/run.ps1 -Modes "keys,key-edges,meta,bridge" -Label new-unique-label. The ignored harness, compiled launcher and immutable-hashes.csv are in target/act-016-fixture. No tracked harness changes. Candidate and evidence hashes were rechecked after execution.


## Reply ACT-016

Production SHA eabf4c6725fc984363c57d54ff8633a66ebef20d.

**IMPLEMENTED / final validation GREEN.** Published the exact existing ACT-016 candidate. The earlier full 80/80 gate and ABI comparison, the adapted ACT-008 original specific filter interposition fixture (both orders [application:false, action]), and the isolated frozen ACT-002 keys/key-edges/meta/bridge runs all apply to this SHA. The ACT-016-FIXTURE reply records the separate reference behavior and production compatibility evidence. Existing approved dispatch priority and consumption changes are the compatibility delta, along with prior ACT-007A changes. Historical desktop focus cause remains unknown. No production sources or classes regenerated during this continuation. Continue ACT-018 then ACT-019.


## Reply ACT-018

Production SHA eabf4c6725fc984363c57d54ff8633a66ebef20d.

**NO_CHANGE.** The shown-stage comparison used production JInvKeyboardManager with the legacy event filter and directly compared requestFocusTraversal(NEXT). The legacy forward call and Ctrl+Tab both emitted an observable TAB that the application filter consumed, keeping focus on the original field. The direct traversal skipped a hidden and a disabled field and moved to TextArea without calling that filter. The existing TextArea branches continued to perform direct previous/next traversal. The observable veto difference blocks a general substitution, and no independently meaningful equivalent replacement was established. Retained existing event semantics. No production commit.

Desktop canary JVM 18420 / runner 1484 focused at first pulse (0/0). TraversalContract JVM 8608 exited 0, no timeout, and emitted ACT-018 PASS. The ignored source, invocation and streams are under target/act-018-validation. Synthetic JavaFX dispatch was used. Actual business validation, table boundaries, ComboBox popup and LOV completion were not all re-characterized here; relevant existing modes are included in the final full gate. Continue read-only ACT-019.


## Reply ACT-019

Production SHA eabf4c6725fc984363c57d54ff8633a66ebef20d.

**PARTIAL / BLOCKED at the separate binary-fixture desktop preflight. STOP.** Fresh final regression gate on this exact clean production SHA passed 80/80 (73 original modes plus seven ACT modes), with actual JVM signed and hex zero, runner zero, all markers and no timeouts. Offline Maven -Pbuild compile reported up to date, PowerShell parse and git diff --check passed. Gate canary JVM 12440 / runner 11956 obtained focus on the first FX pulse (0/0). GUI-005 fresh JVM 9992 passed. The separate canary before the final binary group (JVM 17928 / runner 8896, 0/0, no timeout) was visibly showing with 127 FX pulses and remained unfocused. Mandatory STOP took effect before any fresh binary-fixture or footprint processes. Cause of focus availability change is unknown. No retry, waiver, production write or MAINT-001 cleanup.

ACT-018 saved NO_CHANGE reply was published once at 1dd57c0 after confirming the intervening commits were inbox-only and checking saved source, invocation, preflight, exit and marker. ACT-018 was not repeated.

ABI and binary evidence: the original action inventory matched exactly (including the original nested manifest), Alerts ABI matched the previous inventory, and the scoped package inventory showed only the authorized getWaitActions removals. Prior isolated ACT-002 keys/key-edges/meta/bridge on this exact production SHA remain green as recorded in ACT-016-FIXTURE. Their frozen classes, production fixture inputs, and archived failure files matched the saved hashes during this final gate. That is earlier same-SHA binary evidence. The fresh binary rerun and fresh footprint measurements remain pending.

Lifecycle and architecture findings from the fresh modes and source: form-owned automatic WAIT and invocation-owned progress were exercised through overlap, cancellation, reset, failure, rejection and foreign binding. Form and adapter registries are lazy and retire at tested lifecycle boundaries. Table/toolbar current-row mark routes share the adapter operation; keyboard, other table/tree/form operations and mark-all retain legacy paths where documented. Unified dispatch selects native FILTER command, legacy IAction, then the legacy callback within the applicable phase. The tested case of unconsumed callback followed by handler remains supported. Public legacy list/map identity, payload, admission and hotkey semantics are covered by the fresh suites and prior frozen evidence, with the approved relative interleaving and consumed-callback deltas. Source-review findings remain the ProgressDelivery static sink index (idle removal, retained capacity and reentrancy deserve review) and per-event Match allocation when a native scope is found. Retained heap, full corporate integration, physical input and the original GUI-005 incident cause remain unknown. No separate ACT-018 or ACT-019 production commit.

Verified production chain (commit, parent, subject):
    eabf4c6725fc984363c57d54ff8633a66ebef20d b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563 ACT-016 Unify contextual and legacy shortcut dispatch
    b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563 655b7287728b8f2ab4d4a6adafc7844f066cee1d ACT-017 Share current-row mark operation across dataset views
    655b7287728b8f2ab4d4a6adafc7844f066cee1d 1562d00cdfd3f4ca2c966dfe2009a8eba012ff8b ACT-015 Resolve contextual native shortcuts in an isolated Scene
    1562d00cdfd3f4ca2c966dfe2009a8eba012ff8b 1aa60a5fe393073441066a9b18c0cca9408307c0 ACT-014 Give dataset mini-controllers scoped ActionMaps
    1aa60a5fe393073441066a9b18c0cca9408307c0 832f0719be55f5e0b73352a4d600f9f51a99b469 ACT-013 Give form controllers lifecycle-owned ActionMaps
    832f0719be55f5e0b73352a4d600f9f51a99b469 4818c7a7060ab53d7273d1cea0100c8b347bbc45 ACT-012 Add compact parent-aware ActionMap
    4818c7a7060ab53d7273d1cea0100c8b347bbc45 259f9887b95ee9cd7761a231e86bc57610325b88 ACT-007A Own automatic WAIT by form and progress by execution

Raw results are under target/act-019-validation (matrix.csv, per-mode native/outer evidence and streams, compile, inventories and the blocked binary/preflight logs). A read-only footprint probe is prepared there. The seven new supported modes can be rerun independently from the exact production SHA with JDK 25, Maven on PATH, and a verified focus-capable desktop:

    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
    $env:MAVEN_ARGS = '-o'
    foreach ($mode in 'ActionWaitOwnership','ActionMapCore','ActionMapController','ActionMapAdapters','ActionKeyContext','ActionMapMarkView','ActionKeyUnified') {
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 "-$mode" -SettingsFile "D:\Java\.m2\settings.xml"
        if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
    }

Pending gate: a separately authorized continuation with a verified focus-capable desktop, unchanged isolated fixtures and measurements on this SHA. MAINT-001 remains queued. STOP.


## Reply ACT-019 final continuation

Production SHA eabf4c6725fc984363c57d54ff8633a66ebef20d.

**FINAL GREEN on exact production. STOP.** Completed the pending independent desktop preflight, four frozen modes and footprint suite. The new canary (JVM 1520 / runner 14864) was visible and focused at the first FX pulse, exited 0/0 and did not time out. The previous visible-but-unfocused preflight remains in the archive and its cause remains unknown. The original GUI-005 incident has no new causal finding.

Reused the final 80/80 regression (73 original plus seven ACT modes) and its compile, ABI, lifecycle and architecture results. Verified exact local and remote SHA, clean checkout, saved matrix/native exits and unchanged archived ABI/fixture inputs. Only the approved getWaitActions removals and dispatch behavior deltas apply. ACT-018 remains NO_CHANGE. No production change or maintenance action.

The four frozen ACT-002 modes ran unchanged through the ACT-016-FIXTURE isolated harness. Each run emitted both ACT-002 PASS and ISOLATION PASS. Loader identities and source hashes separate reference binder/Fore classes from production SceneKeyManager/SceneKeyBinder and the production binder; shared JavaFX and legacy contracts are on the app loader. The earlier flat-classpath failure remains preserved.

| Mode | JVM PID | Runner PID | JVM (hex) / runner | Timeout |
|---|---:|---:|---|---|
| keys | 13600 | 5496 | 0 (0x00000000) / 0 | False |
| key-edges | 18768 | 11896 | 0 (0x00000000) / 0 | False |
| meta | 1988 | 5824 | 0 (0x00000000) / 0 | False |
| bridge | 9940 | 9680 | 0 (0x00000000) / 0 | False |

Footprint compared 655b728 (before ACT-017/016) and the final SHA with JDK 25, the same JavaFX/ControlsFX dependencies and Xms/Xmx 256 MiB. Nine measurement JVMs and the measurement runner exited 0, with no timeout. Legacy action/button/menu shallow sizes were 104/688/88 bytes on both revisions; native sizes were 72/680/80. These are shallow sizes, excluding referenced objects. Legacy allocation medians per 1,000 operations (before -> final): action 528000 -> 528000 bytes, action with button and menu 36001672 -> 35682544 bytes, registration/removal 24000 -> 40000 bytes. The last increase is specific to the sampled registration path. The final ActionMap probe used seven measured batches of 20,000 after warmup; inherited lookup measured zero bytes in that sample. Synthetic event baseline versus dispatched hit measured median 96 versus 176 bytes per event. These samples do not measure retained heap, corporate throughput or all dispatch shapes. Source-review notes on the static progress sink index and per-event Match allocation are unchanged.

Raw measurement outputs (allocation figures are bytes per reported batch, not retained bytes):
    before-action FOOTPRINT mode=action count=1000 median=528000 min=440000 max=528888
    before-both FOOTPRINT mode=both count=1000 median=36001672 min=35824256 max=36064000
    before-registration FOOTPRINT mode=registration count=1000 median=24000 min=24000 max=24000
    before-shallow FOOTPRINT legacy shallow action=104 button=688 menu=88
    before-shallow FOOTPRINT native shallow action=72 button=680 menu=80
    final-action FOOTPRINT mode=action count=1000 median=528000 min=528000 max=528744
    final-both FOOTPRINT mode=both count=1000 median=35682544 min=35606160 max=35786464
    final-registration FOOTPRINT mode=registration count=1000 median=40000 min=40000 max=40408
    final-shallow FOOTPRINT legacy shallow action=104 button=688 menu=88
    final-shallow FOOTPRINT native shallow action=72 button=680 menu=80
    final-map FOOTPRINT map-empty n=20000 median=480000 min=480000 max=480664
    final-map FOOTPRINT map-one-entry n=20000 median=2240000 min=2240000 max=2240000
    final-map FOOTPRINT owner-empty n=20000 median=448320000 min=448320000 max=448320000
    final-map FOOTPRINT owner-with-one-entry n=20000 median=450560000 min=450560000 max=450560000
    final-map FOOTPRINT parent-lookup-hit n=20000 median=0 min=0 max=0
    final-map FOOTPRINT event-baseline n=20000 median=1920000 min=1920000 max=1920000
    final-map FOOTPRINT event-dispatch-hit n=20000 median=3520000 min=2880000 max=3625552

Evidence: target/act-019-validation/matrix.csv, compact ABI inventories, continuation/preflight, binary/final-continuation-*, binary/direct.csv, measure.csv, per-mode args/streams and continuation/measure-run.log. The exact production chain and earlier dispositions are recorded in the preceding ACT-019 reply.

Independent Windows rerun on this SHA, with Maven on PATH and a verified focus-capable desktop:

    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
    $env:MAVEN_ARGS = '-o'
    foreach ($mode in 'ActionWaitOwnership','ActionMapCore','ActionMapController','ActionMapAdapters','ActionKeyContext','ActionMapMarkView','ActionKeyUnified') {
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 "-$mode" -SettingsFile "D:\Java\.m2\settings.xml"
        if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
    }

The local frozen fixtures can be repeated after a fresh desktop preflight using target/act-019-validation/binary/run.ps1 -Modes "keys,key-edges,meta,bridge" -Label <new-unique-label>. The prepared footprint command is powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/act-019-validation/measure.ps1; keep the original measurement artifacts when rerunning. Independent acceptance remains separate. MAINT-001 remains queued. STOP.


## Reply MAINT-001

Production SHA eabf4c6725fc984363c57d54ff8633a66ebef20d.

**COMPLETED.** Performed target-only housekeeping at the accepted Action Engine Phase II checkpoint. No active Java or Maven process was found at removal. Verified canonical target paths, registered detached worktree status, no reparse points, no local or ignored files and published ancestry before removal. Used git worktree remove without force. Git objects, commits and published history remain reachable.

| Inventory measurement | Bytes | Decimal MB |
|---|---:|---:|
| Before housekeeping | 624,604,858 | 624.60 |
| After cleanup, before writing this reply | 443,911,331 | 443.91 |
| Net reclaimed | 180,693,527 | 180.69 |
| Gross file bytes removed | 180,991,396 | 180.99 |

Measurements are sums of file lengths within target. Net includes local inventory and hash records and the retained mailbox worktree's fast-forward. Values do not measure physical filesystem allocation.

Removed exactly these clean, reconstructible historical mailbox worktrees. All locations are relative to target:

- act-016-fixture/mailbox (9322453 bytes, 82c6023fee05d92b0c5f83e857595c5fc3c1402c)
- act-016-validation/resume-binary/mailbox (9311739 bytes, 6778d1378b41006ad0c285c77775ca3e04b87519)
- act-017-diag/mailbox (9288764 bytes, 1a205703ab4e55292851c997844d5f59fd279075)
- act-017-diag/resume/mailbox (9296979 bytes, f8d84462e0bbc857bf3f973766621e7f1e735a1e)
- act-017-validation/mailbox (9305698 bytes, 784f1a6aa73891e1e0a2812a7a1e8bf5a3c84149)
- act-019-validation/mailbox (9334812 bytes, cb2e39cc550db9ab354e8962f0deaab4ba2729fc)
- mailbox-013 (8995774 bytes, 527d633ff37c6a9989f34db618cb9bc2e45575f0)
- mailbox-067-074 (8662396 bytes, 7e3d6fe2d9d6bb87503a8fd641d668942b1cdfde)
- mailbox-075-078 (8684566 bytes, bfaae9714c7c61fb31c9930361068128e9d8456e)
- mailbox-079-090 (8709058 bytes, f669409b06028d734d61790c17e9bc099a997224)
- mailbox-079a (8726396 bytes, e84e1110f4b37cef463ba2c8f30d319c8ecc7875)
- mailbox-080-090 (8770604 bytes, e1e05d5120f1e529894af73fa4407c42b4e1b210)
- mailbox-091-097 (8818368 bytes, 42fb0cb3b7c6f344b944420aefeb09d99f223934)
- mailbox-098-103 (8869917 bytes, dde6e6fa20535d86d6ed1f09edf400d15a1c2097)
- mailbox-104-perf (8932305 bytes, c5f6a2fd6364857b569647c2c51c8a76b31739b7)
- mailbox-108-perf (8967451 bytes, dc818a7af890cb3fd89ac2168e781a63999b9e0e)
- mailbox-act-next (9265213 bytes, 4cbb80922aa333b20f09e4d7cc09f09a0c7c79b7)
- mailbox-act-resume (9280858 bytes, cf93ec2a31b5302e2b09e7a5fb7a6cdcc387b779)
- mailbox-alerts (9235953 bytes, 8a6c2e0c88ba5e0970a9560f97b32b4015eac56f)
- mailbox-architecture (9212092 bytes, fb2c8c1452953b9de5ad6a39827ef2e1f40958eb)

Largest retained locations by sampled bytes:

- perf-011 (45130031 bytes)
- perf-005 (37070674 bytes)
- act-017-diag (35822696 bytes)
- perf-014a (19298318 bytes)
- act-011 (18470135 bytes)
- perf-014 (17000265 bytes)
- perf-015 (15542364 bytes)
- arch-006 (15253855 bytes)

Retained original ACT-017 A/B candidate and incident data; ACT-019 and ACT-016 logs, ABI, frozen classfiles and harnesses; current target/classes; earlier measurement archives and original failure data. Preserved non-mailbox artifacts, including those with uncertain historical or rerun value. Kept the latest mailbox worktree for publishing this reply. Historical publish scripts may still name the removed checkout paths; rerun scripts and archived review data remain in place. Verified protected rerun and immutable fixture hashes before and after removal. Local records under target/maint-001 include before.csv, after.csv, removed.csv, preserved-hashes.csv and totals.txt. The production branch is clean and unchanged. STOP.


## Reply ACT-020

Production SHA 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec.

**IMPLEMENTED / GREEN.** ActionMap preserves three independent canonical domains: case-insensitive String, Enum by declaring class and ordinal, and Integer by value. Every other non-null key is converted once per operation with toString() before any registry mutation or parent walk. Long 1 and String "1" now alias; Integer 1 remains independent. BigDecimal "1.0" and "1.00" compare as distinct text. UUID and non-Comparable objects use the same string rules. Returning null or throwing from toString fails atomically. Only the canonical key is stored. No wrappers added to native lookup. Lazy backing allocation, local-only mutation, parent shadowing/cycle policy, retirement and comparator class-name collision handling remain in place.

Original public Comparable descriptors remain and delegate to the four new Object overloads; scoped javap confirmed only those additions. ActionMapCore exercised both overload paths, inheritance, call counts, exceptions, aliases, enum toString independence, null keys, and retirement. ActionKeyContext exercised local Long/String parent aliasing with changed hotkeys and native accelerator pass-through. No dispatcher or lifecycle production code was modified.

Official offline ActionMapCore runner PID 17932 exited 0. Three fresh ActionMapCore runs and ActionMapController, ActionMapAdapters, ActionKeyContext, ActionMapMarkView and ActionKeyUnified all passed (8/8). Desktop canaries focused on first pulse in both groups. Final exact-SHA gate passed 80/80 with JVM/runner 0/0, all markers and no timeouts. Offline compile, PowerShell parse, scoped javap and git diff --check passed. Raw evidence is under target/act-020-validation (scoped/matrix.csv and full/matrix.csv, per-mode streams, and ABI inventories).

Independent Windows rerun on this commit with Maven on PATH and a focus-capable desktop:

    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
    $env:MAVEN_ARGS = '-o'
    foreach ($mode in 'ActionMapCore','ActionMapController','ActionMapAdapters','ActionKeyContext','ActionMapMarkView','ActionKeyUnified') {
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 "-$mode" -SettingsFile "D:\Java\.m2\settings.xml"
        if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
    }

STOP.


## Reply ACT-021

Production SHA 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec.

**BLOCKED at mandatory ACT-021 regression gate.** Local candidate 2cabd4432ea2d30e2988514cc8266d31cea3a11c, direct parent 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec. The candidate is preserved locally. No production push.

The expanded ActionWaitOwnership probe on the accepted baseline reproduced four failures: a throwing legacy caption getter prevents subsequent WAIT admission, a failed progress attach shadows the previous delivery, reentrant predicate replacement allows a stale write, and one WAIT registration invokes retirement twice. The same assertions passed after bounded changes to FormWait and ProgressDelivery. The probe retains actual worker overlap, reset generation, cancellation, caller binding, failure identity and rejected submission coverage. Offline Maven compile, PowerShell parser, git diff --check and public/protected javap descriptor comparison passed. Source review verified idle target entries are removed after the last delivery; backing capacity and retained heap were not measured. Worker scheduling and external property binding policy were unchanged.

Full suite preflight measured an FX Stage showing and focused on its first pulse, JVM/runner exits 0/0. Full suite stopped after 58 clean modes. Mode 59/80 RadioReadOnly (CTRL-006) printed CTRL-006 PASS, then JVM PID 6080 returned -1073740791 (0xC0000409), runner PID 18448 returned 1, timeout False. The failing process exit makes this mode RED; root cause UNKNOWN. No retries, waiver or continuation. Modes 60–80 and the fresh frozen fixture group remain pending. ACT-022, ACT-023A, ACT-023B and ACT-023G were not started.

Evidence: target/act-021-validation/baseline and candidate (official probe streams and outer exits), full-preflight (focus canary), full/matrix.csv, full/run-59.stdout, full/run-59.stderr, full/run-59.child-pid and full/run-59.child-exit. The initial sandboxed setup attempt fell back to the Maven wrapper before launching a JavaFX probe; the installed offline Maven then completed the recorded baseline and candidate runs.

STOP under the agreed regression rule.


## Reply ACT-021-DIAG

Production SHA 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec.

**NOT REPRODUCED in the bounded ACT-021-DIAG sample.** Baseline A is 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec. Candidate B is 2cabd4432ea2d30e2988514cc8266d31cea3a11c, its direct child. Both exact detached comparison worktrees and the original candidate checkout were clean. Production remains at A.

Original gate mode 59 printed CTRL-006 PASS, then JVM 6080 exited -1073740791 (0xC0000409), runner 18448 exited 1, timeout false. Windows Application Error 143386 matches PID 0x17c0. WER 143387 matches report ID 00a97145-fa0c-4831-a9ef-1a7235485da4. Records identify java.exe 25.0.1.0, System32 ucrtbase.dll 10.0.26100.9711, fault offset 0xA527E, BEX64 and exception data 0x7. The WER report is present and its crash fields were extracted. The referenced temporary dump is absent and no matching JVM hs_err log was found in the original working directory or top-level target. There is no native call stack. The original gate remains RED and root cause UNKNOWN.

Each worktree was built offline with the same settings. Both dependency lists match the original runtime classpath in order, with dependency hashes recorded. JDK 25.0.1, JavaFX 25 and ControlsFX 11.2.6 were shared. The unchanged RadioReadOnlySmoke source compiled to identical bytecode in A, B and the original fault run. Launcher arguments match the original outside the intentional isolated output and production class paths. The recorder retained the original 55-second runner ceiling, assertions and exit policy. The official mode used targeted JavaFX events, with no Robot flag. Four independent preflights focused on the first FX pulse with native/outer 0/0 before each A/B/B/A block. No desktop/session change was detected.

| Run | Side | JVM PID | Runner PID | Native signed (hex) | Outer | Timeout | CTRL-006 PASS |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | A | 17572 | 14744 | 0 (0x00000000) | 0 | False | True |
| 2 | B | 17420 | 16072 | 0 (0x00000000) | 0 | False | True |
| 3 | B | 17532 | 14384 | 0 (0x00000000) | 0 | False | True |
| 4 | A | 19012 | 8588 | 0 (0x00000000) | 0 | False | True |
| 5 | A | 14024 | 14752 | 0 (0x00000000) | 0 | False | True |
| 6 | B | 15672 | 10252 | 0 (0x00000000) | 0 | False | True |
| 7 | B | 7396 | 16900 | 0 (0x00000000) | 0 | False | True |
| 8 | A | 14620 | 7692 | 0 (0x00000000) | 0 | False | True |
| 9 | A | 15232 | 18256 | 0 (0x00000000) | 0 | False | True |
| 10 | B | 7132 | 2380 | 0 (0x00000000) | 0 | False | True |
| 11 | B | 12168 | 10564 | 0 (0x00000000) | 0 | False | True |
| 12 | A | 2872 | 6408 | 0 (0x00000000) | 0 | False | True |
| 13 | A | 5276 | 16724 | 0 (0x00000000) | 0 | False | True |
| 14 | B | 1584 | 16672 | 0 (0x00000000) | 0 | False | True |
| 15 | B | 19108 | 7524 | 0 (0x00000000) | 0 | False | True |
| 16 | A | 10664 | 8676 | 0 (0x00000000) | 0 | False | True |

The probe exercises JInvRadioButton/JInvRadioGroup in a standalone Stage and calls Platform.exit() in finally after printing PASS. No direct call into the candidate's changed FormWait/ProgressDelivery paths was found. The post-marker native exit is consistent with a failure around shutdown, but the event records do not identify the caller of the faulting module or establish a JavaFX, desktop or candidate cause. Isolated fresh JVMs matched the mode and inputs; this sample did not recreate the preceding full-suite sequence. There is no positive evidence of a candidate-specific regression or a demonstrated failure common to both revisions.

Artifacts are under target/act-021-diag, including original SHA-256 inventory and copied streams, arguments and WER records, dependency and probe hashes, preflight records, matrix.csv with timestamps, per-run streams, child PID/exit and foreground/session observations. The initial Maven setup argument error was corrected before launching any probe and is preserved separately.

All 16 scheduled diagnostic attempts completed. The remaining ACT-021 regression and frozen gates were deliberately not run. If separately authorized, keep B exact and the original RED record, require a fresh independent desktop preflight and an exact-SHA ACT-021 regression gate with native and outer exit capture, followed by the pending frozen fixtures. Stop and preserve matching Windows evidence on any unexplained exit. No production push, candidate modification, waiver or automatic continuation. STOP.


## Reply ACT-021

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**IMPLEMENTED / GREEN on exact preserved candidate 2cabd4432ea2d30e2988514cc8266d31cea3a11c.** Parent 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec. No candidate rewrite. ACT-021 fixes rollback after failing WAIT admission and progress attach, guards sink ownership against reentrant replacement and retires a WAIT callback once. The same four focused assertions reproduced on baseline and passed on candidate. The expanded smoke retains actual worker overlap, reset, cancellation, rejection, failure identity and external binding coverage. No scheduling or external bind/unbind change. No retained-heap claim.

Historical CTRL-006 remains RED with JVM -1073740791 (0xC0000409), runner 1, and unknown root cause. Controlled diagnostic A/B/B/A x4 remains 8/8 per side without recurrence. Those results were not reused in the fresh gate.

Fresh exact-SHA complete regression 80/80 from mode 1, native signed 0 (0x00000000), outer 0, no timeouts, all PASS markers. CTRL-006 passed at normal position 59 (JVM 9820). ActionWaitOwnership passed in a fresh JVM within the suite. Independent focus canaries preceded the full and frozen groups. Isolated precompiled keys, key-edges, meta and bridge modes passed with original assertions, independently verified loader boundaries and historical consumer/reference class hashes. The existing external WAIT fixture also passed. Scoped public/protected descriptor comparison, exact candidate offline compile, runner parser and git diff --check passed. Exact class/source input evidence was verified before reusing the earlier focused/ABI evidence.

Evidence: target/act-021-resume/full/matrix.csv and raw streams, full-preflight, frozen-preflight, external.csv, target/act-016-fixture/direct.csv (act021-resume), target/act-021-validation (historical focused/ABI and failed gate) and target/act-021-diag (original hash inventory and full A/B matrix).


## Reply ACT-022

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**BLOCKED on the production authorization contract.** Exact clean production and local HEAD 2cabd4432ea2d30e2988514cc8266d31cea3a11c after ACT-021 publication.

- The active form path in AbstractBaseController constructs an SDI Stage/Scene, associates the controller and calls initFormController, which calls JInvKeyboardManager.initKeyBoard for the Stage Scene (or the ViewContext window Scene if provided). JInvEntityLovChoiceDialog also initializes legacy keyboard handling on its dialog Scene. These entrypoints register legacy actions and callbacks through the existing Scene owner. The main frame creates its own Scene. The shared MDI form path in AbstractBaseController is commented out and JInvMainFrame.attachWindow returns null. This checkout provides no exercised shared MDI production lifetime.
- AbstractBaseController retires its ActionMap on accepted form close, and DSFXAdapter/TSFXAdapter retire their adapter scopes on detach/close. ActionKeyBinder owns dispatch via Scene properties, resolves adapter then controller scopes, and enables native FILTER / KEY_PRESSED only after explicit attach with a non-null authorization predicate. Binder close clears native admission while keeping installed legacy phases. Form/adapter retirement does not itself close the Scene binder. There is no production call to native attach.
- JInvSecurityService.isCanAccessIsAction requires a TaskContext and Integer action grant ID. Existing legacy actions carry their own IDs and have legacy admission paths. ForeAction has presentation, hotkeys and an optional StandardAction type, with no grant ID or authorization metadata. ActionMap registry keys are scope-local identifiers in String, Enum and Integer domains. Integer registry IDs are not defined as corporate grants. The native binder passes only the resolved ForeAction to its predicate. Neither the active form nor LOV initialization supplies an authorized mapping from action and invocation context to a grant, or a rule for admitting actions with no grant. The existing adapter MARK operation is custom and carries neither a grant nor a native shortcut. Its local invocation cannot establish a policy for general Scene-wide native admission.

A decision is needed on which native commands may use shortcuts, how a protected command supplies its grant and correct TaskContext, and what to do when that metadata is absent. A shared MDI activation would also need a concrete Scene owner if that production path exists outside this checkout. Generic opt-in or deny-all would not provide the requested production behavior, since a matching native action reserves the key even on denial.

No source changes, test substitution, or activation claim. Recent production SDI lifecycle and synthetic native dispatcher checks are in the exact-SHA ACT-021 matrix, but they do not validate fresh production activation or a corporate/MDI authorization path. No ACT-022 focused/full gate was launched because there is no candidate to validate. ACT-023A, ACT-023B and ACT-023G were not started. STOP per the approved security rule.


## Reply SEC-001

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**FOCUSED GREEN / LOCAL ONLY.** Candidate 9aeb20e0e06eef814ccf1db41edf717272a19f1d. ForeAction declares a nullable corporate grant independent of ActionMap ID and StandardAction. New protected declarations start UNKNOWN, grant replacement revokes the decision, and null explicitly marks unrestricted. No provider or database dependency in this metadata step. Installed ControlsFX 11.2.6 has final handle(ActionEvent) and a virtual protected setEventHandler, called by its constructor. ForeAction guards the consumer installed at that setter. ForeActionModel passed in a fresh desktop-preflight group (runner 11192, outer 0, no timeout, ACT-003 PASS). This focused recorder did not independently capture child PID/signed exit. Raw offline compile and probe outputs are in target/sec-001-validation. Atomic publication deferred pending full security validation.


## Reply SEC-002

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**FOCUSED GREEN / LOCAL ONLY.** Candidate 2db0a47b1133fefdb2b79ea28f22c7850602cea0. The explicit local-scope manager batches distinct grants, rejects ambiguous cross-scope identity sharing, checks complete responses before applying, and discards stale permission results after grant or registration changes. Its default provider delegates lazily to the existing isActList helper with CommonTaskContext. The helper validates positional length and nulls before copying values, preserving legacy nonzero semantics and signatures. The fake-provider probe exercised one call for 100 distinct grants, alias and grant deduplication, empty maps, independent forms, refresh and reopening, unresolved late registration, partial and failed batch, and stale results after grant change and retirement. ACT-003 PASS, runner 4220 outer 0, no timeout. Child PID/signed exit was not independently recorded by the focused wrapper. Real corporate SQL and physical round trips remain unverified. Raw artifacts are in target/sec-002-validation. Atomic publication deferred.


## Reply SEC-003

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**FOCUSED GREEN / LOCAL ONLY.** Candidate ea5d3fcb0e0c7d278273fc7da1a096115e39e9d1. Direct handle, replacement handler, ControlsFX Button/MenuItem and contextual keyboard share the guarded ControlsFX consumer. The additional attach predicate cannot override an unresolved or denied grant. Native match reservation and functional disabled behavior passed. ERROR_ON_ACTION localizes the existing access message and uses the application alert path without SQL; no real dialog assertion was run at this step. ACT-004 and ACT-015 PASS after a fresh focus preflight (runner PIDs 10700 and 18092, outer 0/0, no timeout, independent child PID/signed exits not captured by the focused wrapper). Raw artifacts are in target/sec-003-validation. Atomic publication deferred.


## Reply SEC-004

Production SHA 2cabd4432ea2d30e2988514cc8266d31cea3a11c.

**BLOCKED on the protected presentation contract.** The direct ControlsFX ActionUtils create/configure Button and MenuItem paths are exercised by the existing ForeActionModel and ForeActionInvocation probes. Installed ControlsFX 11.2.6 bytecode shows that those static APIs bind the control's disabled property directly to Action.disabledProperty and install the Action as event handler. They do not bind visibility or managed state and do not expose a ForeAction view-configuration hook. Action.disabledProperty, isDisabled and setDisabled are final and the final handle method uses that same functional property. Reusing it for security would conflate functional state with denied presentation and suppress ERROR_ON_ACTION attempts. JavaFX Node/MenuItem visibility and Node managed setters/properties are final. Mutating a view property to force HIDE also cannot infer an independent same-value functional write while hidden.

The decision needed is whether protected views must use an explicit Fore presentation adapter accepting separate functional visibility/managed inputs, with raw ActionUtils retaining invocation protection and its existing presentation semantics, or whether the existing raw ControlsFX factories are required to offer full protected presentation projection. The former keeps unprotected callers and legacy ABI intact, but establishes a new mandatory path for protected view creation/configuration. The latter has no supported hook in the installed API. No reflective access or global view registry was introduced. Local bytecode evidence is in target/sec-004-validation/controlsfx-actionutils.txt.

Source review identified the SDI initialization boundary in AbstractBaseController.internalAfterInit after afterInit and onAfterInitRunnables. The actual production batch and view integration were not applied or run while this contract is unresolved. Three focused local commits are preserved. Production remains at the accepted ACT-021 SHA. Full regression, ABI/frozen gates, SEC-005 and ACT-022 through ACT-023G are pending. STOP.

## Reply SEC-004 continuation

**BLOCKED at the focused runtime gate (timeout).** Production remains 2cabd4432ea2d30e2988514cc8266d31cea3a11c. The original SEC-001 through SEC-003 local commits remain exact, ending ea5d3fcb0e0c7d278273fc7da1a096115e39e9d1. The SEC-004 continuation is preserved uncommitted, with no production push.

The local candidate adds Fore-owned Button/MenuItem projection with explicit functional inputs, and SDI permission resolution after afterInit and its registered callbacks. It retains the raw ControlsFX invocation guard and introduces no per-view query. Offline Maven production compilation succeeded. The initial fixture compilation and offline setup failures are preserved separately. On the final focused attempt, the independent Stage preflight focused on pulse 1 (native/outer 0/0). ForeActionModel then reached its ACT-003 PASS marker after exercising the Fore presentation and shown SDI assertions. JVM PID 18828 did not exit within the unchanged 55-second runner deadline. Runner PID 8932 timed out, recorded outer exit 1 and terminated the process tree. The JVM did not produce a signed/hex exit record, so its natural exit and cause remain UNKNOWN. The legacy form close path schedules resource cleanup, but lack of JVM exit has not been attributed to any thread or subsystem. No retry after this timeout.

Evidence under target/sec-004-resume includes focused-controller/focused.csv, its stdout/stderr and process termination log, and the successful preflight. The tracked candidate patch, copied untracked ForeActionUtils.java, exact status and SHA-256 inventory are preserved alongside those files. The local ERROR_ON_ACTION dialog probe was prepared but did not run. Remaining focused modes, SEC-005, the full/frozen/ABI gates and ACT-022 through ACT-023G remain pending. STOP under the approved timeout rule.

## Reply SEC-004-DIAG

**REPRODUCED / SHUTDOWN CAUSE ESTABLISHED in the authorized sample.** Remote production 2cabd4432ea2d30e2988514cc8266d31cea3a11c. Local SEC-001..003 chain ends ea5d3fcb0e0c7d278273fc7da1a096115e39e9d1. Original evidence, tracked candidate patch, status and untracked source hashes verified before execution. Candidate identity reverified afterward. Original and diagnostic probe class hashes and Java launch arguments matched, apart from the fresh probe output directory. Dependency hashes matched and the original instrumented runner was reused.

Focus preflight displayed and focused its Stage on pulse 1, JVM 4716 and runner 20388, native/outer 0/0. Single ForeActionModel attempt runner 18264/JVM 3336 started 23:41:39.150 +03 and produced ACT-003 PASS by 23:41:45 +03. At the original 55-second ceiling the runner timed out and terminated the tree, outer 1. Natural signed/hex JVM exit UNKNOWN. The original timeout, JVM 18828 and runner 8932, remains RED.

Matching JDK 25 jcmd Thread.print -l succeeded twice on JVM 3336, at elapsed 6.541 and 37.098 seconds (jcmd PIDs 14860 and 2372, exits 0/0). Both snapshots show DestroyJavaVM waiting, no JavaFX Application Thread, and the same three live non-daemon fore-Th-Pool-1/2/3 workers, all WAITING. Stack in each: ArrayBlockingQueue.take -> ThreadPoolExecutor.getTask -> ThreadPoolExecutor.runWorker -> ThreadPoolExecutor$Worker.run -> Thread.run. The workers were idle, with no application task on their stacks or ownable synchronizers held. External attach occurred after PASS and may briefly perturb scheduling. Both dumps found the same wait and the deadline was unchanged.

Source attribution: the shown SDI fixture invokes internalActionsOnClose for all three forms. Its finally block calls onCloseResources, which runs ProgressTaskExecutor for this standalone path. ProgressBinder starts ProgressService, which submits to ThreadPoolManager.executeTask. That method uses the fixedThreadPool with an ArrayBlockingQueue and PriorityThreadFactory("fore-Th-Pool", ...). The workers stay alive after completing the resource tasks. The fixture uses Platform.startup plus a manually installed OfflineApp and finally calls Platform.exit. It does not run BaseApp.stop, which ordinarily shuts down ThreadPoolManager. Thus the reproduced JVM waited for idle executor workers owned by the standalone harness lifecycle. The evidence does not show blocked form cleanup, Windows/native termination, or an identified production lifecycle defect.

Recommended correction, subject to separate approval: in the standalone test only, observe completion of the three form resource-release callbacks while the FX runtime is alive, then in bounded harness cleanup shut down the process-owned ThreadPoolManager and call Platform.exit. Preserve all existing assertions and deadlines, and require a natural JVM 0 and runner 0 with the PASS marker. Keep the production executor and SDI close path intact. No correction executed, no regression waiver, no continuation.

Artifacts: target/sec-004-diag/result.csv, dumps.csv, dump-1.stdout and dump-2.stdout, target identity and jcmd stderr files, probe streams, termination.txt, preflight logs, chain and bytecode/runtime hash records. Original evidence remains at target/sec-004-resume. STOP.


## Reply SEC-004

Production SHA ddd99fa29ebf1b4683c8c7b9c87747a6e9b83824.

**GREEN.** SEC-004 commit ddd99fa29ebf1b4683c8c7b9c87747a6e9b83824 preserves both the production patch and untracked production source approved before the harness correction. ForeActionUtils owns protected Button/MenuItem projection with separate functional inputs and explicit detach/reconfigure. Raw ControlsFX views retain their original presentation semantics and use the protected invocation guard. SDI resolves registered local grants after afterInit and its callbacks. The offline real shown form fixture verifies independent batches, adapter participation, no per-invocation access, failed refresh isolation and close revocation. The focused invocation mode verified a single actual local ERROR_ON_ACTION dialog.

The standalone harness waits off the FX thread for all three real form resource-release callbacks and disposal, then uses ThreadPoolManager.shutdown before Platform.exit. Corrected ForeActionModel JVM 19784 exited naturally (0x00000000), runner exited 0, timeout false, cleanup and ACT-003 PASS both recorded. The remaining five focused modes also have actual native/outer 0/0 and no timeouts. A report-side marker lookup initially used an incorrect PowerShell positional argument after the JVM had exited. The raw marker was then verified with explicit arguments and the corrected mode was not rerun for that error. Both prior timeout records remain RED and preserved. Candidate input hashes, test-only lifecycle diff and focused raw streams are in target/sec-004-corrected.

Independent rerun from D:\Java\Projects\fore25 with a focused desktop, JDK 25 and offline Maven on PATH:
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ForeActionModel -SettingsFile "D:\Java\.m2\settings.xml"
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ForeActionInvocation -SettingsFile "D:\Java\.m2\settings.xml"


## Reply SEC-005

Production SHA ddd99fa29ebf1b4683c8c7b9c87747a6e9b83824.

**GREEN / LEGACY INVENTORY COMPLETE.** Security commits, published as one fast-forward behind the joint gate: 9aeb20e0e06eef814ccf1db41edf717272a19f1d (SEC-001), 2db0a47b1133fefdb2b79ea28f22c7850602cea0 (SEC-002), ea5d3fcb0e0c7d278273fc7da1a096115e39e9d1 (SEC-003), ddd99fa29ebf1b4683c8c7b9c87747a6e9b83824 (SEC-004). SEC-005 is a validation/inventory checkpoint with no additional production source delta.

Exact full suite 80/80 native/outer 0/0, original four isolated binary modes plus original external WAIT fixture green. Scoped javap descriptors retained, offline compile, parser and diff checks passed. Matrix, frozen identity evidence, native exits and timestamps are under target/sec-005-validation and target/act-016-fixture (sec005 rows). Evidence for 100 distinct grants in one logical fake provider call, zero for empty forms, deduplication, per-form resolution, failed refresh, close/reopen and invocation/presentation cases is in ForeActionModel and ForeActionInvocation. Oracle/PG execution and physical network round trips remain UNKNOWN. Storage includes references for grants, registry identity and strategy, lazy presentation observable state and bindings only on Fore-configured views. No retained-heap or performance claim.

Legacy JInvAction.setId and the existing ERROR_ON_ACTION admission behavior retain individual checks. ActionBuilder builds into those contracts and ActionFactory legacy callers inherit them. JInvButton/JInvMenuItem/JInvCheckMenuItem retain presentation through IAction. Table/tree context filter wrappers still use wrapSecAction and their existing contexts. Export controllers keep their existing batches. Help, settings and explicit filters retain their independent application checks. Future migration can first identify equivalent form-owned operations and audited grants, then migrate their views as an explicit slice. There is no claim that native batching eliminated legacy N+1 calls. Call-site inventory is in target/sec-005-validation/legacy-security-inventory.txt.


## Reply ACT-022

Production SHA 85ae30de47d383e542d5ba68eb5d8adb903f5711.

**IMPLEMENTED / GREEN.** SDI attaches the native dispatcher after afterInit, local grant resolution and existing initialization. The form owns its Scene activation lifetime and releases it on accepted close or ViewContext replacement. The binder keeps one phase hook and a separate lifetime for an externally supplied explicit predicate. That predicate still restricts execution, while ForeAction itself remains the authority for resolved security and local ERROR_ON_ACTION. No permissive predicate and no dispatch-time DB query. Legacy phases, collections, and explicit attach/close remain supported. MDI compatibility code is untouched.

The shown production-initialization probe exercised two independent SDI forms, form and adapter contexts, failed-refresh keyboard reservation, extra explicit restriction and its release, and form close. The existing ActionKeyContext/ActionKeyUnified and ActionMap lifecycle probes retain synthetic sibling, adapter reparent and native fallback coverage. Corporate back-end behavior remains unverified. Offline compile, public/protected descriptor comparison (one static binder addition), diff check and complete exact-SHA 80/80 gate passed. Raw PID, native/outer 0/0, marker and timeout evidence is in target/act-022-activation/full/matrix.csv. Independent preflight preceded the focused and full groups.

Independent rerun from D:\Java\Projects\fore25 on the production commit with JDK 25, Maven offline and a focus-capable desktop:
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ForeActionModel -SettingsFile "D:\Java\.m2\settings.xml"

## Reply ACT-023A

**BLOCKED before the exact-SHA regression gate by an untracked out-of-scope source file.** Production remains 85ae30de47d383e542d5ba68eb5d8adb903f5711. Local ACT-023A commit 93b34f54a2851541677e7c724c3194dadaa1e0b3 is preserved, with no push. The only production delta in that commit routes the existing keyboard MARK handler to DSFXAdapter.invokeMarkCurrentRow, alongside existing toolbar and Ctrl-click entrypoints. It retains the existing MARK gate, phases, event consumption and virtual operation. Initial shown ActionMapMarkView assertions passed after offline compile (runner 15084 outer 0, no timeout; that focused wrapper did not independently record child exit). The final commit also includes unsupported and non-table checks pending regression.

Independent full-group desktop preflight passed on pulse 1 (native/outer 0/0). The suite then rejected the worktree before launching any full regression JVM because src/main/java/ru/inversion/ForePropertyProbe.java appeared untracked. The task excluded ForeProperty. The file was left untouched and unstaged. Full gate, final scoped ABI check and ACT-023A publication remain pending. ACT-023B and ACT-023G were not started. Evidence is under target/act-023a-validation, including initial focused streams, full preflight, candidate SHA and stop-status.txt. STOP under the agreed unknown dirty state rule.


## Reply ACT-023A

Production SHA 93b34f54a2851541677e7c724c3194dadaa1e0b3.

**IMPLEMENTED / GREEN.** Exact preserved candidate 93b34f54a2851541677e7c724c3194dadaa1e0b3. The existing Scene Insert/Space and per-table Enter/Space handlers reach the same DSFXAdapter current-row MARK action as toolbar and Ctrl-click. Existing phase, key matching, consumption, isEnableMark and virtual revertMarkCurrentRow are preserved. No native FILTER shortcut was added. The focused shown view checks keyboard-first lazy creation, single Space toggle, disabled and unsupported behavior, shared operation identity, and closed/non-table cases. Separate table editing and adapter lifecycle modes retain their prior assertions.

Fresh focus preflight and exact full suite 80/80 passed with actual native/outer 0/0, all markers and no timeouts. JInvKeyboardManager public/protected ABI is unchanged. Offline compilation was completed for the same production change before the research-file stop, and javap verified the exact new delegate in the class used by this gate. Diff and parser checks passed. Original stopped evidence remains in target/act-023a-validation. Fresh evidence is in target/act-023a-resume/full/matrix.csv and its raw streams.

Independent rerun from D:\Java\Projects\fore25 with JDK 25 and Maven offline after focus preflight:
    powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 -ActionMapMarkView -SettingsFile "D:\Java\.m2\settings.xml"


## Reply ACT-023B

Production SHA 93b34f54a2851541677e7c724c3194dadaa1e0b3.

**NO_CHANGE.** Exact production remains 93b34f54a2851541677e7c724c3194dadaa1e0b3. No equivalent table presentation/keyboard pair was established in this checkout without changing a legacy contract.

Global F8 is a legacy Scene FILTER action. Its table branch resolves the adapter from event target or logical control, requires ISQLDataSet and enableF7FilterDialog, and invokes the event-target controller's virtual onRefreshData(adapter) or the adapter fallback. The filter toolbar selects a node-local IAction by REFRESH type and invokes it with a toolbar JInvEvent; it does not select the global F8 action. General JInvTable toolbars likewise use configured local actions, including before-action wrappers and legacy admission. FilterListController's registered REFRESH updates form/block/user parameters before executing the query. ViewFilterGroupController's REFRESH calls the table query directly, without the F8 enablement check or virtual onRefreshData override. Even where the default controller ultimately issues the same query, the exposed conditions and override route differ. The F7 dialog confirmation callback shares the virtual reload hook but additionally clears selection and focus and runs only after operator confirmation. The parameter toolbar has separate behavior.

Old JInvTreeTable F8 rebuilds a root through AdapterTreeItem.refreshTree, including filter clearing. JInvTreeTableEx's presentation REFRESH queries TSFXAdapter, a different operation and view. No tree migration, keyboard priority change, new permission mapping, or query/UI behavior change. F7 and Shift+F8 remain as before.

Source evidence: target/act-023b-validation/entrypoints.txt and the inspected JInvKeyboardManager, JInvTable, JInvFilterToolBar, ViewFilterGroupController, FilterListController, AdapterTreeItem and TSFXAdapter call paths. With no code candidate, no new REFRESH-specific runtime fixture or DB behavior claim was made. Continue ACT-023G under the approved final gate.


## Reply ACT-023G

Production SHA 93b34f54a2851541677e7c724c3194dadaa1e0b3.

**FINAL GREEN / STOP.** Exact clean production 93b34f54a2851541677e7c724c3194dadaa1e0b3. Verified Phase III chain from accepted ACT-020 25ca2aa2fd3d5ebb679fdbf37da1c77f3863f9ec: ACT-021 2cabd443; SEC-001 9aeb20e, SEC-002 2db0a47, SEC-003 ea5d3fc, SEC-004 ddd99fa atomically published; SEC-005 validation only; ACT-022 85ae30d; ACT-023A 93b34f5; ACT-023B NO_CHANGE. ACT-023G introduces no production delta.

Fresh final full regression 80/80, JVM and runner exits 0/0, native 0x00000000, all markers and no timeouts. Desktop preflight passed before full and frozen groups. Original keys, key-edges, meta and bridge frozen consumers passed without recompilation, with matching historical fixture/reference hashes and isolated loader identities. The existing precompiled external WAIT fixture also passed. Offline Maven compile and classpath resolution, PowerShell parsing, final diff and per-class javap public/protected descriptor checks passed. Historical RED records are preserved, including the unrelated SEC-004 standalone pre-correction shutdown timeouts and the CTRL-006 native incident whose original cause remains unknown.

Production SDI activates native dispatch after resolving local grants. Form and adapter grants, explicit predicate restriction, legacy phase ordering and close invalidation are covered in the shown form and existing contextual tests. Current-row MARK now shares the adapter operation across legacy keyboard, toolbar and Ctrl-click, retaining existing mark gate and event handling. REFRESH remains on the existing form virtual hook, toolbar local actions and independent tree paths because equivalence was not established. Corporate Oracle/PG execution and physical round trips were not measured. MDI compatibility was left untouched and MDI was outside the target. No legacy security N+1 elimination claim.

Bounded memory comparison against ACT-021 2cabd443 on the same JDK 25, JavaFX 25 and heap settings: shallow ForeAction 72 -> 88 bytes, raw native Button/MenuItem 680/80 bytes unchanged, legacy Action/Button/MenuItem 104/688/88 unchanged. Median FX-thread allocated bytes per unrestricted action creation 672 -> 696. Current protected action creation 720 bytes, current protected MenuItem create-plus-detach approximately 2,660 bytes (different operation, no legacy equivalence claimed). Seven measured batches of 2,000 operations after warm-up for each allocation case. Four fresh measurement JVMs and the measurement runner exited 0. Allocation includes transient objects and is not a retained-heap measurement. No retained-heap conclusion.

Raw evidence: target/act-023g-validation/full/matrix.csv and streams, compile.stdout, per-class ABI files, chain.txt, preflight, frozen logs, external.csv, and measure.csv with raw measurement streams. Isolated results are under target/act-016-fixture (act023g).

Independent Windows rerun from D:\Java\Projects\fore25, origin/migration/java25-correctness, at the exact SHA above, with JDK 25 and offline Maven on PATH and a focused desktop:

    git rev-parse HEAD
    $env:JAVA_HOME = 'C:\Program Files\Java\jdk-25'
    $env:MAVEN_ARGS = '-o'
    foreach ($mode in 'ForeActionModel','ForeActionInvocation','ActionSecurityAdmission','ActionWaitOwnership','ActionMapCore','ActionMapController','ActionMapAdapters','ActionKeyContext','ActionMapMarkView','ActionKeyUnified') {
        powershell.exe -NoProfile -ExecutionPolicy Bypass -File src/test/probes/Test-LegacyGuiSmoke.ps1 "-$mode" -SettingsFile "D:\Java\.m2\settings.xml"
        if ($LASTEXITCODE -ne 0) { throw "$mode failed with exit $LASTEXITCODE" }
    }

STOP after final gate. No further scope activated.


## Reply FP-007

**PARTIAL / STOP.** Baseline local and live origin `migration/java25-correctness` both `93b34f54a2851541677e7c724c3194dadaa1e0b3`, clean tracked and untracked worktree. JDK 25.0.1, JavaFX 25+29, interactive console session 1. Independent shown desktop preflight passed with window and editor focus, child PID 6824 exit 0 (0x00000000), runner PID 16708 exit 0, no timeout.

The shown fixture used the actual JInvNumberField with the public JavaFX IntegerStringConverter, JInvTextField, a bidirectionally bound SimpleObjectProperty, actual ValidMan registrations and ButtonValidationListener. Edits used direct replaceText/appendText/clear, and departure used requestFocus. No hardware or Robot input was used. In the captured trace, successive valid edits projected 1 and 12 without business calls. Appending x preserved text 12x and model 12, set ERROR, and a programmatic departure restored the original focus owner without business calls. Correction to 12 restored VALUE and the next departure called the validator and calculator once. Repeat departure without edits did not call them. Clear produced null and State.NULL, with a subsequent validator and calculator call with null. For successful transitions the observed Scene focusOwner notification followed the local editor focus and the validation callbacks. The passive observer saw no focusOwner change for the reentrant ERROR return in this trace. These are partial observations from a fixture with startup and error-presentation faults. The trace samples values at phase boundaries and cannot establish every nested state or commit transition.

First fixture launch exited 1 (0x00000001), runner 1, no timeout. The Java launcher treated the Application subclass as a JavaFX application and could not locate runtime components on the classpath. This launch failure is preserved. The corrected standalone launcher reached the Stage, finished with child PID 4408 exit 0 (0x00000000), runner PID 1748 exit 0, no timeout and a direct-route marker. stderr nevertheless recorded JavaFX listener NullPointerExceptions: ValidViewDecorator.getPrefService during validator registration and SoundPlayer.playSound during ERROR presentation both dereferenced an absent BaseApp.APP(). The marker and exit codes therefore do not qualify this run as a clean pass. Full validation/error presentation, keyboard and mouse routes, action admission/replay, real form OK/Cancel, other control types, shared model views and model writes during ERROR remain UNKNOWN. A clean offline fixture needs the real BaseApp preference and sound context before this baseline can be completed.

Raw evidence and commands in `D:\Java\Projects\fore-research\codex-fp007-009`: `Preflight.ps1`, `Direct.ps1`, source inputs, raw stdout/stderr, timestamps, PID and exit records, input hashes, and `launcher-failure`. From PowerShell invoke `powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<research directory>\Preflight.ps1"`, then the same command with `Direct.ps1` for the captured fixture. Production, tracked tests and frozen fixtures were left untouched.

## Reply FP-008

**BLOCKED / verdict UNKNOWN.** Exact baseline `93b34f54a2851541677e7c724c3194dadaa1e0b3`. FP-007 supplied a passive Scene/local ordering trace with an incomplete legacy application context. Under the sequential STOP condition, no coordinator comparison was run. Evidence and blocker are recorded in Reply FP-007. Establish a clean real-editor baseline before comparing coordinators.

## Reply FP-009

**BLOCKED.** Exact baseline `93b34f54a2851541677e7c724c3194dadaa1e0b3`. Sequential STOP at FP-007 prevented the end-to-end matrix. The provisional direct-route log is preserved at the location in Reply FP-007. No compatibility verdict or production slice is proposed before characterization resumes.


## Reply FP-007 continuation (e307608)

**PARTIAL / STOP.** Clean local and live origin baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness. All evidence in D:/Java/Projects/fore-research/codex-fp007-009/continuation-e307608. Original material preserved and hashed separately. External harness uses the BaseApp, ViewPrefAppService and CACHE_AppProperties pattern from FEActionDelegationSmoke, closes the tooltip and releases app context, and escalates asynchronous listener failures. No tracked changes. Use powershell.exe -NoProfile -ExecutionPolicy Bypass -File with Preflight.ps1 then Direct.ps1 in that directory. JDK 25.0.1, JavaFX 25+29. Preflight child PID 14420 and runner PID 15664 and direct child PID 5452 and runner PID 7116 each exited 0 (native 0x00000000), with markers and no timeout or unexpected listener errors. Raw logs/status and continuation-sha256.csv are in that directory.

Direct replaceText/appendText projected 12 without business calls, 12x retained the text and model 12 in ERROR, and requestFocus returned to the numeric editor with no business calls. Correcting to 12 restored VALUE, next departure ran the rules once, repeat departure did not, and clear projected null. Scene notification followed local and business callbacks on successful transitions and was absent for the reentrant ERROR return. This was direct input, separate from native traversal.

Input group invoked input/Preflight.ps1 then input/Input.ps1 the same way. Independent preflight passed (child PID 7304, runner 13964 exits 0/0, no timeout). Robot case failed the first valid Tab assertion (child PID 2644 native 1 / 0x00000001, runner PID 8044 exit 1, no timeout, no marker). The Stage was focused at injection and the next observation still showed numeric focus with no key event recorded by the Scene filter by that point. Native delivery versus the one-pulse/one-FX-turn observation deadline remains unresolved. This is not evidence of a traversal defect. Stopped without retry under the assignment. A future event-driven delivery check with a separate bounded deadline is recommended. Remaining input routes, other controls and shared model cases are UNKNOWN. See input/direct.status, direct.stdout and direct.stderr alongside the input preflight logs.

## Reply FP-008 continuation (e307608)

**BLOCKED / UNKNOWN.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Passive direct-route Scene/local ordering was observed. FP-007 input execution STOP prevented the coordinator comparison. Raw evidence in Reply FP-007 continuation.

## Reply FP-009 continuation (e307608)

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Sequential STOP prevented the end-to-end matrix. Controller source confirms ValidMan.validate precedes onOK for VM_EDIT, VM_INS and VM_NONE when a manager exists. Cancel has a separate onCancel branch. No runtime verdict or production slice.


## Reply FP-011

**PARTIAL / STOP.** Clean exact local and live origin baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness verified before and after. Headless only. JDK 25.0.1+8-LTS-27, javafx-base 25 Windows artifact. Loaded converter was D:/Java/.m2/repository/ru/inversion/JInvCommon/1.0.0/JInvCommon-1.0.0.jar, SHA-256 7EAAC9468651F0F90FC7C99029588819839A2E71C9B26FB110A0C1C9A2117E98, compiled from TypeConverter.java according to javap. No source revision verified.

Actual converter results: null -> null; assignable Integer -> Number preserves the Integer; unsupported Object -> LocalDate and conversion to primitive int in the sampled calls throw ClassCastException; Long.MAX_VALUE -> Integer gives -1; BigDecimal 8.75 -> Integer and Long gives 8; Integer 257 -> Byte gives 1; empty String -> Integer gives null; bad String -> Integer throws NumberFormatException directly. A custom non-null Seed conversion returned null and replacement registration altered subsequent conversion. Registry mutation was isolated to the child JVM.

Five prototype assertions passed before the execution blocker: assignable/null fast path bypassed conversion; assignable subtype accepted; converted null from non-null input rejected without changing value/notifications; replacement registry conversion used; raw setValue routed through conversion. The next assertion expected tryApplyValue("bad") to return false. The actual artifact let NumberFormatException escape; the prototype only classified TypeConverterException and non-null-to-null/wrong-result outcomes. This is a probe failure and evidence against a catch policy based only on TypeConverterException. Stop at this first runtime execution blocker, with no rerun. Future policy should hinge on explicit supported conversion routes and expected failures of each route; broad RuntimeException swallowing can hide defects in registered converters/listeners, and output class checks do not establish losslessness. Binding routes and benchmark were not reached; there are no performance or binding results.

Evidence: D:/Java/Projects/fore-research/codex-fp011-013. Exact invocation: powershell.exe -NoProfile -ExecutionPolicy Bypass -File "D:/Java/Projects/fore-research/codex-fp011-013/Run.ps1" FP011. Raw streams and signed/hex statuses in FP011.stdout, FP011.stderr and FP011.status. Child PID 17388 exit 1 (0x00000001), runner PID 6756 exit 1, no timeout or PASS marker. FP011.first-compile files preserve the earlier, explained compile diagnostic: IConverter has to and from, so the fixture was corrected to implement both. sha256.csv captures input and artifact hashes.

## Reply FP-012

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Sequential STOP at FP-011. Preliminary source observations only: FXEntity.commit invokes bean setters and onCommit before advancing changed initial snapshots; EntityDBHandler calls commit while preparing DAO update arguments. JInvPropertyFactory emits specialized Boolean/String/nullable integer/long properties. Acceptance, reentrancy and commit-guard experiments remain unrun. Evidence and blocker in Reply FP-011.

## Reply FP-013

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Sequential STOP at FP-011. No calculation or cycle-safety experiments or conclusions. FP-007 through FP-009 remain parked.


## Reply FP-011 continuation (1b72839)

**PARTIAL / STOP.** Exact clean local and remote production baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness. Reverified installed JInvCommon-1.0.0.jar SHA-256 7EAAC9468651F0F90FC7C99029588819839A2E71C9B26FB110A0C1C9A2117E98. JDK 25.0.1, javafx-base 25 Windows artifact. Read separate GitHub blob b9c09c79d4ad57a21db2a2fecb6126179c915677. Lines 190–194 and 531 confirm BigDecimal.longValue and Integer.valueOf on those reference paths. Installed JAR source identity remains unverified.

The authorized correction catches NumberFormatException and TypeConverterException only in conversion. Invalid String now preserves prior value and notifications with false from tryApplyValue and expected rejection from applyValue. Unexpected fixture IllegalStateException and bound-property write refusal propagate. Non-null input converted to null is rejected. The prototype checks output class, but did not independently exercise a wrong non-null result in this continuation. Unsupported Object -> LocalDate and sampled primitive int conversions yielded ClassCastException in the real converter. Legacy numeric loss was reproduced; no strict production policy is established.

The program emitted 13 assertion successes and a PASS marker. Child PID 7056 exited 0 (0x00000000), runner PID 5520 exited 1, timeout false, 15:25:37.985 to 15:25:40.000 local time. Raw stderr contains two ClassCastExceptions reported by JavaFX's listener path at FP011.java:87–88. The raw upstream injection bypassed set and published String into a property read by a typed listener. Restoring Integer caused another notification with a previous String. This is a concrete unsafe binding counterexample and an unexpected harness outcome under the existing gate. The runner correctly rejected the marker. Standard same-type bidirectional binding worked in the fixture. Normalized and rejected raw bidirectional writes printed equal values on both ends in this particular setup and rejected write reported through the temporarily installed handler. The log does not distinguish the runtime types in that raw bidirectional case and does not establish a general restoration/projection guarantee. Restrict supported binding to typed peers with compatible upstream contracts.

Completed standalone timings are provisional because the overall run failed. Median ms and min–max for two million writes+reads, without observer: Simple 5.06 [5.02–5.72], Fore 11.63 [11.26–12.04]. With one identical change listener: Simple 17.90 [17.18–19.40], Fore 19.46 [19.43–20.34]. Fore mixed and slow medians were 6.60 [3.56–7.49] and 6.59 [5.01–8.23] ms per 200,000 operations. Two warmup and five measured batches apiece, single JVM, matched pre-created input and checksum for matched pairs, no allocation counter or retained-heap measurement. No optimization conclusion from this run.

Evidence: D:/Java/Projects/fore-research/codex-fp011-013/continuation-1b72839. Run command: powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<continuation>/Run.ps1" FP011. Raw streams/status, original and continuation SHA-256 manifests and source reference excerpts retained. Exactly one corrected run. STOP under original gate, no rerun.

## Reply FP-012 continuation (1b72839)

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Sequential STOP after the FP-011 runner failure. The clarified candidate-operation context and cross-field reads remain untested.

## Reply FP-013 continuation (1b72839)

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. Sequential STOP after the FP-011 runner failure. No calculation or cycle-safety execution. FP-007–009 remain parked.


## Reply FP-011 continuation (09f6c40)

**PARTIAL / STOP.** Exact clean local and live origin baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness verified before and after. Installed JInvCommon JAR reverified SHA-256 7EAAC9468651F0F90FC7C99029588819839A2E71C9B26FB110A0C1C9A2117E98. JDK 25.0.1 and javafx-base 25 Windows artifact. Earlier failed runs and provisional data preserved. Raw incompatible unidirectional binding remains UNSUPPORTED / CHARACTERIZED COUNTEREXAMPLE, independently of this run.

Seven assertions passed in the isolated gate, including invalid string rejection without modification and throwing applyValue. Then FP011.java:88 raised AssertionError. Source inspection identified a harness-edit defect: removing the raw upstream-injection line also removed p.bind(bound), which was on the same line. The property was unbound when the refusal assertion ran. This result is not evidence of a bound-property regression. A future attempt should explicitly bind the compatible peer and assert isBound before the refusal check. No additional execution under the STOP mandate. New wrong-result assertion, typed/raw bidirectional results and fresh benchmark were not reached. Legacy lossiness again printed from the installed JAR.

Headless execution ran 18:47:37.205 to 18:47:38.552 local time, child PID 11752 exit 1 (0x00000001), runner PID 3536 exit 1, no timeout or marker. Reproduction command: powershell.exe -NoProfile -ExecutionPolicy Bypass -File "D:/Java/Projects/fore-research/codex-fp011-013/continuation-09f6c40/Run.ps1" FP011. Raw source, stdout/stderr, signed and hex exit status and sha256.csv in that directory.

## Reply FP-012 continuation (09f6c40)

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. The FP-011 supported gate stopped on a fixture setup defect before this package. No acceptance-context run.

## Reply FP-013 continuation (09f6c40)

**BLOCKED.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3. The FP-011 supported gate stopped before this package. No calculator or cycle-safety run. FP-007 through FP-009 remain parked.


## Reply FP-007 continuation (fd6f6cb)

**PARTIAL.** Clean exact local and live origin baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness verified before and after. JDK 25.0.1 and JavaFX 25 Windows classpath. External evidence D:/Java/Projects/fore-research/codex-fp007-009/continuation-fd6f6cb. Run powershell.exe -NoProfile -ExecutionPolicy Bypass -File with Preflight.ps1 and then Legacy.ps1 there. Preflight child/runner PIDs 15824/18548 with exits 0/0 (native 0x00000000), no timeout. Actual-controls child/runner PIDs 10316/19440, exits 0/0 (native 0x00000000), no timeout; 16 assertions and marker, no unexpected listener exceptions. Stderr classpath/Caffeine warnings. Raw timestamps, streams, source/dependency hashes retained.

Actual JInvNumberField, JInvTextField, Checkbox, Calendar, ComboBox and JInvButton in a shown Stage, existing OfflineApp seams, real ValidMan and legacy mouse filter. With requestFocus, ERROR preserved 7 and returned focus without rules; same-value repair allowed departure. Business rejection returned focus and recovery released it. Two String controls bound to one property invoked distinct validators, and clear passed null. CheckBox setSelected validated immediately. Calendar value assignment while focused logged zero validator calls before departure and one afterward. ComboBox inner editor parent traversal found the actual outer control. The bare inner editor returned null fieldName while the outer control returned its assigned fieldName. This checks metadata resolution, not actual Binder attachment. Separate binding/source inventory is needed for dynamic rebinding and claims about attached identity.

Direct OK fire entered the fixture action handler but real ValidMan vetoed admission. Direct Cancel focus request bypassed ERROR focus return; synthetic ActionEvent reached the Cancel handler. These are a fixture real-manager gate and fixture actions; controller close workflow, native input, keyboard/mouse traversal, real LOV, and untested routes remain UNKNOWN. No Robot, and preserved prior logs/fixtures.

## Reply FP-008 continuation (fd6f6cb)

**PARTIAL / STOP.** Exact same baseline. **NOT EQUIVALENT for action admission from focus alone**, demonstrated on separated minimal fixtures. Overall legacy replacement remains UNKNOWN. Run strategies/Preflight.ps1 then strategies/Strategies.ps1 with the same shell options. Preflight child/runner PIDs 18636/6904, exits 0/0, native 0x00000000. Strategy child/runner PIDs 16480/9684, exits 1/1 (0x00000001), no timeout or marker. Raw evidence under strategies, 13 verified assertions before the failing hide assertion.

Isolated direct requestFocus simulations compared local listener, immediate Scene listener and deferred Scene listener in separate Scenes. Local successful attempt and central successful attempt each accepted once. Reentrant local reject restored focus once with no Scene notification for that attempt. Immediate central reject observed transitions and restored focus, but direct Button.fire completed application work even after the return. Deferred strategy let the action complete and allowed a transient departure; generation and retirement checks discarded both stale callbacks. Independent Scene fixture state remained isolated. Successful legacy trace from FP-007 and simulated acceptance here are distinct evidence. Keep local conversion/ERROR/pre-action admission and replay; a passive Scene observer can track stable destinations where available. A central-only acceptance replacement is not supported by these results.

Stage.hide immediately logged owner=a and field focused=true. The harness assertion assumed synchronous focus clearing and failed. A D3D rendering exception Illegal texture dimensions (-1x-1) also appears, and its cause remains unresolved. This blocks execution under STOP; no retry, no conclusion about later-turn hide/null events, native equivalence or nested production contexts. Prior observations before the failure are provisional fixture evidence.

## Reply FP-009 continuation (fd6f6cb)

**BLOCKED.** Same baseline. Sequential STOP at FP-008. Preliminary source evidence: Binder selects fieldName at registration before attaching property routes; actual route and field metadata alone are different. The compatibility matrix, dynamic binding/LOV boundary and vertical slice remain unverified. FP-011 through FP-013 remain parked.


## Reply FP-008 continuation (f8ad5c5)

**CHARACTERIZED within the supported direct routes.** Baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3, clean local and live origin migration/java25-correctness verified before/after. Java 25.0.1, JavaFX 25, dependencies reverified against previous Windows artifact hashes. Evidence under D:/Java/Projects/fore-research/codex-fp007-009/continuation-f8ad5c5. Original RED and source retained and fingerprinted. It remains a failed execution (child and runner exits 1/1), with D3D Illegal texture dimensions (-1x-1) and an immediate focus-clearing assertion. D3D cause UNKNOWN; the isolated fixture did not reproduce it. No software-rendering workaround or rerun of that gate.

Standalone shown/hide/close with default rendering: four assertions, child PID 8204, runner 1292, both 0, native 0x00000000, no timeout, marker and raw streams. WINDOW_HIDING retired the editing context at showing=false. WINDOW_HIDDEN and observations immediately and on the next FX turn retained Stage.focused, field.focused and Scene focus owner. No assertion required unsupported focus clearing. Closing the already hidden Stage did not retire twice. Preflight child/runner 19236/12016, exits 0/0.

Hybrid simulation: seven assertions, child/runner 9848/13728, exits 0/0, native 0x00000000, no timeout, marker and raw streams. Preflight 6472/13412, exits 0/0. Passive Scene listener, explicit action gate and operation context. A candidate remained visible to validation after requestFocus had moved to another editor; another pending field was read as accepted outside its operation. Rejection preserved snapshots and blocked action. Explicit rebind detached from one property and attached to the other; operation read the actually attached property. Separate form instances remained independent and Cancel hid and retired them, blocking later action. This was a simulation with real JavaFX properties and controls, not production acceptance or proof that Binder currently provides rebind lifecycle information.

Verdict: central-only focus notification is **NOT EQUIVALENT for action admission**. In preserved earlier isolated traces the local ERROR reentry could erase the Scene transition notification, the immediate Scene coordinator returned focus after the action had already entered, and deferred coordination allowed transient departure and action completion; generation/retirement discarded stale deferred work. Keep local technical/conversion/ERROR handling, explicit pre-action admission and existing replay paths, and optionally use passive Scene observation for stable ownership. ValidMan can own explicit operation context and retirement directly; the simulations establish no need yet for a separate LogicChain object. If extraction later simplifies ownership, one internal component per ValidMan can own that same context, with no independent lifecycle or per-control/property state. A programmatic write would need an explicit operation context entered through the future acceptance boundary, independent of Scene; actual programmatic semantics and cycle safety stay parked. Native input, simultaneous windows, and full production coordinator equivalence remain UNKNOWN.

Exact invocations: powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<evidence>/Preflight.ps1" then Hide.ps1, and the same shell with hybrid/Preflight.ps1 then hybrid/Hybrid.ps1. Child process bounds and raw timestamped statuses are in the corresponding directories.

## Reply FP-009 continuation (f8ad5c5)

**CHARACTERIZED for the scoped offline routes; remaining behavior UNKNOWN.** Baseline and artifact evidence as in Reply FP-008. Three independent shown groups with explicit markers, natural exits 0/0, native 0x00000000, no timeout or unexpected listener/rendering errors. Actual ValidMan matrix 9 assertions, child/runner 1752/5708, preflight 1168/5776. Existing validator/LOV probe adapted externally for natural exit, 29 assertions, child/runner 18784/17152, preflight 12504/17556. Actual Binder/FXEntity/ChoiceBox fixture 26 assertions, child/runner 1168/1008, preflight 7388/100. Raw logs and timestamps in integration, lov and binder. Exact invocation is the same PowerShell command as FP-008 for each directory's Preflight.ps1, followed by Matrix.ps1, Lov.ps1 and Binder.ps1 respectively.

Runtime: single-control startup passed its value and control, multi-control startup used default no-arg dispatch (null/null in this calculator), and runOnStartForm=false skipped startup but still ran on departure. Multiple registrations ran in insertion order with the triggering control. Ordinary edits marked changed but did not run rules. Calculator write to a peer marked its distinct control changed. Unchanged departure and conversion ERROR skipped calculation. keepChangedState retained changed after successful validation. Form validation reached the local form validator without rerunning ordinary field validators or calculators, consistent with JAVAKERNEL-1055. Prior actual-control evidence covers immediate CheckBox, deferred Calendar and editable ComboBox owner. Offline LOV fixture covered validator registration/removal scope, old provider replacement, detach, normal value mutation and no-mutation default validateOnOk. It did not run a real LOV dialog or native replay. Actual Binder fixture verified fieldName-to-property attachment, mapped ChoiceBox bidirectional projection, and null routes with absent null mapper invocation. Other routes and metadata changes are not proven by it.

Source inventory: ValidMan.validate orders existing tooltip/state gate, required checks, LOV-on-OK checks, local then external form validators. AbstractBaseController internalOnClose validates before onOK in VM_EDIT, VM_INS and VM_NONE with a manager, and Cancel goes through separate onCancel admission. ButtonValidationListener filters eligible picked controls, handles Cancel and LOV exceptions and coordinates ValidMan event replay; direct action and shortcut admission must keep a form/action gate. ValidMan successful validateControl handles choice-dialog bypass, sets validated, conditionally clears changed, runs calculators, then attempts event replay. The calculator map preserves insertion order; AbstractCalculator publicly exposes registered controls and the returned list is mutable. reCalculate passes current control value and catches/reports failures per registration; runCalculators has different startup invocation and no same catch/report wrapper. Public callback signatures, flag semantics and mutable registration are compatibility surfaces. Local listener mechanics are internal. Binder selects typed value, TFSCnv for legacy text, calendar/time and selection-specific routes. Controls fieldName resolution is metadata, and cannot establish an attachment, especially for an unbound control, an inner editor or metadata edited after binding. Reuse the actual Binder attachment when it exists; keep independent validated/changed per Control, including shared model fields.

Smallest future vertical slice for separate approval: one actual Binder-attached ordinary String control in an explicit opt-in form. Keep existing local conversion, validators, pre-action filter/replay and Cancel. At successful ValidMan completion, after control/LOV validation and before calculation and replay, pass the active operation candidate to the entity acceptance boundary. Keep metadata-based validators and editor technical ERROR distinct, retain ordinary JAVAKERNEL-1055 OK behavior, and leave unbound/legacy controls on existing handling. No implementation. Required rejection UI, external validator failure, actual dynamic Binder detachment, calculator exception/reentrant side effects, typed time/money routes, native shortcut/mouse/keyboard, business LOV/DB, full controller close and external consumer behavior remain UNKNOWN. STOP after FP-009. FP-011 through FP-013 remain parked.


## Reply FP-011 continuation (512368e)

**CHARACTERIZED for the supported routes.** Exact clean baseline 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness, verified local and live origin before/after. Runtime Java 25.0.1+8-LTS-27, Windows javafx-base 25. Installed JInvCommon-1.0.0.jar SHA-256 7EAAC9468651F0F90FC7C99029588819839A2E71C9B26FB110A0C1C9A2117E98. Separate source reference TypeConverter blob b9c09c79d4ad57a21db2a2fecb6126179c915677 was read in the prior continuation; Integer.valueOf and BigDecimal.longValue match the observed behaviors without establishing the origin of the installed artifact.

15 assertions and PASS marker, child PID 11988 exit 0 (0x00000000), runner PID 9856 exit 0, no timeout or stderr, time 20:43:15.019–20:43:16.851 +03:00. Explicitly bound compatible upstream and checked isBound before refusal. Null and assignable bypass converter; expected invalid String, null-from-nonnull and wrong non-null type reject, with invalid String preserving value and notifications as asserted. Unrelated IllegalStateException propagates. Unsupported conversion yields ClassCastException on sampled route; primitive metadata sampled as ClassCastException. Long.MAX_VALUE to int wrapper narrows to -1, fractional decimal truncates and 257 to Byte wraps to 1. This is legacy behavior, not an approved strict policy. Supported typed bidirectional peers worked. Raw bidirectional normalization and subsequent rejection left target Integer 19 and source String "19". JavaFX reported rejection via observed handler. Unsafe raw unidirectional case is characterized separately in preserved earlier evidence; it was not repeated and earlier runner failures remain failures.

Fast path benchmark medians (min–max) ms per 2M writes plus reads: no observer Simple 5.06 (5.00–5.49), Fore 11.42 (11.32–11.52); one change listener Simple 17.74 (17.47–17.90), Fore 19.53 (19.41–22.11). Fore mixed 4.10 (3.48–6.59) and slow 6.63 (4.96–6.91) ms per 200K. Two warmup batches and five measured batches per workload, prepared inputs, matching observer configurations and checksums for matched paths, fixed execution order in one standalone JVM. No allocation or retained-heap measurement and no production optimization conclusion.

Evidence: D:/Java/Projects/fore-research/codex-fp011-013/continuation-512368e, command powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<evidence>/Run.ps1" FP011. Raw streams, status and sha256.csv there. Prior REDs preserved in their original directories.

## Reply FP-012 continuation (512368e)

**PARTIAL / STOP.** Same baseline. Actual JavaFX base properties with simulated ValidMan owner and model, no production behavior change. 21 assertions before failure. Legacy logical alias, lazy property creation, initial null, pending/dirty separation, rejection with pending A preserved, explicit A candidate after focus departure, nested B reading scoped A candidate, outer context restored, same-value rejection, candidate and accepted returns, mutating validator detected, local rollback retained property identity, and pending/ERROR save guards observed. No GUI or production acceptance claim.

At setup for bean application cases, FP012.java:115 called program("B",6) outside the former nested operation. The B validator from that earlier scenario was still installed (source line 97) and asserted A's former candidate 8 even after rollback and a new accepted A=4. This is fixture contamination, not an FXEntity runtime defect. Child PID 19396 exit 1 (0x00000001), runner PID 6484 exit 1, no marker or timeout, time 20:44:02.519–20:44:03.126 +03:00. No rerun. Command same Run.ps1 with FP012, raw streams/status in same directory. Partial bean setter failure and simulated DAO rollback assertions were not reached. Production source inspection remains distinct: FXEntity.commit applies setters then listeners, advances changed initial snapshots on successful local application, and EntityDBHandler calls it as an argument before DAO update. DAO/transaction outcomes remain UNKNOWN. Future lab cases should remove scenario-local validators before independent bean cases or create a fresh model.

## Reply FP-013 continuation (512368e)

**BLOCKED.** Same baseline. STOP at the FP-012 fixture failure; no cycle, recovery or calculation-chain run and no production vertical slice proposed. FP-007 through FP-009 remain closed for their characterized scope.


## Reply FP-012 continuation (faa43cd)

**CHARACTERIZED for the headless simulation.** Baseline exact clean local and live origin 93b34f54a2851541677e7c724c3194dadaa1e0b3 on migration/java25-correctness. Java 25.0.1, Windows javafx-base 25, installed JInvCommon SHA-256 7EAAC9468651F0F90FC7C99029588819839A2E71C9B26FB110A0C1C9A2117E98. Original failing run and hashes preserved. Corrected fixture uses fresh Model/Manager/validators for the bean case and keeps prior nested assertions.

25 assertions and FP012 PASS. Child PID 14084 exit 0 (0x00000000), runner PID 7772 exit 0, no timeout, 21:17:36.631–21:17:37.119 +03. Actual JavaFX properties, simulated ValidMan and acceptance/bean lifecycle. LEGACY aliases technical value; VALIDATED keeps pending independent of accepted dirty. Lazy initial null, same-value rejection/retry, edit back to accepted, accepted back to initial and observable property identity after rollback were covered. During a standalone B operation, unrelated pending A was read as accepted and preserved on rejection. During explicitly nested B inside A validation, B read the scoped A candidate, with restoration on unwind. Mutation by a validator was detected before acceptance. Pending or editor ERROR blocks save independently. Controlled typed conversion itself is prior FP-011; programmatic conversion+acceptance composition, bound write and arbitrary observer failures are not established by this prototype.

In the independent bean fixture, the first setter took effect before the second failed, while the initial snapshot did not advance. After successful local bean application the snapshot advanced, and rollback after a simulated later DAO failure could no longer restore original values. These are simulated outcomes. Production source inspection separately shows FXEntity.commit applies setters, calls onCommit, then updates initial snapshots; EntityDBHandler passes commit as an argument to DAO update and owns existing transaction behavior. No DB calls. Arbitrary setter/listener effects cannot be made atomic by changing acceptance. Retain existing transaction ownership and defer any snapshot/DAO recovery change to a separate compatibility decision. Keep specialized factory properties and public legacy ABI untouched.

Minimal research boundary: ValidMan owns a scoped field/candidate operation, validates before acceptance, and passes the admitted data to FXEntity. Save checks pending edit, editor ERROR and failed calculation without replaying every ordinary field validator. Reentrant save during an active chain, model reset with arbitrary binding/listener failures, full production integration and real DAO outcomes remain UNKNOWN.

## Reply FP-013 continuation (faa43cd)

**CHARACTERIZED for the headless simulation.** Same baseline and dependencies. 25 assertions and FP013 PASS. Child PID 1196 exit 0 (0x00000000), runner PID 3260 exit 0, no timeout, 21:18:58.629–21:18:59.088 +03:00. Independent scenarios exercise actual JavaFX properties through simulated owning context. No production or GUI changes.

Interactive A acceptance triggered registration order, nested programmatic A->B->C, a fan-out to D, and one shared join for C and D. A shared callback reused across A and B was legitimate; equal Integer and equal null writes skipped automatic dispatch. Manual nesting worked, with independent state and stack per owner. Repeated active registration/field/accepted-value tuples surfaced direct, indirect and manual self cycles. Monotonically changing convergent writes settled at 5, whereas non-repeating recursion reached a laboratory limit of 24 active frames. That limit is not production policy. Value alone cannot prove global state repetition: a repeated tuple could be legitimate when other state changes, and an endless chain may never repeat that tuple. The tested registration is fixture-local record identity by equality, not a recommended public key or proof of general cycle detection. Same-field validator reentry was a separate pre-acceptance rejection. Equality across different numeric types/BigDecimal scales remains unresolved.

Top-level business rejection accepted nothing and triggered no calculator. Nested business rejection and a deeper calculator exception propagated with partial accepted state, dirty but not necessarily pending. Save remained blocked through a per-owner failure state. Explicit reset to initial values cleared this fixture's failure state but could not undo the observed external side effect. Automatic recovery, retry/resume, per-operation rollback and approval of an exact cycle/recovery policy remain open. Legacy source behavior is distinct: ValidMan.reCalculate catches/reports per calculator; startup passes a single input or calls the no-arg form. Preserve that legacy behavior. For future opt-in, propagate explicit operation failure, disallow saving a failed/in-progress chain and keep recovery explicit. Do not infer that arbitrary user callbacks can roll back.

Future slice for separate approval: one actually Binder-attached ordinary String control on an opt-in form, using existing local ERROR conversion and admission/replay. At successful ValidMan field validation after LOV mutation, use the scoped candidate, ask FXEntity to accept it, and run associated calculation on accepted change before replay. Keep legacy defaults, per-Control flags and unbound paths. Programmatic acceptance can enter the same owned context without Scene focus when approved. No new engine or production code.

Both reports: evidence in D:/Java/Projects/fore-research/codex-fp011-013/continuation-faa43cd. Exact command powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<evidence>/Run.ps1" FP012 (then FP013). Each child bounded to 30 seconds. Sources, per-run raw stdout/stderr, timestamps, exit status and sha256.csv there. FP-011 was not repeated. STOP after FP-013.


## Reply BND-003

**COMPLETE for the inspected source and local ABI scope / STOP.** Clean local and live origin migration/java25-correctness at 93b34f54a2851541677e7c724c3194dadaa1e0b3 verified before and after. Controls blob 0dc35c1aa7be0fe4303cf7dbd4f2b70891699698; Binder blob 6e2bab7d130190833e981f73a97636fa9e33cc56. External report D:/Java/Projects/fore-research/codex-bnd003/BND-003.md (SHA-256 78FAFB2B6DBC6F590094A95FF29C1B0047417D350798693ED9EBDB0162423B83). Sibling manifest sha256.csv, source hashes, JDK 25 javap descriptors/constants/defaults for 34 source-associated classes, 124 method/constant lexical token searches, implementation/type indexes and local frozen fixture disassembly cross-references. Local ABI reflects target/classes; no new compile, GUI or runtime regression. External consumer compatibility remains UNKNOWN.

Confirmed: JInvRadioGroup is a non-Node IJInvControl and inherits Node/Control-dependent defaults selectively. Binder() is implicit public ABI. Controls get/set is not an endpoint abstraction: mapped ComboBox/ChoiceBox/ListView separate display objects from entity keys (including distinct null routes), CalendarTime and CheckBoxString use specialized properties, legacy TFSCnv stays, RadioGroup has a non-Node route, and table read returns an adapter. JInvTextField and its JInvValueField<T> subtype make a String-specific generic capability on the superclass incompatible with a second typed instantiation. Favor separate optional wildcard-property capability exposing existing identity and a small ordered stock resolver, with mapped routes explicit.

Binder currently has anonymous required-state/mapping/tracking registrations without a general symmetric detach. DSComboBoxAdapter constructor registers both row and navigation twice; actual delivery/deduplication is UNKNOWN. ReadOnly property getter materializes state, changed-flag query can avoid it, and traversal admission/scope differs across facades. Controls enable writes target booleans rather than restoring saved values; foreign bindings and external overrides need targeted characterization before change. Retain all existing interfaces/defaults, keys, FXML contracts and method descriptors; private Tooltip reflection and prompt-name fallback are compatibility review/deprecation candidates only. No generally safe removals established.

Binder owns exact endpoint/registration identity and idempotent attachment, including rollback of only acquired effects. Keep ordinary JavaFX pairing for direct routes, consider sparse ownership storage where independently needed, and retain handles for mapped/adapter detach. No mandatory global map or per-control property/listener. ValidMan and FXEntity retain approved responsibilities. Ordered next slices for separate authorization: BND-004 optional capability, BND-004A facade characterization, BND-005 direct lifecycle, BND-006 mapped and adapter routes, FP-014 opt-in String integration, FP-015 regression. Report includes evidence gates and relative allocation/ownership tradeoffs. No implementation authorized or performed.


## Reply BND-004

**GREEN / LOCAL COMMIT / STOP for review.** Candidate 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b, parent and live production 93b34f54a2851541677e7c724c3194dadaa1e0b3, clean migration/java25-correctness. Production not pushed. Ten files: public optional IBindableControl and eight implementations/overrides plus one focused test. Existing direct endpoints: JInvTextField/JInvTextArea/JInvPasswordField textProperty, JInvValueField valueProperty (including Integer and formatted String), JInvCheckBox selectedProperty, JInvCheckBoxString valueProperty, JInvCalendar valueProperty, JInvCalendarTime dateTimeValueProperty. RegExp text inherits text endpoint. Existing property identity and lazy initialization; no instance fields, wrappers, registrations or Binder changes. Mapped, radio and table routes remain outside capability. Source inspection plus per-class javap before/after showed zero field changes and the single new method per changed class. External consumer coverage remains scoped to accessible fixtures.

Offline Maven test-compile and dependency classpath passed with maven-dependency-plugin 2.10 and no downloads. The earlier unpinned classpath command selected 3.0.1 with missing cached plugin dependencies after compiling production/tests; both streams retained. JDK 25.0.1, JavaFX 25. Focused no-Stage JavaFX fixture: 46 assertions and marker, child PID 6444, runner PID 15656, exits 0/0, native 0x00000000, no timeout. Verified exact endpoint identity, typed vs text separation, compatible two-way bindings/detach, empty/null paths, specialization, mapped/stock exclusions and existing FXML bean setters.

Fresh desktop preflight passed. Full established legacy GUI gate 80/80, child/runner all 0/0, no timeouts, exact historical markers. The TextAreaContextMenuLifecycle stderr emitted two historical TextAreaSkin NPE diagnostics matching the baseline case and count. The raw output preserves these; no new diagnostic of the monitored kinds. Frozen group separately preflighted, keys/key-edges/meta/bridge pass with matching original isolated fixture hashes, no recompilation, child and runner 0/0. External frozen WAIT pass, child PID 11024, runner PID 6124, exits 0/0, no timeout. No Robot.

Raw evidence in target/bnd-004-validation (Full.ps1, Frozen.ps1, matrix.csv, focused.csv, external.csv, per-run stdout/stderr, before/after ABI, dependency-artifacts.csv, artifacts.csv and candidate-sha.txt) and bnd004-* results in target/act-016-fixture with direct.csv. No BND-004A or later work activated.


## Reply BND-004 review evidence

Candidate 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b, sole parent 93b34f54a2851541677e7c724c3194dadaa1e0b3. Local migration/java25-correctness clean; live production at parent. git diff --check parent candidate exited 0 with no diagnostics. Ten files, 190 insertions and five deletions. New IBindableControl.java and BindableControlSmoke.java. Implementations: JInvCalendar, JInvCalendarTime, JInvCheckBox, JInvCheckBoxString, JInvPasswordField, JInvTextArea, JInvTextField and JInvValueField.

TextAreaContextMenuLifecycle row 10, raw baseline target/act-023g-validation/full/run-10.stderr and candidate target/bnd-004-validation/run-10.stderr. Each reports exactly two JavaFX Application Thread java.lang.NullPointerException records (lines 3 and 59), message Cannot invoke "javafx.scene.control.TextArea.isWrapText()" because "<local1>" is null. Top frames are TextAreaSkin$ContentView.layoutChildren(TextAreaSkin.java:1196), Parent.layout(Parent.java:1275), then Parent.layout(Parent.java:1282). Complete stack comparison matched except JInvTextArea.lambda$getEditDialogAction$0 line 582 in baseline to line 588 in candidate in both records, consistent with the six inserted lines. First two startup lines also differ in timestamp/module identity. All 80 rows had expected markers, exits 0/0 and no timeout. Across candidate stderr no other monitored diagnostics (Exception in thread, Illegal texture dimensions, HARNESS ASYNC FAILURE). Raw evidence preserved, no reruns.

Complete git diff --no-ext-diff --binary --full-index parent candidate, SHA-256 5CFEE858BDC5DDE63F9D3A61579856665892B3ADE84C0C7AFDE4815B0D1E9793.

```patch
diff --git a/src/main/java/ru/inversion/fx/form/controls/IBindableControl.java b/src/main/java/ru/inversion/fx/form/controls/IBindableControl.java
new file mode 100644
index 0000000000000000000000000000000000000000..8f1936c4ebf4f0219a272286abc8970cbf525385
--- /dev/null
+++ b/src/main/java/ru/inversion/fx/form/controls/IBindableControl.java
@@ -0,0 +1,14 @@
+package ru.inversion.fx.form.controls;
+
+import javafx.beans.property.Property;
+
+/**
+ * Exposes a control's existing direct binding endpoint without attaching it to a model.
+ */
+public interface IBindableControl {
+    /**
+     * Returns the same writable property on repeated calls. Its normal lazy
+     * initialization may occur. Specialized bindings may require a different route.
+     */
+    Property<?> bindingProperty();
+}
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvCalendar.java b/src/main/java/ru/inversion/fx/form/controls/JInvCalendar.java
index 3ad17966bc7beb716a79a8d26501056c0a1cc007..7666cbf8a4a8c730ad9ac7748755df27084e6760 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvCalendar.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvCalendar.java
@@ -36,7 +36,13 @@ import static ru.inversion.fx.form.controls.renderer.ContentTypeManager.MASK_DAT
  *
  * @author antonovdi
  */
-public class JInvCalendar extends DatePicker implements IJInvControl, IStateControl, IValidatableControl, IFilterControl, IContextMenuAppendable {
+public class JInvCalendar extends DatePicker implements IJInvControl, IStateControl, IValidatableControl, IFilterControl, IContextMenuAppendable, IBindableControl {
+
+    @Override
+    public Property<?> bindingProperty() {
+        return valueProperty();
+    }
+
 
     // private static final Logger logger = getLogger( MethodHandles.lookup().lookupClass() );
 
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvCalendarTime.java b/src/main/java/ru/inversion/fx/form/controls/JInvCalendarTime.java
index 661adc6b7678339457a0fb2911ce4682a665f23d..a4d2317ca4e1ba9eef6dbd2b892e3492f992a010 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvCalendarTime.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvCalendarTime.java
@@ -30,6 +30,12 @@ import ru.inversion.utils.scheck.JInvStringWorkerValidationException;
  */
 public class JInvCalendarTime extends JInvCalendar {
 
+    @Override
+    public javafx.beans.property.Property<?> bindingProperty() {
+        return dateTimeValueProperty();
+    }
+
+
     // Основное свойство LocalDateTime
     private ObjectProperty<LocalDateTime> dateTimeValue = new SimpleObjectProperty<>(LocalDateTime.now());
     private final DateConverter simpleDateConverter = new DateConverter();
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvCheckBox.java b/src/main/java/ru/inversion/fx/form/controls/JInvCheckBox.java
index 79cded4a585fd5902293b07678f98aabed5181af..705a95d11841295a36f21bb87e69d91dee6958c1 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvCheckBox.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvCheckBox.java
@@ -29,7 +29,13 @@ import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_SHOW_IN_FILTE
  *
  * @author ssu @
  */
-public class JInvCheckBox extends CheckBox implements IJInvControl, IValidatableByChangeValueControl, IFilterControl {
+public class JInvCheckBox extends CheckBox implements IJInvControl, IValidatableByChangeValueControl, IFilterControl, IBindableControl {
+
+    @Override
+    public javafx.beans.property.Property<?> bindingProperty() {
+        return selectedProperty();
+    }
+
 
     private static final EventHandler<KeyEvent> READ_ONLY_KEY_FILTER = event -> {
         var box = (JInvCheckBox) event.getSource();
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvCheckBoxString.java b/src/main/java/ru/inversion/fx/form/controls/JInvCheckBoxString.java
index c84f4a8e4685d5c212430194d4db65183638c06c..0c29f68e9e36b250300e25843a158a0f05e8adae 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvCheckBoxString.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvCheckBoxString.java
@@ -18,6 +18,12 @@ import javafx.beans.value.ObservableValue;
  */
 public class JInvCheckBoxString extends JInvCheckBox {
 
+    @Override
+    public javafx.beans.property.Property<?> bindingProperty() {
+        return valueProperty();
+    }
+
+
     public final StringProperty propertyValueChecked = new SimpleStringProperty();
     public final StringProperty propertyValueUnchecked = new SimpleStringProperty();
     public final ObjectProperty<OtherValuesEnum> propertyOtherValues = new SimpleObjectProperty<>();
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvPasswordField.java b/src/main/java/ru/inversion/fx/form/controls/JInvPasswordField.java
index e4c9e077d6b6e7cddf58dd089af7a4602e4af29a..d73bdadc4b01eb2ec2673f810409b1a396021012 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvPasswordField.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvPasswordField.java
@@ -20,7 +20,13 @@ import static ru.inversion.fx.form.controls.Controls.*;
  *
  * @author ssu @
  */
-public class JInvPasswordField extends PasswordField implements IJInvControl, IValidatableControl {
+public class JInvPasswordField extends PasswordField implements IJInvControl, IValidatableControl, IBindableControl {
+
+    @Override
+    public javafx.beans.property.Property<?> bindingProperty() {
+        return textProperty();
+    }
+
 
     private final RequiredState requiredState = new RequiredState(this);
     private StringProperty textLabelProperty = new SimpleStringProperty("");
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvTextArea.java b/src/main/java/ru/inversion/fx/form/controls/JInvTextArea.java
index 8e47d2f139f54685008a2ed4c69d9fa10f095993..8714ff93dce3bd2bd72c3b0edcabee7539206eab 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvTextArea.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvTextArea.java
@@ -53,7 +53,13 @@ import ru.inversion.utils.converter.TypeConverter;
  *
  * @author antonovdi
  */
-public class JInvTextArea extends TextArea implements ITextFieldBase {
+public class JInvTextArea extends TextArea implements ITextFieldBase, IBindableControl {
+
+    @Override
+    public javafx.beans.property.Property<?> bindingProperty() {
+        return textProperty();
+    }
+
 
     private final RequiredState requiredState = new RequiredState(this);
     private StringProperty textLabelProperty = new SimpleStringProperty("");
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvTextField.java b/src/main/java/ru/inversion/fx/form/controls/JInvTextField.java
index 560efd8c43911de488003e4af007e0a917157262..56d5575cf4c8254de27a5939d18a3297d52a1d54 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvTextField.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvTextField.java
@@ -62,7 +62,13 @@ import static ru.inversion.fx.form.controls.JInvTableColumn.COLUMN_SHOW_IN_FILTE
  * @author antonovdi
  * @author sulimoff
  */
-public class JInvTextField extends TextField implements ITextFieldBase, IStateControl {
+public class JInvTextField extends TextField implements ITextFieldBase, IStateControl, IBindableControl {
+
+    @Override
+    public Property<?> bindingProperty() {
+        return textProperty();
+    }
+
 
     public static final String CONTROL_CASE_SENSITIVE_MODE = "ru.inversion.control.case_sensitive_mode";
     final private SimpleBooleanProperty validateFromLOV = new SimpleBooleanProperty(this, "validateFromLOV", true);
diff --git a/src/main/java/ru/inversion/fx/form/controls/JInvValueField.java b/src/main/java/ru/inversion/fx/form/controls/JInvValueField.java
index 96a9675dcd7a2692f92ad8e9ffa8d2283eb708e8..2e923185e6b7ef0558caa560ce1507ab895952d7 100644
--- a/src/main/java/ru/inversion/fx/form/controls/JInvValueField.java
+++ b/src/main/java/ru/inversion/fx/form/controls/JInvValueField.java
@@ -16,6 +16,12 @@ import ru.inversion.utils.converter.TypeConverter;
  */
 public abstract class JInvValueField<T> extends JInvTextField  {
 
+    @Override
+    public Property<?> bindingProperty() {
+        return valueProperty();
+    }
+
+
 
     /**
      *
diff --git a/src/test/probes/gui/BindableControlSmoke.java b/src/test/probes/gui/BindableControlSmoke.java
new file mode 100644
index 0000000000000000000000000000000000000000..4a2c62dba8e667df880763d2f54f085ddab8248e
--- /dev/null
+++ b/src/test/probes/gui/BindableControlSmoke.java
@@ -0,0 +1,123 @@
+import javafx.application.Platform;
+import javafx.beans.property.Property;
+import javafx.beans.property.SimpleObjectProperty;
+import javafx.beans.property.SimpleStringProperty;
+import javafx.fxml.FXMLLoader;
+import ru.inversion.fx.form.controls.*;
+
+import java.io.ByteArrayInputStream;
+import java.nio.charset.StandardCharsets;
+import java.time.LocalDate;
+import java.time.LocalDateTime;
+import java.util.Objects;
+import java.util.concurrent.FutureTask;
+import java.util.concurrent.TimeUnit;
+import java.util.concurrent.atomic.AtomicReference;
+
+public final class BindableControlSmoke {
+    private static int assertions;
+
+    private static void check(boolean condition, String detail) {
+        if (!condition) {
+            throw new AssertionError(detail);
+        }
+        assertions++;
+    }
+
+    private static <T> Property<T> endpoint(IBindableControl control, Property<T> existing) {
+        check(control.bindingProperty() == existing, control.getClass().getSimpleName() + " existing endpoint");
+        check(control.bindingProperty() == existing, control.getClass().getSimpleName() + " stable identity");
+        return existing;
+    }
+
+    private static <T> void verifyBinding(Property<T> property, Property<T> peer, T next) {
+        T seed = peer.getValue();
+        property.bindBidirectional(peer);
+        try {
+            check(Objects.equals(property.getValue(), seed), "initial projection");
+            property.setValue(next);
+            check(Objects.equals(peer.getValue(), next), "control-to-peer projection");
+            peer.setValue(seed);
+            check(Objects.equals(property.getValue(), seed), "peer-to-control projection");
+        } finally {
+            property.unbindBidirectional(peer);
+        }
+        peer.setValue(next);
+        check(Objects.equals(property.getValue(), seed), "detached peer");
+    }
+
+    private static void exercise() throws Exception {
+        var text = new JInvTextField();
+        var textEndpoint = endpoint(text, text.textProperty());
+        verifyBinding(textEndpoint, new SimpleStringProperty("seed"), "edit");
+        textEndpoint.setValue("");
+        check("".equals(text.getText()) && Controls.getValue(text) == null, "empty raw text and legacy null");
+        var area = new JInvTextArea();
+        endpoint(area, area.textProperty());
+        var password = new JInvPasswordField();
+        endpoint(password, password.textProperty());
+        var inherited = new JInvRegExpTextField();
+        endpoint(inherited, inherited.textProperty());
+
+        var integer = new JInvIntegerField();
+        var numberEndpoint = endpoint(integer, integer.valueProperty());
+        check(integer.bindingProperty() != integer.textProperty(), "typed endpoint is distinct from editor text");
+        verifyBinding(numberEndpoint, new SimpleObjectProperty<>(7), 12);
+        integer.clear();
+        check(numberEndpoint.getValue() == null, "typed clear retains null semantics");
+        var formatted = new JInvTextFieldFormatted();
+        endpoint(formatted, formatted.valueProperty());
+        check(formatted.bindingProperty() != formatted.textProperty(), "formatted String has typed value endpoint");
+
+        var checkBox = new JInvCheckBox();
+        endpoint(checkBox, checkBox.selectedProperty());
+        var stringBox = new JInvCheckBoxString();
+        endpoint(stringBox, stringBox.valueProperty());
+        check(stringBox.bindingProperty() != stringBox.selectedProperty(), "String checkbox endpoint is distinct");
+
+        var calendar = new JInvCalendar();
+        endpoint(calendar, calendar.valueProperty());
+        var dateTime = new JInvCalendarTime();
+        var dateTimeEndpoint = endpoint(dateTime, dateTime.dateTimeValueProperty());
+        check(dateTime.bindingProperty() != dateTime.valueProperty(), "date-time endpoint is distinct from date");
+        LocalDateTime seed = LocalDate.of(2026, 4, 2).atTime(14, 15);
+        verifyBinding(dateTimeEndpoint, new SimpleObjectProperty<>(seed), seed.plusDays(1));
+
+        Object[] excluded = {new JInvComboBox<>(), new JInvChoiceBox<>(), new JInvListView<>(),
+                new javafx.scene.control.TextField(), new javafx.scene.control.TableView<>()};
+        for (Object control : excluded) {
+            check(!(control instanceof IBindableControl), control.getClass().getSimpleName() + " remains excluded");
+        }
+        String fxml = """
+                <?import ru.inversion.fx.form.controls.JInvTextField?>
+                <JInvTextField xmlns:fx="http://javafx.com/fxml/1" fieldName="sample" text="seed"/>
+                """;
+        JInvTextField loaded = new FXMLLoader().load(new ByteArrayInputStream(fxml.getBytes(StandardCharsets.UTF_8)));
+        check("sample".equals(loaded.getFieldName()) && "seed".equals(loaded.getText()), "existing FXML setters");
+        endpoint(loaded, loaded.textProperty());
+    }
+
+    public static void main(String[] args) throws Exception {
+        var asyncFailure = new AtomicReference<Throwable>();
+        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
+        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
+            asyncFailure.compareAndSet(null, error);
+            error.printStackTrace();
+        });
+        var task = new FutureTask<Void>(() -> {
+            exercise();
+            return null;
+        });
+        try {
+            Platform.startup(() -> Platform.runLater(task));
+            task.get(15, TimeUnit.SECONDS);
+            if (asyncFailure.get() != null) {
+                throw new AssertionError(asyncFailure.get());
+            }
+            System.out.println("BND-004 PASS assertions=" + assertions);
+        } finally {
+            Platform.exit();
+            Thread.setDefaultUncaughtExceptionHandler(previous);
+        }
+    }
+}
```


## Reply BND-004 publication

**PUBLISHED.** Exact candidate 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b, sole parent 93b34f54a2851541677e7c724c3194dadaa1e0b3. Clean local migration/java25-correctness, live parent verified before ordinary fast-forward, live candidate confirmed after push and rechecked at BND-004A completion. Reviewed patch SHA-256 5CFEE858BDC5DDE63F9D3A61579856665892B3ADE84C0C7AFDE4815B0D1E9793 and diff --check verified. No rerun or extra commit.

## Reply BND-004A

**PARTIAL / STOP.** Exact clean local and live baseline 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b. External report D:/Java/Projects/fore-research/codex-bnd004a/BND-004A.md, SHA-256 48D2F0B830B19BDCE1CA0BC6D7D95AA3ABBA9DB9D7AE09EF112C5719BDA7F6AB, with source/artifact manifest and raw evidence. Four actual control assertions passed: normalized empty text, retained typed value plus invalid raw editor text, String checkbox value vs Boolean editor string, and ChoiceBox null facade rejection. The next assertion incorrectly assumed JInvListView lacked a Controls.getValue route. It implements ICustomValueControl and reaches getCustomValue; this corrects the earlier inventory ambiguity. Fixture failure, no production defect inferred, no rerun. Child PID 7004 exit 1 (0x00000001), runner PID 5968 exit 1, no timeout or marker, 22:42:18.026–22:42:20.414 +03. No Stage/Robot. Command powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<evidence>/Run.ps1" FacadeCheck.

Source evidence: preserve custom value priority, specialized/null conversions, raw editor vs typed/display/key roles and legacy TFSCnv. No value facade delegation to bindingProperty. Keep traversal preorder, logical hidden/empty containers, subtree scope and selection admission; duplicate IJInvControl names throw, prompt-name metadata still rejects, and non-Node collection is separate. First proposed slice is sharing only private logical-child dispatch with baseline/candidate visitation and scope gates, no new allocations by design. Subsequently consider guarded stock metadata reads, preserving custom dispatch and absent/null distinctions. Disable/enable sets target flags and filters by control type and leaves a bound Button visibility alone. Restoration and foreign property behavior are separate policy. Installed Tooltip has per-instance setShowDelay and static BEHAVIOR used by old private timer reflection; candidate replacement is behavior-changing and requires review. Remaining runtime cases and external consumers UNKNOWN. No implementation or later tasks activated.


## Reply BND-004A continuation (887a137)

**CHARACTERIZED for the tested scope / STOP for review.** Exact clean local and live baseline 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b on migration/java25-correctness. No production edits. External directory D:/Java/Projects/fore-research/codex-bnd004a/continuation-887a137. Earlier RED and hashes preserved. Exact invocation: powershell.exe -NoProfile -ExecutionPolicy Bypass -File "<evidence>/Run.ps1" FacadeCheck. JDK 25.0.1 and installed JavaFX 25 Windows. 26 assertions, explicit PASS marker, child PID 17684 exit 0 (0x00000000), runner PID 19028 exit 0, no timeout, 22:51:07.411–22:51:09.855 +03. Raw streams, source and SHA-256 manifests retained. JavaFX classpath/native-access warnings only in stderr. No Stage, Robot, or physical input.

Value: actual JInvListView custom getter returns null when unselected and the selected display item later. Controls.setValue uses setCustomValue/setValue, selecting a present display item and rejecting an absent mapped key without changing selection. setSelectedValue looks up that same key via valueFactory and the facade reads the item. JInvComboBox facade write accepts a mapped key and the read returns the item. Text raw empty, normalized facade null, numeric ERROR raw text versus retained typed value, String checkbox versus Boolean editor string, and ChoiceBox null unsupported branch confirmed. Keep Binder and bindingProperty separate from these compatibility conversions, ordering and special branches.

Traversal and metadata: baseline discovers hidden-tab logical content, ignores empty tab content, prunes excluded subtree before calling the selection predicate, rejects duplicate IJInvControl fieldName and rejects recognized legacy prompt metadata without clearing it. External common-walker candidate matched exact visitation and result identity/order against both baseline wrappers on the fixture, including a split/scroll/titled chain, empty content and ButtonBar. Non-Node lookup and changed-flag query left hasProperties false. This does not measure allocation and does not justify bypassing readOnly virtual access or map overrides.

ReadOnly and disable: Button enable writes visible=true even if initially false and preserves managed=false; foreign bound visibility stays bound and false. Text enable writes editable=true even if initially false and a bound editable property rejects the write. CheckBox readOnly remains true across facade disable/enable and JavaFX disabled stays false. Repeated Button disable was covered. Native filter behavior, CSS appearance and complete restoration remain UNKNOWN. No ownership/restoration change proposed.

Tooltip: public setShowDelay affects the supplied instance and leaves a peer unchanged. Legacy Controls.setTooltipStartTiming fails on an ordinary Tooltip subclass with NoSuchFieldException for BEHAVIOR. The installed JavaFX ABI and legacy source show static BEHAVIOR and a shared activation timer; successful live mutation of that timer and actual popup timing remain UNKNOWN. Keep the public descriptor and checked exceptions. Treat any replacement as separate compatibility approval.

First production slice for separate approval: in Controls.java consolidate only the recursion and ordered logical-child dispatch in helperGetListControlsInternal and helperGetListNodeInternal. Preserve control admission (skip ButtonBar/Pane before public control predicate), node scope-before-selection, null skip, excluded editor/skin roots and original container encounter order. Use fixed wrapper callbacks or mode outside the recursion, with no per-node closure/list allocation. Keep fieldName resolution, non-Node collection, method descriptors and metadata untouched. Require exact baseline/candidate result identity and callback trace across the tested fixture plus nested-controller scope, explicitly installed control skins, both accepted/excluded roots, null and default predicates, reentrant/mutating callback characterization if supported. Keep source/readOnly memory, Tooltip, disable and value policy separate. External contracts and untested routes remain UNKNOWN. No BND-005 or FP-014.


## Reply BND-004A.1

**PARTIAL / STOP on full gate timeout.** Exact local HEAD and live origin migration/java25-correctness remain 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b. Baseline started clean. Working tree now has only the uncommitted Controls.java change and new ControlsTraversalSmoke.java. No production commit or push. git diff --check passed.

Private visitLogicalNodes shares preorder recursion and child dispatch, preserving admission/scope in wrappers, logical content, exclusions and iteration order. One capturing visitor per public call, no per-node lambda/list/wrapper. Offline test-compile and classpath resolution passed. Protected/public javap snapshots identical. Baseline and candidate each passed 13 assertions with identical meaningful stdout traces, including actual TextFieldSkin boundary, hidden/empty tabs, split/scroll/titled nesting, explicit nested subtree scope, root/null/default predicates, and mutation before child dispatch plus recursive reentry. No generalized mutation, full nested controller integration or external consumer claim. The BND-004 capability gate passed 46 assertions. All three focused runs exited 0/0 naturally without timeouts.

Independent desktop preflight passed; full 80-mode gate rows 01–02 passed with child and runner exits 0/0. Row 03 ForeActionInvocation timed out, runner PID 13836 exit 1 after termination, child PID 13916 with no natural exit captured, no marker, empty stdout and JavaFX startup warning only. Status wall clock 23:00:18.614–23:20:17.507 +03 versus configured 90-second wait; the tool host also briefly timed out/replaced during monitoring. Cause and relation to traversal UNKNOWN. Termination log records cleanup of process tree. No rerun, frozen group not executed. Do not treat completed focused checks as full gate GREEN.

Raw evidence and scripts in target/bnd-004a1-validation, including baseline/candidate/capability status, build logs, before/after ABI, matrix.csv, run-03 streams/termination, controls-working.patch and evidence-sha256.csv. Focused command powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-004a1-validation/Focused.ps1 -Label candidate. Full.ps1 uses the historical matrix and instrumented runner. Complete commit patch and production commit await a clean gate and explicit release. No later scope activated.


## Reply BND-004A.1 row 03 diagnostic

**NOT REPRODUCED / STOP for review.** Local HEAD and live production 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b. The dirty Controls.java and untracked ControlsTraversalSmoke.java match preserved candidate hashes before and after; no production code changes, commit, push or other row executed.

Original row 03 runner starts a child JVM and waits for its natural exit; full-gate outer waits using WaitForExit(90000) and on timeout terminates the runner tree. Original tool monitoring also interrupted/replaced, and status wall time was about 20 minutes. Old stderr JavaFX startup was only about one second before recorded termination. The old artifact cannot establish whether the 90-second wait elapsed with normal active-process progress or whether suspension/host monitoring, delayed process scheduling or another issue intervened. Termination logged three original processes; prior PIDs no longer observed by Get-Process. Historical parent-chain enumeration was limited by local CIM access. No unrelated process touched.

Fresh independent desktop preflight passed. Both snapshots used separate copies of compiled classes and identical dependencies and test launcher. Baseline Controls source from exact git archive; candidate Controls and untracked test copied and hashed. Controls compiled separately into each isolated classpath. Same established instrumented ForeActionInvocation runner, adjusted only to select isolated classes. Initial preparation stderr-redirection failure was a PowerShell handling of a javac informational note, before any scenario execution; direct process streams resolved it. One run per snapshot, with monotonic deadline. Baseline child PID 13376 and runner PID 16052, exits 0/0 (0x00000000), elapsed 6432 ms. Candidate child PID 4008 and runner PID 4968, exits 0/0 (0x00000000), elapsed 5813 ms. Both ACT-004 PASS, no timeout, no unexpected stderr notification, only JavaFX startup/classpath warning. Both exited naturally; no forced cleanup in diagnostic.

Exact invocation from checkout: powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-004a1-row03-diagnostic/Compare.ps1. Evidence under target/bnd-004a1-row03-diagnostic: preflight, results.csv, raw streams, process observations, runner scripts, source/class/JDK/dependency hashes and evidence-sha256.csv (manifest hash ACEA06F7E2EFD97EF754D85742885FA3BA0A14F4E505C068B2F7A1E8E9686AAA). Prior RED remains untouched. Root cause UNKNOWN; no evidence of a traversal regression in these two isolated runs. Full gate and frozen group remain stopped.


## Reply BND-004A.1 final gate

**GREEN / LOCAL COMMIT / STOP for architect review.** Candidate f7bfda64e79589311f3b6e81f48d730858510d2c, sole parent 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b. Local migration/java25-correctness clean. Live production remains at parent. No production push. git diff --check passed. Exactly two files: Controls.java private logical traversal consolidation and ControlsTraversalSmoke.java. One capturing visitor per invocation, no per-node closure, list, wrapper or stream added. Existing public/protected javap identical. Baseline/candidate 13 assertions with identical traces and 46 capability assertions retained by matching source, diagnostic snapshot, classpath and compiled control hashes. The earlier offline compile evidence applies to these exact artifacts.

New independently preflighted full legacy matrix from row 01 passed 80/80, expected markers and natural JVM/runner 0/0 in each, no timeout, monotonic elapsed times and PID/streams saved. Row 03 ForeActionInvocation ACT-004 PASS in 5353 ms (JVM 1076, runner 4608). Original failed full gate and isolated diagnostic are preserved; original timeout root cause UNKNOWN. TextAreaContextMenuLifecycle has precisely two historical JavaFX Application Thread NullPointerExceptions with TextAreaSkin$ContentView.layoutChildren:1196 and TextArea.isWrapText; compared with published parent run stderr, complete stack payload from line 3 onward matches. No other monitored diagnostics. Separately preflighted frozen keys, key-edges, meta and bridge passed with unchanged isolated hashes and natural 0/0; external frozen WAIT also passed 0/0, child 7748 and runner 18036. No recompilation of frozen fixtures or Robot. Untested third-party and traversal mutation cases remain UNKNOWN.

Evidence in target/bnd-004a1-final (Gate.ps1, Full.ps1, Frozen.ps1, matrix.csv, each raw stdout/stderr, preflights, external.csv, dependency-artifacts.csv and evidence-sha256.csv). Prior focused/ABI evidence in target/bnd-004a1-validation; frozen raw streams under target/act-016-fixture/bnd004a1final-* and direct.csv. No later scope activated.

Complete git diff --no-ext-diff --binary --full-index parent candidate, SHA-256 583BC9493DA69BCC6D15785535FC38FA3E9DBFE9BA7A28BF49DB7D99D1B3BBF6.

```patch
diff --git a/src/main/java/ru/inversion/fx/form/controls/Controls.java b/src/main/java/ru/inversion/fx/form/controls/Controls.java
index 0dc35c1aa7be0fe4303cf7dbd4f2b70891699698..3877ab3d4024087e5613f5ea84c26bc669289e85 100644
--- a/src/main/java/ru/inversion/fx/form/controls/Controls.java
+++ b/src/main/java/ru/inversion/fx/form/controls/Controls.java
@@ -32,6 +32,7 @@ import java.time.LocalDate;
 import java.time.LocalDateTime;
 import java.time.LocalTime;
 import java.util.*;
+import java.util.function.Consumer;
 import java.util.function.Predicate;
 import java.util.stream.Stream;
 
@@ -639,63 +640,29 @@ public class Controls {
         }
     }
 
-    private static void helperGetListControlsInternal( List<Control> controlList, Node n, Predicate<Control> predicat ) {
-        if ( n instanceof ButtonBar || n instanceof Pane ) {
-        } else if ( n instanceof Control && predicat.test( (Control) n ) ) {
-            controlList.add( (Control) n );
-        }
-        if ( n instanceof SplitPane ) {
-            SplitPane pane = (SplitPane) n;
-            for (Node item : pane.getItems()) {
-                helperGetListControlsInternal( controlList, item, predicat );
-            }
-        } else if ( n instanceof TabPane ) {
-            ( (TabPane) n ).getTabs().forEach( ( Tab t ) -> {
-                helperGetListControlsInternal( controlList, t.getContent(), predicat );
-            } );
-        } else if ( n instanceof ScrollPane ) {
-            helperGetListControlsInternal( controlList, ( (ScrollPane) n ).getContent(), predicat );
-        } else if ( n instanceof TitledPane ) {
-            helperGetListControlsInternal( controlList, ( (TitledPane) n ).getContent(), predicat );
-        } else if ( n instanceof Parent && !( n instanceof JInvCalendar ) &&
-                !( n instanceof Spinner ) &&
-                !( n instanceof JInvXMLViewer ) &&
-                !( n instanceof JInvTable ) &&
-                !( n instanceof JInvTextField ) ) {
-            for (Node child : ((Parent) n).getChildrenUnmodifiable()) {
-                helperGetListControlsInternal( controlList, child, predicat );
-            }
-        }
-    }
-
-    private static void helperGetListNodeInternal( List<Node> nodeList, Node n, Predicate<Node> predicat,
-                                                   Predicate<Node> withinScope ) {
-        if ( n == null || !withinScope.test(n) ) {
+    private static void visitLogicalNodes(Node node, Predicate<Node> withinScope, Consumer<Node> visit) {
+        if (node == null || !withinScope.test(node)) {
             return;
         }
-        if ( predicat.test( n ) ) {
-            nodeList.add( n );
-        }
-        if ( n instanceof SplitPane ) {
-            SplitPane pane = (SplitPane) n;
-            for (Node item : pane.getItems()) {
-                helperGetListNodeInternal( nodeList, item, predicat, withinScope );
+        visit.accept(node);
+
+        if (node instanceof SplitPane pane) {
+            for (Node child : pane.getItems()) {
+                visitLogicalNodes(child, withinScope, visit);
+            }
+        } else if (node instanceof TabPane pane) {
+            for (Tab tab : pane.getTabs()) {
+                visitLogicalNodes(tab.getContent(), withinScope, visit);
             }
-        } else if ( n instanceof TabPane ) {
-            ( (TabPane) n ).getTabs().forEach( ( Tab t ) -> {
-                helperGetListNodeInternal( nodeList, t.getContent(), predicat, withinScope );
-            } );
-        } else if ( n instanceof ScrollPane ) {
-            helperGetListNodeInternal( nodeList, ( (ScrollPane) n ).getContent(), predicat, withinScope );
-        } else if ( n instanceof TitledPane ) {
-            helperGetListNodeInternal( nodeList, ( (TitledPane) n ).getContent(), predicat, withinScope );
-        } else if ( n instanceof Parent && !( n instanceof JInvCalendar ) &&
-                !( n instanceof Spinner ) &&
-                !( n instanceof JInvXMLViewer ) &&
-                !( n instanceof JInvTable ) &&
-                !( n instanceof JInvTextField ) ) {
-            for (Node child : ((Parent) n).getChildrenUnmodifiable()) {
-                helperGetListNodeInternal( nodeList, child, predicat, withinScope );
+        } else if (node instanceof ScrollPane pane) {
+            visitLogicalNodes(pane.getContent(), withinScope, visit);
+        } else if (node instanceof TitledPane pane) {
+            visitLogicalNodes(pane.getContent(), withinScope, visit);
+        } else if (node instanceof Parent parent && !(node instanceof JInvCalendar) &&
+                !(node instanceof Spinner) && !(node instanceof JInvXMLViewer) &&
+                !(node instanceof JInvTable) && !(node instanceof JInvTextField)) {
+            for (Node child : parent.getChildrenUnmodifiable()) {
+                visitLogicalNodes(child, withinScope, visit);
             }
         }
     }
@@ -708,9 +675,12 @@ public class Controls {
      */
     public static List<Control> getControlList( Parent parent, Predicate<Control> predicat ) {
         List<Control> controlList = new ArrayList<>();
-        helperGetListControlsInternal( controlList, parent, predicat == null ? c -> {
-            return true;
-        } : predicat );
+        visitLogicalNodes(parent, node -> true, node -> {
+            if (node instanceof Control control && !(control instanceof ButtonBar) &&
+                    (predicat == null || predicat.test(control))) {
+                controlList.add(control);
+            }
+        });
         return controlList;
     }
 
@@ -736,9 +706,11 @@ public class Controls {
     /** Excludes entire subtrees outside the supplied traversal scope. */
     public static List<Node> getNodeList(Parent parent, Predicate<Node> predicat, Predicate<Node> withinScope) {
         List<Node> controlList = new ArrayList<>();
-        helperGetListNodeInternal( controlList, parent, predicat == null ? c -> {
-            return true;
-        } : predicat, withinScope );
+        visitLogicalNodes(parent, withinScope, node -> {
+            if (predicat == null || predicat.test(node)) {
+                controlList.add(node);
+            }
+        });
         return controlList;
     }
 
diff --git a/src/test/probes/gui/ControlsTraversalSmoke.java b/src/test/probes/gui/ControlsTraversalSmoke.java
new file mode 100644
index 0000000000000000000000000000000000000000..36e8869ad8066668ad77795223da8cd7aed8e8e2
--- /dev/null
+++ b/src/test/probes/gui/ControlsTraversalSmoke.java
@@ -0,0 +1,102 @@
+import javafx.application.Platform;
+import javafx.scene.Node;
+import javafx.scene.control.*;
+import javafx.scene.control.skin.TextFieldSkin;
+import javafx.scene.layout.VBox;
+import ru.inversion.fx.form.controls.Controls;
+import ru.inversion.fx.form.controls.JInvTextField;
+
+import java.util.ArrayList;
+import java.util.List;
+import java.util.concurrent.FutureTask;
+import java.util.concurrent.TimeUnit;
+import java.util.concurrent.atomic.AtomicReference;
+import java.util.function.Predicate;
+
+public final class ControlsTraversalSmoke {
+    private static int assertions;
+
+    private static <T extends Node> T named(T node, String id) {
+        node.setId(id);
+        return node;
+    }
+
+    private static List<String> names(List<? extends Node> nodes) {
+        return nodes.stream().map(Node::getId).toList();
+    }
+
+    private static void check(String caseName, List<? extends Node> actual, Node... expected) {
+        if (!actual.equals(List.of(expected))) {
+            throw new AssertionError(caseName + " actual=" + names(actual) + " expected=" + names(List.of(expected)));
+        }
+        assertions++;
+        System.out.println(caseName + " " + names(actual));
+    }
+
+    private static void exercise() {
+        var field = named(new JInvTextField(), "editor");
+        field.setSkin(new TextFieldSkin(field));
+        var hidden = named(new Button(), "hidden");
+        var tabs = named(new TabPane(new Tab("first", field), new Tab("hidden", hidden), new Tab("empty")), "tabs");
+        var leaf = named(new Button(), "leaf");
+        var scroll = named(new ScrollPane(leaf), "scroll");
+        var empty = named(new ScrollPane(), "empty-scroll");
+        var split = named(new SplitPane(scroll, empty), "split");
+        var titled = named(new TitledPane("title", split), "titled");
+        var boundary = named(new VBox(titled), "nested-scope");
+        var bar = named(new ButtonBar(), "bar");
+        var root = named(new VBox(tabs, boundary, bar), "root");
+
+        check("default controls", Controls.getControlList(root, null), tabs, field, hidden, titled, split, scroll, leaf, empty);
+        check("default nodes", Controls.getNodeList(root, null), root, tabs, field, hidden, boundary, titled, split, scroll, leaf, empty, bar);
+        check("accepted control root", Controls.getControlList(field, null), field);
+        check("excluded control root", Controls.getControlList(bar, null));
+        check("node root admission", Controls.getNodeList(bar, null), bar);
+        check("null control root", Controls.getControlList(null, control -> { throw new AssertionError(); }));
+        check("null node root", Controls.getNodeList(null, node -> { throw new AssertionError(); }));
+
+        var events = new ArrayList<Node>();
+        Predicate<Node> scope = node -> { events.add(node); return node != boundary; };
+        Predicate<Node> select = node -> { events.add(node); return node != tabs; };
+        check("scoped nodes", Controls.getNodeList(root, select, scope), root, field, hidden, bar);
+        check("scope then selection trace", events, root, root, tabs, tabs, field, field, hidden, hidden, boundary, bar, bar);
+        events.clear();
+        check("control select", Controls.getControlList(root, control -> { events.add(control); return control == hidden; }), hidden);
+        check("control predicate trace", events, tabs, field, hidden, titled, split, scroll, leaf, empty);
+
+        var nestedRoot = named(new VBox(named(new Label(), "nested-leaf")), "nested-root");
+        var added = named(new Button(), "added");
+        var mutable = named(new VBox(), "mutable");
+        check("reentrant mutation before child dispatch", Controls.getNodeList(mutable, node -> {
+            if (node == mutable) {
+                check("reentrant result", Controls.getNodeList(nestedRoot, null), nestedRoot, nestedRoot.getChildren().getFirst());
+                mutable.getChildren().add(added);
+            }
+            return true;
+        }), mutable, added);
+    }
+
+    public static void main(String[] args) throws Exception {
+        var error = new AtomicReference<Throwable>();
+        var previous = Thread.getDefaultUncaughtExceptionHandler();
+        Thread.setDefaultUncaughtExceptionHandler((thread, failure) -> {
+            error.compareAndSet(null, failure);
+            failure.printStackTrace();
+        });
+        var task = new FutureTask<Void>(() -> {
+            exercise();
+            return null;
+        });
+        try {
+            Platform.startup(() -> Platform.runLater(task));
+            task.get(15, TimeUnit.SECONDS);
+            if (error.get() != null) {
+                throw new AssertionError(error.get());
+            }
+            System.out.println("BND-004A.1 PASS assertions=" + assertions);
+        } finally {
+            Platform.exit();
+            Thread.setDefaultUncaughtExceptionHandler(previous);
+        }
+    }
+}
```


## Reply BND-004A.1 publication

**PUBLISHED.** Reviewed f7bfda64e79589311f3b6e81f48d730858510d2c, sole parent 48d4f0e5d46137e0959e6484c901c33e4c2e9b0b. Verified clean checkout, live parent, patch SHA-256 583BC9493DA69BCC6D15785535FC38FA3E9DBFE9BA7A28BF49DB7D99D1B3BBF6 and clean diff --check. Published exact candidate by ordinary fast-forward, verified live SHA. No test rerun for this publication.

## Reply BND-005

**PARTIAL / STOP at first unexpected fixture result.** Clean baseline f7bfda64e79589311f3b6e81f48d730858510d2c verified local/live. No Binder changes or later stage commenced. The bounded javafx.base Ownership probe passed the initial model-to-editor projection check; its next assertion expected one unbind after a duplicate bind of the identical pair to remove propagation. The assertion failed. The fixture logs no actual state for that assertion, so this result rejects the assumed state and cannot establish exact link count, direction of remaining propagation, or ownership. Child PID 18616 exit 1 (0x00000001), runner PID 15104 exit 1, no timeout or PASS, 23:58:35.671 to 23:58:36.013 +03. No retry. Further cases, including foreign different pair, bound endpoint and listener failure, were not reached. Exact command: powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-ownership/Run.ps1 Ownership. Raw source, streams, status and hashes in target/bnd-005-ownership.

Source findings: Binder invokes the initial property link before descriptor/validation registration; plain text uses TFSCnv and may generate LOV before connectValidMan. Ordinary DatePicker additionally adds an anonymous invalidation listener. connectValidMan adds a required-state listener plus descriptor validators, while ValidMan registers control change and focus listeners and tracks required state at control level. Existing controller initialization consumes Binder.bind and does not hand it a per-registration token. A JavaFX pair alone supplies no public ownership query, and tracking the pair locally does not grant ownership of foreign links or validation registrations. Proposed next isolated experiment after release: snapshot actual values in both directions at each bind/unbind step, use one-before/two-after controls, and diagnose duplicate effects before asserting a lifecycle. For production, identify a proven exclusive owner or explicit owned-registration boundary first; defer public route switching until owned rollback/detach and existing projection semantics can be demonstrated. No compatibility decision or general lifecycle claim. BND-006 and the extended later stages remain stopped at this gate.


## Reply BND-005 continuation (0009a7d)

**CHARACTERIZED / STOP on ownership and registration contract.** Exact clean f7bfda64e79589311f3b6e81f48d730858510d2c local and live origin. Original RED preserved. Headless observation-first probe used independent SimpleStringProperty pairs and recorded both values and callback counts. One bind then one unbind disconnected both directions. Two identical binds then one unbind preserved propagation both directions; the second disconnected both. Exact different-pair detach preserved other pair, and removing one editor preserved another editor of the same model. A unidirectionally bound receiver rejected attachment without losing its existing link. Distinct peer attachment initially propagated the third peer's value through the existing link. Reentrant update ended a=input and b=nested; no generic synchronization claim.

Initial listener failure was delivered to the uncaught handler at the explicit injected boundary, while projection and link installation completed. String converter rejection of bad left raw text bad and nullable Integer model null; JavaFX logged the expected NumberFormatException. Original broad runner retained exit 1 for that diagnostic, child PID 18280 exit 0 (0x00000000), runner PID 10208, seven assertions and marker, no timeout, 00:03:29.049–00:03:31.145 +03. Post-run scoped review verifies exact injected event was sole stderr exception. No rerun or relabeling of runner as GREEN. Command powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-continuation-0009a7d/Run.ps1 OwnershipObserved. Raw artifacts and SHA-256 manifests there.

Design blocker: observed duplicate bind/unbind multiplicity does not give public JavaFX acquisition token, ownership query, or a guarantee which registration was removed. Per-pair storage alone cannot establish exclusive ownership. Binder binds before LOV/metadata/ValidMan, accumulates per-control failures and proceeds with other controls. Required registrations and removals are control-wide, binder required listener is anonymous, ValidMan installs change/focus behavior, and no existing per-attachment retirement/rollback token connects these effects to controller close. Initial writes can reach other peers, and listener failure can be reported outside bind's exception return. A local core switching existing public routes with detachable records could silently alter duplicate/partial behavior or remove foreign effects. Mapped routes can create equivalent lifecycle risks and the extended sequence requires compatible Stage 1 first.

Decision requested for future production work: authorize an explicit exclusive internal controller-managed route opt-in with known endpoints and owner, separate from legacy public Binder entry semantics. Define exact per-registration Required/validator/listener ownership and release at existing controller retirement, including whether legacy partial install must be retained. For the first slice limit to one eligible direct route with proven exclusivity and test foreign pairs, same-field peers, partial registration, and close before broader routing. Keep legacy TFSCnv, mapped routes and external attachments unchanged until ownership is proven. No production code/commit/push or BND-006 gates. External behavior, arbitrary callback rollback and retention not established.


## Reply BND-005 managed enrollment review (f30941f)

**STOP / production enrollment decision needed.** Exact clean local/live f7bfda64e79589311f3b6e81f48d730858510d2c on migration/java25-correctness. Exclusive managed pair contract accepted as sufficient. The remaining issue is where that contract is actually established for a live form, and how to release only its registrations. No repeat of duplicate-pair experiment, no production edits or commit.

Source review: the production Binder.bind call at AbstractBaseController.java:1565 is the protected base bindControls path. It accepts the generic getBindingFilter traversal plus whatever IFXEntity the form returns, after label setup. A call originating in the controller is not evidence that the actual supplied properties have never been linked by subclass/application code. No explicit enrollment or fresh-property guarantee was found in that path. The tracked main source search found no specific JInvIntegerField FXML form to enroll; Controls constructs that type dynamically by metadata. Choosing by exact control class, fieldName, or the fact of being a controller call would silently impose the new precondition on pre-existing callers.

The typed route at Binder.java:101–112 attaches first, then gets TaskContext/generates LOV, then gets descriptor/connects ValidMan. Even no Required/LOV metadata does not make the current route effect-free: connectValidMan adds a RequiredState listener, independent of whether the current descriptor is required. ValidMan has control-level Required mutation and shared focus/change listeners, and its removal API does not identify the owner of Required registration. The existing close path provides a potential lifecycle hook (AbstractBaseController.java:2003–2058), but no Binder attachment enrollment or registration identity currently flows there. These issues affect only switching routes into managed lifecycle; existing legacy routes remain intact. No standalone tracking class was added without a live authorized caller. BND-006 stages depend on a compatible Stage 1 and were not started.

Smallest production proposal: name one explicitly controlled application form/endpoint with a fresh or otherwise exclusive pair and nominate its initialization caller as the managed entry. If that caller lives outside this repository, approve an additive opt-in integration point or supply an in-repository live form. Use exact editor/model property identities and only attach at that entry. Keep ordinary public Binder.bind behavior. Limit the first slice to a form where LOV and Required/validation registration ownership can be verified independently, or separately approve ownership accounting in ValidMan/ReqValidator before migrating a route with shared Required state. On failure release only demonstrably acquired effects and test consumer retirement, partial registration and unrelated peer preservation before expanding. No public contract change inferred from the approved pair precondition.

Source evidence and hashes: target/bnd-005-enrollment-review. No runtime probe or regression gate was necessary to confirm the missing enrollment/ownership connection. Original RED and characterized JavaFX results are preserved under target/bnd-005-ownership and target/bnd-005-continuation-0009a7d. External consumer uses remain UNKNOWN.


## Reply BND-005 managed direct slice (36ae93d)

**IMPLEMENTED locally / PARTIAL / STOP at independent desktop preflight.** Local HEAD and live production f7bfda64e79589311f3b6e81f48d730858510d2c. Baseline started clean. Four modified production files (AbstractBaseController, Binder, ValidMan, ReqValidator) and new ManagedBinderSmoke are uncommitted. No production push, BND-006 or later scope.

Production: additive protected isManagedBindingEnabled default false. Existing controller binding selects form-scoped managed state only on opt-in, while existing Binder public entry retains legacy route and partial-install handling. Managed typed endpoint checks actual writable pair identity, leaves LOV/pattern routes legacy, keeps exact pair and owner per attached control, makes same-pair repeat idempotent, detaches or rebinds using captured properties, attempts restore on failed replacement, and retires links at existing synchronous close-resource entry before async cleanup. No duplicate observable or global map. ValidMan exposes two narrow cross-package hooks for Binder-owned Required and exact validator registrations. ReqValidator keeps a lazily allocated Binder contribution separate from application membership. Shared validation behavior remains with ValidMan. There is one lazy owner reference on a controller and one record per attached control plus owned Required/validator effects; no measured allocation or retained heap claim. Legacy TFSCnv, mapped routes, adapter and ListView unchanged.

Offline test-compile passed, diff --check passed. Before/after javap shows no removed public/protected descriptors, Binder public surface unchanged, only declared opt-in and validation hooks added. First focused fixture errored before the managed entry: default preference service tried to load DB-backed preferences. Raw exit 1/1 preserved. Fixture was corrected to reuse the established offline preference override. Focused no-Stage production-path fixture then passed 10 assertions with actual opted-in controller/FXEntity/ValidMan: injected RequiredState lookup failure after link installation was reported and owned pair released; initial external callback effects remained; foreign peer retained; projection, two editors, repeat, rebind, detach and independent validator retention passed. Child 15684, runner 3044, natural exits 0/0, no timeout. Capability 46 and traversal 13 passed. The FXML retirement case compiled but was not executed. Complete mixed Required release-order, decorated visual state, reentrant retirement and unknown external consumers are not proven.

Fresh preflight and full 80-mode gate passed 80/80, natural child and runner 0/0, no timeout. Run 10's two historical TextAreaSkin stack payloads match parent exactly from line 3 onward. No new monitored diagnostics. Then independent frozen preflight did not obtain focus (shown=true, focused=false, 127 pulses, desktop suitable=false), child PID 6200 exit 0, runner PID 12660 exit 0, no timeout. Preflight semantic failure blocks frozen executions, external WAIT and later shown retirement gate. No retry and no commit. Overall gate exit 1. Preserve code and evidence for release.

Evidence: target/bnd-005-managed, source and dependency manifests, working-production.patch, offline build logs, focused groups, ABI snapshots, matrix.csv, raw streams, gate.status and frozen-preflight.log. No main or dependency edits.


## Reply BND-005 desktop release and retirement continuation

**PARTIAL / STOP at shown retirement JVM shutdown timeout.** Exact local HEAD/live production f7bfda64e79589311f3b6e81f48d730858510d2c. Checked retained source hashes and exact production patch hash, no production source changes. Existing 80/80 gate retained, no rerun. Candidate remains uncommitted. No later stages.

Fresh independent desktop preflight was suitable. Frozen keys/key-edges/meta/bridge passed with unchanged isolated hashes, natural child/runner 0/0, no recompilation. External WAIT passed naturally 0/0, child PID 4264 and runner PID 6772, no timeout. Artifacts are target/bnd-005-managed/resume-frozen.log, resume-frozen-preflight*, external.csv and target/act-016-fixture/bnd005resume-* plus direct.csv.

Separate retirement desktop preflight succeeded. First shown fixture (child 17944, runner 5444, exits 1/1, no timeout) incorrectly read the form before FXFormLauncher invoked its controller callback. Retained source and streams; corrected fixture only to wait a later FX turn, consistent with the established form fixture. Fresh separate preflight before the corrected shown fixture also succeeded. All 13 assertions printed, including actual FXML opt-in binding, close callback without reported error and editor unchanged after a post-close model write. The child then failed to terminate naturally within 35 seconds even with the explicit PASS marker. Runner PID 10724, child PID 5000, forced exit -1 (0xFFFFFFFF), outer 1, Timeout=True, Marker=True, 00:38:40.581–00:39:15.631 +03. No unexpected listener diagnostic in stderr. Exact shutdown cause UNKNOWN. No rerun or workaround. As required, applied STOP without commit or beginning BND-006.

Exact invocation powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-managed/CloseAfterCallback.ps1. Source before/after and raw statuses in close and close-after-callback, with preflight, SHA-256 manifest resume-evidence-sha256.csv and preserved prior RED. Asserted retirement behavior is scoped evidence, not a clean execution gate.


## Reply BND-005 functional gate and local commit

FUNCTIONAL GATES PASSED / RETIREMENT SHUTDOWN DEFERRED. Local commit 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0, sole parent f7bfda64e79589311f3b6e81f48d730858510d2c. Production not pushed. Exact production patch unchanged. Mixed Required release in both orders and same-instance validator registration ownership passed. Child PID 13020, runner 18928, 15 assertions, natural exits 0/0, no timeout. Retained 80/80, offline compilation, ABI, capability/traversal and frozen/WAIT results.

Deferred ThreadPoolManager investigation: shown retirement assertions 13 and marker, child 5000 forced -1, runner 10724 exit 1, timeout true. Root cause UNKNOWN. No rerun. Evidence target/bnd-005-managed/close-after-callback and managed-mixed-direct. Complete patch kept locally in target/bnd-005-managed/complete-local.patch, SHA-256 6E74DEB414756B50C387F8C764BF04BEDDE14301F9A555D28D1E24C0E274A3F8. Automatic approval rejected full source-patch export to mailbox, so this Reply carries results only.


## Reply BND-006A incremental

Local compatible slice 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a, sole parent 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0. Private mapped listener hookup shared by JInvComboBox/JInvChoiceBox, with forward handlers preserving current valueFactory lookup, mapped display/key distinction, mapper-null differences, projection and existing ValidMan order. ListView and RadioGroup unchanged. Offline compile, javap Binder public/protected surface exact, diff check and targeted preflight/4 modes (DataBinding, ComboReadOnly, BinderChoiceNull, ChoiceNonNullSet), child/outer 0/0. Raw target/bnd-006a-selection. Patch local at complete-local.patch SHA-256 C679A0F20FE967C40AC2CAFD8D76F61F43DA45B90CFAAF63B9F625B68E00A0AE. Managed mapped detach/rebind not yet covered and no legacy cutover. No push.

## Reply BND-006B incremental

Local exception-safe navigation guard slice 022115bbdb79529b4d0b9c16058b0058b76d87c2, sole parent 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a. DSComboBoxAdapter restores prior guard in finally, matching exception safety of the existing ChoiceBox guard. Offline compile and focused no-Stage adapter fixture passed two assertions (injected exact callback error and subsequent DataSet navigation), child 9668 and runner 6288 natural 0/0. Actual installed ArrayDataSet duplicate navigation listener trial observed deliveries 1/0/0 after two adds, one remove, two removes; external IDataSet effects and row listener multiplicity not inferred. No removal of duplicate registrations, no new adapter detach contract, no JInvCommon change. Raw target/bnd-006b-dataset. Patch local at complete-local.patch SHA-256 D3AB8CF9A575A8C2A2FFD748C845ED4787C3100C8CA788FDB22FC2D46487E13A. Cumulative gate in progress for BND-006C. No push.


## Reply BND-006C cumulative gate / STOP

**PARTIAL / STOP at independent frozen desktop preflight.** Live production f7bfda64e79589311f3b6e81f48d730858510d2c. Local clean commits 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 (BND-005), 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a (BND-006A), 022115bbdb79529b4d0b9c16058b0058b76d87c2 (BND-006B), each the child of the preceding. Local HEAD at 022115b with only Binder.java and ManagedBinderSmoke.java modified (BND-006C), no commit or production push for that last slice.

Managed direct only: a successful opt-in controller bind snapshot prunes owned links for controls no longer in the traversal. Identity comparison, no per-control observable; temporary removal list allocated only if controls are absent. Focused real controller/FXEntity completed 17 assertions, child PID 11600 and runner 17536, natural exits 0/0. Includes removing one editor, model change while detached and reattachment projection. Earlier same fixture failed when a leftover unbound legacy field requested a real TaskContext, raw logs retained; offline fixture override corrected before final pass. No runtime proof on cumulative candidate of shown close beyond earlier BND-005 scoped functional retirement and deferred JVM shutdown. No shutdown test rerun.

Offline compile, diff check, cumulative javap: Binder, DSComboBoxAdapter and ReqValidator public/protected surfaces unchanged, approved AbstractBaseController/ValidMan additions only. Capability 46, traversal 13, adapter recovery 2, fresh complete 80/80 GUI matrix from row 01, all natural exits 0/0 and no timeouts. The only monitored diagnostics are the two historical TextAreaSkin NPEs, entire stack payload exact match to parent from stderr line 3 onward. Separately preflighted frozen group failed semantic desktop check before any frozen fixture (runner PID 7380, child 2656, exits 0/0, no timeout; shown=true focused=false, 124 pulses, desktop suitable=false). No cumulative frozen/WAIT rerun, overall pipeline exit 1 and STOP. Prior BND-005 frozen/WAIT passes are preserved and not substituted for this cumulative gate.

Managed mapped links, replacement/close of DataSet adapters, duplicate listener removal across unknown external IDataSet implementations, and legacy ListView migration remain deferred. RadioGroup and legacy ListView routing unchanged. Research-only next-package.md records CTRL-201 and FP-014 proposed route, including unresolved conversion, snapshot/DAO and calculator recovery. No source changes to those modules/later tasks. Deferred exact retirement shutdown from prior Reply remains open.

Evidence target/bnd-006c-lifecycle: build, ABI, managed-offline, capability/traversal/combo statuses, matrix, both preflights, streams, gate.status, next-package.md, working-local.patch and cumulative-local.patch with hashes in evidence-sha256.csv. Full source patch remains local after automatic review rejected mailbox export; the report contains evidence only.
