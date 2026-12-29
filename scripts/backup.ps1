#requires -Version 7.0
param(
    [ValidateSet('fintrack','fintrack_demo')] [string] $Banco = 'fintrack',
    [ValidateRange(1,65535)] [int] $Porta = 3306
)
$ErrorActionPreference = 'Stop'
$usuario = if ($Banco -eq 'fintrack') { 'fintrack_local' } else { 'fintrack_app' }
$pasta = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'FinTrack/backups'
[IO.Directory]::CreateDirectory($pasta) | Out-Null
$arquivo = Join-Path $pasta "$Banco-$(Get-Date -Format yyyyMMdd-HHmmss-fff).sql"
$temporario = "$arquivo.partial"
try {
    & mysqldump --protocol=TCP --host=127.0.0.1 "--port=$Porta" "--user=$usuario" --password --single-transaction --quick --no-tablespaces --skip-triggers --set-gtid-purged=OFF --default-character-set=utf8mb4 "--result-file=$temporario" $Banco
    if ($LASTEXITCODE -ne 0 -or !(Get-Item -LiteralPath $temporario).Length) {
        throw 'Backup incompleto. Confira o banco, o usuário e as permissões.'
    }
    [IO.File]::Move($temporario, $arquivo)
    (Get-FileHash -LiteralPath $arquivo -Algorithm SHA256).Hash | Set-Content -LiteralPath "$arquivo.sha256" -Encoding ascii
    Write-Output $arquivo
} finally {
    if (Test-Path -LiteralPath $temporario) { Remove-Item -LiteralPath $temporario }
}
