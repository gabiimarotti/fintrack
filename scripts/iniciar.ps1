#requires -Version 7.0
param(
    [ValidateSet('fintrack','fintrack_demo')] [string] $Banco = 'fintrack',
    [ValidateRange(1,65535)] [int] $Porta = 3306,
    [SecureString] $Senha,
    [switch] $Recompilar
)
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot)
try {
    $jar = 'target/fintrack-0.1.0.jar'
    if ($Recompilar -or !(Test-Path -LiteralPath $jar)) {
        & mvn -B package
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar o FinTrack.' }
    }
    $usuario = if ($Banco -eq 'fintrack') { 'fintrack_local' } else { 'fintrack_app' }
    if (!$Senha) { $Senha = Read-Host "Senha MySQL de $usuario" -AsSecureString }
    $processo = [System.Diagnostics.ProcessStartInfo]::new('java')
    $processo.UseShellExecute = $false
    $processo.WorkingDirectory = $PWD.Path
    $processo.ArgumentList.Add('-jar')
    $processo.ArgumentList.Add($jar)
    $processo.Environment['FINTRACK_DB_URL'] = "jdbc:mysql://127.0.0.1:$Porta/$Banco"
    $processo.Environment['FINTRACK_DB_USER'] = $usuario
    $processo.Environment['FINTRACK_DB_PASSWORD'] = [System.Net.NetworkCredential]::new('', $senha).Password
    Write-Host "Banco $Banco | http://127.0.0.1:8080/ | Ctrl+C para encerrar"
    $servidor = [System.Diagnostics.Process]::Start($processo)
    $processo.Environment.Remove('FINTRACK_DB_PASSWORD') | Out-Null
    $servidor.WaitForExit()
    if ($servidor.ExitCode -ne 0) { throw 'O servidor foi encerrado com erro.' }
} finally {
    Pop-Location
}
