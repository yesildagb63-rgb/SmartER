$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$pg = "C:\Program Files\PostgreSQL\19\bin"

& "$pg\pg_isready.exe" -h 127.0.0.1 -p 5432

if ($LASTEXITCODE -ne 0) {
    & "$pg\pg_ctl.exe" -D "$env:USERPROFILE\SmartER_DB" -l "$env:USERPROFILE\smarter-postgres.log" -w -t 120 start

    if ($LASTEXITCODE -ne 0) {
        throw "PostgreSQL could not start."
    }
}

$credential = "$env:USERPROFILE\SmartER_DB_Credential.txt"

if (-not (Test-Path $credential)) {
    Read-Host "PostgreSQL Password" -AsSecureString |
        ConvertFrom-SecureString |
        Set-Content $credential
}

$securePassword = Get-Content $credential | ConvertTo-SecureString

$env:SMARTER_DB_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password

$env:SMARTER_IDENTITY_SECRET = [Environment]::GetEnvironmentVariable("SMARTER_IDENTITY_SECRET", "User")

$env:SMARTER_JWT_SECRET = [Environment]::GetEnvironmentVariable("SMARTER_JWT_SECRET", "User")

foreach ($key in @("SMARTER_DB_PASSWORD","SMARTER_IDENTITY_SECRET","SMARTER_JWT_SECRET")) {
    if (-not [Environment]::GetEnvironmentVariable($key)) {
        throw "$key is missing."
    }
}

Write-Host "Starting SmartER Server..." -ForegroundColor Green

mvn spring-boot:run
