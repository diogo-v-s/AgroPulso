$ErrorActionPreference = 'Continue'
$base = 'http://localhost:8080'
$json = 'application/json'

function Show([string]$label, $value) {
    Write-Output "--- $label ---"
    $value | ConvertTo-Json -Depth 6
}

Write-Output '=== 1. HEALTH ==='
try { Show 'health' (Invoke-RestMethod "$base/actuator/health") } catch { Write-Output "ERRO: $($_.Exception.Message)" }

Write-Output '=== 2. REGISTER ==='
$reg = @{ name = 'Diogo'; email = 'diogo@agropulso.test'; password = 'senha12345' } | ConvertTo-Json
try {
    $auth = Invoke-RestMethod -Uri "$base/api/auth/register" -Method Post -Body $reg -ContentType $json
    Show 'register' $auth
    $token = $auth.accessToken
    Write-Output ("TOKEN (inicio): " + $token.Substring(0, [Math]::Min(40, $token.Length)) + '...')
} catch {
    Write-Output "ERRO: $($_.Exception.Message)"
    if ($_.ErrorDetails.Message) { Write-Output $_.ErrorDetails.Message }
}

if ($token) {
    $headers = @{ Authorization = "Bearer $token" }

    Write-Output '=== 3. ME ==='
    try { Show 'me' (Invoke-RestMethod "$base/api/auth/me" -Headers $headers) } catch { Write-Output "ERRO: $($_.Exception.Message)" }

    Write-Output '=== 4. CROPS ==='
    try { Show 'crops' (Invoke-RestMethod "$base/api/crops" -Headers $headers) } catch { Write-Output "ERRO: $($_.Exception.Message)" }

    Write-Output '=== 5. CREATE PROPERTY ==='
    $prop = @{ name = 'Fazenda Teste'; address = 'Rua Principal, 100'; city = 'Londrina'; state = 'PR' } | ConvertTo-Json
    try {
        $created = Invoke-RestMethod -Uri "$base/api/properties" -Method Post -Body $prop -Headers $headers -ContentType $json
        Show 'property' $created
        $propertyId = $created.id
    } catch {
        Write-Output "ERRO: $($_.Exception.Message)"
        if ($_.ErrorDetails.Message) { Write-Output $_.ErrorDetails.Message }
    }

    Write-Output '=== 6. CREATE PLOT ==='
    if ($propertyId) {
        $crops = Invoke-RestMethod "$base/api/crops" -Headers $headers
        $sojaId = ($crops | Where-Object { $_.name -eq 'Soja' } | Select-Object -First 1).id
        $plot = @{
            name = 'Talhao A'; areaHa = 12.5; latitude = -23.3; longitude = -51.1
            cropId = $sojaId; plantingDate = '2026-10-01'
        } | ConvertTo-Json
        try { Show 'plot' (Invoke-RestMethod -Uri "$base/api/properties/$propertyId/plots" -Method Post -Body $plot -Headers $headers -ContentType $json) }
        catch { Write-Output "ERRO: $($_.Exception.Message)"; if ($_.ErrorDetails.Message) { Write-Output $_.ErrorDetails.Message } }
    }

    Write-Output '=== 7. DASHBOARD ==='
    try { Show 'dashboard' (Invoke-RestMethod "$base/api/dashboard" -Headers $headers) } catch { Write-Output "ERRO: $($_.Exception.Message)" }

    Write-Output '=== 8. LOGOUT ==='
    try { Invoke-RestMethod -Uri "$base/api/auth/logout" -Method Post -Headers $headers | Out-Null; Write-Output 'logout OK' }
    catch { Write-Output "ERRO: $($_.Exception.Message)" }
}

Write-Output '=== 9. LOGIN COM SENHA ERRADA (deve ser 401) ==='
$bad = @{ email = 'diogo@agropulso.test'; password = 'senhaERRADA' } | ConvertTo-Json
try {
    Invoke-RestMethod -Uri "$base/api/auth/login" -Method Post -Body $bad -ContentType $json | Out-Null
    Write-Output 'PROBLEMA: login com senha errada retornou sucesso!'
} catch {
    Write-Output ("Esperado -> " + $_.Exception.Message)
    if ($_.ErrorDetails.Message) { Write-Output $_.ErrorDetails.Message }
}

Write-Output '=== 10. ACESSO SEM TOKEN (deve ser 401) ==='
try {
    Invoke-RestMethod "$base/api/properties" | Out-Null
    Write-Output 'PROBLEMA: acessou sem token!'
} catch {
    Write-Output ("Esperado -> " + $_.Exception.Message)
    if ($_.ErrorDetails.Message) { Write-Output $_.ErrorDetails.Message }
}
