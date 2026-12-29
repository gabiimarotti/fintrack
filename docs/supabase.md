# FinTrack com Supabase e GitHub Codespaces

O Supabase guarda os dados no PostgreSQL. O Codespaces executa o Java e serve a interface. Use dados fictícios e mantenha a porta privada, pois o FinTrack ainda não exige login.

## Uma vez por projeto

1. Abra um projeto de demonstração no [Supabase](https://supabase.com/dashboard). Em **SQL Editor → New query**, cole [fintrack.sql](../supabase/fintrack.sql) inteiro e clique em **Run**. Não execute os scripts MySQL da pasta sql.
2. Guarde o valor de **senha_fintrack_app** em um gerenciador de senhas. Ele é exclusivo do usuário do aplicativo. Não use a chave de API ou a senha de administrador. O script cria um esquema privado fintrack com seis tabelas e exemplos. Se o esquema ou o usuário já existir, a transação falha sem apagar os dados. Não há importação do MySQL.
3. Em **Connect → Session pooler**, selecione a porta 5432. Anote o host (termina em .pooler.supabase.com) e a referência do projeto (parte do usuário depois de postgres.). Não copie a URL completa.

## Para abrir o painel

No [GitHub](https://github.com/gabiimarotti/fintrack), clique em **Code → Codespaces → Create codespace on main**. No terminal Bash da raiz do projeto, rode

```bash
bash scripts/supabase.sh
```

Informe o host, a referência e a senha quando solicitado. A senha fica invisível durante a digitação. O primeiro início baixa o Maven e as dependências. Na aba **Ports**, abra a porta **8080** em **Open in Browser**. Se necessário, adicione a porta manualmente. Selecione **outubro de 2026** para ver os exemplos.

Para iniciar sem digitar os dados novamente, salve os três valores em [Codespaces secrets](https://github.com/settings/codespaces), limitados ao repositório fintrack, com os nomes FINTRACK_DB_HOST, FINTRACK_PROJECT_REF e FINTRACK_DB_PASSWORD. Pare e reabra o Codespace após a alteração. Nunca inclua credenciais em commits.

Use Ctrl+C para parar o aplicativo e interrompa o Codespace quando terminar. Os dados permanecem no Supabase. Se a conexão falhar, confira se o projeto está ativo, o modo é Session pooler e o host pertence ao projeto correto. Mantenha o TLS habilitado (`sslmode=require`).

## Verificar um banco já instalado

Execute `bash scripts/supabase.sh --verificar` no terminal do Codespaces. Use a senha de fintrack_app, nunca um token pessoal. O teste usa uma transação somente de leitura e mostra o usuário, o esquema, as permissões de leitura e as contagens das seis tabelas. Na instalação de exemplo há uma conta, quatro categorias e seis lançamentos. Se já cadastrou dados, as quantidades podem variar. Para abrir a aplicação após o teste, execute `bash scripts/supabase.sh` sem argumentos.
