# API local do FinTrack

Use JDK 21, Maven 3.9 e MySQL 8.4. Prepare o banco fintrack_demo com os scripts 001, 002 (opcional) e 005 do [guia SQL](../sql/README.md). Aplique também as permissões da seção de recorrências abaixo. No MySQL, crie o usuário local com uma senha própria gerada pelo servidor. Guarde a senha exibida para iniciar a aplicação.

```sql
CREATE USER 'fintrack_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT ON fintrack_demo.conta TO 'fintrack_app'@'localhost';
GRANT SELECT ON fintrack_demo.categoria TO 'fintrack_app'@'localhost';
GRANT SELECT, INSERT, UPDATE ON fintrack_demo.lancamento TO 'fintrack_app'@'localhost';
```

Na raiz do projeto, execute no PowerShell. A variável FINTRACK_DB_URL é opcional e permite trocar o endereço padrão jdbc:mysql://localhost:3306/fintrack_demo.

```powershell
$env:FINTRACK_DB_USER = 'fintrack_app'
$env:FINTRACK_DB_PASSWORD = (Get-Credential -UserName 'fintrack_app' -Message 'Senha do MySQL').GetNetworkCredential().Password
mvn spring-boot:run
```

Em outro PowerShell, use os IDs do banco de exemplo recém-criado. Cada POST cria um novo registro.

```powershell
$url = 'http://127.0.0.1:8080/api/lancamentos'
$dados = @{
    descricao = 'Lanche'
    tipo = 'DESPESA'
    valor = '12.35'
    vencimento = '2026-10-31'
    contaId = 1
    categoriaId = 3
} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri $url -ContentType 'application/json' -Body $dados
Invoke-RestMethod -Uri "$($url)?mes=2026-10"
```

O POST retorna 201 com o ID e a situação PENDENTE. O GET lista por vencimento, incluindo os dois limites do mês. Reinicie o servidor e repita apenas o GET para conferir a persistência. Trocar o valor por zero deve produzir 400 sem alterar a lista.

O controller recebe o JSON e o converte em um DTO de entrada. O serviço carrega a conta e a categoria ativas e usa o construtor de Lancamento para validar os dados. A anotação @Transactional mantém os bloqueios de leitura até o fim da gravação. O repositório usa JdbcTemplate com parâmetros e devolve o registro criado. A API usa o MySQL e o console continua com dados em memória.

## Operações no extrato

Se o usuário já existia na etapa 6, execute no MySQL com uma conta administradora do banco de demonstração.

```sql
GRANT UPDATE ON fintrack_demo.lancamento TO 'fintrack_app'@'localhost';
```

Abra um lançamento no extrato para consultar suas ações. Depois de salvar, fechar a pergunta ou escolher **Manter pendente** preserva o cadastro. A confirmação final usa a data real, que pode pertencer a outro mês. O extrato continua organizado por vencimento.

| Método e rota | Entrada e efeito |
| --- | --- |
| PUT /api/lancamentos/{id} | Mesmo JSON do cadastro. Atualiza apenas pendentes com vínculos ativos. |
| POST /api/lancamentos/{id}/quitacao | `{"dataLiquidacao":"2026-10-12"}` confirma o valor integral. |
| DELETE /api/lancamentos/{id}/quitacao | Reverte a confirmação e limpa a data real. |
| POST /api/lancamentos/{id}/cancelamento | Cancela um pendente e preserva seu histórico. |

Cada alteração bloqueia a linha durante a transação. Uma transição incompatível retorna 409. Um ID inexistente retorna 404. Para editar ou cancelar um lançamento quitado, primeiro reverta a quitação.

## Recorrências e contratos

Antes de iniciar esta versão, selecione o banco do FinTrack no MySQL e execute [005_recorrencias.sql](../sql/005_recorrencias.sql) uma vez após a estrutura inicial. Em um banco existente, mantenha os lançamentos e pule a carga de exemplos. Execute as permissões abaixo com a conta administradora, ajustando os nomes se necessário.

```sql
GRANT SELECT, INSERT, UPDATE ON fintrack_demo.recorrencia TO 'fintrack_app'@'localhost';
GRANT SELECT, INSERT ON fintrack_demo.contrato TO 'fintrack_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON fintrack_demo.feriado TO 'fintrack_app'@'localhost';
```

Em **+ → Frequência**, escolha uma das opções.

- **Mensal** cria um lançamento pendente por mês, do início até o mês atual ou o fim informado, inclusive. O dia 31 vira o último dia em meses mais curtos.
- **Salário** cria receitas para o quinto dia útil, contando sábados e excluindo domingos e feriados cadastrados. Configure as datas em **Gerenciar recorrências e feriados** antes de criar a regra.
- **Despesa parcelada** divide o total em centavos, distribui a sobra entre as primeiras parcelas e mostra a prévia. Só a confirmação grava o contrato e todas as parcelas pendentes.

O servidor verifica as regras ao iniciar e diariamente à meia-noite no seu fuso local. O log registra a quantidade recuperada. A geração ignora vínculos arquivados. O mês de referência continua o mesmo quando você edita o vencimento pelo extrato. Alterar valores e datas no extrato só afeta aquela ocorrência. Feriados novos afetam apenas previsões futuras ainda não geradas. Encerrar uma regra mantém o histórico e interrompe novas gerações. Para mudar o padrão, encerre a regra e cadastre outra a partir do próximo mês.

As requisições de criação usam um UUID por formulário. Reenviar o mesmo identificador retorna 409. A chave única de regra e mês preserva inclusive registros cancelados. Contratos têm uma chave própria por número de parcela e não entram na verificação mensal.
