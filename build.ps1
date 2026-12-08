# Runs Gradle for this project from Windows PowerShell.
# A source folder with Chinese letters in its path breaks the Java launcher, and a synced one locks Gradle's files. So
# the folder is mapped to a drive letter, and Gradle's project cache and build output (see build.gradle) live under the
# Gradle user home.
param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Tasks = @("build"))
$ErrorActionPreference = "Continue"
$drive = "W:"
if (-not (Test-Path "$drive\gradlew.bat")) { subst $drive $PSScriptRoot }
# Minecraft 26.x needs Java 25.
if (-not ($env:JAVA_HOME -match "jdk-?2[5-9]")) { $env:JAVA_HOME = "C:\Program Files\Java\jdk-25" }
$cache = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { "$HOME\.gradle" }
Push-Location "$drive\"
try {
    & "$drive\gradlew.bat" --project-cache-dir "$cache\woodland-project-cache" -PexternalBuild @Tasks
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
