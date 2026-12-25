# Detached verification build. Start it with Start-Process and poll phase_build.exit.
#   -Quick : compile + unit tests only.
# The full run skips lintVitalRelease on purpose to keep the build short.
param([switch]$Quick)

Set-Location (Split-Path $PSScriptRoot -Parent)
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
Remove-Item phase_build.exit -ErrorAction SilentlyContinue
$t = if ($Quick) { @(':app:compileDebugKotlin', ':app:testDebugUnitTest') }
     else { @(':app:testDebugUnitTest', ':app:assembleDebug', ':app:assembleRelease', '-x', 'lintVitalRelease') }
# Low-memory machine (8 GB): the Kotlin daemon / Gradle daemon crashed with a native OOM, so
# compile in-process and limit the number of workers for this verification run only.
$m = @('--max-workers=2', '-Pkotlin.compiler.execution.strategy=in-process')
& .\gradlew.bat @t @m --console=plain *> phase_build.log
$LASTEXITCODE | Out-File -Encoding ascii phase_build.exit
