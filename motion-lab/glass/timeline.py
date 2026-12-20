"""Inspect video timing locally. No filenames, metadata or images in output."""
import argparse
import csv
import json
import statistics
import subprocess
import sys
from decimal import Decimal
from pathlib import Path


def timeline(frames):
    if len(frames) < 2:
        raise ValueError("At least two decoded video frames required")
    values = []
    for frame in frames:
        raw = frame.get("best_effort_timestamp_time")
        if raw is None:
            raise ValueError("Missing presentation timestamp")
        stamp = Decimal(raw)
        if not stamp.is_finite() or (values and stamp <= values[-1]):
            raise ValueError("Nonfinite or non-increasing timestamps; inspect source")
        values.append(stamp)
    ms = [(v - values[0]) * 1000 for v in values]
    delta = [b - a for a, b in zip(ms, ms[1:])]
    cutoff = statistics.median(delta) * Decimal("1.5")
    return [(i, t, gap, int(gap > cutoff))
            for i, (t, gap) in enumerate(zip(ms, [0] + delta))]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("video", type=Path)
    args = parser.parse_args()
    if not args.video.is_file():
        sys.exit("Expected a local video")
    result = subprocess.run([
        "ffprobe", "-v", "error", "-protocol_whitelist", "file",
        "-select_streams", "v:0", "-show_frames", "-show_entries",
        "frame=best_effort_timestamp_time", "-of", "json",
        str(args.video.resolve())
    ], capture_output=True, text=True)
    if result.returncode or result.stderr.strip():
        sys.exit("Video probe or decoding failed; inspect privately")
    rows = timeline(json.loads(result.stdout)["frames"])
    out = csv.writer(sys.stdout)
    out.writerow(["index", "ms", "gap_ms", "long_gap"])
    out.writerows(rows)


if __name__ == "__main__":
    main()
