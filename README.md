# Coleta Seletiva Municipal - Mensageria com RabbitMQ

## 1. Identificacao do Grupo
- **Grupo / Tema:** Tema 10 - Coleta Seletiva Municipal (Sistemas Distribuidos e Cloud Computing)
- **Integrantes:**
  - Gabriel Cordeiro
  - Jose Gabriel
  - Lais de Oliveira
  - Milena Romano
  - Thiago Machado

## 2. Descricao do Projeto
Solucao baseada em mensageria com RabbitMQ, Java 17, Spring Boot 3.3.5 e PostgreSQL 16. Uma API produtora publica eventos JSON na exchange `coleta.events` (tipo `topic`) e cinco setores consumidores processam os eventos de forma independente, idempotente e tolerante a falhas.

## 3. Preparacao do Ambiente
Pre-requisitos: **Docker** e **Docker Compose** instalados (a compilacao Java/Maven ocorre automaticamente dentro do Docker).

## 4. Configuracao do RabbitMQ (`definitions.json`)
O arquivo `definitions.json` na raiz contem a exchange `coleta.events`, a DLX `coleta.events.dlx`, as 5 filas de consumo, a fila `coleta.dlq` e todos os bindings.
Para importar em uma instancia limpa do RabbitMQ:
1. Acesse o painel `http://localhost:15672` (usuario `guest`, senha `guest`).
2. Na aba **Overview**, role ate **Import definitions**.
3. Selecione `definitions.json` e clique em **Upload broker definitions**.

## 5. Execucao da Aplicacao
### 5.1 Inicializacao do Produtor e dos Consumidores
Para subir o RabbitMQ, PostgreSQL, a API produtora (porta `8080`) e todos os consumidores (portas `8081` a `8086`):
```bash
docker compose up -d --build
```
Para iniciar individualmente via Docker Compose:
- **Produtor:** `docker compose up -d produtor`
- **Consumidores:** `docker compose up -d operacao comunicacao triagem auditoria indicadores-1 indicadores-2`

### 5.2 Publicacao dos Quatro Eventos do Cenario
Com a aplicacao no ar, execute via terminal (PowerShell ou curl):
1. **Coleta Concluida:** `curl -X POST http://localhost:8080/eventos/coleta-concluida`
2. **Coleta Cancelada:** `curl -X POST http://localhost:8080/eventos/coleta-cancelada`
3. **Triagem Aprovada:** `curl -X POST http://localhost:8080/eventos/triagem-aprovada`
4. **Triagem Reprovada:** `curl -X POST http://localhost:8080/eventos/triagem-reprovada`

## 6. Documentacao da Solucao
- [Diagrama da Arquitetura](docs/arquitetura.png)
- [Matriz Evento x Consumidor](docs/matriz-eventos-consumidores.md)
- [Exemplo do Contrato JSON](docs/exemplo-evento.json)
- [Decisoes de Roteamento e Comparacao de Exchanges](docs/decisoes-roteamento.md)
- [Roteiro Completo de Testes](docs/roteiro-testes.md)
