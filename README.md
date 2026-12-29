# FinTrack

[Executar com Supabase e GitHub Codespaces](docs/supabase.md)

[Guia de instalação, execução e recuperação no Windows](docs/uso-local.md)

No PowerShell 7, use `./scripts/iniciar.ps1` após preparar a base pessoal. Para a demonstração, use `./scripts/iniciar.ps1 -Banco fintrack_demo`.

## Painel web

**Atualização do banco** — Execute a migração 005 e as [permissões adicionais](docs/api.md#recorrências-e-contratos) antes de iniciar o servidor. No botão +, escolha a frequência para registrar uma assinatura mensal, salário ou despesa parcelada.

Inicie a [API local](docs/api.md) e abra http://127.0.0.1:8080/. Use o seletor de mês para consultar os dados de outubro de 2026 da demonstração. O saldo considera as contas ativas até hoje. Receitas, despesas e gráfico usam o mês da liquidação. O extrato usa o mês do vencimento. O botão + cadastra receitas e despesas pendentes. Abra uma linha do extrato para editar, quitar, reverter ou cancelar. Para instalações anteriores, atualize a permissão de UPDATE conforme o guia da API. Metas, nome e preferência de visibilidade ficam neste navegador.

Projeto de aprendizado para construir um gerenciador financeiro pessoal local com HTML, CSS, JavaScript, Java e MySQL.

## Estado atual

Requisitos e rascunhos de telas registrados. O domínio Java representa contas, categorias e lançamentos, com quitação, reversão, armazenamento em memória, totais mensais e saldo por conta. Todo lançamento começa pendente. O método `quitar(data)` registra a data real, recusa datas futuras e impede quitação repetida. O exemplo de console e os testes usam dados fictícios. A [API local](docs/api.md) cadastra e consulta lançamentos no MySQL via JDBC.

Para compilar apenas o console e seus testes com JDK 17 ou superior, execute na raiz do projeto

```sh
javac -encoding UTF-8 -d build/classes src/main/java/br/com/fintrack/*.java src/test/java/br/com/fintrack/*.java
java -cp build/classes br.com.fintrack.FinTrack
java -cp build/classes br.com.fintrack.LancamentoTest
java -cp build/classes br.com.fintrack.ResumoMensalTest
java -cp build/classes br.com.fintrack.ContaCategoriaTest
```

`SituacaoLancamento` restringe os estados disponíveis. Os métodos `quitar` e `reverterQuitacao` protegem as mudanças de situação. A reversão aceita apenas lançamentos quitados, limpa a data real e retorna à situação pendente, permitindo uma nova confirmação.

`LancamentoRepository` define as operações de armazenamento. `LancamentoRepositoryEmMemoria` guarda os objetos enquanto o programa está aberto. Salvar novamente a mesma instância não a duplica. Objetos distintos são registros distintos, mesmo com dados iguais. A listagem é uma cópia não modificável da coleção, com referências aos objetos do domínio. Alterações nesses objetos são visíveis ao repositório. Identificadores e persistência serão definidos ao modelar o MySQL.

`ResumoMensalService` depende da interface do repositório. Ele soma apenas lançamentos quitados, usando o mês da data de liquidação, e calcula receitas menos despesas com `BigDecimal`. Reverter uma quitação retira o lançamento dos totais realizados. O resultado mensal representa os movimentos daquele mês.

`Conta` tem nome, saldo inicial, data de referência e situação ativa. O saldo inicial aceita valores negativos, zero ou positivos, com até duas casas decimais, e representa a posição imediatamente anterior aos movimentos da data de referência. `Categoria` tem nome, tipo e situação ativa. O construtor completo de `Lancamento` exige conta e categoria ativas e categoria compatível com o tipo. Vencimento e liquidação devem ocorrer a partir da referência da conta. Arquivar preserva os vínculos e as operações dos lançamentos existentes e impede novos vínculos.

`SaldoContaService.calcular(conta, dataConsulta)` soma o saldo inicial às receitas recebidas e subtrai as despesas pagas até a data consultada, incluindo essa data. Pendências ficam fora do cálculo. A reversão é refletida no saldo a cada consulta. Enquanto o armazenamento é em memória, a conta é identificada pela mesma instância usada nos lançamentos. Duas contas com nomes iguais são contas distintas.

O construtor inicial de quatro argumentos foi mantido para os exercícios anteriores e marcado como obsoleto. Esses lançamentos têm conta e categoria nulas, continuam nos totais mensais e ficam fora do saldo por conta. O exemplo principal já utiliza o construtor completo. O cadastro futuro deverá exigir os vínculos e definir a migração dos registros antigos.

A implementação do domínio da etapa 4 está coberta pelos três programas de teste acima. A revisão dos conceitos com o usuário continua fazendo parte do aprendizado. A [etapa 5](sql/README.md) inclui o modelo MySQL, dados fictícios e consultas verificadas. A etapa 6 adiciona a API Spring Boot. A etapa 8 inclui edição e cancelamento de pendentes, quitação e reversão.

O fluxo aprovado usa o botão **Salvar**, seguido de uma pergunta sobre confirmar o pagamento. A quitação ocorre somente na tela de confirmação, com a data real. No parcelamento, o sistema divide o valor integral pela quantidade de parcelas, preservando o total e distribuindo os centavos restantes nas primeiras parcelas.

## Documentação

- [Plano de desenvolvimento e aprendizado](docs/FinTrack_Plano_de_Desenvolvimento.md)
- [Requisitos e decisões](docs/requisitos.md)
- [Telas, navegação e simulação de uso](docs/telas-e-navegacao.md)
- [Ambiente de desenvolvimento e próximos exercícios](docs/ambiente-de-desenvolvimento.md)

## Organização inicial

`docs/` contém a documentação. O exercício introdutório foi removido; o aprendizado seguirá a implementação das funcionalidades do FinTrack. `.gitignore` prepara as exclusões do versionamento, incluindo `build/`, onde ficam os resultados da compilação. Os passos de execução da aplicação serão registrados conforme seus incrementos forem implementados.

O histórico Git local foi iniciado na branch `main`. O repositório público é [gabiimarotti/FinTrack](https://github.com/gabiimarotti/FinTrack), destinado ao código e aos exemplos fictícios. Os dados do contrato pessoal na documentação foram substituídos por um exemplo fictício. O código do domínio foi acrescentado nos incrementos seguintes.

Credenciais, dados financeiros reais, backups e arquivos ativos do MySQL não devem ser versionados. Scripts de estrutura do banco e dados fictícios poderão ser versionados após revisão.

Os registros financeiros de uso real ficarão no MySQL local. Salvar um lançamento não enviará informações ao GitHub. Dados reais também não devem aparecer em documentação, imagens ou exemplos públicos.

## Resumo mensal

Selecione o mês no topo e abra um cartão ou uma categoria para conferir os lançamentos. O realizado subtrai as despesas pagas das receitas recebidas pela data de liquidação. O previsto adiciona as receitas pendentes e subtrai as despesas pendentes com vencimento no mês. O painel avisa sobre recorrências ainda sem lançamento.

Pendências anteriores aparecem separadamente. Os indicadores de atraso abrangem pendências vencidas antes de hoje até o fim do mês consultado, inclusive as anteriores. Uma pendência pode aparecer nas duas listas e não deve ser somada novamente. O saldo disponível hoje acompanha as contas ativas independentemente do mês selecionado.
