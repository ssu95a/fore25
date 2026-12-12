[CmdletBinding()]
param(
    [switch] $ActionKeyUnified,
    [switch] $ActionMapMarkView,
    [switch] $ActionKeyContext,
    [switch] $ActionMapAdapters,
    [switch] $ActionMapController,
    [switch] $ActionMapCore,
    [switch] $ActionWaitOwnership,
    [switch] $AlertsFacade,
    [switch] $AlertsCheckbox,
    [switch] $AlertsLayout,
    [switch] $AlertsLifecycle,
    [switch] $AlertsKeyboard,
    [switch] $AlertsMaker,
    [switch] $TableAdapterRowRefreshClose,
    [switch] $TableAdapterBulkMarkClose,
    [switch] $TableAdapterBulkMarkErrorDelivery,
    [switch] $TableAdapterSearchMissDelivery,
    [switch] $TableAdapterSearchWorkerClose,
    [switch] $TableAdapterBulkWorkerClose,
    [switch] $CurrencyLovDelayedCompletion,
    [switch] $TableAdapterSearchListener,
    [switch] $TextAreaToolbarOwnership,
    [switch] $TableEditRowIdentity,
    [switch] $TableAdapterBulkClose,
    [switch] $TableAdapterQueuedClose,
    [switch] $TextFieldLovDelayedCompletion,
    [switch] $TableAdapterPagingClose,
    [switch] $TextAreaLovDelayedCompletion,
    [switch] $ExternalLovReadOnly,
    [switch] $WrapButtonOwnership,
    [switch] $TabPaneSkinListeners,
    [switch] $TextAreaSkinDisposal,
    [switch] $ValidatorSubchanges,
    [switch] $TableAdapterClose,
    [switch] $TextAreaLovLifecycle,
    [switch] $ActionSecurityAdmission,
    [switch] $LegacyActionFacade,
    [switch] $ForeActionInvocation,
    [switch] $ForeActionModel,
    [switch] $FEButtonConstruction,
    [switch] $TextFieldInnerButtonOwnership,
    [switch] $ButtonTargetAssociation,
    [switch] $FEActionDelegation,
    [switch] $TextAreaContextMenuLifecycle,
    [switch] $TextFieldContextMenuLifecycle,
    [switch] $TextFieldSkinDisposal,
    [switch] $LovBindingInterleaving,
    [switch] $BoundLovSetter,
    [switch] $WrapButtonDeferred,
    [switch] $Editors,
    [switch] $TableEditing,
    [switch] $TableCancel,
    [switch] $EditorReentry,
    [switch] $DataBinding,
    [switch] $FormLifecycle,
    [switch] $FormCancel,
    [switch] $SceneKeyLookup,
    [switch] $LovListenerLifecycle,
    [switch] $LovDefaultValidation,
    [switch] $LovIntegration,
    [switch] $SingletonCloseVeto,
    [switch] $SingletonLifecycleMatrix,
    [switch] $ValidatorScopedUnbind,
    [switch] $ValidatorMultiControl,
    [switch] $TextFields,
    [switch] $ValueFields,
    [switch] $ValueLifecycle,
    [switch] $MoneyDecimal,
    [switch] $DatePickerBinding,
    [switch] $NodeTraversal,
    [switch] $RadioReadOnly,
    [switch] $ComboReadOnly,
    [switch] $CheckBoxReadOnly,
    [switch] $ValueChangedFlag,
    [switch] $ControlsFollowup,
    [switch] $ChoiceAdapter,
    [switch] $BinderChoiceNull,
    [switch] $ChoiceNullLookup,
    [switch] $ChoiceNonNullSet,
    [switch] $RobotInput,
    [ValidateNotNullOrEmpty()]
    [string] $SettingsFile
)

$probeParameters = $MyInvocation.MyCommand.Parameters
# Count only explicitly enabled probe switches, excluding common parameters.
$selectors = @($PSBoundParameters.Keys | Where-Object {
    $_ -ne 'RobotInput' -and $PSBoundParameters[$_] -and
    $probeParameters[$_].ParameterType -eq [switch] -and
    $_ -notin [System.Management.Automation.PSCmdlet]::CommonParameters
})
if ($selectors.Count -gt 1) { throw 'Choose at most one probe selector' }
if ($RobotInput -and !($RadioReadOnly -or $ComboReadOnly -or $CheckBoxReadOnly)) {
    throw 'RobotInput requires RadioReadOnly, ComboReadOnly or CheckBoxReadOnly'
}

$probeId = 'GUI-001'
$probeClass = 'LegacyGuiSmoke'
$probeArgs = @()
if ($ActionKeyUnified) {
    $probeId = 'ACT-016'
    $probeClass = 'ActionKeyUnifiedSmoke'
} elseif ($ActionMapMarkView) {
    $probeId = 'ACT-017'
    $probeClass = 'ActionMapMarkViewSmoke'
} elseif ($ActionKeyContext) {
    $probeId = 'ACT-015'
    $probeClass = 'ActionKeyContextSmoke'
} elseif ($ActionMapAdapters) {
    $probeId = 'ACT-014'
    $probeClass = 'ActionMapAdaptersSmoke'
} elseif ($ActionMapController) {
    $probeId = 'ACT-013'
    $probeClass = 'SingletonCloseVetoSmoke'
    $probeArgs = @('action-map')
} elseif ($ActionMapCore) {
    $probeId = 'ACT-012'
    $probeClass = 'ActionMapCoreSmoke'
} elseif ($ActionWaitOwnership) {
    $probeId = 'ACT-007A'
    $probeClass = 'ActionWaitOwnershipSmoke'
} elseif ($AlertsFacade) {
    $probeId = 'ALERT-007'
    $probeClass = 'AlertsFacadeSmoke'
} elseif ($AlertsCheckbox) {
    $probeId = 'ALERT-006'
    $probeClass = 'AlertsCheckboxSmoke'
} elseif ($AlertsLayout) {
    $probeId = 'ALERT-005'
    $probeClass = 'AlertsLayoutSmoke'
} elseif ($AlertsLifecycle) {
    $probeId = 'ALERT-004'
    $probeClass = 'AlertsLifecycleSmoke'
} elseif ($AlertsKeyboard) {
    $probeId = 'ALERT-003'
    $probeClass = 'AlertsKeyboardSmoke'
} elseif ($AlertsMaker) {
    $probeId = 'ALERT-002'
    $probeClass = 'AlertsMakerSmoke'
} elseif ($TextAreaToolbarOwnership) {
    $probeId = 'CTRL-066'
    $probeClass = 'TextAreaToolbarOwnershipSmoke'
} elseif ($TableEditRowIdentity) {
    $probeId = 'CTRL-075'
    $probeClass = 'TableEditRowIdentitySmoke'
} elseif ($TableAdapterBulkMarkErrorDelivery) {
    $probeId = 'CTRL-104'
    $probeClass = 'TableAdapterBulkMarkErrorDeliverySmoke'
} elseif ($TableAdapterBulkMarkClose) {
    $probeId = 'CTRL-105'
    $probeClass = 'TableAdapterBulkMarkErrorDeliverySmoke'
    $probeArgs = @('close')
} elseif ($TableAdapterRowRefreshClose) {
    $probeId = 'CTRL-106'
    $probeClass = 'TableAdapterRowRefreshCloseSmoke'
} elseif ($TableAdapterSearchMissDelivery) {
    $probeId = 'CTRL-098'
    $probeClass = 'TableAdapterSearchMissDeliverySmoke'
} elseif ($TableAdapterSearchWorkerClose) {
    $probeId = 'CTRL-093'
    $probeClass = 'TableAdapterSearchWorkerCloseSmoke'
} elseif ($TableAdapterSearchListener) {
    $probeId = 'CTRL-081'
    $probeClass = 'TableAdapterSearchListenerSmoke'
} elseif ($TableAdapterBulkWorkerClose) {
    $probeId = 'CTRL-092'
    $probeClass = 'TableAdapterBulkWorkerCloseSmoke'
} elseif ($TableAdapterBulkClose) {
    $probeId = 'CTRL-076'
    $probeClass = 'TableAdapterBulkCloseSmoke'
} elseif ($TableAdapterQueuedClose) {
    $probeId = 'CTRL-077'
    $probeClass = 'TableAdapterQueuedCloseSmoke'
} elseif ($CurrencyLovDelayedCompletion) {
    $probeId = 'CTRL-091'
    $probeClass = 'CurrencyLovDelayedCompletionSmoke'
} elseif ($TextFieldLovDelayedCompletion) {
    $probeId = 'CTRL-078'
    $probeClass = 'TextFieldLovDelayedCompletionSmoke'
} elseif ($TableAdapterPagingClose) {
    $probeId = 'CTRL-065'
    $probeClass = 'TableAdapterPagingCloseSmoke'
} elseif ($TextAreaLovDelayedCompletion) {
    $probeId = 'CTRL-062'
    $probeClass = 'TextAreaLovDelayedCompletionSmoke'
} elseif ($ExternalLovReadOnly) {
    $probeId = 'CTRL-061'
    $probeClass = 'ExternalLovReadOnlySmoke'
} elseif ($WrapButtonOwnership) {
    $probeId = 'CTRL-055'
    $probeClass = 'WrapButtonOwnershipSmoke'
} elseif ($TabPaneSkinListeners) {
    $probeId = 'CTRL-054'
    $probeClass = 'TabPaneSkinListenersSmoke'
} elseif ($TextAreaSkinDisposal) {
    $probeId = 'CTRL-053'
    $probeClass = 'TextAreaSkinDisposalSmoke'
} elseif ($ValidatorSubchanges) {
    $probeId = 'CTRL-052'
    $probeClass = 'ValidatorSubchangesSmoke'
} elseif ($TableAdapterClose) {
    $probeId = 'CTRL-051'
    $probeClass = 'TableAdapterCloseSmoke'
} elseif ($TextAreaLovLifecycle) {
    $probeId = 'CTRL-050'
    $probeClass = 'TextAreaLovLifecycleSmoke'
} elseif ($ActionSecurityAdmission) {
    $probeId = 'ACT-006'
    $probeClass = 'ActionSecurityAdmissionSmoke'
} elseif ($LegacyActionFacade) {
    $probeId = 'ACT-005'
    $probeClass = 'LegacyActionFacadeSmoke'
} elseif ($ForeActionInvocation) {
    $probeId = 'ACT-004'
    $probeClass = 'ForeActionInvocationSmoke'
} elseif ($ForeActionModel) {
    $probeId = 'ACT-003'
    $probeClass = 'ForeActionModelSmoke'
} elseif ($FEButtonConstruction) {
    $probeId = 'ARCH-006'
    $probeClass = 'FEButtonConstructionSmoke'
} elseif ($TextFieldInnerButtonOwnership) {
    $probeId = 'ARCH-003'
    $probeClass = 'TextFieldInnerButtonOwnershipSmoke'
} elseif ($ButtonTargetAssociation) {
    $probeId = 'ARCH-002'
    $probeClass = 'ru.inversion.fx.form.controls.ButtonTargetAssociationSmoke'
} elseif ($FEActionDelegation) {
    $probeId = 'ARCH-001'
    $probeClass = 'FEActionDelegationSmoke'
} elseif ($TextAreaContextMenuLifecycle) {
    $probeId = 'PERF-015'
    $probeClass = 'TextAreaContextMenuLifecycleSmoke'
} elseif ($TextFieldContextMenuLifecycle) {
    $probeId = 'PERF-014'
    $probeClass = 'TextFieldContextMenuLifecycleSmoke'
} elseif ($TextFieldSkinDisposal) {
    $probeId = 'CTRL-049'
    $probeClass = 'TextFieldSkinDisposalSmoke'
} elseif ($LovBindingInterleaving) {
    $probeId = 'CTRL-045'
    $probeClass = 'LovBindingInterleavingSmoke'
} elseif ($BoundLovSetter) {
    $probeId = 'CTRL-044'
    $probeClass = 'BoundLovSetterAtomicitySmoke'
} elseif ($WrapButtonDeferred) {
    $probeId = 'CTRL-043'
    $probeClass = 'WrapButtonDeferredBindingSmoke'
} elseif ($Editors) {
    $probeId = 'GUI-004'
    $probeClass = 'LegacyEditorsSmoke'
} elseif ($TableEditing) {
    $probeId = 'GUI-005'
    $probeClass = 'LegacyTableEditingSmoke'
} elseif ($TableCancel) {
    $probeId = 'GUI-006'
    $probeClass = 'LegacyTableCancelSmoke'
} elseif ($EditorReentry) {
    $probeId = 'GUI-007'
    $probeClass = 'LegacyTableCancelSmoke'
    $probeArgs = @('reentry')
} elseif ($DataBinding) {
    $probeId = 'GUI-009'
    $probeClass = 'LegacyDataBindingSmoke'
} elseif ($FormLifecycle) {
    $probeId = 'GUI-010'
    $probeClass = 'ru.inversion.fx.form.LegacyFormLifecycleSmoke'
} elseif ($FormCancel) {
    $probeId = 'CTRL-022'
    $probeClass = 'ru.inversion.fx.form.LegacyFormCancelSmoke'
} elseif ($SceneKeyLookup) {
    $probeId = 'CTRL-024'
    $probeClass = 'SceneKeyLookupSmoke'
} elseif ($LovListenerLifecycle) {
    $probeId = 'CTRL-026'
    $probeClass = 'LovListenerLifecycleSmoke'
} elseif ($LovDefaultValidation) {
    $probeId = 'CTRL-027'
    $probeClass = 'LovDefaultValidationSmoke'
} elseif ($LovIntegration) {
    $probeId = 'CTRL-031'
    $probeClass = 'LovIntegrationSmoke'
} elseif ($SingletonCloseVeto) {
    $probeId = 'CTRL-032'
    $probeClass = 'SingletonCloseVetoSmoke'
} elseif ($SingletonLifecycleMatrix) {
    $probeId = 'CTRL-035'
    $probeClass = 'SingletonCloseVetoSmoke'
    $probeArgs = @('matrix')
} elseif ($ValidatorScopedUnbind) {
    $probeId = 'CTRL-033'
    $probeClass = 'ValidatorScopedUnbindSmoke'
} elseif ($ValidatorMultiControl) {
    $probeId = 'CTRL-036'
    $probeClass = 'ValidatorMultiControlSmoke'
} elseif ($TextFields) {
    $probeId = 'GUI-012'
    $probeClass = 'LegacyTextFieldsSmoke'
} elseif ($ValueFields) {
    $probeId = 'VF-001'
    $probeClass = 'LegacyValueFieldsSmoke'
} elseif ($ValueLifecycle) {
    $probeId = 'VF-002'
    $probeClass = 'LegacyValueLifecycleSmoke'
} elseif ($MoneyDecimal) {
    $probeId = 'NUM-001'
    $probeClass = 'LegacyMoneyDecimalSmoke'
} elseif ($DatePickerBinding) {
    $probeId = 'CTRL-002'
    $probeClass = 'DatePickerBindingSmoke'
} elseif ($NodeTraversal) {
    $probeId = 'CTRL-003'
    $probeClass = 'NodeTraversalSmoke'
} elseif ($RadioReadOnly) {
    $probeId = 'CTRL-006'
    $probeClass = 'RadioReadOnlySmoke'
    if ($RobotInput) {
        $probeArgs = @('robot')
    }
} elseif ($ComboReadOnly) {
    $probeId = 'CTRL-007'
    $probeClass = 'ComboReadOnlySmoke'
    if ($RobotInput) {
        $probeArgs = @('robot')
    }
} elseif ($CheckBoxReadOnly) {
    $probeId = 'CTRL-009'
    $probeClass = 'CheckBoxReadOnlySmoke'
    if ($RobotInput) {
        $probeArgs = @('robot')
    }
} elseif ($ValueChangedFlag) {
    $probeId = 'CTRL-013'
    $probeClass = 'ValueChangedFlagSmoke'
} elseif ($ControlsFollowup) {
    $probeId = 'CTRL-CONTROLS-FOLLOWUP'
    $probeClass = 'ControlsFollowupSmoke'
} elseif ($ChoiceAdapter) {
    $probeId = 'CTRL-015'
    $probeClass = 'ChoiceAdapterSmoke'
} elseif ($BinderChoiceNull) {
    $probeId = 'CTRL-017'
    $probeClass = 'BinderChoiceNullSmoke'
} elseif ($ChoiceNullLookup) {
    $probeId = 'CTRL-018'
    $probeClass = 'ChoiceNullLookupSmoke'
} elseif ($ChoiceNonNullSet) {
    $probeId = 'CTRL-019'
    $probeClass = 'ChoiceNonNullSetSmoke'
}
$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
$mavenSettings = @()
if ($PSBoundParameters.ContainsKey('SettingsFile')) {
    if (!(Test-Path -LiteralPath $SettingsFile -PathType Leaf)) {
        throw "$probeId settings file does not exist: $SettingsFile"
    }
    $mavenSettings = @('-s', (Resolve-Path -LiteralPath $SettingsFile).ProviderPath)
}
if ($env:JAVA_HOME) {
    $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
    $javac = Join-Path $env:JAVA_HOME 'bin/javac.exe'
    if (!(Test-Path -LiteralPath $java -PathType Leaf) -or !(Test-Path -LiteralPath $javac -PathType Leaf)) {
        throw "JAVA_HOME must point to a JDK 25: $env:JAVA_HOME"
    }
} else {
    $java = (Get-Command java -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
    $javac = (Get-Command javac -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
}
$javaVersion = & $java '--version'
if ($LASTEXITCODE -ne 0 -or ($javaVersion -join "`n") -notmatch '^(?:openjdk|java) 25(?:[. +\-]|$)') {
    throw "$probeId requires Java 25. $java reported: $javaVersion"
}
$javacVersion = & $javac '--version'
if ($LASTEXITCODE -ne 0 -or ($javacVersion -join "`n") -notmatch '^javac 25(?:[. +\-]|$)') {
    throw "$probeId requires javac 25. $javac reported: $javacVersion"
}

$maven = (Get-Command mvn -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (!$maven) {
    $maven = Join-Path $root 'mvnw.cmd'
    if (!(Test-Path -LiteralPath $maven -PathType Leaf)) { throw "$probeId requires mvn or mvnw.cmd" }
}

$output = Join-Path $root ("target/$($probeId.ToLowerInvariant())-" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $output | Out-Null
$dependencyFile = Join-Path $output 'dependencies.txt'
Push-Location $root
try {
    & $maven @mavenSettings '-o' '-Pbuild' '-Dmaven.buildNumber.skip=true' '-DskipTests' 'compile' 'dependency:build-classpath' "-Dmdep.outputFile=$dependencyFile" '-DincludeScope=test'
    if ($LASTEXITCODE -ne 0) { throw "$probeId Maven project compile/classpath failed" }
} finally {
    Pop-Location
}
if (!(Test-Path -LiteralPath $dependencyFile -PathType Leaf)) { throw "$probeId Maven dependency classpath missing" }
$dependencies = [IO.File]::ReadAllText($dependencyFile).Trim()
if (!$dependencies) { throw "$probeId Maven dependency classpath empty" }

$classpath = (Join-Path $root 'target/classes') + [IO.Path]::PathSeparator + $dependencies
$sourceName = ($probeClass -split '\.')[-1]
$probeSource = Join-Path $PSScriptRoot "gui/$sourceName.java"
$compileArgs = Join-Path $output 'javac.args'
$runArgs = Join-Path $output 'java.args'
$runClasspath = $output + [IO.Path]::PathSeparator + $classpath
[IO.File]::WriteAllLines($compileArgs, @('-proc:none', '-cp', ('"' + $classpath.Replace('\', '/') + '"'),
    '-d', ('"' + $output.Replace('\', '/') + '"'), ('"' + $probeSource.Replace('\', '/') + '"')))
[IO.File]::WriteAllLines($runArgs, @('--enable-native-access=ALL-UNNAMED',
    '-cp', ('"' + $runClasspath.Replace('\', '/') + '"'), $probeClass) + $probeArgs)
& $javac "@$compileArgs"
if ($LASTEXITCODE -ne 0) { throw "$probeId smoke source compilation failed" }
& $java "@$runArgs"
if ($LASTEXITCODE -ne 0) { throw "$probeId JavaFX runtime/assertion failed" }
