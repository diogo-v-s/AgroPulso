# Popula o banco com um cenario mais rico para testes/demo
$ErrorActionPreference = 'Continue'
$base = 'http://localhost:8080'
$json = 'application/json'

function Login([string]$email, [string]$password) {
    $body = @{ email = $email; password = $password } | ConvertTo-Json
    return Invoke-RestMethod -Uri "$base/api/auth/login" -Method Post -Body $body -ContentType $json
}

Write-Output '=== 1. LOGIN ADMIN ==='
$admin = Login 'diogo@agropulso.test' 'senha12345'
$adminHeader = @{ Authorization = "Bearer $($admin.accessToken)" }
Write-Output 'OK'

Write-Output '=== 2. CRIAR USUARIO PRODUTOR ==='
try {
    $body = @{ name = 'Produtor Secundario'; email = 'produtor@agropulso.test'; password = 'senha12345' } | ConvertTo-Json
    $p = Invoke-RestMethod -Uri "$base/api/auth/register" -Method Post -Body $body -ContentType $json
    Write-Output ("Criado: " + $p.user.email + " (" + $p.user.role + ")")
} catch {
    Write-Output ("Ja existe ou erro: " + $_.Exception.Message)
}

Write-Output '=== 3. CRIAR MAIS PROPRIEDADES E TALHOES ==='
$props = @(
    @{ name = 'Sitio Norte'; address = 'Rodovia BR-153, km 40'; city = 'Apartecida do Tabuado'; state = 'MS' },
    @{ name = 'Fazenda Sul'; address = 'Estrada Rural, s/n'; city = 'Maringa'; state = 'PR' }
)
$crops = Invoke-RestMethod "$base/api/crops" -Headers $adminHeader
$soja = ($crops | Where-Object { $_.name -eq 'Soja' } | Select-Object -First 1).id
$milho = ($crops | Where-Object { $_.name -eq 'Milho' } | Select-Object -First 1).id
$cafe = ($crops | Where-Object { $_.name -eq 'Cafe' } | Select-Object -First 1).id

foreach ($prop in $props) {
    try {
        $created = Invoke-RestMethod -Uri "$base/api/properties" -Method Post -Body ($prop | ConvertTo-Json) -Headers $adminHeader -ContentType $json
        Write-Output ("Propriedade: " + $created.name)
        $plots = @(
            @{ name = "$($created.name) - Talhao 1"; areaHa = 20.0; latitude = -23.5; longitude = -51.2; cropId = $milho; plantingDate = '2026-09-15' },
            @{ name = "$($created.name) - Talhao 2"; areaHa = 8.0; latitude = -23.6; longitude = -51.3; cropId = $cafe; plantingDate = '2026-08-01' }
        )
        foreach ($plot in $plots) {
            try {
                $r = Invoke-RestMethod -Uri "$base/api/properties/$($created.id)/plots" -Method Post -Body ($plot | ConvertTo-Json) -Headers $adminHeader -ContentType $json
                Write-Output ("  Talhao: " + $r.name)
            } catch { Write-Output ("  ERRO talhao: " + $_.Exception.Message) }
        }
    } catch { Write-Output ("ERRO propriedade: " + $_.Exception.Message) }
}

Write-Output '=== 4. AJUSTAR REGRAS PARA DISPARAR ALERTAS (demo) ==='
docker exec agropulso-postgres psql -U postgres -d agropulso -c "update alert_rules set threshold_value = 2 where type = 'DRY_SPELL'; update alert_rules set threshold_value = 1 where type = 'HEAT_STRESS';" 2>&1

Write-Output '=== 5. REPROCESSAR INGESTAO (pode levar ~1 min) ==='
try {
    Invoke-RestMethod -Uri "$base/api/ingestion/history" -Method Post -Headers $adminHeader | ConvertTo-Json
} catch { Write-Output ("ERRO: " + $_.Exception.Message) }

Write-Output '=== 6. RESULTADO ==='
$dashboard = Invoke-RestMethod "$base/api/dashboard" -Headers $adminHeader
$dashboard | ConvertTo-Json -Depth 6
Write-Output '--- contagens ---'
docker exec agropulso-postgres psql -U postgres -d agropulso -c "select (select count(*) from users) as usuarios, (select count(*) from properties) as propriedades, (select count(*) from plots) as talhoes, (select count(*) from climate_readings) as leituras, (select count(*) from indicators) as indicadores, (select count(*) from alerts) as alertas, (select count(*) from login_history) as historico;" 2>&1
