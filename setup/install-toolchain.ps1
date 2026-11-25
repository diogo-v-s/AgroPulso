# ============================================================
# Setup do ambiente - Spring Boot + Angular + Postgres/Docker
# Executar UMA VEZ como ADMINISTRADOR
# Pode ser reexecutado: o winget pula pacotes ja instalados.
# ============================================================

$ErrorActionPreference = 'Stop'
$log = Join-Path $PSScriptRoot 'install-log.txt'

function Log([string]$msg) {
    $linha = "[{0}] {1}" -f (Get-Date -Format 'HH:mm:ss'), $msg
    Write-Output $linha
    Add-Content -Path $log -Value $linha
}

function Install-Pkg([string]$id, [string]$nome) {
    Log "Instalando $nome ($id) ..."
    winget install --id $id --exact --accept-package-agreements --accept-source-agreements --silent
    if ($LASTEXITCODE -ne 0 -and $LASTEXITCODE -ne 8) {
        Log "AVISO: $nome retornou codigo $LASTEXITCODE (pode ja estar instalado)."
    } else {
        Log "OK: $nome"
    }
}

Log "========== INICIO DO SETUP =========="

# --- 1. JDK 21 (Temurin) ---
Install-Pkg 'EclipseAdoptium.Temurin.21.JDK' 'JDK 21 Temurin'

# --- 2. Node.js 22 LTS (compatibilidade com Angular) ---
Install-Pkg 'OpenJS.NodeJS.22' 'Node.js 22 LTS'

# --- 3. Docker Desktop (Postgres + deploy) ---
Install-Pkg 'Docker.DockerDesktop' 'Docker Desktop'

# --- 4. Atualiza PATH do processo atual ---
$env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' +
            [Environment]::GetEnvironmentVariable('Path', 'User')

# --- 5. JAVA_HOME ---
$jdk = Get-ChildItem 'C:\Program Files\Eclipse Adoptium' -Directory -ErrorAction SilentlyContinue |
       Where-Object { $_.Name -like 'jdk-21*' } |
       Select-Object -First 1
if ($jdk) {
    [Environment]::SetEnvironmentVariable('JAVA_HOME', $jdk.FullName, 'Machine')
    $env:JAVA_HOME = $jdk.FullName
    Log "JAVA_HOME definido: $($jdk.FullName)"
} else {
    Log "AVISO: JDK 21 nao encontrado em 'Program Files'. Ajuste o JAVA_HOME manualmente."
}

# --- 6. Angular CLI ---
Log "Instalando Angular CLI (npm install -g @angular/cli) ..."
npm install -g @angular/cli
if ($LASTEXITCODE -ne 0) {
    Log "AVISO: falha ao instalar Angular CLI (codigo $LASTEXITCODE)."
} else {
    Log "OK: Angular CLI"
}

# --- 7. Verificacao final ---
Log "========== VERIFICACAO =========="
foreach ($cmd in @('java', 'javac', 'node', 'npm', 'ng', 'docker', 'git')) {
    $c = Get-Command $cmd -ErrorAction SilentlyContinue
    if ($c) {
        Log ("{0,-8} -> {1}" -f $cmd, $c.Source)
    } else {
        Log ("{0,-8} -> NAO ENCONTRADO (pode exigir reboot/relogin)" -f $cmd)
    }
}
Log "java -version:"
& java -version 2>&1 | ForEach-Object { Log $_ }
Log "node -v: $(& node -v 2>&1)"
Log "npm -v: $(& npm -v 2>&1)"
Log "========== FIM DO SETUP =========="
Log "REINICIE o computador (Docker costuma exigir) e depois abra um NOVO terminal."
