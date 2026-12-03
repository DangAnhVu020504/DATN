# Collect 5 alternating-order runs for the 50-Mock vs 50-No-Mock experiment.
# For each run we do `mvn -B clean test -Dgroups=<group>` so compile conditions are the
# same for both groups. We save the full Maven log, the Surefire XML, the JaCoCo csv
# and the external wall-clock time.
$ErrorActionPreference = "Continue"

$root   = "C:\Users\ANHVU\LEARNING\DATN\DATN-Project"
$be     = Join-Path $root "speed-backend"
$pom    = Join-Path $be "pom.xml"
$out    = Join-Path $root "experiment-results\raw\exp50"
$logs   = Join-Path $out "logs"
$cov    = Join-Path $out "coverage"

New-Item -ItemType Directory -Force -Path $logs | Out-Null
foreach ($d in @("mock", "nomock")) {
    New-Item -ItemType Directory -Force -Path (Join-Path $out $d) | Out-Null
}
New-Item -ItemType Directory -Force -Path $cov | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $out "combined-surefire") | Out-Null

# Alternating order: M->N, N->M, M->N, N->M, M->N
$orders = @(
    @("mock", "nomock"),
    @("nomock", "mock"),
    @("mock", "nomock"),
    @("nomock", "mock"),
    @("mock", "nomock")
)

$summary = @()

for ($r = 1; $r -le 5; $r++) {
    $runTag = "run-{0:D2}" -f $r
    foreach ($g in $orders[$r - 1]) {
        $group = if ($g -eq "mock") { "exp-mock" } else { "exp-nomock" }
        $sfDir = Join-Path $out "$g\$runTag-surefire"
        New-Item -ItemType Directory -Force -Path $sfDir | Out-Null
        Get-ChildItem $sfDir -Filter "TEST-*.xml" -ErrorAction SilentlyContinue | Remove-Item -Force
        $log = Join-Path $logs "$runTag-$g.log"

        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        & mvn -B -f $pom clean test "-Dgroups=$group" 2>&1 | Out-File -Encoding utf8 $log
        $sw.Stop()
        $wall = [math]::Round($sw.Elapsed.TotalSeconds, 3)
        "WALL_SEC=$wall" | Out-File -Append -Encoding utf8 $log

        Copy-Item (Join-Path $be "target\surefire-reports\TEST-*.xml") $sfDir -Force
        Copy-Item (Join-Path $be "target\site\jacoco\jacoco.csv") (Join-Path $cov "jacoco-$g-$runTag.csv") -Force

        $tests = (Select-String -Path $log -Pattern "Tests run: \d+, Failures: \d+, Errors: \d+, Skipped: \d+$" |
            Select-Object -Last 1).Line
        Write-Output "$runTag $g wall=$wall  $tests"
        $summary += [pscustomobject]@{ run = $runTag; group = $g; wall_sec = $wall }
    }
}

# One combined run for a merged coverage report (both groups, same build).
$combinedLog = Join-Path $logs "combined.log"
$swc = [System.Diagnostics.Stopwatch]::StartNew()
& mvn -B -f $pom clean test "-Dgroups=exp-mock | exp-nomock" 2>&1 | Out-File -Encoding utf8 $combinedLog
$swc.Stop()
Copy-Item (Join-Path $be "target\site\jacoco\jacoco.csv") (Join-Path $cov "jacoco-combined.csv") -Force
$combinedSf = Join-Path $out "combined-surefire"
Get-ChildItem $combinedSf -Filter "TEST-*.xml" -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item (Join-Path $be "target\surefire-reports\TEST-*.xml") $combinedSf -Force
Write-Output ("combined wall=" + [math]::Round($swc.Elapsed.TotalSeconds, 3))

$summary | Export-Csv -Path (Join-Path $out "exp50-runs-raw.csv") -NoTypeInformation -Encoding utf8
Write-Output "DONE"
