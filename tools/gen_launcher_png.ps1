Add-Type -AssemblyName System.Drawing

function New-Icon([int]$size) {
  $bmp = New-Object System.Drawing.Bitmap $size, $size
  $g = [System.Drawing.Graphics]::FromImage($bmp)
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
  $g.Clear([System.Drawing.Color]::FromArgb(255, 13, 148, 136))
  $s = $size / 108.0
  $m = 32 * $s
  $brushWhite = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::White)
  $brushTeal = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb(255, 15, 118, 110))
  $radius = [Math]::Max(2.0, 8 * $s)
  $rect = New-Object System.Drawing.RectangleF $m, $m, ($size - 2 * $m), ($size - 2 * $m)
  $path = New-Object System.Drawing.Drawing2D.GraphicsPath
  $d = [double]($radius * 2)
  $path.AddArc([float]$rect.X, [float]$rect.Y, [float]$d, [float]$d, 180, 90)
  $path.AddArc([float]($rect.Right - $d), [float]$rect.Y, [float]$d, [float]$d, 270, 90)
  $path.AddArc([float]($rect.Right - $d), [float]($rect.Bottom - $d), [float]$d, [float]$d, 0, 90)
  $path.AddArc([float]$rect.X, [float]($rect.Bottom - $d), [float]$d, [float]$d, 90, 90)
  $path.CloseFigure()
  $g.FillPath($brushWhite, $path)

  $polys = @(
    @(@(50, 42), @(38, 54), @(50, 66), @(54.5, 61.5), @(46.5, 54), @(54.5, 46.5)),
    @(@(58, 42), @(70, 54), @(58, 66), @(53.5, 61.5), @(61.5, 54), @(53.5, 46.5))
  )
  foreach ($poly in $polys) {
    $points = New-Object 'System.Drawing.PointF[]' $poly.Count
    for ($i = 0; $i -lt $poly.Count; $i++) {
      $points[$i] = New-Object System.Drawing.PointF ([float]($poly[$i][0] * $s)), ([float]($poly[$i][1] * $s))
    }
    $g.FillPolygon($brushTeal, $points)
  }

  $g.Dispose()
  return $bmp
}

$base = Join-Path $PSScriptRoot '..\app\src\main\res'
$map = [ordered]@{
  'mipmap-mdpi'    = 48
  'mipmap-hdpi'    = 72
  'mipmap-xhdpi'   = 96
  'mipmap-xxhdpi'  = 144
  'mipmap-xxxhdpi' = 192
}

foreach ($name in $map.Keys) {
  $dir = Join-Path $base $name
  New-Item -ItemType Directory -Force -Path $dir | Out-Null
  $bmp = New-Icon ([int]$map[$name])
  $bmp.Save((Join-Path $dir 'ic_launcher.png'), [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Save((Join-Path $dir 'ic_launcher_round.png'), [System.Drawing.Imaging.ImageFormat]::Png)
  $bmp.Dispose()
  Write-Host "wrote $name $($map[$name])"
}
