param(
    [switch]$WriteBaseline,
    [switch]$AppendCsv,
    [switch]$ExportM3Symbols,
    [string]$Phase = "P0"
)

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$JavaRoot = Join-Path $RepoRoot "app\src\main\java\com\yenaly\han1meviewer"
$UiRoot = Join-Path $JavaRoot "ui"
$ComponentRoot = Join-Path $UiRoot "component"
$ThemeRoot = Join-Path $UiRoot "theme"
$TestRoot = Join-Path $RepoRoot "app\src\test"

function Get-KotlinFiles([string]$Path) {
    if (-not (Test-Path $Path)) { return @() }
    return Get-ChildItem -Path $Path -Filter "*.kt" -Recurse -File
}

function Normalize-PathRel([string]$FullPath) {
    $rel = $FullPath.Substring($RepoRoot.Length).TrimStart('\', '/')
    return ($rel -replace '\\', '/')
}

$allUiFiles = Get-KotlinFiles $UiRoot
$componentFiles = Get-KotlinFiles $ComponentRoot
$screenFiles = $allUiFiles | Where-Object {
    -not $_.FullName.StartsWith($ComponentRoot, [System.StringComparison]::OrdinalIgnoreCase) -and
    -not $_.FullName.StartsWith($ThemeRoot, [System.StringComparison]::OrdinalIgnoreCase)
}

# 1. designsystem/ 四包齐备数 (token / style / primitive / pattern)
# 设计系统自 P2 起落在 ui/component（基础件）与 ui/skin（皮肤令牌），designsystem/ 包结构从未落地，
# 原 designsystem/ 路径变量已删除（P6-E1 清理死配置）。指标与 CSV 列保留以维持历史可比，恒为 0。
$presentPackages = @()
$m1DesignSystemPkgCount = 0

# 提取 M3 import 符号函数
function Extract-M3Symbols($Files) {
    $symbolMap = @{}
    $pattern = '^\s*import\s+androidx\.compose\.material3\.([^\s]+)'
    foreach ($f in $Files) {
        $rel = Normalize-PathRel $f.FullName
        $lines = Get-Content -Path $f.FullName -Encoding UTF8
        foreach ($line in $lines) {
            if ($line -match $pattern) {
                $raw = $Matches[1]
                # 只取最末段符号名或首段（如 MaterialTheme / adaptive.xxx -> 取规范 import 项）
                $sym = ($raw -split '\s+as\s+')[0].Trim()
                if (-not $symbolMap.ContainsKey($sym)) {
                    $symbolMap[$sym] = New-Object System.Collections.Generic.HashSet[string]
                }
                [void]$symbolMap[$sym].Add($rel)
            }
        }
    }
    return $symbolMap
}

# 2. 屏幕层 M3 distinct 符号数
$screenM3Map = Extract-M3Symbols $screenFiles
$m2ScreenM3Distinct = $screenM3Map.Count

# 3. 屏幕层 MaterialTheme. 引用数
$m3ScreenMaterialThemeRefs = 0
foreach ($f in $screenFiles) {
    $text = Get-Content -Path $f.FullName -Raw -Encoding UTF8
    $m3ScreenMaterialThemeRefs += ([regex]::Matches($text, '\bMaterialTheme\.')).Count
}

# 4. 屏幕内裸 AlertDialog( 次数（附注 BasicAlertDialog(）
$m4ScreenBareAlertDialog = 0
$screenBasicAlertDialog = 0
foreach ($f in $screenFiles) {
    $text = Get-Content -Path $f.FullName -Raw -Encoding UTF8
    $m4ScreenBareAlertDialog += ([regex]::Matches($text, '(?<![A-Za-z0-9_])AlertDialog\s*\(')).Count
    $screenBasicAlertDialog += ([regex]::Matches($text, '\bBasicAlertDialog\s*\(')).Count
}

# 5. 直接 import foundation.lazy.(LazyColumn/LazyRow/LazyVerticalGrid/LazyHorizontalGrid) 文件数
$lazyImportPattern = '^\s*import\s+androidx\.compose\.foundation\.lazy\.(LazyColumn|LazyRow|grid\.LazyVerticalGrid|grid\.LazyHorizontalGrid)\b'
$lazyImportFiles = @()
foreach ($f in $allUiFiles) {
    $lines = Get-Content -Path $f.FullName -Encoding UTF8
    if ($lines | Where-Object { $_ -match $lazyImportPattern }) {
        $lazyImportFiles += (Normalize-PathRel $f.FullName)
    }
}
$m5LazyColumnFiles = $lazyImportFiles.Count
$m5ScreenOnlyLazyFiles = ($lazyImportFiles | Where-Object { $_ -notlike "*AnimatedLazy.kt" }).Count

function Remove-KotlinComments([string]$Text) {
    return [regex]::Replace(
        $Text,
        '"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|/\*[\s\S]*?\*/|//[^\r\n]*',
        {
            param($m)
            if ($m.Value.StartsWith('"')) { return $m.Value }
            return ""
        }
    )
}

# 6. 使用项目标准设置行原语 (Setting*Item / CouiSettingRow) 的屏幕数
$newSettingScreenCount = 0
$legacySettingFiles = 0
foreach ($f in $screenFiles) {
    $text = Remove-KotlinComments (Get-Content -Path $f.FullName -Raw -Encoding UTF8)
    if ($text -match '\b(Setting(Switch|Navigation|Info|Slider|Choice)Item|CouiSettingRow)\b') {
        $newSettingScreenCount++
    }
    if ($text -match 'com\.yenaly\.han1meviewer\.ui\.component\.settings\.PawSwitch') {
        $legacySettingFiles++
    }
}
$m6SettingMigratedScreens = $newSettingScreenCount

# 7. 组件层 M3 distinct 符号数
$componentM3Map = Extract-M3Symbols $componentFiles
$m7ComponentM3Distinct = $componentM3Map.Count

# 8. ui/ 硬编码 .dp 出现次数（统计前剥离 // 与 /*...*/ 注释）
$m8UiHardcodedDp = 0
foreach ($f in $allUiFiles) {
    $text = Remove-KotlinComments (Get-Content -Path $f.FullName -Raw -Encoding UTF8)
    $m8UiHardcodedDp += ([regex]::Matches($text, '\.\s*dp\b')).Count
}

# 9. 使用 ExperimentalMaterial3ExpressiveApi 的文件数
$m9ExpressiveFiles = 0
foreach ($f in $allUiFiles) {
    $text = Get-Content -Path $f.FullName -Raw -Encoding UTF8
    if ($text -match '\bExperimentalMaterial3ExpressiveApi\b') {
        $m9ExpressiveFiles++
    }
}

# 10. app/src/test 单元测试方法数（统计 @Test 注解）
$testFiles = Get-KotlinFiles $TestRoot
$m10UnitTestCount = 0
foreach ($f in $testFiles) {
    $text = Get-Content -Path $f.FullName -Raw -Encoding UTF8
    $m10UnitTestCount += ([regex]::Matches($text, '@Test\b')).Count
}

$timestamp = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss")

$reportLines = @(
    "Han1meViewer DesignSystem Metrics ($Phase @ $timestamp)"
    "================================================================"
    "1. designsystem_packages (token/style/primitive/pattern) : $m1DesignSystemPkgCount / 4 ($($presentPackages -join ', '))"
    "2. screen_m3_distinct_symbols                            : $m2ScreenM3Distinct"
    "3. screen_material_theme_refs                            : $m3ScreenMaterialThemeRefs"
    "4. screen_bare_alert_dialog                              : $m4ScreenBareAlertDialog (BasicAlertDialog: $screenBasicAlertDialog)"
    "5. foundation_lazy_files (Column/Row/Grid)             : $m5LazyColumnFiles (excluding AnimatedLazy.kt: $m5ScreenOnlyLazyFiles)"
    "6. setting_row_migrated_screens                          : $m6SettingMigratedScreens (PawSwitch refs: $legacySettingFiles)"
    "7. component_m3_distinct_symbols                         : $m7ComponentM3Distinct"
    "8. ui_hardcoded_dp_count                                 : $m8UiHardcodedDp"
    "9. expressive_api_files                                  : $m9ExpressiveFiles"
    "10. unit_test_count                                      : $m10UnitTestCount"
)

$reportText = ($reportLines -join "`r`n")
Write-Output $reportText

if ($WriteBaseline) {
    $baselinePath = Join-Path $PSScriptRoot "baseline.txt"
    [System.IO.File]::WriteAllText($baselinePath, $reportText + "`r`n", (New-Object System.Text.UTF8Encoding $false))
}

if ($AppendCsv) {
    $csvPath = Join-Path $PSScriptRoot "metrics-history.csv"
    $header = "timestamp,phase,designsystem_packages,screen_m3_distinct,screen_material_theme_refs,screen_bare_alert_dialog,foundation_lazy_column_files,setting_row_migrated_screens,component_m3_distinct,ui_hardcoded_dp,expressive_api_files,unit_test_count"
    $row = "$timestamp,$Phase,$m1DesignSystemPkgCount,$m2ScreenM3Distinct,$m3ScreenMaterialThemeRefs,$m4ScreenBareAlertDialog,$m5LazyColumnFiles,$m6SettingMigratedScreens,$m7ComponentM3Distinct,$m8UiHardcodedDp,$m9ExpressiveFiles,$m10UnitTestCount"
    if (-not (Test-Path $csvPath)) {
        [System.IO.File]::WriteAllText($csvPath, $header + "`r`n" + $row + "`r`n", (New-Object System.Text.UTF8Encoding $false))
    } else {
        [System.IO.File]::AppendAllText($csvPath, $row + "`r`n", (New-Object System.Text.UTF8Encoding $false))
    }
}

if ($ExportM3Symbols) {
    $m3Path = Join-Path $PSScriptRoot "m3-symbols.txt"
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine("# Material 3 Symbols Inventory ($timestamp)")
    [void]$sb.AppendLine("")
    [void]$sb.AppendLine("## Component Layer (ui/component/) - $($componentM3Map.Count) distinct imports")
    foreach ($k in ($componentM3Map.Keys | Sort-Object)) {
        $files = ($componentM3Map[$k] | Sort-Object) -join ", "
        [void]$sb.AppendLine("- $k ($($componentM3Map[$k].Count) files): $files")
    }
    [void]$sb.AppendLine("")
    [void]$sb.AppendLine("## Screen Layer (ui/ excluding component & theme) - $($screenM3Map.Count) distinct imports")
    foreach ($k in ($screenM3Map.Keys | Sort-Object)) {
        $files = ($screenM3Map[$k] | Sort-Object) -join ", "
        [void]$sb.AppendLine("- $k ($($screenM3Map[$k].Count) files): $files")
    }
    [void]$sb.AppendLine("")
    [void]$sb.AppendLine("## Direct Foundation Lazy Imports ($($lazyImportFiles.Count) files)")
    foreach ($lf in ($lazyImportFiles | Sort-Object)) {
        [void]$sb.AppendLine("- $lf")
    }
    [System.IO.File]::WriteAllText($m3Path, $sb.ToString(), (New-Object System.Text.UTF8Encoding $false))
}
