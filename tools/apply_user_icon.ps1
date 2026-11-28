Add-Type -AssemblyName System.Drawing

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$srcPath = Join-Path $PSScriptRoot 'html-viewer.png'
$res = Join-Path $root 'app\src\main\res'

if (-not (Test-Path $srcPath)) {
  throw "Source icon not found: $srcPath"
}

$src = [System.Drawing.Image]::FromFile($srcPath)
Write-Host "source $($src.Width)x$($src.Height)"

function Resize-Icon([System.Drawing.Image]$image, [int]$size) {
  $bmp = New-Object System.Drawing.Bitmap $size, $size
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
  $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
  $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
  $g.Clear([System.Drawing.Color]::Transparent)
  $g.DrawImage($image, 0, 0, $size, $size)
  $g.Dispose()
  return $bmp
}

function Save-Png([System.Drawing.Bitmap]$bmp, [string]$path) {
  $dir = Split-Path $path -Parent
  New-Item -ItemType Directory -Force -Path $dir | Out-Null
  $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
}

# Legacy / fallback mipmaps
$densities = [ordered]@{
  'mipmap-mdpi'    = 48
  'mipmap-hdpi'    = 72
  'mipmap-xhdpi'   = 96
  'mipmap-xxhdpi'  = 144
  'mipmap-xxxhdpi' = 192
}
foreach ($name in $densities.Keys) {
  $size = [int]$densities[$name]
  $bmp = Resize-Icon $src $size
  $dir = Join-Path $res $name
  Save-Png $bmp (Join-Path $dir 'ic_launcher.png')
  Save-Png $bmp (Join-Path $dir 'ic_launcher_round.png')
  $bmp.Dispose()
  Write-Host "mipmap $name ${size}px"
}

# Adaptive layers: full art as foreground (system applies mask)
$fg = Resize-Icon $src 432
Save-Png $fg (Join-Path $res 'drawable\ic_launcher_foreground.png')
$fg.Dispose()

# Sample interior dark bg (corners are light padding outside the squircle)
$sampleBmp = New-Object System.Drawing.Bitmap $src, $src.Width, $src.Height
$c = $sampleBmp.GetPixel([int]($src.Width / 2), [int]($src.Height * 0.08))
# Fallback if somehow light: sample near center-left
if (($c.R + $c.G + $c.B) -gt 600) {
  $c = $sampleBmp.GetPixel([int]($src.Width * 0.12), [int]($src.Height / 2))
}
$sampleBmp.Dispose()
$bgColor = [System.Drawing.Color]::FromArgb(255, $c.R, $c.G, $c.B)
$bg = New-Object System.Drawing.Bitmap 108, 108
$g = [System.Drawing.Graphics]::FromImage($bg)
$g.Clear($bgColor)
$g.Dispose()
Save-Png $bg (Join-Path $res 'drawable\ic_launcher_background.png')
$bg.Dispose()

# Also keep a full drawable copy for non-adaptive reference
$full = Resize-Icon $src 512
Save-Png $full (Join-Path $res 'drawable\ic_launcher.png')
$full.Dispose()

$src.Dispose()
Write-Host "done bg=$($c.R),$($c.G),$($c.B)"

