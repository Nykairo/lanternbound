# Puts the mods Lanternbound needs next to it: the SkyBlock API, Fabric API and Fabric Language
# Kotlin. Whoever has one of them already keeps it, unless it is too old or made for another
# Minecraft; then the old file stays in the folder as .jar.old, where Fabric doesn't look.
# What was added is written down, so that -Remove can put everything back the way it was.
# Works with the PowerShell 5.1 that ships with Windows.
param(
	[Parameter(Mandatory = $true)][string]$Mods,
	[string]$Needs = "",
	[Parameter(Mandatory = $true)][string]$Record,
	[switch]$Remove
)
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

# id, version and Minecraft version out of a jar's fabric.mod.json, or nothing if it isn't a Fabric
# mod. The Minecraft version is behind the plus sign (0.161.1+26.2) or in the dependencies (26.2.x).
function Read-Mod([string]$jar) {
	try { $zip = [IO.Compression.ZipFile]::OpenRead($jar) } catch { return $null }
	try {
		$entry = $zip.GetEntry("fabric.mod.json")
		if ($null -eq $entry) { return $null }
		$reader = New-Object IO.StreamReader($entry.Open(), [Text.Encoding]::UTF8)
		$text = $reader.ReadToEnd()
		$reader.Dispose()
	} finally { $zip.Dispose() }
	$id = [regex]::Match($text, '"id"\s*:\s*"([^"]+)"').Groups[1].Value
	$version = [regex]::Match($text, '"version"\s*:\s*"([^"]+)"').Groups[1].Value
	if (-not $id) { return $null }
	$minecraft = [regex]::Match($version, '\+(?:mc)?(\d+\.\d+(?:\.\d+)?)$').Groups[1].Value
	if (-not $minecraft) { $minecraft = [regex]::Match($text, '"minecraft"\s*:\s*"[~=]?(\d+\.\d+)').Groups[1].Value }
	return [pscustomobject]@{ Id = $id; Version = $version; Minecraft = $minecraft; Path = $jar; Name = [IO.Path]::GetFileName($jar) }
}

function Get-Numbers([string]$version) {
	return @([regex]::Matches(($version -split '[+-]')[0], '\d+') | ForEach-Object { [long]$_.Value })
}

function Test-AtLeast([string]$have, [string]$want) {
	$a = Get-Numbers $have
	$b = Get-Numbers $want
	for ($i = 0; $i -lt [Math]::Max($a.Count, $b.Count); $i++) {
		$x = if ($i -lt $a.Count) { $a[$i] } else { 0 }
		$y = if ($i -lt $b.Count) { $b[$i] } else { 0 }
		if ($x -ne $y) { return $x -gt $y }
	}
	return $true
}

$added = New-Object System.Collections.Generic.List[string]
$replaced = New-Object System.Collections.Generic.List[string]
$swapped = New-Object System.Collections.Generic.List[string]
if (Test-Path -LiteralPath $Record) {
	foreach ($line in [IO.File]::ReadAllLines($Record)) {
		if ($line.StartsWith("added ")) { $added.Add($line.Substring(6)) }
		if ($line.StartsWith("replaced ")) { $replaced.Add($line.Substring(9)) }
		if ($line.StartsWith("swapped ")) { $swapped.Add($line.Substring(8)) }
	}
}

if ($Remove) {
	# what was made for another Minecraft comes back in any case, in place of ours
	foreach ($name in $swapped) {
		$old = Join-Path $Mods "$name.old"
		if (-not (Test-Path -LiteralPath $old)) { continue }
		$theirs = Read-Mod $old
		foreach ($jar in @(Get-ChildItem -LiteralPath $Mods -Filter "*.jar")) {
			if ($added.Contains($jar.Name) -and $theirs -and (Read-Mod $jar.FullName).Id -eq $theirs.Id) { Remove-Item -LiteralPath $jar.FullName }
		}
		Move-Item -LiteralPath $old -Destination (Join-Path $Mods $name) -Force
		Write-Output "back again: $name"
	}
	$others = @(Get-ChildItem -LiteralPath $Mods -Filter "*.jar" -ErrorAction SilentlyContinue | Where-Object { -not $added.Contains($_.Name) })
	if ($others.Count -gt 0) {
		Write-Output "The SkyBlock API and its libraries stay, the other mods in the folder may use them."
	} else {
		foreach ($name in $added) {
			$path = Join-Path $Mods $name
			if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path; Write-Output "removed $name" }
		}
		foreach ($name in $replaced) {
			$old = Join-Path $Mods "$name.old"
			$path = Join-Path $Mods $name
			if ((Test-Path -LiteralPath $old) -and -not (Test-Path -LiteralPath $path)) {
				Move-Item -LiteralPath $old -Destination $path
				Write-Output "back again: $name"
			}
		}
	}
	if (Test-Path -LiteralPath $Record) { Remove-Item -LiteralPath $Record }
	exit 0
}

$there = @(Get-ChildItem -LiteralPath $Mods -Filter "*.jar" | ForEach-Object { Read-Mod $_.FullName } | Where-Object { $_ })
foreach ($jar in Get-ChildItem -LiteralPath $Needs -Filter "*.jar" | Sort-Object Name) {
	$need = Read-Mod $jar.FullName
	if ($null -eq $need) { Write-Output "$($jar.Name) is damaged"; exit 4 }
	$same = @($there | Where-Object { $_.Id -eq $need.Id })
	$good = @($same | Where-Object {
		(Test-AtLeast $_.Version $need.Version) -and (-not $_.Minecraft -or -not $need.Minecraft -or $_.Minecraft -eq $need.Minecraft)
	})
	if ($good.Count -gt 0) {
		Write-Output "already there: $($good[0].Name)"
		continue
	}
	foreach ($old in $same) {
		if ($added.Contains($old.Name)) {
			# an earlier setup put it there, so nobody misses it
			Remove-Item -LiteralPath $old.Path
			[void]$added.Remove($old.Name)
		} else {
			Move-Item -LiteralPath $old.Path -Destination "$($old.Path).old" -Force
			if (Test-AtLeast $old.Version $need.Version) {
				if (-not $swapped.Contains($old.Name)) { $swapped.Add($old.Name) }
				Write-Output "for Minecraft $($old.Minecraft), set aside as $($old.Name).old"
			} else {
				if (-not $replaced.Contains($old.Name)) { $replaced.Add($old.Name) }
				Write-Output "too old, set aside as $($old.Name).old"
			}
		}
	}
	Copy-Item -LiteralPath $jar.FullName -Destination (Join-Path $Mods $jar.Name) -Force
	if (-not $added.Contains($jar.Name)) { $added.Add($jar.Name) }
	Write-Output "added $($jar.Name)"
}

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Record) | Out-Null
$lines = @("# what the Lanternbound setup put into the mods folder, for taking it out again")
$lines += @($added | ForEach-Object { "added $_" })
$lines += @($replaced | ForEach-Object { "replaced $_" })
$lines += @($swapped | ForEach-Object { "swapped $_" })
[IO.File]::WriteAllLines($Record, [string[]]$lines, (New-Object Text.UTF8Encoding $false))
exit 0
