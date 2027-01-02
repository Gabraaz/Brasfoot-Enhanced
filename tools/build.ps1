# Monta o mod dentro do jogo e roda todos os testes.
#
#   powershell -ExecutionPolicy Bypass -File tools/build.ps1
#
# Rode na pasta do projeto. O jogo instalado não é alterado: a versão nova fica em tools/build.
# Os testes jogam numa área de trabalho escondida: nenhuma janela aparece na tela. As fotos das telas ficam em tools/build/telas-*.
$ErrorActionPreference = 'Stop'
$projectPath = Split-Path -Parent $PSScriptRoot
$gamePath = Join-Path $projectPath 'Brasfoot Enhanced.exe'
$buildPath = Join-Path $PSScriptRoot 'build'
$jarPath = Join-Path $buildPath 'game.jar'
$classesPath = Join-Path $buildPath 'classes'
$testsPath = Join-Path $buildPath 'test-classes'
$librariesPath = Join-Path $buildPath 'libraries'
$themePath = Join-Path $PSScriptRoot 'lib\flatlaf-3.8.1.jar'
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

# 2. Compila o mod e coloca numa cópia do executável. Montar em cima do que já está montado não pode mudar nada.
Invoke-Jdk 'javac.exe' (@('--release', '8', '-encoding', 'UTF-8', '-cp', "$jarPath;$themePath", '-d', $classesPath) + (Get-Source 'src')) 'Falha na compilação do mod'
Invoke-Jdk 'javac.exe' ($exports + @('-encoding', 'UTF-8', '-d', $classesPath) + (Get-Source 'patch')) 'Falha na compilação do montador'
$againPath = Join-Path $buildPath 'segunda-vez.exe'
foreach ($step in @($gamePath, $outputPath), @($outputPath, $againPath)) { Invoke-Jdk 'java.exe' ($exports + @('-cp', "$classesPath;$jarPath", 'PatchTransfers', $step[0], $classesPath, $step[1], $PSScriptRoot)) 'Falha na geração do executável' }
if ((Get-FileHash $outputPath).Hash -ne (Get-FileHash $againPath).Hash) { throw 'Montar duas vezes deu executáveis diferentes' }
Remove-Item $againPath

# 3. Testa a cópia. Com qualquer falha, não instale este executável. O acesso ao sun.java2d é o mesmo que o executável dá ao jogo.
Invoke-Jdk 'javac.exe' (@('-encoding', 'UTF-8', '-nowarn', '-XDignore.symbol.file', '-cp', "$classesPath;$jarPath;$themePath;$librariesPath\*", '-d', $testsPath) + (Get-Source 'tests')) 'Falha na compilação dos testes'
Add-Type -TypeDefinition @'
using System; using System.ComponentModel; using System.IO; using System.Runtime.InteropServices; using System.Text;
/// Roda um programa numa área de trabalho só dele e guarda o que ele escreve num arquivo.
public sealed class HiddenRun {
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)] struct Startup { public int size; public string reserved, desktop, title; public int x, y, width, height, columns, rows, fill, flags; public short show, extra; public IntPtr more, input, output, error; }
    [StructLayout(LayoutKind.Sequential)] struct Started { public IntPtr process, thread; public int processId, threadId; }
    [DllImport("user32.dll", CharSet = CharSet.Unicode, SetLastError = true)] static extern IntPtr CreateDesktopW(string name, IntPtr device, IntPtr mode, int flags, uint access, IntPtr security);
    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)] static extern bool CreateProcessW(string file, StringBuilder command, IntPtr a, IntPtr b, bool inherit, int flags, IntPtr environment, string folder, ref Startup startup, out Started started);
    [DllImport("kernel32.dll")] static extern int WaitForSingleObject(IntPtr process, int milliseconds);
    [DllImport("kernel32.dll")] static extern bool GetExitCodeProcess(IntPtr process, out int code);
    [DllImport("kernel32.dll")] static extern bool TerminateProcess(IntPtr process, int code);
    readonly IntPtr process;
    public HiddenRun(string name, string command, string folder, string report) {
        if (CreateDesktopW("brasfoot-" + name, IntPtr.Zero, IntPtr.Zero, 0, 0x10000000, IntPtr.Zero) == IntPtr.Zero) throw new Win32Exception();
        using (FileStream file = new FileStream(report, FileMode.Create, FileAccess.Write, FileShare.ReadWrite | FileShare.Inheritable)) {
            Startup s = new Startup(); s.size = Marshal.SizeOf(typeof(Startup)); s.desktop = "WinSta0\\brasfoot-" + name; s.flags = 0x100; s.output = s.error = file.SafeFileHandle.DangerousGetHandle(); Started p;
            if (!CreateProcessW(null, new StringBuilder(command), IntPtr.Zero, IntPtr.Zero, true, 0x08000000, IntPtr.Zero, folder, ref s, out p)) throw new Win32Exception();
            process = p.process;
        }
    }
    public int Wait(int seconds) { int code; if (WaitForSingleObject(process, seconds * 1000) != 0) TerminateProcess(process, 99); GetExitCodeProcess(process, out code); return code; }
}
'@
function Invoke-Tests([string[][]]$Tests) {
    $runs = foreach ($test in $Tests) {
        $name = $test -join '-'; $report = Join-Path $buildPath "$name.txt"; $extra = @(); if ($test.Length -gt 1) { $extra = @($projectPath, $test[1], (Join-Path $buildPath ('telas-' + $test[1])), $test[2]) }
        $arguments = @((Join-Path $jdkPath 'java.exe'), '--add-exports', 'java.desktop/sun.java2d=ALL-UNNAMED', '-Xverify:all', '-Xmx700m', '-Dstdout.encoding=UTF-8', '-cp', "$outputPath;$testsPath;$librariesPath\*", "mods.$($test[0])") + $extra
        @{ Name = $name; Report = $report; Run = New-Object HiddenRun $name, (($arguments | ForEach-Object { '"' + $_ + '"' }) -join ' '), $projectPath, $report }
    }
    $failed = @()
    foreach ($run in $runs) { if ($run.Run.Wait(180) -ne 0) { $failed += $run.Name }; Get-Content $run.Report -Encoding UTF8 | Where-Object { $_ -notlike 'WARNING:*' -and $_ -notlike '*-Xverify*' } | Write-Host }
    if ($failed) { throw "Falha em $($failed -join ', '); não instale este executável" }
}
Invoke-Tests @(@('NegotiationRulesTest'), @('NegotiationTest'), @('SponsorshipTest'), @('GameSpeedTest'), @('CareerStartTest'))
Invoke-Tests @(@('InterfaceTest', '1920x1032', '3'), @('InterfaceTest', '1280x688', '2'))
Write-Host "Pronto, todos os testes passaram: $outputPath"
