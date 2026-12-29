#requires -Version 7.0
param(
    [Parameter(Mandatory)] [string] $Arquivo,
    [ValidateRange(1,65535)] [int] $Porta = 3306,
    [string] $Usuario = 'root'
)
$ErrorActionPreference = 'Stop'
$arquivoSql = Get-Item -LiteralPath $Arquivo
$esperado = (Get-Content -LiteralPath "$($arquivoSql.FullName).sha256" -Raw).Trim()
if ((Get-FileHash -LiteralPath $arquivoSql.FullName -Algorithm SHA256).Hash -ne $esperado) {
    throw 'O arquivo diverge do backup original. Restauração interrompida.'
}
$destino = 'fintrack_teste_' + (Get-Date -Format yyyyMMdd_HHmmss_fff)
Write-Host "Restaurando em $destino. Informe a senha MySQL de $Usuario."
$mysql = [System.Diagnostics.ProcessStartInfo]::new('mysql')
$mysql.UseShellExecute = $false
$mysql.RedirectStandardInput = $true
foreach ($opcao in @('--protocol=TCP','--host=127.0.0.1',"--port=$Porta","--user=$Usuario",'--password','--default-character-set=utf8mb4','--binary-mode')) {
    $mysql.ArgumentList.Add($opcao)
}
$cliente = [System.Diagnostics.Process]::Start($mysql)
try {
    $entrada = $cliente.StandardInput
    $entrada.WriteLine("CREATE DATABASE $destino CHARACTER SET utf8mb4; USE $destino;")
    $entrada.Flush()
    $origem = $arquivoSql.OpenRead()
    try { $origem.CopyTo($entrada.BaseStream) } finally { $origem.Dispose() }
    $entrada.WriteLine()
    $entrada.WriteLine(@'
SELECT COUNT(*) AS lancamentos,
       COALESCE(SUM(IF(tipo='RECEITA' AND situacao='QUITADO',valor,0)),0) AS recebido,
       COALESCE(SUM(IF(tipo='DESPESA' AND situacao='QUITADO',valor,0)),0) AS pago,
       (SELECT COUNT(*) FROM conta) AS contas,
       (SELECT COUNT(*) FROM categoria) AS categorias,
       (SELECT COUNT(*) FROM recorrencia) AS recorrencias,
       (SELECT COUNT(*) FROM contrato) AS contratos,
       (SELECT COUNT(*) FROM feriado) AS feriados
FROM lancamento;
'@)
} finally {
    $cliente.StandardInput.Close()
    $cliente.WaitForExit()
}
if ($cliente.ExitCode -ne 0) { throw "Falha na restauração. Confira o banco de teste $destino." }
Write-Output $destino
