"""Sign a Sidekey release and check which signer Android will use."""
import os
from pathlib import Path
import subprocess
import sys

root = Path(__file__).resolve().parent
keys = Path.home() / ".android" / "Sidekey"
sdk = Path(sys.argv[1])
jar = sdk / "build-tools" / "34.0.0" / "lib" / "apksigner.jar"
out = root / "build" / "distribution" / "Sidekey.apk"
out.parent.mkdir(parents=True, exist_ok=True)
source = root / "build" / "outputs" / "apk" / "release" / "Sidekey-release-unsigned.apk"
legacy = "340b1d96fab7c70fde3b39f82401cb1f925a5c1c6044073a94f8bd9554965570"
release = "14752b6764373224cecce2c9cb470653a17e8cc05a59d362a0f98ffdd46b05b0"

def signer(*args):
    return subprocess.check_output(["java", "-jar", jar, *args], text=True)

candidate = out.with_suffix(".candidate.apk")
signer("sign", "--lineage", keys / "sidekey.lineage", "--rotation-min-sdk-version", "28",
       "--v4-signing-enabled", "false", "--ks", keys.parent / "debug.keystore",
       "--ks-key-alias", "androiddebugkey", "--ks-pass", "pass:android",
       "--next-signer", "--ks", keys / "Sidekey.p12", "--ks-key-alias", "sidekey",
       "--ks-pass", "file:" + str(keys / "release.pass"), "--out", candidate, source)
signer("verify", candidate)
for api in (26, 27, 28, 30, 32, 33, 35, 36):
    cert = signer("verify", "--min-sdk-version", str(api), "--max-sdk-version", str(api),
                  "--print-certs", candidate)
    expected = legacy if api < 28 else release
    if "Signer #1 certificate SHA-256 digest: " + expected not in cert:
        raise SystemExit("Unexpected signing identity on API " + str(api))
    print("API", api, expected)
os.replace(candidate, out)
