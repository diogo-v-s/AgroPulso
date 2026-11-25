Add-Type -AssemblyName System.Drawing

$brandBoard = 'C:\Users\diogo\Downloads\Gemini_Generated_Image_9lb39c9lb39c9lb3.jfif'
$field = 'C:\Users\diogo\Downloads\lavoura-de-soja-em-estagios-iniciais-1.webp'
$brandDir = 'C:\Projetos Diogo\AgroPulso\frontend\public\assets\branding'
$landDir  = 'C:\Projetos Diogo\AgroPulso\frontend\public\assets\images\landing'
New-Item -ItemType Directory -Force -Path $brandDir, $landDir | Out-Null

# --- 1. LOGO: recorta o topo do brand board (simbolo + nome + assinatura) ---
# O brand board e 1366x768; a logo ocupa aproximadamente x=470..910, y=45..260
$src = [System.Drawing.Image]::FromFile($brandBoard)
$rect = New-Object System.Drawing.Rectangle(455, 40, 470, 225)
$bmp = New-Object System.Drawing.Bitmap($rect.Width, $rect.Height)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.DrawImage($src, (New-Object System.Drawing.Rectangle(0,0,$rect.Width,$rect.Height)), $rect, [System.Drawing.GraphicsUnit]::Pixel)
$g.Dispose(); $src.Dispose()

# Remove o fundo (verde/azul claro) deixando transparente, preservando o texto/simbolo
for ($x = 0; $x -lt $bmp.Width; $x++) {
    for ($y = 0; $y -lt $bmp.Height; $y++) {
        $p = $bmp.GetPixel($x, $y)
        # fundo claro: alto brilho e baixa saturacao relativa (R,G,B altos ou verde-azulado claro)
        $max = [Math]::Max($p.R, [Math]::Max($p.G, $p.B))
        $min = [Math]::Min($p.R, [Math]::Min($p.G, $p.B))
        $light = $max -gt 150
        $lowSat = ($max - $min) -lt 70
        if ($light -and $lowSat) {
            $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0,0,0,0))
        }
    }
}
$bmp.Save((Join-Path $brandDir 'agropulso-logo.png'), [System.Drawing.Imaging.ImageFormat]::Png)
Write-Output ("LOGO: " + (Get-Item (Join-Path $brandDir 'agropulso-logo.png')).Length + " bytes")

# Icone: so o simbolo (folha + pulso + nuvem), mesmo recorte menor
$src2 = [System.Drawing.Image]::FromFile($brandBoard)
$rect2 = New-Object System.Drawing.Rectangle(575, 45, 195, 140)
$icon = New-Object System.Drawing.Bitmap($rect2.Width, $rect2.Height)
$g2 = [System.Drawing.Graphics]::FromImage($icon)
$g2.DrawImage($src2, (New-Object System.Drawing.Rectangle(0,0,$rect2.Width,$rect2.Height)), $rect2, [System.Drawing.GraphicsUnit]::Pixel)
$g2.Dispose(); $src2.Dispose()
for ($x = 0; $x -lt $icon.Width; $x++) {
    for ($y = 0; $y -lt $icon.Height; $y++) {
        $p = $icon.GetPixel($x, $y)
        $max = [Math]::Max($p.R, [Math]::Max($p.G, $p.B))
        $min = [Math]::Min($p.R, [Math]::Min($p.G, $p.B))
        if ($max -gt 150 -and ($max - $min) -lt 70) {
            $icon.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0,0,0,0))
        }
    }
}
$icon.Save((Join-Path $brandDir 'agropulso-icon.png'), [System.Drawing.Imaging.ImageFormat]::Png)
Write-Output ("ICON: " + (Get-Item (Join-Path $brandDir 'agropulso-icon.png')).Length + " bytes")

# --- 2. BACKGROUND: copia a foto da lavoura ---
Copy-Item -Force $field (Join-Path $landDir 'agropulso-hero-background.jpg')
Copy-Item -Force $field (Join-Path $landDir 'agropulso-field-banner.jpg')
Write-Output ("BG: " + (Get-Item (Join-Path $landDir 'agropulso-hero-background.jpg')).Length + " bytes")
