# CI check on a real Windows runner: install into a throwaway .minecraft, check every
# file and the launcher profile, install again over it, then uninstall and make sure
# the saves and the other profiles survived. Then the same with a mods folder that has
# mods of its own in it. Writes installer-check.log next to it.
$ErrorActionPreference = "Stop"
$log = Join-Path $PSScriptRoot "..\..\installer-check.log"
function Say($text) { Write-Output $text; Add-Content -LiteralPath $log -Value $text }
function Must($ok, $what) {
	if (-not $ok) { Say "FAIL: $what"; throw $what }
	Say "ok: $what"
}

Set-Content -LiteralPath $log -Value "installer check $(Get-Date -Format o)"
$setup = Get-ChildItem -Path "dist" -Filter "*-Setup.exe" | Select-Object -First 1
Must ($null -ne $setup) "setup exe exists ($($setup.Name), $([math]::Round($setup.Length / 1MB, 1)) MB)"

$mc = Join-Path $env:RUNNER_TEMP "dotminecraft"
New-Item -ItemType Directory -Force -Path "$mc\mods", "$mc\config\lanternbound" | Out-Null
Set-Content -LiteralPath "$mc\config\lanternbound\keep.txt" -Value "a saved story"
Set-Content -LiteralPath "$mc\mods\lanternbound-0.9.0+26.2.jar" -Value "old build"
$profiles = '{ "profiles" : { "f00d" : { "name" : "", "type" : "latest-release", "lastVersionId" : "latest-release" } }, "settings" : { "enableSnapshots" : false }, "version" : 3 }'
[IO.File]::WriteAllText("$mc\launcher_profiles.json", $profiles)

function Install() {
	$p = Start-Process -FilePath $setup.FullName -ArgumentList "/S", "/D=$mc" -Wait -PassThru
	Must ($p.ExitCode -eq 0) "setup exit code $($p.ExitCode)"
}

Install
$jars = @(Get-ChildItem "$mc\mods" -Filter "lanternbound-*.jar")
Must ($jars.Count -eq 1 -and $jars[0].Name -ne "lanternbound-0.9.0+26.2.jar") "exactly one new Lanternbound jar ($($jars.Name -join ', '))"
foreach ($need in "skyblock-api-*.jar", "fabric-api-*.jar", "fabric-language-kotlin-*.jar") {
	$found = @(Get-ChildItem "$mc\mods" -Filter $need)
	Must ($found.Count -eq 1 -and $found[0].Length -gt 100KB) "came along: $($found.Name -join ', ')"
}
Must (Test-Path "$mc\config\lanternbound\added-mods.txt") "what came along is written down"
Must (-not (Test-Path "$env:LOCALAPPDATA\Lanternbound\needs")) "no copies left behind"
$version = Get-ChildItem "$mc\versions" -Directory | Select-Object -First 1
$vjson = Get-Content -Raw "$($version.FullName)\$($version.Name).json" | ConvertFrom-Json
Must ($vjson.id -eq $version.Name -and $vjson.inheritsFrom -eq "26.2") "Fabric version $($version.Name) inherits from 26.2"
Must (Test-Path "$($version.FullName)\$($version.Name).jar") "placeholder version jar"
$data = Get-Content -Raw "$mc\launcher_profiles.json" | ConvertFrom-Json
Must ($data.profiles.lanternbound.lastVersionId -eq $version.Name) "launcher profile points at $($version.Name)"
Must ($data.profiles.lanternbound.icon -like "data:image/png;base64,*") "launcher profile has its icon"
Must ($null -ne $data.profiles.f00d -and $data.settings.enableSnapshots -eq $false) "existing profiles and settings kept"
Must (Test-Path "$env:LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe") "uninstaller written"

Install
Must (@(Get-ChildItem "$mc\mods" -Filter "lanternbound-*.jar").Count -eq 1) "second install leaves one jar"
Must (@(Get-ChildItem "$mc\mods").Count -eq 4) "and one of each mod it needs"
$raw = Get-Content -Raw "$mc\launcher_profiles.json"
Must (([regex]::Matches($raw, '"lanternbound"')).Count -eq 1) "second install leaves one profile"

$u = Start-Process -FilePath "$env:LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe" -ArgumentList "/S", "_?=$env:LOCALAPPDATA\Lanternbound" -Wait -PassThru
Must ($u.ExitCode -eq 0) "uninstaller exit code $($u.ExitCode)"
Must (@(Get-ChildItem "$mc\mods").Count -eq 0) "uninstall removed the mod and what came with it"
$data = Get-Content -Raw "$mc\launcher_profiles.json" | ConvertFrom-Json
Must ($null -eq $data.profiles.lanternbound -and $null -ne $data.profiles.f00d) "uninstall removed only our profile"
Must ((Get-Content -Raw "$mc\config\lanternbound\keep.txt").Trim() -eq "a saved story") "saved stories untouched"

# a folder somebody uses already: an old Fabric API, a newer Kotlin, an API for another
# Minecraft and a mod of their own
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
function New-Mod($name, $id, $version, $minecraft) {
	$zip = [IO.Compression.ZipFile]::Open("$mc\mods\$name", "Create")
	$writer = New-Object IO.StreamWriter($zip.CreateEntry("fabric.mod.json").Open())
	$writer.Write("{ `"schemaVersion`": 1, `"id`": `"$id`", `"version`": `"$version`", `"depends`": { `"minecraft`": `"$minecraft`" } }")
	$writer.Dispose()
	$zip.Dispose()
}
New-Mod "fabric-api-0.150.0+26.2.jar" "fabric-api" "0.150.0+26.2" "~26.2"
New-Mod "Kotlin for Fabric.jar" "fabric-language-kotlin" "9.9.9+kotlin.9.9.9" ">=1.20"
New-Mod "skyblock-api-99.0.0-26.9.jar" "skyblock-api" "99.0.0" "26.9.x"
New-Mod "sodium.jar" "sodium" "0.9.2+mc26.2" "26.2"
Install
$names = @(Get-ChildItem "$mc\mods" | ForEach-Object { $_.Name })
Say ("mods: " + ($names -join ", "))
Must ($names -contains "fabric-api-0.150.0+26.2.jar.old" -and @($names -like "fabric-api-*.jar").Count -eq 1) "the old Fabric API made room for a newer one"
Must (@($names -like "fabric-language-kotlin-*").Count -eq 0 -and $names -contains "Kotlin for Fabric.jar") "a newer Kotlin stays, whatever its file is called"
Must ($names -contains "skyblock-api-99.0.0-26.9.jar.old" -and @($names -like "skyblock-api-*.jar").Count -eq 1) "an API for another Minecraft is set aside"
Must ($names -contains "sodium.jar") "other mods are left alone"
$u = Start-Process -FilePath "$env:LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe" -ArgumentList "/S", "_?=$env:LOCALAPPDATA\Lanternbound" -Wait -PassThru
$names = @(Get-ChildItem "$mc\mods" | ForEach-Object { $_.Name })
Say ("mods: " + ($names -join ", "))
Must ($names -contains "skyblock-api-99.0.0-26.9.jar" -and @($names -like "skyblock-api-*").Count -eq 1) "the API for another Minecraft is back"
Must (@($names -like "fabric-api-*.jar").Count -eq 1 -and $names -contains "sodium.jar" -and $names -contains "Kotlin for Fabric.jar") "libraries stay as long as other mods are there"
Say "all good"
