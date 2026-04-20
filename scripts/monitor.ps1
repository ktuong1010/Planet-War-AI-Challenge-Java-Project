param(
  [int]$IntervalSeconds = 1,
  [int]$DurationSeconds = 120,
  [string]$OutDir = "metrics",
  [string]$WindowTitleContains = "Planet Wars"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Get-ProcessByWindowTitle([string]$needle) {
  $procs = Get-Process -Name "java","javaw" -ErrorAction SilentlyContinue | Where-Object {
    $_.MainWindowTitle -and $_.MainWindowTitle -like "*$needle*"
  }
  if (-not $procs) { return $null }
  return $procs | Select-Object -First 1
}

function Get-ProcessByCommandLine([string]$needle) {
  # Fallback: some JavaFX setups may not expose MainWindowTitle on the java/javaw process.
  try {
    $cand = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" | Where-Object {
      $_.CommandLine -and $_.CommandLine -like "*$needle*"
    } | Select-Object -First 1
    if (-not $cand) { return $null }
    return Get-Process -Id $cand.ProcessId -ErrorAction SilentlyContinue
  } catch {
    return $null
  }
}

function Get-PerfProcByPid([int]$procId) {
  # Uses formatted performance data, avoids per-counter instance name mapping.
  try {
    return Get-CimInstance Win32_PerfFormattedData_PerfProc_Process | Where-Object { $_.IDProcess -eq $procId } | Select-Object -First 1
  } catch {
    return $null
  }
}

function Get-CpuTotalPct() {
  try {
    $cpu = Get-CimInstance Win32_PerfFormattedData_PerfOS_Processor | Where-Object { $_.Name -eq "_Total" } | Select-Object -First 1
    if ($cpu) { return [double]$cpu.PercentProcessorTime }
    return $null
  } catch {
    return $null
  }
}

function Get-AvailMemMB() {
  try {
    $os = Get-CimInstance Win32_OperatingSystem | Select-Object -First 1
    if (-not $os) { return $null }
    return [Math]::Round(([double]$os.FreePhysicalMemory / 1024.0), 2)
  } catch {
    return $null
  }
}

function Get-Gpu3DUtilForPid([int]$procId) {
  # Best-effort: sum 3D engine utilization for this process only.
  # Note: GPU Engine instance names typically contain "pid_<n>".
  try {
    $samples = (Get-Counter "\GPU Engine(*)\Utilization Percentage").CounterSamples
    $sum = 0.0
    $any = $false
    foreach ($s in $samples) {
      if ($s.InstanceName -like "*pid_$procId*" -and $s.InstanceName -like "*engtype_3D*") {
        $sum += [double]$s.CookedValue
        $any = $true
      }
    }
    if (-not $any) { return $null }
    return [Math]::Round($sum, 2)
  } catch {
    return $null
  }
}

function Get-LatestTickLatencyMs([string]$outDir) {
  # Reads a single number written by the game: "tick_latency_ms.txt"
  try {
    $p = Join-Path $outDir "tick_latency_ms.txt"
    if (-not (Test-Path $p)) { return $null }
    $txt = (Get-Content $p -TotalCount 1 -ErrorAction SilentlyContinue).Trim()
    if (-not $txt) { return $null }
    return [double]$txt
  } catch {
    return $null
  }
}
if (-not (Test-Path $OutDir)) {
  New-Item -ItemType Directory -Path $OutDir | Out-Null
}

$proc = Get-ProcessByWindowTitle $WindowTitleContains
$procNeedle = "com.planetwars.Main"
if (-not $proc) {
  $proc = Get-ProcessByCommandLine $procNeedle
}
if (-not $proc) {
  Write-Error "Could not find the game process. Start the game first. Tried window title '*$WindowTitleContains*' and command line '*$procNeedle*'."
}

$javaPid = $proc.Id
$perf = Get-PerfProcByPid $javaPid
if (-not $perf) {
  Write-Error "Could not read perf counters for PID $javaPid."
}

$ts = Get-Date -Format "yyyyMMdd_HHmmss"
$outFile = Join-Path $OutDir "planetwars_metrics_$ts.csv"

"timestamp_iso,elapsed_s,cpu_total_pct,cpu_java_pct,ws_private_mb,private_mb,threads,handles,avail_mem_mb,gpu_3d_util_pct,tick_latency_ms" | Out-File -FilePath $outFile -Encoding utf8

$start = Get-Date
$end = $start.AddSeconds($DurationSeconds)

while ((Get-Date) -lt $end) {
  $now = Get-Date
  $elapsed = [Math]::Round(($now - $start).TotalSeconds, 3)

  $perf = Get-PerfProcByPid $javaPid
  if (-not $perf) { break }
  $cpuTotal = Get-CpuTotalPct
  $cpuProc = [double]$perf.PercentProcessorTime
  $wsPriv = [double]$perf.WorkingSetPrivate
  $privBytes = [double]$perf.PrivateBytes
  $threads = [double]$perf.ThreadCount
  $handles = [double]$perf.HandleCount
  $availMem = Get-AvailMemMB
  $gpu3d = Get-Gpu3DUtilForPid $javaPid
  $latMs = Get-LatestTickLatencyMs $OutDir

  $line = @(
    $now.ToString("o"),
    $elapsed,
    $(if ($null -eq $cpuTotal) { "" } else { [Math]::Round($cpuTotal, 2) }),
    [Math]::Round($cpuProc, 2),
    [Math]::Round($wsPriv / 1MB, 2),
    [Math]::Round($privBytes / 1MB, 2),
    [int]$threads,
    [int]$handles,
    $(if ($null -eq $availMem) { "" } else { [Math]::Round($availMem, 2) }),
    $(if ($null -eq $gpu3d) { "" } else { $gpu3d }),
    $(if ($null -eq $latMs) { "" } else { [Math]::Round($latMs, 2) })
  ) -join ","

  Add-Content -Path $outFile -Value $line -Encoding utf8
  Start-Sleep -Seconds $IntervalSeconds
}

Write-Host "Done. Metrics written to: $outFile"
