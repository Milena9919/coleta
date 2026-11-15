# ETAPA 4 - Interrupção e recuperação: para Comunicação, publica, mostra a pendência e religa.
. "$PSScriptRoot\_comum.ps1"
Push-Location "$PSScriptRoot\.."
try {
    Titulo 'ETAPA 4 - Parando o consumidor de Comunicacao'
    Compose stop comunicacao | Out-Host
    Mostrar-Fila 'coleta.comunicacao'

    Pausa "Publicar 'coleta.cancelada' (Comunicacao e Auditoria devem receber)?"
    $evento = Publicar 'coleta-cancelada'
    Aguardar
    Mostrar-Quem-Processou $evento.eventId 'coleta.cancelada'
    Write-Host 'Auditoria processou normalmente. A mensagem de Comunicacao ficou guardada na fila:' -ForegroundColor Magenta
    Mostrar-Fila 'coleta.comunicacao'

    Pausa 'Religar o consumidor de Comunicacao?'
    Compose start comunicacao | Out-Host
    Write-Host 'Aguardando a aplicacao subir...' -ForegroundColor DarkGray
    for ($i = 0; $i -lt 60; $i++) {
        try { Invoke-RestMethod "http://localhost:8082/processados/x" -TimeoutSec 2 | Out-Null; break } catch { Start-Sleep 2 }
    }
    Aguardar
    Mostrar-Fila 'coleta.comunicacao'
    Mostrar-Quem-Processou $evento.eventId 'coleta.cancelada'
    Write-Host 'Aviso registrado apos a retomada:' -ForegroundColor Magenta
    (Invoke-RestMethod 'http://localhost:8082/comunicacao/avisos') | Where-Object { $_.event_id -eq $evento.eventId } |
        Select-Object tipo, mensagem, registrado_em | Format-List | Out-Host
}
finally { Pop-Location }
