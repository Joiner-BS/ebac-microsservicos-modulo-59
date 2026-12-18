# Orçamentos com microsserviços — Módulo 59 EBAC

Projeto acadêmico com quatro aplicações Spring Boot independentes: Clientes,
Produtos, Fretes e Orçamentos. O serviço Orçamentos coordena um fluxo HTTP pelos
outros três serviços, preserva os valores utilizados e aplica Circuit Breaker
com fallback na consulta de frete.

## Atendimento ao exercício

| Requisito obrigatório | Implementação | Validação realizada |
|---|---|---|
| No mínimo quatro microsserviços independentes | Quatro projetos, cada um com `pom.xml`, aplicação, configuração e JAR próprios | Inicialização individual e execução dos quatro JARs |
| Dados isolados por serviço | Um banco PostgreSQL, quatro schemas e quatro usuários com permissões próprias | Proprietários e permissões conferidos; acesso cruzado negado |
| Sem relacionamentos entre domínios | IDs externos armazenados como UUID simples; integração por HTTP | Consulta de chaves estrangeiras entre schemas sem resultados |
| Circuit Breaker com fallback | `FreteClient`, Resilience4j e métodos `freteIndisponivel` | Testes automatizados e demonstração no Postman |
| Fluxo atravessando todos os serviços | Orçamentos consulta Clientes, Produtos e Fretes antes de registrar o resultado | Orçamento completo de R$ 405,00 validado |

## Tecnologias

- Java 25.
- Spring Boot 3.5.16 e Maven Wrapper.
- Spring Web, RestClient e Jakarta Validation.
- Spring Data JPA / Hibernate e PostgreSQL.
- Spring Boot Actuator e Spring AOP.
- Resilience4j 2.3.0 (`resilience4j-spring-boot3`).
- JUnit Jupiter e MockRestServiceServer.
- Postman para validação manual.

Não há interface visual. Os valores monetários utilizam `BigDecimal`.

## Arquitetura

```mermaid
flowchart TD
    P["Postman / consumidor HTTP"] --> O["Orçamentos — 8094"]
    O --> C["Clientes — 8091"]
    O --> R["Produtos — 8092"]
    O --> B{"Circuit Breaker de Fretes"}
    B -->|"Chamada permitida"| F["Fretes — 8093"]
    B -->|"Circuito aberto"| D["Frete pendente"]
    F -->|"Conexão, timeout ou HTTP 5xx"| D
```

| Serviço | Pacote principal | Porta | Domínio |
|---|---|---:|---|
| `clientes-service` | `br.com.ebac.clientes` | 8091 | Cliente, nome e região de entrega |
| `produtos-service` | `br.com.ebac.produtos` | 8092 | Produto, nome e preço |
| `fretes-service` | `br.com.ebac.fretes` | 8093 | Tarifa fixa por região |
| `orcamentos-service` | `br.com.ebac.orcamentos` | 8094 | Orçamento, itens e cópia dos dados consultados |

Os serviços não compartilham entidades, repositórios ou bibliotecas de domínio.
Os contratos HTTP são representados por DTOs locais ao consumidor.

### Fluxo de negócio

1. O consumidor envia o ID do cliente, os IDs dos produtos e as quantidades.
2. Orçamentos consulta Clientes para obter nome e região.
3. Orçamentos consulta Produtos para obter nomes e preços.
4. Orçamentos consulta Fretes, por meio do Circuit Breaker.
5. O subtotal é a soma de preço unitário multiplicado pela quantidade de cada item.
6. Orçamentos registra o resultado em suas próprias tabelas e retorna HTTP 201.

As chamadas HTTP acontecem antes da transação de gravação. A leitura posterior
do orçamento utiliza os dados persistidos, sem repetir as consultas externas.

### Valores preservados

O orçamento registra o ID e o nome do cliente, a região, o instante da criação,
os IDs e nomes dos produtos, os preços unitários, as quantidades e os valores
calculados. Alterações posteriores nos serviços externos não reescrevem esse registro.

| Situação do frete | Status do orçamento | Frete | Total |
|---|---|---|---|
| Tarifa disponível | `COMPLETO` | Valor consultado | Subtotal + frete |
| Tarifa igual a zero | `COMPLETO` | `0.00` | Igual ao subtotal |
| Indisponibilidade tratada pelo fallback | `FRETE_PENDENTE` | `null` | `null` |

Orçamentos pendentes não são recalculados automaticamente. Após a recuperação
de Fretes, novos orçamentos podem voltar a ser completos.

## Estrutura do repositório

```text
clientes-service/
produtos-service/
fretes-service/
orcamentos-service/
docs/
    preparacao-banco.sql
    verificacao-isolamento.sql
    registro-desenvolvimento.md
README.md
```

Cada serviço possui seu próprio Maven Wrapper, código-fonte, testes e configuração.
Os comandos Maven devem ser executados dentro da pasta do serviço correspondente.

## PostgreSQL e isolamento dos dados

O padrão database per service é simulado por schemas e permissões, conforme o
escopo do exercício. Há um único banco físico:

```text
ebac_microsservicos_modulo59
```

| Serviço | Schema | Usuário | Tabelas |
|---|---|---|---|
| Clientes | `clientes` | `ebac59_clientes_app` | `clientes` |
| Produtos | `produtos` | `ebac59_produtos_app` | `produtos` |
| Fretes | `fretes` | `ebac59_fretes_app` | `tarifas` |
| Orçamentos | `orcamentos` | `ebac59_orcamentos_app` | `orcamentos`, `itens_orcamento` |

O proprietário do banco é `postgres`; cada usuário de aplicação é proprietário
somente de seu schema. Os usuários não são superusuários, não criam bancos ou
roles e não possuem participação nos papéis dos outros serviços.

IDs de clientes e produtos no orçamento são referências externas simples, sem
chaves estrangeiras para outros schemas. A relação entre orçamento e seus itens
permanece dentro do domínio Orçamentos.

### Preparação em um ambiente novo

1. Disponibilize o PostgreSQL em `localhost:5432`.
2. No pgAdmin, como administrador, crie os quatro usuários da tabela acima.
   Em cada um, defina uma senha própria e habilite somente `Can login`.
   Mantenha os demais privilégios desabilitados e não atribua outros grupos.
3. Crie o banco `ebac_microsservicos_modulo59`, com proprietário `postgres`.
4. Abra o Query Tool **desse banco**, como `postgres`, e execute
   [docs/preparacao-banco.sql](docs/preparacao-banco.sql).
5. Configure as senhas nas variáveis de ambiente descritas abaixo.
6. Inicie os serviços. Durante o desenvolvimento, `ddl-auto=update` cria ou
   atualiza as tabelas a partir dos mapeamentos JPA.

O script de preparação pressupõe banco e usuários já existentes e schemas ainda
não criados. Não é um script de reinicialização ou limpeza de dados.

Para conferir proprietários, permissões e ausência de relacionamentos entre
domínios, utilize [docs/verificacao-isolamento.sql](docs/verificacao-isolamento.sql).
A tentativa de leitura cruzada ao final desse arquivo deve falhar e ser seguida
de `ROLLBACK`, executado separadamente.

## Variáveis de ambiente

| Serviço | Variável obrigatória |
|---|---|
| Clientes | `EBAC59_CLIENTES_DB_PASSWORD` |
| Produtos | `EBAC59_PRODUTOS_DB_PASSWORD` |
| Fretes | `EBAC59_FRETES_DB_PASSWORD` |
| Orçamentos | `EBAC59_ORCAMENTOS_DB_PASSWORD` |

Em Orçamentos, os endereços externos também podem ser definidos por variáveis:

| Variável opcional | Endereço padrão |
|---|---|
| `CLIENTES_URL` | `http://localhost:8091` |
| `PRODUTOS_URL` | `http://localhost:8092` |
| `FRETES_URL` | `http://localhost:8093` |

No IntelliJ, configure a senha em **Run → Edit Configurations → Environment
variables**, na configuração efetivamente utilizada para iniciar cada serviço.
As variáveis dessa configuração não são transferidas para o terminal.

No Git Bash, dentro de `clientes-service`, por exemplo:

```bash
read -r -s -p "Senha PostgreSQL de Clientes: " EBAC59_CLIENTES_DB_PASSWORD
export EBAC59_CLIENTES_DB_PASSWORD
```

Digite a senha após executar `read` e pressione Enter. Os caracteres não aparecem.
Nos outros serviços, use a variável correspondente. Não registre senhas em arquivos versionados.

## Compilação, testes e execução

Com o PostgreSQL preparado e a variável do serviço exportada, execute dentro de
cada uma das quatro pastas:

```bash
./mvnw clean verify
```

Depois, execute cada JAR em seu próprio terminal:

| Pasta atual | Comando |
|---|---|
| `clientes-service` | `java -jar target/clientes-service-0.0.1-SNAPSHOT.jar` |
| `produtos-service` | `java -jar target/produtos-service-0.0.1-SNAPSHOT.jar` |
| `fretes-service` | `java -jar target/fretes-service-0.0.1-SNAPSHOT.jar` |
| `orcamentos-service` | `java -jar target/orcamentos-service-0.0.1-SNAPSHOT.jar` |

Pare as execuções equivalentes do IntelliJ antes de iniciar os JARs nas mesmas
portas. Use Ctrl+C em cada terminal para encerrar a aplicação.

Confira `GET /actuator/health` nas portas 8091, 8092, 8093 e 8094. Todas devem
retornar HTTP 200 com `{"status":"UP"}`.

### Resultado confirmado dos testes

| Serviço | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| Clientes | 1 | 0 | 0 | 0 |
| Produtos | 1 | 0 | 0 | 0 |
| Fretes | 1 | 0 | 0 | 0 |
| Orçamentos | 11 | 0 | 0 | 0 |
| **Total** | **14** | **0** | **0** | **0** |

- Quatro testes de inicialização do contexto Spring, um por serviço.
- Quatro testes de cálculo: valores completos, frete pendente, frete grátis e precisão decimal.
- Seis testes do `FreteClient`: sucesso, falha de conexão, HTTP 500, tarifa inexistente,
  abertura e bloqueio do circuito, e recuperação.

Os testes de contexto usam o PostgreSQL configurado em cada serviço. Os testes de
cálculo não iniciam o Spring; os testes de Circuit Breaker iniciam um contexto
restrito e simulam HTTP com MockRestServiceServer, sem acessar banco. Não é utilizado H2.

Para executar somente os dez testes de cálculo e Circuit Breaker, dentro de Orçamentos:

```bash
./mvnw -Dtest=OrcamentoTest,FreteClientTest test
```

Os relatórios Maven ficam em `target/surefire-reports` de cada serviço. O fluxo
completo também foi conferido manualmente no Postman, inclusive com os quatro JARs.

## APIs e reprodução do fluxo

Use `Content-Type: application/json` nas requisições com corpo. No Postman,
selecione **Body → raw → JSON**. As consultas GET não precisam de corpo.

| Método | Porta e caminho | Finalidade |
|---|---|---|
| POST | `8091/clientes` | Cadastrar cliente |
| GET | `8091/clientes` | Listar clientes por nome e ID |
| GET | `8091/clientes/{id}` | Consultar cliente |
| POST | `8092/produtos` | Cadastrar produto |
| GET | `8092/produtos` | Listar produtos por nome e ID |
| GET | `8092/produtos/{id}` | Consultar produto |
| PUT | `8093/fretes/{regiao}` | Criar ou substituir tarifa |
| GET | `8093/fretes/{regiao}` | Consultar tarifa |
| POST | `8094/orcamentos` | Criar orçamento consultando os outros três serviços |
| GET | `8094/orcamentos/{id}` | Consultar orçamento persistido |

### 1. Cadastrar cliente

`POST http://localhost:8091/clientes`

```json
{
  "nome": "Ana",
  "regiao": "SUDESTE"
}
```

Resultado: HTTP 201. Guarde o `id` retornado. Regiões aceitas: `NORTE`,
`NORDESTE`, `CENTRO_OESTE`, `SUDESTE` e `SUL`. Nome obrigatório, com até 100 caracteres.

### 2. Cadastrar produtos

Envie cada corpo separadamente para `POST http://localhost:8092/produtos`:

```json
{
  "nome": "Teclado",
  "preco": 150.00
}
```

```json
{
  "nome": "Mouse",
  "preco": 80.00
}
```

Cada resposta terá HTTP 201 e seu próprio `id`. O nome é obrigatório, com até
100 caracteres. O preço deve ser pelo menos `0.01`, com até dez dígitos inteiros
e duas casas decimais.

### 3. Definir tarifa

`PUT http://localhost:8093/fretes/SUDESTE`

```json
{
  "valor": 25.00
}
```

Resultado: HTTP 200. Repetir o PUT substitui a tarifa da mesma região. O valor
deve ser não negativo, com até dez dígitos inteiros e duas casas decimais.
Zero representa frete grátis. Região válida sem tarifa cadastrada retorna HTTP 404.

### 4. Criar orçamento

`POST http://localhost:8094/orcamentos`

Substitua os três textos pelos UUIDs reais obtidos nos cadastros:

```json
{
  "clienteId": "COLE-O-ID-DA-ANA",
  "itens": [
    {
      "produtoId": "COLE-O-ID-DO-TECLADO",
      "quantidade": 2
    },
    {
      "produtoId": "COLE-O-ID-DO-MOUSE",
      "quantidade": 1
    }
  ]
}
```

Resultado esperado: HTTP 201, `status` igual a `COMPLETO`, subtotal `380.00`,
frete `25.00` e total `405.00`. A resposta inclui ID, data, mensagem, dados do
cliente e itens. Consulte o resultado em `GET /orcamentos/{id}` na porta 8094.

São aceitos de 1 a 50 itens por requisição, cada um com quantidade de 1 a 1000.
Cliente e produto devem existir. O consumidor não fornece preços.

### Principais erros

| Cenário | Resultado |
|---|---|
| Dados obrigatórios ausentes, valor inválido ou UUID malformado | HTTP 400 |
| Consulta direta de cliente, produto ou orçamento inexistente | HTTP 404 |
| Cliente ou produto inexistente ao criar orçamento | HTTP 422 |
| Tarifa não cadastrada ao criar orçamento, com chamada permitida pelo circuito | HTTP 422 |
| Clientes ou Produtos inacessível ou respondendo HTTP 5xx | HTTP 503 |
| Resposta externa inesperada ou não interpretável | Erro de integração; não gera orçamento completo |
| Fretes inacessível, timeout ou HTTP 5xx | HTTP 201 com orçamento `FRETE_PENDENTE` |
| Circuito de Fretes aberto | HTTP 201 com orçamento `FRETE_PENDENTE`, sem chamar Fretes |

## Circuit Breaker e fallback

A anotação `@CircuitBreaker(name = "fretes", fallbackMethod = "freteIndisponivel")`
está no método público `FreteClient.calcular`. O serviço coordenador chama esse
bean separado, permitindo a atuação do proxy AOP do Spring.

| Configuração | Valor |
|---|---|
| Janela | Últimas 4 chamadas contabilizadas |
| Mínimo para avaliar taxa | 4 chamadas |
| Taxa de falhas para abertura | 50% ou mais |
| Espera em `OPEN` | 10 segundos |
| Chamadas de teste em `HALF_OPEN` | 2 |
| Eventos armazenados | 50 |
| Timeout de conexão HTTP | 2 segundos |
| Timeout de leitura HTTP | 3 segundos |

Há fallbacks específicos para `ResourceAccessException`, `HttpServerErrorException`
e `CallNotPermittedException`. Eles registram a ocorrência no log e retornam
ausência de valor, que produz status `FRETE_PENDENTE` e total nulo.

Respostas HTTP 4xx são convertidas em `ResponseStatusException`, sem fallback e
sem entrar na contagem do circuito. Respostas vazias ou com dados inválidos
detectados pelo cliente também são rejeitadas. A configuração ignora
`ResponseStatusException`; outras exceções continuam sujeitas às regras do circuito.

O Circuit Breaker não aplica novas tentativas automáticas. Os limites de espera
HTTP são configurados separadamente.

### Demonstração manual de indisponibilidade e recuperação

1. Mantenha os quatro serviços disponíveis e reinicie somente Orçamentos para
   começar com um circuito novo.
2. Consulte `GET http://localhost:8094/actuator/circuitbreakers`; confira `fretes`
   em `CLOSED`.
3. Pare somente Fretes. Envie quatro POSTs válidos de orçamento.
   Os quatro devem retornar `FRETE_PENDENTE`, subtotal `380.00`, frete e total nulos.
4. Imediatamente após a quarta chamada, confira o estado `OPEN`.
5. Antes de dez segundos desde a abertura, envie outro POST. O log deve indicar
   `CallNotPermittedException`, demonstrando o bloqueio da chamada externa.
6. Consulte `GET http://localhost:8094/actuator/circuitbreakerevents` e confira
   `ERROR`, `STATE_TRANSITION` e `NOT_PERMITTED`.
7. O health de Orçamentos deve continuar `UP`, pois o indicador do circuito não
   foi registrado no health global.
8. Reinicie Fretes e confirme seu health. Aguarde pelo menos dez segundos desde
   a última abertura do circuito.
9. Envie um POST válido: ele testa Fretes, retorna orçamento completo e deixa o
   circuito em `HALF_OPEN`. Um segundo sucesso leva a `CLOSED`.

A transição de `OPEN` para `HALF_OPEN` é provocada por uma nova chamada após o
período de espera. Se Fretes continuar indisponível durante a tentativa de
recuperação, o circuito poderá abrir novamente.

Cada POST cria um novo orçamento. Os registros pendentes anteriores permanecem
como evidência do funcionamento degradado.

## Documentação de validação

O histórico de implementação, os pontos de controle e a matriz de evidências
estão em [docs/registro-desenvolvimento.md](docs/registro-desenvolvimento.md).

O projeto foi validado localmente com 14 testes aprovados, verificações de
isolamento no PostgreSQL e execução do fluxo pelos quatro JARs. Trata-se de uma
simulação acadêmica; o escopo não inclui autenticação das APIs, pagamento,
movimentação de estoque ou atualização automática de orçamentos pendentes.
