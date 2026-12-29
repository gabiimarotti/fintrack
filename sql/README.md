# Etapa 5 · Modelo relacional do FinTrack

Cada conta e cada categoria podem ter zero ou vários lançamentos. Cada lançamento pertence a uma única conta e uma única categoria.

```mermaid
erDiagram
    CONTA ||--o{ LANCAMENTO : movimenta
    CATEGORIA ||--o{ LANCAMENTO : classifica
```

A chave estrangeira composta por `categoria_id` e `tipo` impede que uma despesa use uma categoria de receita. O banco exige valor positivo e data de liquidação apenas nos registros quitados. O estado CANCELADO fica reservado para a etapa de edição e cancelamento. O código Java ainda deve validar datas futuras, data de referência, vínculos ativos e casas decimais antes de gravar. Inserções diretas em SQL não aplicam essas quatro regras do domínio.

## Execução no MySQL 8.4

Em uma sessão do cliente MySQL aberta na raiz do projeto, crie um banco vazio de demonstração. No Workbench, abra os arquivos na mesma ordem com esse banco selecionado.

```sql
CREATE DATABASE fintrack_demo CHARACTER SET utf8mb4;
USE fintrack_demo;
SOURCE sql/001_estrutura.sql
SOURCE sql/002_exemplo.sql
SOURCE sql/003_consultas.sql
SOURCE sql/004_transacao.sql
SOURCE sql/005_recorrencias.sql
```

Execute a estrutura e a carga uma vez por banco vazio. Repetir a carga duplica os exemplos. O COMMIT confirma os seis registros de outubro. As consultas e o exercício de transação podem ser repetidos.

A migração 005 acrescenta as tabelas de recorrências, contratos e feriados e os vínculos opcionais dos lançamentos. Para atualizar um banco com a estrutura anterior, execute apenas 005 uma vez e aplique as [permissões da API](../docs/api.md).

## Conferência

Em outubro de 2026, os seis lançamentos da [seção 8 dos requisitos](../docs/requisitos.md) geram R$ 3.000,00 recebidos, R$ 270,00 pagos, R$ 20,00 a pagar e R$ 0,00 a receber. O resultado realizado é R$ 2.730,00 e o previsto é R$ 2.710,00. Em 12/10, o saldo de R$ 3.730,00 inclui os R$ 1.000,00 iniciais.

O JOIN associa cada despesa à categoria. O GROUP BY reúne os dois lanches em Alimentação, com R$ 60,00. Compras soma R$ 180,00 e Assinaturas soma R$ 30,00. As pendências usam o vencimento e os movimentos realizados usam a liquidação. A consulta mensal considera a situação atual dos registros. A data de consulta limita apenas o saldo.

O exercício 004 reproduz o console Java em uma conta separada. A reversão do lanche eleva o saldo de R$ 3.975,00 para R$ 4.000,00. O ROLLBACK desfaz os dados do exercício e a última consulta deve retornar zero.
