#!/usr/bin/env bash
set -euo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3; do
    set +e
    gradle "$@" 2>&1 | tee "$log"
    result=${PIPESTATUS[0]}
    set -e
    if (( result == 0 )); then exit 0; fi
    if (( attempt == 3 )) || ! grep -Eq 'Received status code 429|HTTP.*429|Too Many Requests' "$log"; then
        exit "$result"
    fi
    echo "Dependency server rate-limited Gradle. Retrying complete task set after $((attempt * 30)) seconds."
    sleep "$((attempt * 30))"
done
exit 1
