#!/usr/bin/env python3
import hashlib, json, pathlib, sys, zipfile
root=pathlib.Path(sys.argv[1])
version=sys.argv[2]
base=root/"io/github/batmancpu/mangoglass"
for name in ("glass","glass-compose"):
    folder=base/name/version
    for ext in ("aar","pom","module"):
        path=folder/f"{name}-{version}.{ext}"
        if not path.is_file(): raise SystemExit(f"Missing {path}")
    source=folder/f"{name}-{version}-sources.jar"
    if not source.is_file(): raise SystemExit(f"Missing {source}")
    with zipfile.ZipFile(folder/f"{name}-{version}.aar") as archive:
        if "classes.jar" not in archive.namelist(): raise SystemExit("Missing classes.jar")
    metadata=json.loads((folder/f"{name}-{version}.module").read_text())
    for variant in metadata.get("variants",[]):
        for dep in variant.get("dependencies",[]):
            if any(word in dep["module"].lower() for word in ("player","music","demo")):
                raise SystemExit(f"Unexpected product dependency {dep}")
paths=sorted(p for p in root.rglob("*") if p.is_file() and p.name!="SHA256SUMS")
(root/"SHA256SUMS").write_text("".join(f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.relative_to(root)}\n" for p in paths))
