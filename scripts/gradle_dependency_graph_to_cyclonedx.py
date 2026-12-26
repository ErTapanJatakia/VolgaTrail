#!/usr/bin/env python3
"""Convert GitHub Gradle dependency-submission JSON into a CycloneDX 1.5 SBOM.

The source manifest includes the resolved Gradle graph (including build plugins),
which is intentionally kept separate from the Android runtime SBOM.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import sys
import uuid
import zipfile
from pathlib import Path


def load_manifest(source: Path, expected_sha: str | None) -> dict:
    if zipfile.is_zipfile(source):
        with zipfile.ZipFile(source) as archive:
            names = [name for name in archive.namelist() if name.endswith(".json")]
            if len(names) != 1:
                raise ValueError(f"Expected exactly one JSON manifest in archive; found {len(names)}")
            raw = archive.read(names[0])
    else:
        raw = source.read_bytes()

    document = json.loads(raw)
    if expected_sha and document.get("sha") != expected_sha:
        raise ValueError(
            f"Dependency graph SHA mismatch: expected {expected_sha}, got {document.get('sha')}"
        )
    manifests = document.get("manifests")
    if not isinstance(manifests, dict) or not manifests:
        raise ValueError("Dependency submission contains no manifests")

    resolved: dict[str, dict] = {}
    for manifest_name, manifest in manifests.items():
        entries = manifest.get("resolved")
        if not isinstance(entries, dict):
            raise ValueError(f"Manifest {manifest_name!r} has no resolved dependency map")
        overlap = set(resolved).intersection(entries)
        if overlap:
            raise ValueError(f"Duplicate Gradle coordinates across manifests: {sorted(overlap)[:5]}")
        resolved.update(entries)
    if not resolved:
        raise ValueError("Gradle dependency graph is empty")
    return {"document": document, "resolved": resolved}


def to_cyclonedx(document: dict, resolved: dict[str, dict]) -> dict:
    components_by_purl: dict[str, dict] = {}
    purl_by_coordinate: dict[str, str] = {}

    for coordinate, item in resolved.items():
        purl = item.get("package_url")
        if not isinstance(purl, str) or not purl.startswith("pkg:maven/"):
            raise ValueError(f"Missing or unsupported Maven package URL for {coordinate}")
        parts = coordinate.split(":")
        if len(parts) != 3:
            raise ValueError(f"Unexpected Gradle coordinate format: {coordinate}")
        group, name, version = parts
        purl_by_coordinate[coordinate] = purl
        component = {
            "type": "library",
            "bom-ref": purl,
            "group": group,
            "name": name,
            "version": version,
            "purl": purl,
            "properties": [
                {
                    "name": "volgatrail:gradle-relationship",
                    "value": str(item.get("relationship", "unknown")),
                }
            ],
        }
        existing = components_by_purl.get(purl)
        if existing and existing != component:
            raise ValueError(f"Conflicting metadata for package URL: {purl}")
        components_by_purl[purl] = component

    dependencies = []
    for coordinate, item in resolved.items():
        ref = purl_by_coordinate[coordinate]
        children = sorted(
            {
                purl_by_coordinate[child]
                for child in item.get("dependencies", [])
                if child in purl_by_coordinate and purl_by_coordinate[child] != ref
            }
        )
        dependencies.append({"ref": ref, "dependsOn": children})

    source_sha = document.get("sha", "unknown")
    return {
        "bomFormat": "CycloneDX",
        "specVersion": "1.5",
        "serialNumber": f"urn:uuid:{uuid.uuid4()}",
        "version": 1,
        "metadata": {
            "timestamp": dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z"),
            "component": {
                "type": "application",
                "name": "VolgaTrail Gradle dependency graph",
                "version": source_sha[:12],
                "properties": [{"name": "volgatrail:source-commit", "value": source_sha}],
            },
        },
        "components": sorted(components_by_purl.values(), key=lambda item: item["purl"]),
        "dependencies": sorted(dependencies, key=lambda item: item["ref"]),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--expected-sha")
    args = parser.parse_args()

    try:
        loaded = load_manifest(args.input, args.expected_sha)
        bom = to_cyclonedx(loaded["document"], loaded["resolved"])
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(bom, indent=2) + "\n", encoding="utf-8")
        print(
            f"CycloneDX Gradle build graph validated: {len(bom['components'])} components, "
            f"{len(bom['dependencies'])} dependency nodes, source SHA {loaded['document'].get('sha')}"
        )
    except (OSError, ValueError, json.JSONDecodeError, zipfile.BadZipFile) as error:
        print(f"Unable to create Gradle dependency SBOM: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
