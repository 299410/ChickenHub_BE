# ChickenHub PostgreSQL Backup Script (NFR-BACK-001)
# Usage: .\backup-db.ps1 -DbName chickenhub_db -DbUser postgres -OutputDir .\backups
param(
    [string]$DbHost = "localhost",
    [int]$DbPort = 5432,
    [string]$DbName = "chickenhub_db",
    [string]$DbUser = "postgres",
    [string]$OutputDir = ".\backups"
)

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$outFile = Join-Path $OutputDir "${DbName}_${timestamp}.sql"

Write-Host "Backing up PostgreSQL database '$DbName' to $outFile ..."
pg_dump -h $DbHost -p $DbPort -U $DbUser -F p -f $outFile $DbName
if ($LASTEXITCODE -eq 0) {
    Write-Host "Backup completed successfully: $outFile"
} else {
    Write-Error "Backup failed with exit code $LASTEXITCODE"
    exit $LASTEXITCODE
}
