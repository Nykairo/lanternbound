; Lanternbound setup for Windows, built by tools/package/package.sh with makensis.
; It puts the mod and the three mods it needs (the SkyBlock API, Fabric API and Fabric Language
; Kotlin) into .minecraft\mods, adds Fabric Loader as a version and gives the Minecraft
; Launcher a "Lanternbound" profile. Saved stories are never touched.

Unicode true
!include "MUI2.nsh"
!include "LogicLib.nsh"

!ifndef VERSION
	!error "pass -DVERSION=..."
!endif
!define UNINST_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\Lanternbound"
!define STATE_KEY "Software\SoftwareVault\Lanternbound"
!define MODJAR "lanternbound-${VERSION}+${MC}.jar"

Name "Lanternbound"
OutFile "${OUTFILE}"
InstallDir "$APPDATA\.minecraft"
RequestExecutionLevel user
SetCompressor /SOLID lzma
BrandingText "Lanternbound ${VERSION} for Minecraft ${MC}"
ShowInstDetails show
ShowUninstDetails show

VIProductVersion "${VERSION}.0"
VIAddVersionKey "ProductName" "Lanternbound"
VIAddVersionKey "FileDescription" "Lanternbound setup"
VIAddVersionKey "CompanyName" "SoftwareVault"
VIAddVersionKey "LegalCopyright" "MIT License"
VIAddVersionKey "FileVersion" "${VERSION}"
VIAddVersionKey "ProductVersion" "${VERSION}"

!define MUI_ICON "branding/lanternbound.ico"
!define MUI_UNICON "branding/lanternbound.ico"
!define MUI_WELCOMEFINISHPAGE_BITMAP "branding/welcome.bmp"
!define MUI_UNWELCOMEFINISHPAGE_BITMAP "branding/welcome.bmp"
!define MUI_HEADERIMAGE
!define MUI_HEADERIMAGE_RIGHT
!define MUI_HEADERIMAGE_BITMAP "branding/header.bmp"
!define MUI_HEADERIMAGE_UNBITMAP "branding/header.bmp"
!define MUI_BGCOLOR "1A1426"
!define MUI_TEXTCOLOR "F3E6CF"
!define MUI_ABORTWARNING
!define MUI_ABORTWARNING_TEXT "Leave without lighting the lantern?"

!define MUI_WELCOMEPAGE_TITLE "Light a lantern in your game"
!define MUI_WELCOMEPAGE_TEXT "Lanternbound is a little story RPG that lives inside Minecraft ${MC}. Its people hand you quests, you do them in Hypixel SkyBlock, and your wanderer grows.$\r$\n$\r$\nThis puts Lanternbound, Fabric Loader and the SkyBlock API, which tells the quests how far you are, into your Minecraft folder and adds a Lanternbound profile to the Minecraft Launcher.$\r$\n$\r$\nClose Minecraft before you go on."
!insertmacro MUI_PAGE_WELCOME

!define MUI_PAGE_HEADER_TEXT "Where is Minecraft?"
!define MUI_PAGE_HEADER_SUBTEXT "Lanternbound goes where Minecraft keeps its files."
!define MUI_DIRECTORYPAGE_TEXT_TOP "This is the usual Minecraft folder. Leave it as it is unless you moved Minecraft somewhere else, or point it at a launcher instance's .minecraft folder."
!define MUI_DIRECTORYPAGE_TEXT_DESTINATION "Minecraft folder"
!insertmacro MUI_PAGE_DIRECTORY

!insertmacro MUI_PAGE_INSTFILES

!define MUI_FINISHPAGE_TITLE "Your lantern is lit"
!define MUI_FINISHPAGE_TEXT "Open the Minecraft Launcher, pick the Lanternbound profile next to the Play button and play.$\r$\n$\r$\nIn game, press J to open Lanternbound. Each Minecraft account keeps its own three stories."
!insertmacro MUI_PAGE_FINISH

!define MUI_UNCONFIRMPAGE_TEXT_TOP "This takes Lanternbound, the mods that came with it and its launcher profile out again. Fabric stays, and so do your saved stories, in case you come back."
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES

!insertmacro MUI_LANGUAGE "English"

Section "Lanternbound"
	SetOverwrite on
	CreateDirectory "$INSTDIR\mods"

	; an old copy has to go first; if Windows will not let go of it, the game is running
	retry:
	ClearErrors
	Delete "$INSTDIR\mods\lanternbound-*.jar"
	${If} ${Errors}
		MessageBox MB_RETRYCANCEL|MB_ICONEXCLAMATION "Minecraft still has the old Lanternbound open. Close Minecraft, then press Retry." /SD IDCANCEL IDRETRY retry
		Abort "Minecraft is still running."
	${EndIf}

	SetOutPath "$INSTDIR\mods"
	File "${STAGE}/${MODJAR}"
	DetailPrint "Lanternbound: mods\${MODJAR}"

	; the mods it needs, unless somebody has them already
	SetOutPath "$LOCALAPPDATA\Lanternbound"
	File "mods.ps1"
	SetOutPath "$LOCALAPPDATA\Lanternbound\needs"
	!include "${STAGE}/needs.nsh"
	SetOutPath "$LOCALAPPDATA\Lanternbound"
	nsExec::ExecToLog 'powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "$LOCALAPPDATA\Lanternbound\mods.ps1" -Mods "$INSTDIR\mods" -Needs "$LOCALAPPDATA\Lanternbound\needs" -Record "$INSTDIR\config\lanternbound\added-mods.txt"'
	Pop $0
	${If} $0 != "0"
		DetailPrint "Could not look into the mods folder (code $0), so everything goes in"
		CopyFiles /SILENT "$LOCALAPPDATA\Lanternbound\needs\*.jar" "$INSTDIR\mods"
	${EndIf}
	RMDir /r "$LOCALAPPDATA\Lanternbound\needs"

	SetOutPath "$INSTDIR\versions\${PROFILE}"
	File "${STAGE}/${PROFILE}.json"
	FileOpen $0 "$INSTDIR\versions\${PROFILE}\${PROFILE}.jar" w
	FileClose $0
	DetailPrint "Fabric Loader: versions\${PROFILE}"

	; the helper and the uninstaller live outside the Minecraft folder
	SetOutPath "$LOCALAPPDATA\Lanternbound"
	File "profile.ps1"
	File "/oname=icon.png" "branding/profile-icon.png"
	WriteUninstaller "$LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe"

	${If} ${FileExists} "$INSTDIR\launcher_profiles.json"
		nsExec::ExecToLog 'powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "$LOCALAPPDATA\Lanternbound\profile.ps1" -Dir "$INSTDIR" -Version "${PROFILE}" -Icon "$LOCALAPPDATA\Lanternbound\icon.png"'
		Pop $0
		${If} $0 == "0"
			DetailPrint "Launcher profile: Lanternbound"
		${Else}
			DetailPrint "Launcher profile could not be added (code $0)"
			MessageBox MB_ICONEXCLAMATION "Everything is in place, but the launcher profile could not be added. In the Minecraft Launcher, open Installations, press New and pick the version ${PROFILE}." /SD IDOK
		${EndIf}
	${Else}
		DetailPrint "No launcher_profiles.json yet, profile skipped"
		MessageBox MB_ICONINFORMATION "The Minecraft Launcher has not been opened with this folder yet, so there is no profile list to add Lanternbound to. Open the launcher once and run this setup again (or add an installation with version ${PROFILE} yourself)." /SD IDOK
	${EndIf}

	WriteRegStr HKCU "${STATE_KEY}" "MinecraftDir" "$INSTDIR"
	WriteRegStr HKCU "${UNINST_KEY}" "DisplayName" "Lanternbound for Minecraft ${MC}"
	WriteRegStr HKCU "${UNINST_KEY}" "DisplayVersion" "${VERSION}"
	WriteRegStr HKCU "${UNINST_KEY}" "Publisher" "SoftwareVault"
	WriteRegStr HKCU "${UNINST_KEY}" "DisplayIcon" "$LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe"
	WriteRegStr HKCU "${UNINST_KEY}" "UninstallString" '"$LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe"'
	WriteRegStr HKCU "${UNINST_KEY}" "QuietUninstallString" '"$LOCALAPPDATA\Lanternbound\Uninstall Lanternbound.exe" /S'
	WriteRegDWORD HKCU "${UNINST_KEY}" "NoModify" 1
	WriteRegDWORD HKCU "${UNINST_KEY}" "NoRepair" 1
SectionEnd

Section "Uninstall"
	ReadRegStr $0 HKCU "${STATE_KEY}" "MinecraftDir"
	${If} $0 != ""
		Delete "$0\mods\lanternbound-*.jar"
		DetailPrint "Removed the mod from $0\mods"
		nsExec::ExecToLog 'powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "$INSTDIR\mods.ps1" -Mods "$0\mods" -Record "$0\config\lanternbound\added-mods.txt" -Remove'
		Pop $1
		${If} ${FileExists} "$0\launcher_profiles.json"
			nsExec::ExecToLog 'powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "$INSTDIR\profile.ps1" -Dir "$0" -Remove'
			Pop $1
		${EndIf}
	${EndIf}
	Delete "$INSTDIR\profile.ps1"
	Delete "$INSTDIR\mods.ps1"
	Delete "$INSTDIR\icon.png"
	Delete "$INSTDIR\Uninstall Lanternbound.exe"
	RMDir "$INSTDIR"
	DeleteRegKey HKCU "${UNINST_KEY}"
	DeleteRegKey HKCU "${STATE_KEY}"
SectionEnd
