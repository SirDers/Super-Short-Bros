# Run from the repository root with a JDK 17+ and the Maven JavaFX dependencies.
param([string]$JdkBin = "", [string]$JavaFxPath = "")
$ErrorActionPreference = "Stop"
if (!$JdkBin) { $JdkBin = Split-Path (Get-Command javac.exe).Source }
if (!$JavaFxPath) {
    $JavaFxPath = (Get-ChildItem "$HOME/.m2/repository/org/openjfx" -Recurse -Filter "*17.0.6-win.jar").FullName -join ";"
}
$files = (Get-ChildItem src,tests -Recurse -Filter "*.java").FullName
$output = Join-Path ([IO.Path]::GetTempPath()) ("short-bros-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $output | Out-Null
& "$JdkBin/javac.exe" --release 17 --module-path $JavaFxPath -d $output $files
if ($LASTEXITCODE) { throw "Compilation failed" }
& "$JdkBin/java.exe" --enable-native-access=javafx.graphics --module-path "$JavaFxPath;$output" -m JavaFXProject/game.PhysicsChecks
if ($LASTEXITCODE) { throw "Checks failed" }
