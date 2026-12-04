# SigmaPro — AprovaPay Mini

Aplicação acadêmica em **Java 25**, com interface desktop **Swing** em português e testes automatizados com **JUnit 5**. Desenvolvida para o Caso 7 da SigmaPro, na atividade A3 de Garantia da Qualidade de Software.

O sistema permite cadastrar uma conta fictícia, realizar movimentações e analisar transações, aplicando regras de aprovação, bloqueio e preservação do histórico.

## Tecnologias

- Java 25.
- Java Swing.
- JUnit Jupiter 5.10.3.
- Maven, com configuração em `pom.xml`.
- Arquivo local para persistência da sessão, sem banco de dados externo.

## Requisitos funcionais

| Requisito | Comportamento esperado |
| --- | --- |
| RF01 | Cadastrar transação com valor positivo. Até R$ 10.000,00, inclusive, exigir uma aprovação para liberar. |
| RF02 | Acima de R$ 10.000,00, exigir duas aprovações de usuários distintos. |
| RF03 | Impedir que o mesmo usuário aprove duas vezes a mesma transação. A identificação considera o CPF. |
| RF04 | Impedir aprovação por usuário bloqueado. |
| RF05 | Impedir liberação de transação rejeitada. Nova análise exige justificativa, retorno a PENDENTE e novas aprovações, preservando o histórico. |
| RF06 | Registrar cada decisão com identificação do usuário e data/hora. |

Nesta versão, um CPF que já aprovou uma transação não pode aprová-la novamente, inclusive após a reabertura. As aprovações anteriores permanecem no histórico, mas não contam para o novo ciclo.

## Estrutura principal

```text
src/
  Main.java                 # Inicia a interface Swing
  TelaAprovaPay.java         # Janelas, formulários e interação com o usuário
  Usuario.java              # Identificação e bloqueio
  ContaBancaria.java         # Saldo, movimentações e extrato
  Transacao.java             # Aprovação, rejeição e nova análise
  RegistroDecisao.java       # Registro das decisões
  StatusTransacao.java       # Estados da transação
  ArquivoSessao.java         # Persistência local
test/
  TestesCaixaBranca.java     # Suíte com CT01 a CT12
pom.xml
README.md
```

Conforme a distribuição utilizada, também podem existir `lib`, `ferramentas`, `documentacao`, `evidencias`, arquivos `.bat` e cópias anteriores. `target`, `bin` e `bin-testes` são pastas de arquivos gerados na compilação ou nos testes.

## Executar pelo IntelliJ IDEA

1. Baixe e extraia o projeto ou clone o repositório.
2. Abra o arquivo `pom.xml` como projeto Maven.
3. Configure o **Project SDK como JDK 25** e selecione o mesmo JDK para o Maven.
4. Aguarde o carregamento das dependências. O primeiro carregamento com Maven pode precisar de internet.
5. Abra `src/Main.java` e execute o método `main` pelo ícone ao lado do método ou da classe.

O método `main` inicia o aplicativo. Os testes são executados separadamente.

### Alternativa pelo terminal

Na pasta que contém `pom.xml`, com Java 25 e Maven configurados:

```shell
mvn compile
java -cp target/classes Main
```

## Conta de demonstração

Na interface, selecione **Conta de demonstração** para criar uma sessão fictícia com saldo de **R$ 50.000,00**. A senha dessa conta é `senha123`.

Se já houver sessão salva, utilize **Abrir / cadastrar conta**. A seleção de avaliadores no painel é uma s  imulação didática de identidade e autorização. Utilize somente dados fictícios.

Exemplo de fluxo:

1. Solicitar saque de R$ 15.000,00.
2. Aprovar como Ana: a transação permanece PENDENTE.
3. Repetir a aprovação como Ana: o sistema deve recusar.
4. Tentar aprovar como Pedro, usuário bloqueado: o sistema deve recusar.
5. Aprovar como Carlos: a transação deve ser EFETIVADA e o saldo deve ficar em R$ 35.000,00.
6. Consultar o extrato e o histórico das decisões.

## Executar os testes

### Pela IDE

Abra `test/TestesCaixaBranca.java` e execute a classe pelo ícone do JUnit. Para uma verificação específica, execute somente o método correspondente.

### Pelo Maven

```shell
mvn test
```

Os relatórios dessa execução ficam em `target/surefire-reports`. A execução pelo IntelliJ apresenta os resultados no painel de testes; ela não atualiza necessariamente os relatórios do Maven nem os arquivos históricos da pasta `evidencias`.

Executar somente os casos selecionados para a apresentação:

```shell
mvn "-Dtest=TestesCaixaBranca#ct02RamosFalsoEVerdadeiroDoLimite" test
mvn "-Dtest=TestesCaixaBranca#ct07DesviosENormalizacaoDaReabertura" test
```

### Casos da suíte atual

| Caso | Requisito ou foco | Verificação |
| --- | --- | --- |
| CT01 | RF01 | Valor nulo, zero, negativo e positivo. |
| CT02 | RF01 e RF02 | Uma aprovação em R$ 10.000,00 e em R$ 10.000,01. |
| CT03 | RF02 | Duas aprovações distintas e movimentação do saldo. |
| CT04 | RF05 e estado final | Bloqueios de novas decisões em transações rejeitadas ou efetivadas. |
| CT05 | RF03 | CPF duplicado, inclusive após reabertura. |
| CT06 | RF04 | Aprovação por usuário bloqueado e desbloqueado. |
| CT07 | RF05 | Reabertura, justificativa, preservação do histórico e novas aprovações. |
| CT08 | RF01 e RF02 | Caminhos de saque, depósito e transferência. |
| CT09 | Integridade do saldo | Saldo consumido antes da aprovação final. |
| CT10 | Validação da conta | Saldo inicial, destino e saldo insuficiente. |
| CT11 | RF06, parcialmente | Tipos de decisão, justificativa padrão, nome preservado e histórico protegido. |
| CT12 | RF06 e armazenamento | Arquivo ausente, válido, incompatível e corrompido. |

Cada teste prepara uma conta nova. O CT12 utiliza uma pasta temporária. Os testes não dependem da conta salva usada na apresentação.

Na conferência registrada para a versão correta, os **12 testes passaram**. Esse resultado identifica aquela execução e deve ser novamente conferido após alterações.

## Demonstração de defeitos: CT02 e CT07

Faça os experimentos em uma cópia ou branch de demonstração. Preserve a versão correta no histórico e restaure os trechos antes de apresentar a versão final como aprovada.

### CT02 — limite inclusivo

Em `src/Transacao.java`, método `verificarEfetivacao`, a condição correta é:

```java
if (valor.compareTo(new BigDecimal("10000.00")) > 0) {
    aprovacoesNecessarias = 2;
}
```

Adicionar `=` e usar `>= 0` introduz o defeito: exatamente R$ 10.000,00 passa a exigir duas aprovações nessa decisão. O CT02 deve falhar, mostrando esperado EFETIVADA e obtido PENDENTE.

Para corrigir, retire somente o `=`. **Mantenha a outra comparação, existente no método `aprovar`, inalterada neste experimento.**

### CT07 — justificativa com somente espaços

Em `validarJustificativa`, a condição correta usa `isBlank()`:

```java
if (justificativa == null || justificativa.isBlank())
    throw new IllegalArgumentException("Justificativa obrigatória.");
```

Trocar `isBlank()` por `isEmpty()` permite que uma justificativa formada apenas por espaços ultrapasse essa verificação. O CT07 deve falhar por não receber a exceção esperada nessa entrada.

Para corrigir, restaure `isBlank()`. Após cada correção, execute o caso afetado para o **reteste** e a suíte completa para a **regressão**. Os números das linhas podem variar após edições; localize os métodos pelos nomes.

## TDD e alcance dos testes

Os 12 casos usam a técnica de **caixa-branca**, com situações derivadas de decisões internas do código. Técnica e nível de teste são conceitos diferentes: alguns casos também verificam a integração entre classes.

A suíte não automatiza os cliques da interface Swing. Os fluxos de sistema e os critérios de aceitação apresentados manualmente precisam de seus próprios registros de execução.

As fases RED, GREEN e REFACTOR da justificativa foram documentadas separadamente em uma versão precedente. Os TD01 a TD03 dessa demonstração não fazem parte dos 12 CT da V2 Swing. Introduzir um defeito em código pronto e corrigi-lo demonstra detecção e reteste; a caracterização do TDD depende da evidência de que o teste precedeu a implementação da regra.

O código registra data/hora em cada decisão, mas esta suíte não possui uma asserção específica para validar essa data/hora. Não foi medido percentual de cobertura nem redução do tempo de espera da empresa fictícia.

## Armazenamento local

A sessão Swing utiliza, por padrão, `dados/sessao-swing.bin`, relativo à pasta de execução. Para preservar a sessão e começar outra demonstração, feche o aplicativo e renomeie o arquivo existente como backup.

Também é possível definir outro caminho com a propriedade Java `sigmapro.dados`. Evite versionar arquivos de sessão no GitHub.

## Preparar o repositório no GitHub

Coloque este `README.md` na mesma pasta de `pom.xml`. Inclua o código de `src`, a suíte de `test` e a documentação/evidências que serão entregues. Se utilizar os iniciadores sem Maven, mantenha também as bibliotecas e os arquivos necessários a esse modo de execução.

Sugestão de conteúdo para `.gitignore`:

```gitignore
target/
bin/
bin-testes/
out/
.idea/
*.iml
dados/
*.log
```

Se os logs forem evidências acadêmicas que precisam acompanhar a entrega, retire `*.log` dessa sugestão ou adicione uma exceção para a pasta escolhida. Não publique senhas pessoais, dados reais de clientes ou sessões de uso.

Antes da entrega, confira se o link do repositório está acessível ao professor e se a branch apresentada contém o código correto. A documentação não substitui a publicação do repositório pelo grupo.
