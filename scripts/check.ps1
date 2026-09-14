$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    & python tools/gate.py @args
    if ($LASTEXITCODE -ne 0) { throw 'IC2HM gate failed' }
} finally { Pop-Location }
