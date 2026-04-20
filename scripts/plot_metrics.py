import csv
import sys
from datetime import datetime
from pathlib import Path


def parse_float(x):
    try:
        return float(x)
    except Exception:
        return None


def main():
    if len(sys.argv) < 2:
        print("Usage: python scripts/plot_metrics.py <metrics_csv_path>")
        sys.exit(2)

    p = Path(sys.argv[1])
    if not p.exists():
        print(f"File not found: {p}")
        sys.exit(2)

    rows = []
    with p.open("r", encoding="utf-8") as f:
        r = csv.DictReader(f)
        for row in r:
            rows.append(row)

    if not rows:
        print("No rows found.")
        sys.exit(1)

    try:
        import matplotlib.pyplot as plt
    except Exception:
        print("matplotlib is not installed.")
        print("Install it with: pip install matplotlib")
        sys.exit(2)

    t = [parse_float(r["elapsed_s"]) for r in rows]
    cpu_total = [parse_float(r["cpu_total_pct"]) for r in rows]
    cpu_java = [parse_float(r["cpu_java_pct"]) for r in rows]
    ws_priv = [parse_float(r["ws_private_mb"]) for r in rows]
    priv_mb = [parse_float(r["private_mb"]) for r in rows]
    avail_mb = [parse_float(r["avail_mem_mb"]) for r in rows]
    gpu_3d = [parse_float(r.get("gpu_3d_util_pct", "")) for r in rows]
    tick_lat = [parse_float(r.get("tick_latency_ms", "")) for r in rows]

    fig, axes = plt.subplots(4, 1, figsize=(11, 12), sharex=True)

    axes[0].plot(t, cpu_total, label="CPU total (%)", linewidth=1.3)
    axes[0].plot(t, cpu_java, label="CPU java (%)", linewidth=1.3)
    axes[0].set_ylabel("CPU %")
    axes[0].grid(True, alpha=0.25)
    axes[0].legend(loc="upper right")

    axes[1].plot(t, ws_priv, label="Working Set Private (MB)", linewidth=1.3)
    axes[1].plot(t, priv_mb, label="Private Bytes (MB)", linewidth=1.3)
    axes[1].plot(t, avail_mb, label="Available RAM (MB)", linewidth=1.3)
    axes[1].set_ylabel("MB")
    axes[1].grid(True, alpha=0.25)
    axes[1].legend(loc="upper right")

    if any(v is not None for v in gpu_3d):
        axes[2].plot(t, gpu_3d, label="GPU 3D util (this process, %)", linewidth=1.3)
    axes[2].set_ylabel("GPU %")
    axes[2].grid(True, alpha=0.25)
    axes[2].legend(loc="upper right")

    if any(v is not None for v in tick_lat):
        axes[3].plot(t, tick_lat, label="Tick latency (ms)", linewidth=1.3)
    axes[3].set_ylabel("ms")
    axes[3].set_xlabel("Elapsed seconds")
    axes[3].grid(True, alpha=0.25)
    axes[3].legend(loc="upper right")

    fig.suptitle(f"Planet Wars metrics: {p.name}", fontsize=14)
    fig.tight_layout()

    out = p.with_suffix(".png")
    fig.savefig(out, dpi=160)
    print(f"Wrote: {out}")


if __name__ == "__main__":
    main()
