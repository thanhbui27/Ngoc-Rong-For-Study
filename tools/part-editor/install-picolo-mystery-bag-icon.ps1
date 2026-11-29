param(
    [int]$ImageId = 32695,
    [string]$SourcePath = (Join-Path $PSScriptRoot 'output/picolo-mystery-bag/concept-approved.png')
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$imageRoot = (Resolve-Path (Join-Path $PSScriptRoot '../../Server/resources/normal/image')).Path
$sourcePath = (Resolve-Path -LiteralPath $SourcePath).Path
$outputDir = Split-Path -Parent $sourcePath
$manifestPath = Join-Path $outputDir 'installed-image-ids.json'
if ($ImageId -lt 1 -or $ImageId -gt 32767) { throw 'Image ID must fit the client signed short.' }
foreach ($zoom in 1..4) {
    $destination = Join-Path $imageRoot "$zoom/icon/$ImageId.png"
    if (Test-Path -LiteralPath $destination) { throw "Image ID already exists at x${zoom}: $destination" }
}
if (Test-Path -LiteralPath $manifestPath) { throw "Manifest already exists: $manifestPath" }

$source = [System.Drawing.Bitmap]::new($sourcePath)
$base = $null
$prepared = [System.Collections.Generic.List[object]]::new()
try {
    # Bound the visible artwork rather than near-transparent generation noise.
    $left = $source.Width
    $top = $source.Height
    $right = -1
    $bottom = -1
    for ($y = 0; $y -lt $source.Height; $y++) {
        for ($x = 0; $x -lt $source.Width; $x++) {
            if ($source.GetPixel($x, $y).A -ge 128) {
                if ($x -lt $left) { $left = $x }
                if ($y -lt $top) { $top = $y }
                if ($x -gt $right) { $right = $x }
                if ($y -gt $bottom) { $bottom = $y }
            }
        }
    }
    if ($right -lt $left -or $bottom -lt $top) { throw 'The approved source is fully transparent.' }
    $bounds = [System.Drawing.Rectangle]::new($left, $top, $right - $left + 1, $bottom - $top + 1)

    # Match the existing mystery boxes: 24 logical pixels, four zooms.
    # One master at x4 retains detail, with a one-logical-pixel clear border.
    $base = [System.Drawing.Bitmap]::new(96, 96, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $scale = 88.0 / [Math]::Max($bounds.Width, $bounds.Height)
    $width = [Math]::Max(1, [int][Math]::Round($bounds.Width * $scale))
    $height = [Math]::Max(1, [int][Math]::Round($bounds.Height * $scale))
    $target = [System.Drawing.Rectangle]::new([int][Math]::Floor((96 - $width) / 2.0), [int][Math]::Floor((96 - $height) / 2.0), $width, $height)
    $graphics = [System.Drawing.Graphics]::FromImage($base)
    try {
        $graphics.Clear([System.Drawing.Color]::Transparent)
        $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
        $graphics.DrawImage($source, $target, $bounds, [System.Drawing.GraphicsUnit]::Pixel)
    } finally { $graphics.Dispose() }

    foreach ($zoom in 1..4) {
        $size = 24 * $zoom
        $scaled = [System.Drawing.Bitmap]::new($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $graphics = [System.Drawing.Graphics]::FromImage($scaled)
        try {
            $graphics.Clear([System.Drawing.Color]::Transparent)
            $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
            $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
            $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
            $graphics.DrawImage($base, [System.Drawing.Rectangle]::new(0, 0, $size, $size))
        } finally { $graphics.Dispose() }
        if ($scaled.GetPixel(0, 0).A -ne 0 -or $scaled.GetPixel($size - 1, $size - 1).A -ne 0) {
            $scaled.Dispose()
            throw "Transparent margin validation failed at x$zoom"
        }
        $prepared.Add([pscustomobject]@{ zoom = $zoom; size = $size; bitmap = $scaled; path = (Join-Path $imageRoot "$zoom/icon/$ImageId.png") })
    }

    $files = [System.Collections.Generic.List[object]]::new()
    foreach ($entry in $prepared) {
        $stream = [System.IO.FileStream]::new($entry.path, [System.IO.FileMode]::CreateNew, [System.IO.FileAccess]::Write)
        try { $entry.bitmap.Save($stream, [System.Drawing.Imaging.ImageFormat]::Png) }
        finally { $stream.Dispose() }
        $files.Add([pscustomobject]@{
            zoom = $entry.zoom
            size = @($entry.size, $entry.size)
            path = "Server/resources/normal/image/$($entry.zoom)/icon/$ImageId.png"
            sha256 = (Get-FileHash -LiteralPath $entry.path -Algorithm SHA256).Hash.ToLowerInvariant()
        })
    }
    $manifest = [ordered]@{
        name = 'Túi Mù Picolo'
        iconId = $ImageId
        itemTemplateId = $null
        source = 'concept-approved.png'
        sourceSha256 = (Get-FileHash -LiteralPath $sourcePath -Algorithm SHA256).Hash.ToLowerInvariant()
        sourceSize = @($source.Width, $source.Height)
        alphaCrop = @($bounds.X, $bounds.Y, $bounds.Width, $bounds.Height)
        conversion = 'Approved image; visible alpha bounds (>=128); aspect-fit; nearest-neighbor PNG at x1-x4'
        files = @($files)
    }
    $manifest | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $manifestPath -Encoding UTF8
    Write-Output "Installed Picolo mystery bag icon $ImageId at x1-x4 (24, 48, 72, 96 px)."
} finally {
    foreach ($entry in $prepared) { $entry.bitmap.Dispose() }
    if ($null -ne $base) { $base.Dispose() }
    $source.Dispose()
}
