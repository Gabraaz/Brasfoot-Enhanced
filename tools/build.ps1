# Monta o mod dentro do jogo e roda todos os testes.
#
#   powershell -ExecutionPolicy Bypass -File tools/build.ps1
#
# Rode na pasta do projeto. O jogo instalado não é alterado: a versão nova fica em tools/build.
$ErrorActionPreference = 'Stop'
$projectPath = Split-Path -Parent $PSScriptRoot
$gamePath = Join-Path $projectPath 'Brasfoot Enhanced.exe'
$buildPath = Join-Path $PSScriptRoot 'build'
$jarPath = Join-Path $buildPath 'game.jar'
$classesPath = Join-Path $buildPath 'classes'
$testsPath = Join-Path $buildPath 'test-classes'
$librariesPath = Join-Path $buildPath 'libraries'
$outputPath = Join-Path $buildPath ('brasfoot-enhanced-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.exe')
$jdkPath = 'C:\Program Files\Java\jdk-19\bin'
$exports = @('--add-exports', 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED', '--add-exports', 'java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED')

function Invoke-Jdk([string]$Tool, [string[]]$Arguments, [string]$Failure) {
    & (Join-Path $jdkPath $Tool) @Arguments
    if ($LASTEXITCODE -ne 0) { throw $Failure }
}
function Get-Source([string]$Folder) { (Get-ChildItem (Join-Path $PSScriptRoot "$Folder\*.java")).FullName }

# Classes de uma montagem anterior não podem entrar nesta.
foreach ($path in $classesPath, $testsPath) { if (Test-Path $path) { Remove-Item $path -Recurse -Force } }
foreach ($path in $classesPath, $testsPath, $librariesPath) { New-Item -ItemType Directory -Force $path | Out-Null }

# 1. Separa o jogo do executável, com as bibliotecas que ele traz dentro.
$exeBytes = [IO.File]::ReadAllBytes($gamePath)
$zipOffset = -1
for ($i = 0; $i -lt $exeBytes.Length - 4; $i++) {
    if ($exeBytes[$i] -eq 80 -and $exeBytes[$i+1] -eq 75 -and $exeBytes[$i+2] -eq 3 -and $exeBytes[$i+3] -eq 4) { $zipOffset = $i; break }
}
if ($zipOffset -lt 0) { throw 'JAR embutido não encontrado' }
$jar = [IO.File]::Create($jarPath)
try { $jar.Write($exeBytes, $zipOffset, $exeBytes.Length - $zipOffset) } finally { $jar.Dispose() }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$game = [IO.Compression.ZipFile]::OpenRead($jarPath)
try { foreach ($entry in $game.Entries) { if ($entry.FullName -like '*.jar') { [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, (Join-Path $librariesPath $entry.Name), $true) } } } finally { $game.Dispose() }

# 2. Compila o mod e coloca numa cópia do executável.
Invoke-Jdk 'javac.exe' (@('--release', '8', '-encoding', 'UTF-8', '-cp', $jarPath, '-d', $classesPath) + (Get-Source 'src')) 'Falha na compilação do mod'
Invoke-Jdk 'javac.exe' ($exports + @('-encoding', 'UTF-8', '-d', $classesPath) + (Get-Source 'patch')) 'Falha na compilação do montador'
Invoke-Jdk 'java.exe' ($exports + @('-cp', "$classesPath;$jarPath", 'PatchTransfers', $gamePath, $classesPath, $outputPath)) 'Falha na geração do executável'

# 3. Testa a cópia. Com qualquer falha, não instale este executável. O acesso ao sun.java2d é o mesmo que o executável dá ao jogo.
Invoke-Jdk 'javac.exe' (@('-encoding', 'UTF-8', '-cp', "$classesPath;$jarPath;$librariesPath\*", '-d', $testsPath) + (Get-Source 'tests')) 'Falha na compilação dos testes'
foreach ($test in 'NegotiationRulesTest', 'TransferIntegrationTest', 'SponsorshipStateTest', 'UiRegressionTest', 'FirstFrameTest', 'GameSpeedTest', 'CareerStartTest') {
    Invoke-Jdk 'java.exe' @('--add-exports', 'java.desktop/sun.java2d=ALL-UNNAMED', '-Xverify:all', '-cp', "$outputPath;$testsPath;$librariesPath\*", "mods.$test") "Falha em $test; não instale este executável"
}
Write-Host "Pronto, todos os testes passaram: $outputPath"
