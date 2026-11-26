# Roteiro de Testes e Demonstracao

## Preparacao
Suba o ambiente completo com:
```bash
docker compose up -d --build
```
Painel RabbitMQ: `http://localhost:15672` (login: `guest` / `guest`).

## Execucao dos Testes (Scripts PowerShell)
1. **Contrato e Arquitetura:** `.\demo\1-contrato.ps1` - Publica `coleta.concluida` e valida o JSON na Auditoria.
2. **Roteamento:** `.\demo\2-roteamento.ps1` - Publica os 4 eventos e valida a matriz nas filas.
3. **Trabalho Concorrente:** `.\demo\3-concorrencia.ps1` - Publica 10 eventos e comprova a divisao entre `indicadores-1` e `indicadores-2` (`prefetch: 1`).
4. **Interrupcao e Recuperacao:** `.\demo\4-interrupcao.ps1` - Para o container `comunicacao`, publica evento (fica retido na fila duravel) e religa o servico para processar a pendencia.
5. **Duplicidade e Idempotencia:** `.\demo\5-duplicidade.ps1` - Republica o mesmo `eventId` 3 vezes e comprova que o peso e somado apenas uma vez pela chave primaria `(consumidor, event_id)` no PostgreSQL.
6. **Confirmacao (ACK):** Configurado com `acknowledge-mode: manual`. O consumidor executa `basicAck` somente apos o `commit` da transacao no banco. Em caso de falha, envia `basicNack` para a DLQ (`coleta.dlq`).
