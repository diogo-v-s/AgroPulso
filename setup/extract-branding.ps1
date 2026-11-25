# Extrai a logo e o icone da imagem oficial da landing page
Add-Type -AssemblyName System.Drawing

$srcPath = 'C:\Users\diogo\Downloads\AgroPulso_ Tecnologia a Favor do Campo.png'
$assets = 'C:\Projetos Diogo\AgroPulso\frontend\src\assets\branding'
New-Item -ItemType Directory -Force -Path $assets | Out-Null

$src = [System.Drawing.Image]::FromFile($srcPath)

function Crop-And-Save([int]$x, [int]$y, [int]$w, [int]$h, [string]$outPath) {
    $rect = New-Object System.Drawing.Rectangle($x, $y, $w, $h)
    $bmp = New-Object System.Drawing.Bitmap($w, $h)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.DrawImage($src, (New-Object System.Drawing.Rectangle(0,0,$w,$h)), $rect, [System.Drawing.GraphicsUnit]::Pixel)
    $bmp.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose(); $bmp.Dispose()
    Write-Output ("OK: " + $outPath + " (" + (Get-Item $outPath).Length + " bytes)")
}

# Logo completa (simbolo + AGROPULSO + assinatura)
Crop-And-Save 150 25 460 110 (Join-Path $assets 'agropulso-logo.png')

# Simbolo isolado (folha + pulso + nuvem)
Crop-And-Save 150 25 115 105 (Join-Path $assets 'agropulso-icon.png')

$src.Dispose()
