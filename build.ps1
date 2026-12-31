param([string]$Game = '', [string]$Mods = '')
$ErrorActionPreference = 'Stop'
$localPaths = Join-Path $PSScriptRoot 'local.paths.ps1'
if (Test-Path -LiteralPath $localPaths) {
 . $localPaths
}
if (-not $Game -and $env:MC_GAME_DIR) { $Game = $env:MC_GAME_DIR }
if (-not $Mods -and $env:MC_MODS_DIR) { $Mods = $env:MC_MODS_DIR }
if (-not $Game) {
 throw 'Game directory not configured. Pass -Game <path-to-.minecraft>, set $env:MC_GAME_DIR, or create local.paths.ps1.'
}
if (-not $Mods) { $Mods = Join-Path $Game 'mods' }

$lib = Join-Path $Game libraries
$dependencies = @(
 'org\spongepowered\mixin\0.8.5\mixin-0.8.5.jar'
 'org\apache\maven\maven-artifact\3.8.5\maven-artifact-3.8.5.jar'
 'net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar'
 'net\minecraftforge\forge\1.20.1-47.4.11\forge-1.20.1-47.4.11-universal.jar'
 'net\minecraftforge\mergetool\1.1.5\mergetool-1.1.5-api.jar'
 'net\minecraftforge\eventbus\6.0.5\eventbus-6.0.5.jar'
 'net\minecraftforge\forgespi\7.0.1\forgespi-7.0.1.jar'
 'com\mojang\brigadier\1.1.8\brigadier-1.1.8.jar'
 'com\mojang\datafixerupper\6.0.8\datafixerupper-6.0.8.jar'
 'com\google\guava\guava\31.1-jre\guava-31.1-jre.jar'
 'org\lwjgl\lwjgl\3.3.1\lwjgl-3.3.1.jar'
 'org\lwjgl\lwjgl-opengl\3.3.1\lwjgl-opengl-3.3.1.jar'
 'org\lwjgl\lwjgl-glfw\3.3.1\lwjgl-glfw-3.3.1.jar'
)
foreach ($module in 'fmlcore', 'fmlloader', 'javafmllanguage') {
 $dependencies += "net\minecraftforge\$module\1.20.1-47.4.11\$module-1.20.1-47.4.11.jar"
}
$cp = ($dependencies | ForEach-Object { (Resolve-Path -LiteralPath (Join-Path $lib $_)).Path }) -join ';'
$build = Join-Path $PSScriptRoot 'build'
$out = Join-Path $build ([guid]::NewGuid().ToString())
$classes = Join-Path $out 'classes'
New-Item -ItemType Directory -Path $classes -Force | Out-Null
$sources = (Get-ChildItem "$PSScriptRoot\src" -Recurse -Filter *.java).FullName
javac --release 17 -encoding UTF-8 -proc:none -cp $cp -d $classes $sources
if ($LASTEXITCODE) { throw 'Compile failed' }
javac --release 17 -proc:none -encoding UTF-8 -cp "$classes;$cp" -d $out "$PSScriptRoot\test\Checks.java"
if ($LASTEXITCODE) { throw 'Test compile failed' }
java "-Djava.io.tmpdir=$out" -ea -cp "$out;$classes;$cp" mooncake.Checks $out
if ($LASTEXITCODE) { throw 'Checks failed' }
$patched = Join-Path $lib 'net\minecraftforge\forge\1.20.1-47.4.11\forge-1.20.1-47.4.11-client.jar'
$verifyParts = @(
 (Join-Path $lib 'org\ow2\asm\asm\9.6\asm-9.6.jar')
 (Join-Path $lib 'org\ow2\asm\asm-tree\9.6\asm-tree-9.6.jar')
 $patched
)
if (Test-Path -LiteralPath $Mods) {
 $emb = (Get-ChildItem -LiteralPath $Mods -Filter 'embeddium-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1).FullName
 if ($emb) {
  $verifyParts += $emb
 } else {
  Write-Host 'Note: embeddium-*.jar not found in mods directory; skipping optional @Pseudo target checks.'
 }
} else {
 Write-Host "Note: mods directory not found ($Mods); skipping optional @Pseudo target checks."
}
$verify = ($verifyParts -join ';') + ';' + $cp
javac --release 17 -proc:none -cp $verify -d $out "$PSScriptRoot\test\Targets.java"
if ($LASTEXITCODE) { throw 'Target test compile failed' }
java -cp "$out;$verify" Targets "$PSScriptRoot\src\mooncake\mixin"
if ($LASTEXITCODE) { throw 'Probe target verification failed' }
jar cfm "$build\mooncake-0.4.0.jar" "$PSScriptRoot\manifest.mf" -C $classes . -C "$PSScriptRoot\resources" .
if ($LASTEXITCODE) { throw 'Packaging failed' }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$jarPath = "$build\mooncake-0.4.0.jar"
$zip = [System.IO.Compression.ZipFile]::OpenRead($jarPath)
try {
 $entries = @{}
 foreach ($e in $zip.Entries) {
  $entries[$e.FullName.Replace('\', '/')] = $e
 }
 $required = @('META-INF/LICENSE', 'META-INF/mods.toml', 'icon.png', 'pack.mcmeta', 'mooncake.mixins.json')
 foreach ($req in $required) {
  if (-not $entries.ContainsKey($req)) { throw "Missing required jar entry: $req" }
  if ($entries[$req].Length -le 0) { throw "Required jar entry is empty: $req" }
 }
 $forbidden = $entries.Keys | Where-Object { $_ -like '*Checks*' -or $_ -like '*Targets*' -or $_ -like '*GpuCheck*' }
 if ($forbidden) { throw "Forbidden test entries found in jar: $($forbidden -join ', ')" }
 $licEntry = $entries['META-INF/LICENSE']
 $licStream = $licEntry.Open()
 try {
  $lms = New-Object System.IO.MemoryStream
  $licStream.CopyTo($lms)
  $licBytes = $lms.ToArray()
  if ($licBytes.Length -ge 3 -and $licBytes[0] -eq 0xEF -and $licBytes[1] -eq 0xBB -and $licBytes[2] -eq 0xBF) {
   throw 'META-INF/LICENSE must be UTF-8 without BOM'
  }
 } finally {
  $licStream.Dispose()
 }
 $modsEntry = $entries['META-INF/mods.toml']
 $modsStream = $modsEntry.Open()
 $modsOut = Join-Path $out 'mods.toml'
 try {
  $ms = New-Object System.IO.MemoryStream
  $modsStream.CopyTo($ms)
  $modsBytes = $ms.ToArray()
  if ($modsBytes.Length -ge 3 -and $modsBytes[0] -eq 0xEF -and $modsBytes[1] -eq 0xBB -and $modsBytes[2] -eq 0xBF) {
   throw 'META-INF/mods.toml must be UTF-8 without BOM'
  }
  $modsText = [System.Text.UTF8Encoding]::new($false, $true).GetString($modsBytes)
  [System.IO.File]::WriteAllBytes($modsOut, $modsBytes)
 } finally {
  $modsStream.Dispose()
 }
 $expectedRepo = 'https://github.com/wenhaokevin39-dot/mooncake'
 $expectedIssues = 'https://github.com/wenhaokevin39-dot/mooncake/issues'
 foreach ($field in 'modLoader="javafml"', 'loaderVersion="[47,48)"', 'license="All Rights Reserved"', "issueTrackerURL=`"$expectedIssues`"", 'modId="mooncake"', 'version="0.4.0"', 'authors="Wenhao_Kevin39"', 'credits="Shanhaiyu Optimization Project"', "displayURL=`"$expectedRepo`"", 'logoFile="icon.png"', 'displayTest="IGNORE_ALL_VERSION"', 'catalogueImageIcon="icon.png"') {
  if ($modsText -notmatch [regex]::Escape($field)) { throw "META-INF/mods.toml missing required metadata: $field" }
 }
 $ncCore = (Resolve-Path -LiteralPath (Join-Path $lib 'com\electronwill\night-config\core\3.6.4\core-3.6.4.jar')).Path
 $ncToml = (Resolve-Path -LiteralPath (Join-Path $lib 'com\electronwill\night-config\toml\3.6.4\toml-3.6.4.jar')).Path
 $tomlCheckSrc = Join-Path $out 'TomlCheck.java'
 $tomlCheckCode = @'
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
public class TomlCheck {
 public static void main(String[] args) throws Exception {
  String text = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
  Config cfg = new TomlParser().parse(text);
  String issueUrl = cfg.get("issueTrackerURL");
  if (!"https://github.com/wenhaokevin39-dot/mooncake/issues".equals(issueUrl)) {
   throw new AssertionError("Unexpected issueTrackerURL: " + issueUrl);
  }
  List<Config> mods = cfg.get("mods");
  if (mods == null || mods.isEmpty()) throw new AssertionError("Missing [[mods]]");
  Config m = mods.get(0);
  if (!"mooncake".equals(m.get("modId"))) throw new AssertionError("Unexpected modId");
  if (!"0.4.0".equals(m.get("version"))) throw new AssertionError("Unexpected version");
  if (!"Wenhao_Kevin39".equals(m.get("authors"))) throw new AssertionError("Unexpected authors: " + m.get("authors"));
  String displayUrl = m.get("displayURL");
  if (!"https://github.com/wenhaokevin39-dot/mooncake".equals(displayUrl)) {
   throw new AssertionError("Unexpected displayURL: " + displayUrl);
  }
  System.out.println("TOML check passed: " + m.get("modId") + " " + m.get("version") + " (" + m.get("authors") + ")");
 }
}
'@
 [System.IO.File]::WriteAllText($tomlCheckSrc, $tomlCheckCode, [System.Text.UTF8Encoding]::new($false))
 javac --release 17 -encoding UTF-8 -proc:none -cp "$ncCore;$ncToml" -d $out $tomlCheckSrc
 if ($LASTEXITCODE) { throw 'TOML check compile failed' }
 java -cp "$out;$ncCore;$ncToml" TomlCheck $modsOut
 if ($LASTEXITCODE) { throw 'META-INF/mods.toml parse failed' }
 Write-Host "Jar integrity check passed: $($zip.Entries.Count) entries"
} finally {
 $zip.Dispose()
}
Get-Item "$build\mooncake-0.4.0.jar" | Select-Object FullName, Length
