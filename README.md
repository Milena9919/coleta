# Coleta Seletiva Municipal — Mensageria com RabbitMQ

Trabalho final de Sistemas Distribuídos e Cloud Computing — Tema 10.

**Integrantes:** _(preencher)_ · _(preencher)_ · _(preencher)_ · _(preencher)_ · _(preencher)_

---

## 1. Visão geral

Uma **API produtora** (Spring Boot) registra fatos do domínio e publica eventos JSON numa
**exchange do tipo topic** (`coleta.events`). Cinco **consumidores independentes** (cada um é uma
aplicação Spring Boot separada) recebem só o que lhes interessa, aplicam seu efeito no banco
PostgreSQL e confirmam o consumo (ACK).

```mermaid
flowchart TD
    U[Funcionário / Teste] -->|POST /eventos/...| P[API Produtora<br/>Spring Boot]
    P -->|evento JSON<br/>routing key = tipo| X{{Exchange TOPIC<br/>coleta.events}}
    X -->|coleta.concluida| Q1[Fila coleta.operacao]
    X -->|coleta.concluida<br/>coleta.cancelada<br/>triagem.reprovada| Q2[Fila coleta.comunicacao]
    X -->|triagem.*| Q3[Fila coleta.triagem]
    X -->|#| Q4[Fila coleta.auditoria]
    X -->|coleta.concluida| Q5[Fila coleta.indicadores]
    Q1 --> C1[Consumidor Operação]
    Q2 --> C2[Consumidor Comunicação]
    Q3 --> C3[Consumidor Triagem]
    Q4 --> C4[Consumidor Auditoria]
    Q5 --> C5a[Indicadores - instância 1]
    Q5 --> C5b[Indicadores - instância 2]
    C1 & C2 & C3 & C4 & C5a & C5b --> DB[(PostgreSQL)]
    Q1 & Q2 & Q3 & Q4 & Q5 -. NACK .-> DLQ[DLX coleta.events.dlx → fila coleta.dlq]
```

### Estrutura do repositório

| Pasta | O que é |
|---|---|
| `common/` | Código compartilhado: contrato `Evento`, tipos, **topologia do RabbitMQ** (`TopologiaRabbit`), **idempotência** |
| `produtor/` | API REST que dispara os 4 eventos (porta 8080) |
| `consumidor-operacao/` | Consumidor 1 (porta 8081) |
| `consumidor-comunicacao/` | Consumidor 2 (porta 8082) |
| `consumidor-triagem/` | Consumidor 3 (porta 8083) |
| `consumidor-auditoria/` | Consumidor 4 (porta 8084) |
| `consumidor-indicadores/` | Consumidor 5 — roda 2 instâncias (portas 8085 e 8086) |
| `db/init.sql` | Criação das tabelas |
| `docker-compose.yml` | Sobe RabbitMQ, PostgreSQL e todas as aplicações |
| `demo/` | Scripts PowerShell, um para cada etapa da apresentação |

Cada consumidor tem 3 classes, sempre com o mesmo papel:
`*Listener` (recebe da fila e faz ACK/NACK) → `*Servico` (efeito no banco, com idempotência) → `*Controller` (consulta do efeito).

---

## 2. Como executar

Pré-requisito: **Docker Desktop**. (Não precisa ter Java nem Maven: a compilação acontece dentro do Docker.)

```bash
docker compose up -d --build
```

Aguarde ~30 s e confira:

- Painel do RabbitMQ: http://localhost:15672 (usuário `guest`, senha `guest`) → abas *Exchanges* e *Queues*
- Produtor: http://localhost:8080/eventos

Parar/iniciar um consumidor isoladamente:

```bash
docker compose stop comunicacao
```

```bash
docker compose start comunicacao
```

Ver logs de um consumidor (ex.: as duas instâncias de indicadores):

```bash
docker compose logs -f indicadores-1 indicadores-2
```

Zerar tudo (apaga dados do banco e filas):

```bash
docker compose down -v
```

> **Docker Desktop não inicia (Windows)?** Se o log `%LOCALAPPDATA%\Docker\log\host\com.docker.backend.exe.log`
> mostrar `remove ...dockerInference` ou `...engine.sock: Não é possível o acesso ao arquivo pelo sistema`,
> são arquivos de socket que ficaram travados após uma queda. Feche o Docker Desktop e apague-os pelo WSL
> (o Windows não consegue):
> `wsl -d docker-desktop -e sh -c "rm -f /mnt/host/c/Users/$env:USERNAME/AppData/Local/Docker/run/* /mnt/host/c/Users/$env:USERNAME/AppData/Local/docker-secrets-engine/*.sock"`
> Depois, `wsl --shutdown` e abra o Docker Desktop de novo.

> Rodar fora do Docker (opcional, pela IDE): Java 17 + Maven. Suba só `rabbitmq` e `postgres`
> (`docker compose up -d rabbitmq postgres`) e execute cada `*Application` pela IDE.
> Para a 2ª instância de indicadores use as variáveis `SERVER_PORT=8086` e `APP_INSTANCIA=indicadores-2`.

---

## 3. Contrato do evento (JSON)

```json
{
  "eventId": "3b6f0f0e-6d1a-4b8e-9a51-2f1f3c1a9e77",
  "tipo": "coleta.concluida",
  "ocorridoEm": "2026-11-15T13:42:10.512Z",
  "dados": {
    "coletaId": "COL-4821",
    "rota": "R-07",
    "regiao": "Sul",
    "pontoRecolhimento": "Ecoponto Vila Nova",
    "pesoKg": 320.5
  }
}
```

| Campo | Significado |
|---|---|
| `eventId` | Identificador único (UUID). Usado na **idempotência**. Ao republicar para o teste de duplicidade, o **mesmo** id é reaproveitado. |
| `tipo` | Tipo do fato, no formato `familia.fato`. **É também a routing key.** |
| `ocorridoEm` | Momento em que o fato ocorreu (ISO-8601, UTC). |
| `dados` | Campos de negócio de cada tipo (ver abaixo). |

| Tipo | Campos em `dados` |
|---|---|
| `coleta.concluida` | `coletaId`, `rota`, `regiao`, `pontoRecolhimento`, `pesoKg` |
| `coleta.cancelada` | `coletaId`, `rota`, `regiao`, `motivo` |
| `triagem.aprovada` | `loteId`, `coletaId`, `material` |
| `triagem.reprovada` | `loteId`, `coletaId`, `material`, `motivo` |

---

## 4. Configuração do RabbitMQ

A topologia está em **um único arquivo**: [`TopologiaRabbit.java`](common/src/main/java/br/edu/coleta/common/mensageria/TopologiaRabbit.java).
Todas as aplicações a carregam; a primeira que conecta cria exchange, filas e bindings, e as demais
apenas confirmam (declaração idempotente). Assim, `docker compose up` reproduz a configuração do zero.

| Elemento | Nome | Tipo / propriedades |
|---|---|---|
| Exchange principal | `coleta.events` | **topic**, durável |
| Filas | `coleta.operacao`, `coleta.comunicacao`, `coleta.triagem`, `coleta.auditoria`, `coleta.indicadores` | duráveis, com dead-letter para `coleta.events.dlx` |
| Dead-letter | `coleta.events.dlx` → `coleta.dlq` | fanout; recebe mensagens rejeitadas (NACK) |

### Bindings (critérios de encaminhamento)

| Fila | Binding key | Por quê |
|---|---|---|
| `coleta.operacao` | `coleta.concluida` | Seleção por evento: só um tipo |
| `coleta.comunicacao` | `coleta.concluida`, `coleta.cancelada`, `triagem.reprovada` | Três eventos específicos, de famílias diferentes → três bindings |
| `coleta.triagem` | `triagem.*` | Acompanha a **família** inteira, inclusive fatos novos |
| `coleta.auditoria` | `#` | Recebimento **abrangente**: tudo |
| `coleta.indicadores` | `coleta.concluida` | Só um tipo; **uma fila com dois consumidores** (competing consumers) |

### Matriz de roteamento (evento × consumidor)

| Evento | Operação | Comunicação | Triagem | Auditoria | Indicadores |
|---|:-:|:-:|:-:|:-:|:-:|
| `coleta.concluida` | ✅ | ✅ | — | ✅ | ✅ (1 instância) |
| `coleta.cancelada` | — | ✅ | — | ✅ | — |
| `triagem.aprovada` | — | — | ✅ | ✅ | — |
| `triagem.reprovada` | — | ✅ | ✅ | ✅ | — |

### Evento novo de uma família já acompanhada

Ex.: `triagem.em-analise`. Casa com `triagem.*` e com `#` → **Triagem e Auditoria recebem
automaticamente**, sem mudar código nem configuração. O consumidor de Triagem deriva o resultado
do próprio tipo (`EM-ANALISE`). Comunicação não recebe, porque se inscreveu em tipos específicos.

### Evento que não atende a nenhuma regra específica

Ex.: `coleta.agendada`. Não casa com nenhum binding específico, mas casa com `#` → **apenas a
Auditoria recebe** (fica registrado no histórico). Se um dia não houvesse o `#`, o broker devolveria a
mensagem ao produtor (`mandatory=true`) e o produtor registraria um aviso de "evento não roteado" no log.

Ambos podem ser testados com:

```bash
curl -X POST localhost:8080/eventos/personalizado -H "Content-Type: application/json" -d "{\"tipo\":\"triagem.em-analise\",\"dados\":{\"loteId\":\"LOTE-1\"}}"
```

### Comparação com outros tipos de exchange

| Critério | **Direct** | **Fanout** | **Topic (escolhida)** |
|---|---|---|---|
| Seleção por evento (Operação, Indicadores) | ✅ binding = tipo exato | ❌ toda fila recebe tudo | ✅ binding = tipo exato |
| Acompanhar uma família (Triagem: `triagem.*`) | ⚠️ um binding por tipo; tipo novo exige novo binding | ❌ | ✅ curinga `*`, tipo novo chega sozinho |
| Recebimento abrangente (Auditoria) | ⚠️ precisa de binding para cada tipo | ✅ natural | ✅ curinga `#` |
| Os três ao mesmo tempo, numa exchange só | ❌ | ❌ | ✅ |

A **headers exchange** também resolveria, mas roteia por cabeçalhos em vez da routing key; é mais
verbosa e não tem curingas hierárquicos, então não traz vantagem aqui.

---

## 5. Processamento, confirmação e idempotência

### Quando a entrega é confirmada (ACK)

Os consumidores usam **ACK manual** (`acknowledge-mode: manual`, `prefetch: 1`):

1. O RabbitMQ entrega a mensagem; ela fica **unacked** (não é apagada).
2. O `*Servico` processa dentro de uma **transação** no banco (marca de idempotência + efeito).
3. **Depois do commit**, o `*Listener` chama `basicAck` → só então o RabbitMQ apaga a mensagem.
4. Se der erro, `basicNack(requeue=false)` → a mensagem vai para a `coleta.dlq` para análise (sem loop infinito).
5. Se o consumidor cair **antes** do ACK, o RabbitMQ reentrega a mensagem quando ele (ou outra instância) voltar.

Do lado do produtor, usamos **publisher confirms**: a API só responde depois que o broker confirmou
o recebimento. Filas e exchange são duráveis e as mensagens persistentes (padrão do Spring AMQP).

Resultado: entrega **pelo menos uma vez** (*at-least-once*). Por isso é preciso idempotência.

### Idempotência (teste de duplicidade)

Tabela `eventos_processados` com chave primária `(consumidor, event_id)`. No início da transação:

```sql
INSERT INTO eventos_processados (consumidor, event_id, instancia) VALUES (?, ?, ?)
ON CONFLICT (consumidor, event_id) DO NOTHING
```

- Inseriu 1 linha → primeira vez → aplica o efeito (ex.: soma o peso na região).
- Inseriu 0 linhas → já processado → ignora, mas **faz ACK** (a mensagem foi tratada com sucesso).

Como a marca e o efeito estão na mesma transação, não existe o caso "marcou mas não somou" nem
"somou mas não marcou". E como o banco é compartilhado, funciona mesmo que a cópia repetida caia na
**outra** instância de Indicadores.

### Distribuição entre instâncias

As duas instâncias de Indicadores consomem da **mesma fila**. O RabbitMQ entrega cada mensagem a
**um** consumidor só (round-robin, com `prefetch: 1` para não acumular em uma delas). Em condições
normais há uma única execução por evento; a idempotência cobre os casos anormais (queda antes do ACK).

---

## 6. Procedimento de teste (scripts da demonstração)

Com tudo rodando (`docker compose up -d --build`), em um PowerShell na pasta do projeto:

| Etapa | Script | O que demonstra |
|---|---|---|
| 1 | `.\demo\1-contrato.ps1` | Publica um evento e mostra o JSON |
| 2 | `.\demo\2-roteamento.ps1` | Para cada um dos 4 eventos: previsão → publicação → quem realmente processou |
| 3 | `.\demo\3-concorrencia.ps1` | 10 eventos divididos entre as 2 instâncias de Indicadores |
| 4 | `.\demo\4-interrupcao.ps1` | Para Comunicação, publica, mostra a pendência na fila, religa e mostra a retomada |
| 5 | `.\demo\5-duplicidade.ps1` | Republica o mesmo `eventId` e mostra que o peso da região não muda |

> Se o PowerShell bloquear scripts: `Set-ExecutionPolicy -Scope Process Bypass`

### Endpoints

| Aplicação | Endpoint |
|---|---|
| Produtor | `POST /eventos/coleta-concluida`, `/coleta-cancelada`, `/triagem-aprovada`, `/triagem-reprovada` (corpo opcional sobrescreve campos, ex. `{"regiao":"Sul","pesoKg":100}`) |
| Produtor | `POST /eventos/coletas-concluidas/lote?quantidade=10`, `POST /eventos/{eventId}/republicar`, `POST /eventos/personalizado`, `GET /eventos` |
| Todos os consumidores | `GET /processados/{eventId}` |
| Operação :8081 | `GET /operacao/coletas` |
| Comunicação :8082 | `GET /comunicacao/avisos` |
| Triagem :8083 | `GET /triagem/lotes?loteId=` |
| Auditoria :8084 | `GET /auditoria/eventos?eventId=&tipo=&de=&ate=` (datas ISO, ex. `2026-11-15T00:00:00Z`) |
| Indicadores :8085/:8086 | `GET /indicadores/regioes`, `GET /indicadores/processamentos` |

---

## 7. Principais decisões técnicas

1. **Exchange topic** com routing key = tipo do evento (`familia.fato`): atende seleção por evento, família e tudo numa exchange só.
2. **Uma fila por responsabilidade**: cada consumidor recebe sua própria cópia e é independente (um parado não afeta os outros; a fila dele acumula).
3. **Indicadores com uma fila e dois consumidores** (competing consumers) para dividir o trabalho.
4. **ACK manual após o commit** + **DLQ** para falhas.
5. **Idempotência no banco** por `(consumidor, eventId)`, na mesma transação do efeito.
6. **Topologia declarada no código compartilhado** e ambiente inteiro em **docker-compose** → reprodutível.
7. **Multi-módulo Maven**: código comum compartilhado, mas cada consumidor é um processo separado.
