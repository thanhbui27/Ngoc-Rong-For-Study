param(
    [string]$PartFile = (Join-Path $PSScriptRoot '../../../NRO-server14-assets/game-data/part.bin'),
    [string]$OutputDir = (Join-Path $PSScriptRoot 'output/picolo-mystery-bag/previews'),
    [string]$ItemsFile = (Join-Path $PSScriptRoot 'output/picolo-mystery-bag/namec-costumes.json'),
    [int[]]$ItemIds = @(1829, 1499, 1926, 1867, 877, 907, 939, 958, 973, 1379, 2033, 923, 1157),
    [string]$Title = 'CẢI TRANG PICOLO / NAMEC',
    [string]$OverviewName = 'namec-costumes-overview.png',
    [string]$FooterText = 'Mô phỏng tư thế đứng từ dữ liệu sprite gốc.',
    [hashtable]$PartOverrides = @{}
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$icons = Join-Path $repo 'Server/resources/normal/image/4/icon'
$source = Get-Content -LiteralPath $ItemsFile -Raw -Encoding UTF8 | ConvertFrom-Json
$sql = Get-Content -LiteralPath (Join-Path $repo 'db/migrations/V24__upsert_observed_costume_items.sql') -Raw -Encoding UTF8
$sourceParts = @{}
foreach ($row in [regex]::Matches($sql, '(?m)^\((\d+),\s*(-?\d+),\s*(-?\d+),\s*(-?\d+)\),?\s*$')) {
    $sourceParts[[int]$row.Groups[1].Value] = @([int]$row.Groups[2].Value, [int]$row.Groups[3].Value, [int]$row.Groups[4].Value)
}
$bytes = [System.IO.File]::ReadAllBytes((Resolve-Path -LiteralPath $PartFile))
$position = 0
function Read-I16 {
    $unsigned = ([int]$bytes[$script:position] -shl 8) -bor [int]$bytes[$script:position + 1]
    $script:position += 2
    if ($unsigned -ge 32768) { return $unsigned - 65536 }
    return $unsigned
}
function Read-S8 {
    $value = [int]$bytes[$script:position]
    $script:position++
    if ($value -ge 128) { return $value - 256 }
    return $value
}
$count = Read-I16
$parts = @{}
for ($id = 0; $id -lt $count; $id++) {
    $type = Read-S8
    $frameCount = switch ($type) { 0 { 3 } 1 { 17 } 2 { 14 } 3 { 2 } default { throw "Unknown part type $type" } }
    $frames = [System.Collections.Generic.List[object]]::new()
    for ($frame = 0; $frame -lt $frameCount; $frame++) {
        $frames.Add([pscustomobject]@{ id = (Read-I16); dx = (Read-S8); dy = (Read-S8) })
    }
    $parts[$id] = [pscustomobject]@{ type = $type; frames = $frames }
}
[System.IO.Directory]::CreateDirectory($OutputDir) | Out-Null
$order = $ItemIds
$renders = [System.Collections.Generic.List[object]]::new()
foreach ($id in $order) {
    $item = $source.items | Where-Object { $_.id_json -eq $id }
    $mapping = $sourceParts[$id]
    if ($PartOverrides.ContainsKey($id)) { $mapping = $PartOverrides[$id] }
    if ($null -eq $mapping) { throw "Missing captured part mapping for $id" }
    if ($parts[$mapping[0]].type -ne 0 -or $parts[$mapping[1]].type -ne 1 -or $parts[$mapping[2]].type -ne 2) {
        throw "Wrong head/body/leg slots for $id"
    }
    # Same neutral pose/anchors as the existing compose_costume_previews.ps1.
    # These are original source-part IDs; never mix runtime-alias part IDs here.
    $layers = @(
        @{ part = $mapping[0]; frame = 0; x = -13; y = 34 },
        @{ part = $mapping[2]; frame = 1; x = -8; y = 10 },
        @{ part = $mapping[1]; frame = 1; x = -9; y = 16 }
    )
    $canvas = [System.Drawing.Bitmap]::new(384, 384, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics = [System.Drawing.Graphics]::FromImage($canvas)
    try {
        $graphics.Clear([System.Drawing.Color]::Transparent)
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        foreach ($layer in $layers) {
            $frame = $parts[$layer.part].frames[$layer.frame]
            $spritePath = Join-Path $icons "$($frame.id).png"
            if (-not (Test-Path -LiteralPath $spritePath)) { throw "Missing sprite $($frame.id) for costume $id" }
            $sprite = [System.Drawing.Bitmap]::new($spritePath)
            try {
                $x = (48 + $layer.x + $frame.dx) * 4
                $y = (50 - $layer.y + $frame.dy) * 4
                $graphics.DrawImage($sprite, [System.Drawing.Rectangle]::new($x, $y, $sprite.Width, $sprite.Height))
            } finally { $sprite.Dispose() }
        }
    } finally { $graphics.Dispose() }
    try {
        $left = $canvas.Width; $top = $canvas.Height; $right = -1; $bottom = -1
        for ($y = 0; $y -lt $canvas.Height; $y++) {
            for ($x = 0; $x -lt $canvas.Width; $x++) {
                if ($canvas.GetPixel($x, $y).A -ge 128) {
                    $left = [Math]::Min($left, $x); $top = [Math]::Min($top, $y)
                    $right = [Math]::Max($right, $x); $bottom = [Math]::Max($bottom, $y)
                }
            }
        }
        if ($right -lt $left) { throw "Costume $id rendered empty" }
        $bounds = [System.Drawing.Rectangle]::new($left, $top, $right - $left + 1, $bottom - $top + 1)
        $cropped = $canvas.Clone($bounds, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $path = Join-Path $OutputDir "$id.png"
        if (Test-Path -LiteralPath $path) { $cropped.Dispose(); throw "Preview already exists: $path" }
        $cropped.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
        $renders.Add([pscustomobject]@{ item = $item; image = $cropped; path = $path })
    } finally { $canvas.Dispose() }
}

$cellWidth = 280; $cellHeight = 292; $header = 88; $footer = 40
$rowCount = [int][Math]::Ceiling($renders.Count / 4.0)
$width = $cellWidth * 4; $height = $header + $cellHeight * $rowCount + $footer
$sheet = [System.Drawing.Bitmap]::new($width, $height)
$g = [System.Drawing.Graphics]::FromImage($sheet)
$fontTitle = [System.Drawing.Font]::new('Segoe UI', 24, [System.Drawing.FontStyle]::Bold)
$fontName = [System.Drawing.Font]::new('Segoe UI', 12, [System.Drawing.FontStyle]::Bold)
$fontId = [System.Drawing.Font]::new('Segoe UI', 11)
$white = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(237, 244, 237))
$muted = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(155, 181, 158))
$card = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(27, 43, 34))
$accent = [System.Drawing.SolidBrush]::new([System.Drawing.Color]::FromArgb(164, 230, 108))
$format = [System.Drawing.StringFormat]::new()
$format.Alignment = [System.Drawing.StringAlignment]::Center
try {
    $g.Clear([System.Drawing.Color]::FromArgb(14, 24, 19))
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.DrawString($Title, $fontTitle, $white, [single]24, [single]14)
    $g.DrawString('Sprite game có sẵn · Tư thế đứng · ID chuẩn theo JSON', $fontId, $muted, [single]26, [single]56)
    for ($index = 0; $index -lt $renders.Count; $index++) {
        $entry = $renders[$index]
        $col = $index % 4; $row = [int][Math]::Floor($index / 4)
        $itemsInRow = [Math]::Min(4, $renders.Count - $row * 4)
        $rowOffset = [int](($width - $itemsInRow * $cellWidth) / 2)
        $x = $rowOffset + $col * $cellWidth; $y = $header + $row * $cellHeight
        $g.FillRectangle($card, $x + 8, $y + 5, $cellWidth - 16, $cellHeight - 12)
        $image = $entry.image
        $scale = [Math]::Min(232.0 / $image.Width, 204.0 / $image.Height)
        $drawWidth = [int]($image.Width * $scale); $drawHeight = [int]($image.Height * $scale)
        $drawX = $x + [int](($cellWidth - $drawWidth) / 2)
        $drawY = $y + 12 + [int]((204 - $drawHeight) / 2)
        $g.DrawImage($image, [System.Drawing.Rectangle]::new($drawX, $drawY, $drawWidth, $drawHeight))
        $idRect = [System.Drawing.RectangleF]::new($x + 10, $y + 218, $cellWidth - 20, 22)
        $nameRect = [System.Drawing.RectangleF]::new($x + 12, $y + 242, $cellWidth - 24, 44)
        $idLabel = "ID $($entry.item.id_json)"
        if ($entry.item.tier) { $idLabel += " · $($entry.item.tier)" }
        $g.DrawString($idLabel, $fontId, $accent, $idRect, $format)
        $name = $entry.item.name -replace '^(Cải trang |CT )', ''
        $g.DrawString($name, $fontName, $white, $nameRect, $format)
    }
    $g.DrawString($FooterText, $fontId, $muted, [single]24, [single]($height - 31))
    $sheetPath = Join-Path $OutputDir $OverviewName
    if (Test-Path -LiteralPath $sheetPath) { throw "Overview already exists: $sheetPath" }
    $sheet.Save($sheetPath, [System.Drawing.Imaging.ImageFormat]::Png)
    Write-Output "Rendered $($renders.Count) full-body costume previews: $sheetPath"
} finally {
    $g.Dispose(); $sheet.Dispose(); $fontTitle.Dispose(); $fontName.Dispose(); $fontId.Dispose()
    $white.Dispose(); $muted.Dispose(); $card.Dispose(); $accent.Dispose(); $format.Dispose()
    foreach ($entry in $renders) { $entry.image.Dispose() }
}
