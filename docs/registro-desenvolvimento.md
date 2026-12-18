# Registro de desenvolvimento e validação

## Microsserviços de orçamento — Módulo 59 EBAC

Este documento consolida as etapas executadas e confirmadas pelo aluno durante
o desenvolvimento. Os totais automatizados foram obtidos dos relatórios Maven
Surefire apresentados na conversa. Publicação e envio só serão considerados
concluídos após confirmação específica.

## 1. Objetivo e escopo

Implementar quatro microsserviços independentes, com dados isolados por serviço,
um fluxo de orçamento atravessando todos eles e Circuit Breaker com fallback
na consulta de frete.

O sistema recebe um cliente e itens, consulta os cadastros, calcula o subtotal,
obtém o frete e registra o orçamento. Quando o frete está indisponível, preserva
os itens e o subtotal, informa a pendência e mantém frete e total nulos.

## 2. Decisões de arquitetura

| Decisão | Aplicação no projeto |
|---|---|
| Quatro aplicações independentes | Clientes, Produtos, Fretes e Orçamentos, cada um com POM e JAR próprios |
| Comunicação HTTP | Orçamentos utiliza RestClient e DTOs locais |
| Persistência isolada | Um banco PostgreSQL com quatro schemas e usuários próprios |
| Referências entre serviços | IDs simples e contratos HTTP; nenhuma relação JPA entre domínios |
| Valores históricos | Cópia dos nomes, preços e região no orçamento |
| Valores monetários | BigDecimal e colunas decimais |
| Resiliência | Circuit Breaker e fallbacks específicos em FreteClient |
| Transações | Chamadas externas antes da transação local de gravação |
| Validação | DTOs com Jakarta Validation e respostas HTTP apropriadas |
| Observabilidade didática | Health, estado do circuito, eventos e logs |

Tecnologias: Java 25, Spring Boot 3.5.16, Maven Wrapper, Spring Web, Spring Data
JPA/Hibernate, PostgreSQL, Jakarta Validation, Actuator, Spring AOP, Resilience4j
2.3.0, JUnit Jupiter, MockRestServiceServer e Postman. Não foi utilizado H2.

## 3. Serviços, portas e dados

Banco: `ebac_microsservicos_modulo59`. Proprietário do banco: `postgres`.

| Serviço | Porta | Schema | Proprietário das tabelas | Tabelas |
|---|---:|---|---|---|
| Clientes | 8091 | clientes | ebac59_clientes_app | clientes |
| Produtos | 8092 | produtos | ebac59_produtos_app | produtos |
| Fretes | 8093 | fretes | ebac59_fretes_app | tarifas |
| Orçamentos | 8094 | orcamentos | ebac59_orcamentos_app | orcamentos, itens_orcamento |

As senhas são fornecidas por variáveis de ambiente. Cada usuário possui login,
sem privilégios de superusuário, criação de bancos ou criação de roles.

Regiões: NORTE, NORDESTE, CENTRO_OESTE, SUDESTE e SUL. Clientes e Fretes possuem
seus próprios enums; Orçamentos recebe a região como texto no contrato HTTP.

## 4. Fluxo de negócio

```mermaid
flowchart TD
    A["POST de orçamento válido"] --> B["Consultar cliente por HTTP"]
    B --> C["Consultar produtos por HTTP"]
    C --> D["Consultar frete pelo Circuit Breaker"]
    D --> E{"Resultado da integração"}
    E -->|"Tarifa disponível"| F["COMPLETO: subtotal + frete"]
    E -->|"Indisponibilidade ou circuito aberto"| G["FRETE_PENDENTE: frete e total nulos"]
    E -->|"Erro de negócio"| H["Retornar erro sem gravar"]
    F --> I["Gravar orçamento e itens em transação local"]
    G --> I
    I --> J["Retornar HTTP 201"]
```

Falhas em Clientes e Produtos interrompem a criação. Tarifa não cadastrada é
erro de negócio quando a chamada chega ao serviço de Fretes; com o circuito
aberto, o fallback não consulta a existência da tarifa.

Os orçamentos persistidos são consultados localmente, sem repetir chamadas
externas. A recuperação de Fretes atende novos orçamentos e não atualiza
automaticamente os anteriores.

## 5. Pontos de controle

| Identificador | Etapa | Situação e evidência |
|---|---|---|
| 59.01 | Arquitetura, domínios e fluxo | Validada: proposta de orçamento aprovada |
| 59.02A | Projeto Clientes e organização inicial | Validada: dependências corrigidas, compilação aprovada e subpasta conferida |
| 59.02B | Projetos Produtos, Fretes e Orçamentos | Validada: projetos independentes criados e compilados |
| 59.03A | Banco e usuários PostgreSQL | Validada: banco e quatro usuários criados e conferidos |
| 59.03B | Schemas e permissões | Validada: quatro schemas, proprietários e permissões isoladas |
| 59.04 | Inicialização das quatro aplicações | Validada: portas próprias, conexão PostgreSQL e health UP |
| 59.05A | Modelo e repositório de Clientes | Validada: tabela no schema e proprietário corretos |
| 59.05B | API de Clientes | Validada: cadastro, consulta, dados inválidos e inexistência no Postman |
| 59.06 | API de Produtos | Validada: preços, consultas, validações e propriedade da tabela |
| 59.07 | API de Fretes | Validada: criação e substituição de tarifa, consulta, validações e tabela isolada |
| 59.08A | Persistência de Orçamentos | Validada: orçamento, itens, valores históricos e tabelas próprias |
| 59.08B | Clientes HTTP | Validada: configuração, limites de espera, tratamento de erros e compilação |
| 59.08C | Circuit Breaker e fallbacks | Validada: configuração, compilação e circuito identificado no Actuator |
| 59.09 | Fluxo completo entre serviços | Validada: orçamento persistido, consulta e rejeição de dados inválidos |
| 59.10 | Resiliência manual | Validada: CLOSED, OPEN, HALF_OPEN, fallback, bloqueio e recuperação |
| 59.11A | Testes de cálculo | Validada: quatro testes aprovados |
| 59.11B | Testes de Circuit Breaker | Validada: seis testes de integração do componente aprovados |
| 59.12 | Conferência final do isolamento | Validada: proprietários, permissões, acesso cruzado negado e ausência de FKs entre serviços |
| 59.13 | Testes completos e empacotamento | Validada: quatro builds aprovados e quatro JARs gerados |
| 59.14 | Execução dos JARs | Validada: quatro healths UP e orçamento completo aprovado |
| 59.15 | Consolidação da documentação | Elaborada nesta etapa; conferência final do aluno pendente |

Também foram adicionadas listagens GET de Clientes e Produtos para consultar
os IDs disponíveis e facilitar a montagem do orçamento.

## 6. Ajustes realizados durante o desenvolvimento

- O assistente gerou dependências de Spring Boot 4. O POM foi ajustado para
  Spring Boot 3.5.16, substituindo starters de teste específicos por
  `spring-boot-starter-test` e utilizando `spring-boot-starter-web`.
- O projeto Clientes inicialmente ocupava a pasta principal. Foi movido para
  `clientes-service`, ao lado dos demais projetos.
- A configuração de execução efetiva no IntelliJ recebeu sua variável de senha.
  Configurações diferentes não compartilham automaticamente essas variáveis.
- Duas propriedades coladas na mesma linha em Produtos foram separadas.
- Após falhas de conexão e mapeamento durante a preparação de Fretes, a
  inicialização, a API e os cenários previstos foram novamente conferidos.
- O uso de `read` no Git Bash foi esclarecido: a senha é digitada após o comando,
  sem eco dos caracteres, e exportada para os processos Maven e Java.

## 7. Evidências automatizadas

| Serviço / classe | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| Clientes — EbacMicrosservicosModulo59ApplicationTests | 1 | 0 | 0 | 0 |
| Produtos — ProdutosServiceApplicationTests | 1 | 0 | 0 | 0 |
| Fretes — FretesServiceApplicationTests | 1 | 0 | 0 | 0 |
| Orçamentos — OrcamentosServiceApplicationTests | 1 | 0 | 0 | 0 |
| Orçamentos — OrcamentoTest | 4 | 0 | 0 | 0 |
| Orçamentos — FreteClientTest | 6 | 0 | 0 | 0 |
| **Total** | **14** | **0** | **0** | **0** |

Os números foram conferidos nas linhas `Tests run` dos arquivos
`*/target/surefire-reports/*.txt`, fornecidas pelo aluno após `clean verify`.

### Cálculos

- Subtotal, frete e total do orçamento completo.
- Subtotal preservado com frete e total nulos na pendência.
- Frete zero distinguido de frete indisponível.
- Precisão decimal: 0,10 × 3 + 0,20 = 0,50.

### Integração do componente de resiliência

- Tarifa retornada em resposta válida.
- Fallback após falha de conexão.
- Fallback após HTTP 500.
- Tarifa inexistente resulta em 422, sem contar como falha do circuito.
- Quatro falhas abrem o circuito; a quinta chamada é bloqueada antes do HTTP.
- Duas chamadas bem-sucedidas em HALF_OPEN fecham o circuito.

O FreteClient real é criado como bean, com a anotação e o aspecto AOP ativos.
MockRestServiceServer simula o transporte HTTP. Cada teste cria um contexto
independente. A recuperação automatizada avança explicitamente para HALF_OPEN,
sem espera de relógio; a espera real foi validada no Postman.

Os quatro testes de contexto usam o PostgreSQL configurado para os serviços.
Os dez testes de cálculo e resiliência não acessam banco. Não foi criado banco
exclusivo de testes neste exercício; não se deve confundir esse arranjo com o
utilizado no projeto de streaming do módulo 55.

## 8. Evidências manuais

| Área | Conferências realizadas |
|---|---|
| Clientes | Cadastro, consulta, listagem de apoio, dados inválidos e cliente inexistente |
| Produtos | Cadastro, consulta, listagem de apoio, preço obrigatório, positivo e com até duas casas decimais |
| Fretes | Tarifa ausente, criação, atualização, consulta, região e valores inválidos |
| Orçamentos | Criação e consulta persistida; itens e quantidades inválidas; cliente e produto inexistentes |
| Circuit Breaker | Fretes parado, fallback, abertura, chamada não permitida, eventos, HALF_OPEN e recuperação |
| PostgreSQL | Cinco tabelas e proprietários corretos; matriz de acesso; tentativa cruzada negada; nenhuma FK entre schemas |
| Empacotamento | Quatro JARs executando em processos separados, healths UP e fluxo completo aprovado |

Caso de referência: Ana em SUDESTE; dois Teclados de R$ 150,00 e um Mouse de
R$ 80,00; subtotal R$ 380,00, frete R$ 25,00 e total R$ 405,00.

## 9. Matriz final dos requisitos obrigatórios

| Requisito | Componentes / evidência | Resultado |
|---|---|---|
| Quatro microsserviços independentes | Quatro POMs, aplicações, portas e JARs; pontos 59.02 e 59.14 | Validado |
| Database per service simulado | Quatro schemas e usuários; pontos 59.03 e 59.12 | Validado |
| Sem relações entre domínios | IDs externos simples; consulta de FKs entre schemas sem linhas | Validado |
| Circuit Breaker com método de fallback | FreteClient, anotação, fallbacks por exceção; pontos 59.08C, 59.10 e 59.11B | Validado |
| Fluxo envolvendo todos os serviços | POST de orçamento com consultas HTTP a Clientes, Produtos e Fretes; pontos 59.09 e 59.14 | Validado |
| Código em repositório público | Publicação e verificação de acesso ainda não realizadas nesta etapa | Pendente |
| Link enviado à EBAC | Aguardar confirmação do aluno após publicação | Pendente |

## 10. Situação de encerramento

- Implementação e validação dos requisitos técnicos: concluídas.
- Suíte completa: 14 testes aprovados, sem falhas, erros ou ignorados.
- Quatro JARs gerados e executados: validados.
- Documentação: consolidada para conferência no ponto 59.15.
- Revisão dos arquivos para versionamento, commit e publicação: pendentes.
- Acesso público ao repositório e envio do link à EBAC: pendentes.

Após a entrega, este registro poderá receber o link público e a identificação
do commit efetivamente publicado. Não há hash ou confirmação de envio presumidos.
