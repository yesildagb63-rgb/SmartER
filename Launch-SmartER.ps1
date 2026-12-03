$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Ready { try { $r=Invoke-RestMethod 'http://127.0.0.1:8080/api/health' -TimeoutSec 2; return ($r.system -eq 'SmartER' -and $r.status -eq 'ONLINE') } catch { return $false } }
if (-not (Ready)) {
    $server=Start-Process powershell.exe -ArgumentList '-NoExit','-ExecutionPolicy','Bypass','-File',('"'+(Join-Path $PSScriptRoot 'Start-SmartER.ps1')+'"') -PassThru
    $deadline=(Get-Date).AddMinutes(5)
    while (-not (Ready)) { if ((Get-Date) -gt $deadline -or $server.HasExited) { throw 'Server not ready. Check server window.' }; Start-Sleep -Seconds 2 }
}
mvn javafx:run
