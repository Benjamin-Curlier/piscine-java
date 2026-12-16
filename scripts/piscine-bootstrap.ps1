# Bootstrap autonome de la Piscine Java en mode local (Windows).
# Usage : .\scripts\piscine-bootstrap.ps1 -Nom <slug> [-Dest <dossier>] [-Force]

param(
    [Parameter(Mandatory=$true)] [ValidatePattern("^[a-zA-Z0-9][a-zA-Z0-9_-]*$")] [string] $Nom,
    [string] $Dest = "",
    [switch] $Force
)

$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path "$PSScriptRoot\..").Path
if (-not $Dest) { $Dest = Join-Path (Split-Path $RepoRoot -Parent) "piscine-$Nom" }

# Résolution de java : préfère $env:JAVA_HOME\bin\java (utile si le java du PATH est trop ancien)
$JavaBin = "java"
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $JavaBin = "$env:JAVA_HOME\bin\java.exe"
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Error "git introuvable. Voir docs/setup-dev.md."
}

$javaVer = @(& $JavaBin --version)[0]
if ($javaVer -notmatch '^(?:openjdk|java) (\d+)') {
    Write-Error "Impossible de parser la version de Java ($JavaBin)."
}
if ([int]$Matches[1] -lt 25) {
    Write-Error "Java 25+ requis (détecté : $($Matches[1])). Voir docs/setup-dev.md. Astuce : définissez JAVA_HOME vers un JDK 25."
}

$Jar = "$RepoRoot\moulinette\console\build\libs\moulinette-console.jar"

if ((Test-Path -LiteralPath $Dest) -and -not $Force) {
    Write-Host "Workspace déjà présent : $Dest"
    Write-Host "Utilisez -Force pour créer un autre espace, ou reprenez la console avec la commande suivante."
    Write-Host "  & `"$JavaBin`" -jar `"$Jar`" repl --repo `"$Dest`" --piscine-repo `"$RepoRoot`""
    return
}

if ((Test-Path -LiteralPath $Dest) -and $Force) {
    $Ancien = (Get-Item -LiteralPath $Dest).FullName
    if ([System.IO.Path]::GetPathRoot($Ancien) -eq $Ancien) { throw "Choisissez un sous-dossier." }
    $Dest = $Ancien + "-" + (Get-Date -Format "yyyyMMdd-HHmmss-fff")
    if (Test-Path -LiteralPath $Dest) { throw "Un espace existe déjà à cet emplacement." }
    Write-Host "[bootstrap] Espace précédent conservé dans $Ancien"
    Write-Host "[bootstrap] Nouvel espace dans $Dest"
}

Write-Host "[bootstrap] Build moulinette-console (via gradlew) ..."
& "$RepoRoot\moulinette\gradlew.bat" -p "$RepoRoot\moulinette" -q :console:shadowJar
if ($LASTEXITCODE -ne 0) { throw "Build Gradle échoué." }

if (-not (Test-Path $Jar)) { throw "Build du jar échoué : $Jar introuvable." }

Write-Host "[bootstrap] Initialisation du workspace stagiaire ..."
& $JavaBin "-Dstdout.encoding=UTF-8" "-Dstderr.encoding=UTF-8" -jar $Jar init --nom $Nom --dest $Dest --piscine-repo $RepoRoot
if ($LASTEXITCODE -ne 0) { throw "Initialisation interrompue. Vérifiez le dossier de travail." }

Write-Host ""
Write-Host "[bootstrap] OK. Lancez la console avec la commande suivante."
Write-Host "  & `"$JavaBin`" -jar `"$Jar`" repl --repo `"$Dest`" --piscine-repo `"$RepoRoot`""
