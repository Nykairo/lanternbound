# Adds or removes the "Lanternbound" profile in the Minecraft Launcher's profile list.
# Works with the PowerShell 5.1 that ships with Windows. Other profiles are kept as they are.
param(
	[Parameter(Mandatory = $true)][string]$Dir,
	[string]$Version = "",
	[string]$Icon = "",
	[switch]$Remove
)
$ErrorActionPreference = "Stop"

$path = Join-Path $Dir "launcher_profiles.json"
if (-not (Test-Path -LiteralPath $path)) {
	Write-Output "no launcher_profiles.json in $Dir"
	exit 3
}

$data = [IO.File]::ReadAllText($path) | ConvertFrom-Json
if (-not $data.PSObject.Properties["profiles"]) {
	$data | Add-Member -NotePropertyName "profiles" -NotePropertyValue ([pscustomobject]@{})
}

if ($Remove) {
	$data.profiles.PSObject.Properties.Remove("lanternbound")
} else {
	if (-not $Version) {
		Write-Output "no version given"
		exit 2
	}
	$backup = "$path.lanternbound-backup"
	if (-not (Test-Path -LiteralPath $backup)) {
		Copy-Item -LiteralPath $path -Destination $backup
	}
	$now = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ss.000Z")
	$entry = [ordered]@{
		name          = "Lanternbound"
		type          = "custom"
		created       = $now
		lastUsed      = $now
		lastVersionId = $Version
	}
	if ($Icon -and (Test-Path -LiteralPath $Icon)) {
		$entry["icon"] = "data:image/png;base64," + [Convert]::ToBase64String([IO.File]::ReadAllBytes($Icon))
	}
	$data.profiles | Add-Member -NotePropertyName "lanternbound" -NotePropertyValue ([pscustomobject]$entry) -Force
}

$json = $data | ConvertTo-Json -Depth 32
$tmp = "$path.tmp"
[IO.File]::WriteAllText($tmp, $json, (New-Object Text.UTF8Encoding $false))
Move-Item -LiteralPath $tmp -Destination $path -Force
Write-Output "ok"
exit 0
