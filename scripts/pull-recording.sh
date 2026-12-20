#!/usr/bin/env bash
set -euo pipefail
remote=$1
local_file=$2
for attempt in $(seq 1 5); do
  if adb pull "$remote" "$local_file" && python3 - "$local_file" <<'PYVALID'
import pathlib,sys
data=pathlib.Path(sys.argv[1]).read_bytes()
assert len(data)>1024 and b"ftyp" in data[:32] and b"moov" in data and b"mdat" in data
PYVALID
  then exit 0; fi
  sleep 2
done
echo "Missing or invalid recording: $remote" >&2
exit 1
