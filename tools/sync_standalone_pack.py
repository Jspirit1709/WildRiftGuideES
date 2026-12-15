#!/usr/bin/env python3
"""Sync verified OTA data packs into RiftWise standalone repository.

Usage:
  python3 tools/sync_standalone_pack.py [--source-repo owner/repo] [--branch main]
                                        [--dest-dir data-pack/wrai]
                                        [--assets-dest app/src/main/assets/data/patch_pack.json]
                                        [--pubkey tools/pack_public_key.pem]
                                        [--force]

Fetches latest signed manifest and pack, verifies ECDSA P-256 signature and SHA-256
against the public key. Only applies updates if the package is valid and newer.
Outputs JSON summary of the operation.
"""
import argparse
import json
import os
import shutil
import subprocess
import sys
import tempfile
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)


def main():
    parser = argparse.ArgumentParser(description="Sync standalone OTA pack")
    parser.add_argument("--source-repo", default="yooyoo78/wr-patch", help="Source repository slug")
    parser.add_argument("--branch", default="main", help="Git branch to fetch from")
    parser.add_argument("--dest-dir", default=os.path.join(ROOT, "data-pack", "wrai"), help="Destination directory")
    parser.add_argument("--assets-dest", default=os.path.join(ROOT, "app", "src", "main", "assets", "data", "patch_pack.json"), help="App assets destination for bundled pack")
    parser.add_argument("--pubkey", default=os.path.join(HERE, "pack_public_key.pem"), help="ECDSA public key PEM")
    parser.add_argument("--force", action="store_true", help="Force update even if version is not higher")
    args = parser.parse_args()

    local_manifest_path = os.path.join(args.dest_dir, "manifest.json")
    local_version = -1
    local_patch = ""
    if os.path.isfile(local_manifest_path):
        try:
            with open(local_manifest_path, encoding="utf-8") as f:
                lm = json.load(f)
                local_version = int(lm.get("packVersion", -1))
                local_patch = str(lm.get("patchVersion", ""))
        except Exception as e:
            print(f"Warning: could not read local manifest: {e}", file=sys.stderr)

    remote_manifest_url = f"https://raw.githubusercontent.com/{args.source_repo}/{args.branch}/wrai/manifest.json"
    req = urllib.request.Request(remote_manifest_url, headers={"User-Agent": "RiftWise-standalone-sync/1.0"})
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            remote_manifest = json.loads(resp.read().decode("utf-8"))
    except Exception as e:
        print(json.dumps({"updated": False, "error": f"Failed to fetch remote manifest from {remote_manifest_url}: {e}"}))
        sys.exit(2)

    remote_version = int(remote_manifest.get("packVersion", -1))
    remote_patch = str(remote_manifest.get("patchVersion", ""))

    if not args.force and remote_version <= local_version:
        print(json.dumps({
            "updated": False,
            "reason": "up_to_date",
            "currentVersion": local_version,
            "remoteVersion": remote_version,
            "patchVersion": local_patch,
        }))
        return

    with tempfile.TemporaryDirectory() as stage_dir:
        for fname in ["manifest.json", "patch_pack.json"]:
            file_url = f"https://raw.githubusercontent.com/{args.source_repo}/{args.branch}/wrai/{fname}"
            dest_file = os.path.join(stage_dir, fname)
            f_req = urllib.request.Request(file_url, headers={"User-Agent": "RiftWise-standalone-sync/1.0"})
            try:
                with urllib.request.urlopen(f_req, timeout=45) as resp, open(dest_file, "wb") as out_f:
                    out_f.write(resp.read())
            except Exception as e:
                print(json.dumps({"updated": False, "error": f"Failed to download {fname}: {e}"}))
                sys.exit(2)

        val_script = os.path.join(HERE, "validate_pack.py")
        cmd = [sys.executable, val_script, "--wrai", stage_dir, "--pubkey", args.pubkey]
        proc = subprocess.run(cmd, capture_output=True, text=True)
        if proc.returncode != 0:
            print(json.dumps({
                "updated": False,
                "error": f"Pack validation failed with exit code {proc.returncode}",
                "stdout": proc.stdout,
                "stderr": proc.stderr,
            }))
            sys.exit(1)

        os.makedirs(args.dest_dir, exist_ok=True)
        shutil.copy2(os.path.join(stage_dir, "manifest.json"), os.path.join(args.dest_dir, "manifest.json"))
        shutil.copy2(os.path.join(stage_dir, "patch_pack.json"), os.path.join(args.dest_dir, "patch_pack.json"))

        if args.assets_dest:
            os.makedirs(os.path.dirname(args.assets_dest), exist_ok=True)
            shutil.copy2(os.path.join(stage_dir, "patch_pack.json"), args.assets_dest)

        print(json.dumps({
            "updated": True,
            "oldVersion": local_version,
            "newVersion": remote_version,
            "oldPatch": local_patch,
            "newPatch": remote_patch,
        }))


if __name__ == "__main__":
    main()
