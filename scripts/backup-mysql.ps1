param(
  [string]$OutputDirectory = ".\backups",
  [string]$ContainerName = "vintact-mysql-1"
)

$ErrorActionPreference = "Stop"
$dbPassword = $env:VINTACT_DB_ROOT_PASSWORD
if ([string]::IsNullOrWhiteSpace($dbPassword)) { throw "VINTACT_DB_ROOT_PASSWORD is not set." }
if (-not (Test-Path -LiteralPath $OutputDirectory)) { New-Item -ItemType Directory -Path $OutputDirectory | Out-Null }
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$file = Join-Path $OutputDirectory ("vintact-" + $stamp + ".sql")
docker exec $ContainerName mysqldump -uroot ("-p" + $dbPassword) --single-transaction --routines --triggers vintact | Out-File -FilePath $file -Encoding utf8
Write-Output ("Backup created: " + (Resolve-Path -LiteralPath $file))
