$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$serverJar = Join-Path $repoRoot 'Server\target\TeaMobi-1.0-RELEASE-jar-with-dependencies.jar'
$output = Join-Path $repoRoot 'Server\target\part-editor-classes'
$source = @(
    (Join-Path $repoRoot 'Server\src\main\java\nro\tools\PartEditorServer.java'),
    (Join-Path $repoRoot 'Server\src\main\java\nro\tools\GamePartEditorClient.java')
)
if (-not (Test-Path -LiteralPath $serverJar)) {
    throw "Không thấy $serverJar. Hãy build Server trước."
}
New-Item -ItemType Directory -Force -Path $output | Out-Null
& javac -proc:none -encoding UTF-8 -cp $serverJar -d $output $source
if ($LASTEXITCODE -ne 0) { throw 'Biên dịch PartEditorServer thất bại' }

# Only close Part Studio instances started from this checkout. Another app may
# also use port 8182, and must not be stopped by this launcher.
$previous = Get-CimInstance Win32_Process -Filter "Name = 'java.exe' OR Name = 'javaw.exe'" |
    Where-Object {
        $_.CommandLine -and
        $_.CommandLine.Contains('nro.tools.PartEditorServer') -and
        $_.CommandLine.IndexOf($output, [StringComparison]::OrdinalIgnoreCase) -ge 0
    }
foreach ($instance in $previous) {
    Write-Host "Đóng Part Studio cũ (PID $($instance.ProcessId))..."
    Stop-Process -Id $instance.ProcessId -Force -ErrorAction SilentlyContinue
}
foreach ($instance in $previous) {
    $oldProcess = Get-Process -Id $instance.ProcessId -ErrorAction SilentlyContinue
    if ($oldProcess) {
        $oldProcess.WaitForExit(5000) | Out-Null
        if (-not $oldProcess.HasExited) {
            throw "Không đóng được Part Studio cũ (PID $($instance.ProcessId))."
        }
    }
}

Push-Location $repoRoot
try {
    $gameHost = Read-Host 'Game server IP [103.116.52.124]'
    if ([string]::IsNullOrWhiteSpace($gameHost)) { $gameHost = '103.116.52.124' }
    $gamePort = Read-Host 'Game server port [14445]'
    if ([string]::IsNullOrWhiteSpace($gamePort)) { $gamePort = '14445' }
    if ($gamePort -notmatch '^\d{1,5}$' -or [int]$gamePort -lt 1 -or [int]$gamePort -gt 65535) {
        throw 'Cổng game không hợp lệ'
    }
    & java -cp "$output;$serverJar" nro.tools.PartEditorServer $gameHost $gamePort
} finally {
    Pop-Location
}
