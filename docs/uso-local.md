# FinTrack no Windows

Use PowerShell 7, JDK 21, Maven 3.9 e MySQL 8.4. Verifique no terminal se os comandos estão no PATH.

```powershell
Get-Command java, javac, mvn, mysql, mysqldump
```

## Primeira instalação

Abra o terminal na raiz do projeto. Inicie o serviço MySQL local e conecte-se com `mysql -u root -p`. Para um banco pessoal novo, execute no cliente MySQL:

```sql
CREATE DATABASE fintrack CHARACTER SET utf8mb4;
USE fintrack;
SOURCE sql/001_estrutura.sql
SOURCE sql/005_recorrencias.sql
SOURCE sql/006_acesso_local.sql
```

Guarde a senha aleatória exibida para fintrack_local. O script 006 concede leitura no banco e escrita somente nas tabelas necessárias. Mantenha o MySQL acessível apenas na máquina local. Para conferir, use `SHOW VARIABLES LIKE 'bind_address';`. Configure `bind-address=127.0.0.1` em [mysqld] no my.ini de uma instância dedicada e reinicie o serviço caso esteja ouvindo em outras interfaces.

Cadastre uma conta e categorias no cliente MySQL como administrador. Substitua o saldo e a data de referência pelos valores de início do seu controle antes de executar. O saldo inicial corresponde à posição anterior aos movimentos dessa data. Use o terminal local para os dados pessoais.

```sql
INSERT INTO conta (nome, saldo_inicial, data_referencia)
VALUES ('Conta corrente', 0.00, CURRENT_DATE);
INSERT INTO categoria (nome, tipo) VALUES
('Salário', 'RECEITA'), ('Alimentação', 'DESPESA'), ('Moradia', 'DESPESA');
```

O banco fintrack_demo usa os exemplos e o usuário do [guia da API](api.md). Para continuar usando essa instalação, pule a criação da base pessoal e acrescente `-Banco fintrack_demo` aos comandos de início e backup.

## Abrir, encerrar e atualizar

Na raiz do projeto, execute no PowerShell 7:

```powershell
./scripts/iniciar.ps1
```

A primeira execução compila com Maven e precisa de internet. Informe a senha do usuário da aplicação quando solicitado. Abra http://127.0.0.1:8080/ após a inicialização. Use Ctrl+C no terminal para encerrar. Se o MySQL usar outra porta, informe `-Porta 3307` nos três scripts, substituindo pelo número correto.

Antes de atualizar, encerre o servidor, faça o backup e confira a restauração. Atualize o código com `git pull --ff-only`. Em bancos com a estrutura 001, aplique 005 apenas se a tabela recorrencia estiver ausente. O script 006 cria o usuário da base pessoal uma única vez. Os scripts 002 a 004 são exercícios de demonstração. Execute `./scripts/iniciar.ps1 -Recompilar` após mudanças no código.

## Backup e teste de recuperação

Use uma sessão interativa e mantenha o MySQL ligado. Evite alterações no esquema durante o backup.

```powershell
$arquivo = ./scripts/backup.ps1
./scripts/restaurar-teste.ps1 -Arquivo $arquivo
```

O primeiro comando solicita a senha da aplicação. Ele grava o SQL e seu arquivo de verificação SHA-256 em `%LOCALAPPDATA%\FinTrack\backups`. Ambos devem acompanhar a cópia em uma segunda unidade protegida. O SQL contém os dados em texto legível. O hash verifica alterações acidentais. Restaure somente cópias próprias confiáveis.

O segundo comando verifica o hash e pede a senha de administrador do MySQL. Cria uma base separada com nome fintrack_teste seguido de data e hora, sem substituir a original. Confira as contagens e totais exibidos. Para a demonstração original, espere 6 lançamentos, 1 conta, 4 categorias, R$ 3.000,00 recebidos e R$ 270,00 pagos. Selecione a base restaurada com USE e execute `SOURCE sql/003_consultas.sql` para conferir o saldo de R$ 3.730,00 em 12/10/2026. Para dados próprios, ajuste o período e compare com os totais anotados na origem.

Se o servidor original for perdido, instale o MySQL em outra máquina, copie o par de arquivos e execute a restauração de teste. Depois da conferência, crie uma base fintrack vazia e importe o mesmo SQL com SOURCE seguido do caminho do arquivo usando barras normais. Recrie o acesso com 006 em uma instalação nova. O backup já inclui as tabelas e os registros.

## Limites

A aplicação é de uso individual e não exige login no navegador. A API escuta em 127.0.0.1. Metas, nome e visibilidade ficam no perfil do navegador, compartilhados pelas bases abertas no mesmo endereço. O backup MySQL cobre apenas as tabelas do FinTrack. Contas e categorias são cadastradas pelo cliente SQL. A geração automática depende do servidor ligado e recupera meses faltantes ao reiniciar.
