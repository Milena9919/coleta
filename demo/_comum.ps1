# Funções usadas por todos os scripts de demonstração.
$ErrorActionPreference = 'Stop'
$PRODUTOR = 'http://localhost:8080'
$RABBIT_API = 'http://localhost:15672/api'
$RABBIT_AUTH = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('guest:guest')) }

# Consumidor -> endereço da API de consulta
$CONSUMIDORES = [ordered]@{
    'Operacao'    = 'http://localhost:8081'
    'Comunicacao' = 'http://localhost:8082'
    'Triagem'     = 'http://localhost:8083'
    'Auditoria'   = 'http://localhost:8084'
    'Indicadores' = 'http://localhost:8085'   # as 2 instâncias leem o mesmo banco
}

# Matriz de roteamento ESPERADA (evento x consumidor)
$MATRIZ = @{
    'coleta.concluida'  = @('Operacao', 'Comunicacao', 'Auditoria', 'Indicadores')
    'coleta.cancelada'  = @('Comunicacao', 'Auditoria')
    'triagem.aprovada'  = @('Triagem', 'Auditoria')
    'triagem.reprovada' = @('Comunicacao', 'Triagem', 'Auditoria')
}

function Pausa([string]$texto = 'Enter para continuar') {
    Read-Host "`n>>> $texto" | Out-Null
}

function Titulo([string]$texto) {
    Write-Host ''
    Write-Host ('=' * 70) -ForegroundColor DarkCyan
    Write-Host "  $texto" -ForegroundColor Cyan
    Write-Host ('=' * 70) -ForegroundColor DarkCyan
}

function Publicar([string]$rota, $corpo = $null) {
    $json = if ($corpo) { $corpo | ConvertTo-Json } else { '{}' }
    $evento = Invoke-RestMethod -Method Post -Uri "$PRODUTOR/eventos/$rota" -ContentType 'application/json; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($json))
    Write-Host "Publicado: $($evento.tipo)  eventId=$($evento.eventId)" -ForegroundColor Green
    return $evento
}

function Republicar([string]$eventId) {
    $evento = Invoke-RestMethod -Method Post -Uri "$PRODUTOR/eventos/$eventId/republicar"
    Write-Host "REPUBLICADO (mesmo eventId): $($evento.tipo)  eventId=$($evento.eventId)" -ForegroundColor Yellow
    return $evento
}

function Mostrar-Previsao([string]$tipo) {
    Write-Host "`nPREVISAO para '$tipo':" -ForegroundColor Magenta
    foreach ($nome in $CONSUMIDORES.Keys) {
        $deve = $MATRIZ[$tipo] -contains $nome
        $txt = if ($deve) { 'DEVE receber' } else { 'NAO deve receber' }
        Write-Host ("  {0,-12} {1}" -f $nome, $txt)
    }
}

# Pergunta a cada consumidor se ele processou o evento e compara com a matriz.
function Mostrar-Quem-Processou([string]$eventId, [string]$tipo) {
    Write-Host "`nRESULTADO REAL (consultando cada consumidor):" -ForegroundColor Magenta
    $linhas = foreach ($nome in $CONSUMIDORES.Keys) {
        $url = $CONSUMIDORES[$nome]
        try {
            $r = Invoke-RestMethod -Uri "$url/processados/$eventId" -TimeoutSec 3
            $proc = [bool]$r.processado
            $status = if ($proc) { "processou ($($r.processadoPor))" } else { 'nao recebeu' }
        } catch {
            $proc = $false
            $status = 'OFFLINE'
        }
        $esperado = if ($tipo) { $MATRIZ[$tipo] -contains $nome } else { $null }
        $confere = if ($null -eq $esperado) { '' }
                   elseif ($status -eq 'OFFLINE' -and $esperado) { 'PENDENTE (na fila)' }
                   elseif ($esperado -eq $proc) { 'OK' } else { 'DIFERENTE' }
        [pscustomobject]@{ Consumidor = $nome; Status = $status; Esperado = $(if ($esperado) { 'sim' } elseif ($null -ne $esperado) { 'nao' }); Confere = $confere }
    }
    $linhas | Format-Table -AutoSize | Out-Host
}

function Mostrar-Fila([string]$fila) {
    $q = Invoke-RestMethod -Uri "$RABBIT_API/queues/%2F/$fila" -Headers $RABBIT_AUTH
    Write-Host ("Fila {0,-20} pendentes(ready)={1}  em processamento(unacked)={2}  consumidores conectados={3}" -f `
        $fila, $q.messages_ready, $q.messages_unacknowledged, $q.consumers) -ForegroundColor Yellow
}

function Mostrar-Regioes {
    Write-Host "`nPeso acumulado por regiao (Indicadores):" -ForegroundColor Magenta
    (Invoke-RestMethod -Uri 'http://localhost:8085/indicadores/regioes') |
        Select-Object regiao, peso_total_kg, quantidade_coletas | Format-Table -AutoSize | Out-Host
}

# Roda "docker compose ..." sem que o PowerShell 5.1 trate o progresso (escrito em stderr) como erro.
function Compose {
    $antes = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { & cmd /c "docker compose $args 2>&1" | ForEach-Object { "$_" } }
    finally { $ErrorActionPreference = $antes }
}

function Aguardar([int]$segundos = 2) {
    Write-Host "(aguardando $segundos s para os consumidores processarem...)" -ForegroundColor DarkGray
    Start-Sleep -Seconds $segundos
}
