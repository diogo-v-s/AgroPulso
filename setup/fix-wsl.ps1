$ErrorActionPreference = 'Continue'
$log = Join-Path $PSScriptRoot 'wsl-setup.log'
function L([string]$msg) {
    $line = "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $msg
    Write-Output $line
    Add-Content -Path $log -Value $line
}

L '========== INICIO WSL SETUP =========='
L '--- wsl --update ---'
wsl --update 2>&1 | ForEach-Object { L $_ }
L '--- wsl --install -d Ubuntu --no-launch ---'
wsl --install -d Ubuntu --no-launch 2>&1 | ForEach-Object { L $_ }
L '--- wsl --status ---'
wsl --status 2>&1 | ForEach-Object { L $_ }
L '--- wsl --list --verbose ---'
wsl --list --verbose 2>&1 | ForEach-Object { L $_ }
L '========== FIM WSL SETUP =========='
L 'Se o kernel foi instalado, pode ser necessario REINICIAR novamente.'
