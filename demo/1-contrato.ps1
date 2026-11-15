# ETAPA 1 - Arquitetura e contrato: publica uma coleta concluída e mostra o JSON.
. "$PSScriptRoot\_comum.ps1"

Titulo 'ETAPA 1 - Contrato do evento (JSON)'
Write-Host 'Publicando uma "coleta concluida" com dados ficticios...'
$evento = Publicar 'coleta-concluida'

Write-Host "`nEste e o JSON que vai para a exchange 'coleta.events' com routing key = tipo:" -ForegroundColor Magenta
$evento | ConvertTo-Json -Depth 5 | Out-Host

Aguardar
Write-Host "`nComo esse evento ficou registrado na Auditoria:" -ForegroundColor Magenta
(Invoke-RestMethod "http://localhost:8084/auditoria/eventos?eventId=$($evento.eventId)") | Format-List | Out-Host
