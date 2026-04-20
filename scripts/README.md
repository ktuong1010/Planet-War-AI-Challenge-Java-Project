## Check performance (Windows, beginner-friendly)

You only need 2 commands.

### Step 1: Start the game

Run the game (keep the window open):

```powershell
.\mvnw.cmd javafx:run
```

### Step 2: Record performance for 2 minutes

Open a new PowerShell in the project folder and run:

```powershell
pwsh -File scripts/monitor.ps1
```

After ~2 minutes, it will print the CSV path, for example:

`metrics/planetwars_metrics_20260324_123000.csv`

### What the numbers mean (simple)

- `cpu_java_pct`: CPU used by the game (Java process). If this is very high, the game is CPU-heavy.
- `ws_private_mb`: RAM used by the game. If it keeps growing, you may have a memory leak.
- `gpu_3d_util_pct`: GPU 3D usage for the game process only (may be blank on some PCs/drivers — that’s OK).
- `tick_latency_ms`: how long one game tick took to process (AI + game update). Lower is better.

### (Optional) Make a chart image (PNG)

Install plotting once:

```powershell
python -m pip install matplotlib
```

Then plot your CSV:

```powershell
python scripts/plot_metrics.py metrics\planetwars_metrics_YYYYMMDD_HHMMSS.csv
```

It will create a `.png` next to the `.csv`.
