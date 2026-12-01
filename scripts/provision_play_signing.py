#!/usr/bin/env python3
"""Run locally in a trusted environment. Creates a dedicated upload key and sends it only to GitHub Secrets.
Never run in public CI or with a shared/untrusted working directory."""
import base64
import getpass
import os
from pathlib import Path
import shutil
import subprocess
import sys

repo = "Chasmet/Carte-magasin-"
alias = "cartes-fidelite-upload"
names = ["PLAY_CARTES_KEYSTORE_BASE64", "PLAY_CARTES_STORE_PASSWORD", "PLAY_CARTES_KEY_ALIAS", "PLAY_CARTES_KEY_PASSWORD"]
if len(sys.argv) != 2 or not all(shutil.which(x) for x in ("keytool","gh")):
    raise SystemExit("Usage: python scripts/provision_play_signing.py <existing private encrypted vault directory>; Java and authenticated gh CLI required.")
vault = Path(sys.argv[1]).expanduser().resolve()
if not vault.is_dir():
    raise SystemExit("Use an existing encrypted private directory, not the repository.")
if any((p/".git").exists() for p in (vault,*vault.parents)):
    raise SystemExit("Refusing to store a private key inside a Git repository.")
key = vault/"sync-cartes-play-upload.p12"
if key.exists():
    raise SystemExit("Existing key: do not overwrite; recover its existing configuration.")
subprocess.run(["gh","auth","status"],check=True)
existing = subprocess.check_output(["gh","secret","list","--repo",repo],text=True)
if any(line.split()[0] in names for line in existing.splitlines() if line.split()):
    raise SystemExit("One or more signing secrets exist; investigate rather than overwriting.")
if input("Confirm encrypted private vault and new independent upload key (YES): ") != "YES":
    raise SystemExit("Cancelled")
password=getpass.getpass("New unique strong password (20+ characters): ")
if len(password)<20 or password!=getpass.getpass("Repeat password: "):
    raise SystemExit("Password requirements or confirmation failed.")
env={**os.environ,"SYNC_SIGNING_PASSWORD":password}
subprocess.run(["keytool","-genkeypair","-keystore",str(key),"-storetype","PKCS12","-alias",alias,"-keyalg","RSA","-keysize","3072","-validity","10000","-dname","CN=Sync Cartes Upload,O=Sync 30 Numerique,C=FR","-storepass:env","SYNC_SIGNING_PASSWORD","-keypass:env","SYNC_SIGNING_PASSWORD"],env=env,check=True)
if os.name!="nt":
    key.chmod(0o600)
cert=vault/"sync-cartes-play-upload-cert.pem"
subprocess.run(["keytool","-exportcert","-rfc","-keystore",str(key),"-alias",alias,"-storepass:env","SYNC_SIGNING_PASSWORD","-file",str(cert)],env=env,check=True)
values=[base64.b64encode(key.read_bytes()).decode(),password,alias,password]
for name,value in zip(names,values):
    subprocess.run(["gh","secret","set",name,"--repo",repo],input=value,text=True,check=True)
subprocess.run(["keytool","-printcert","-file",str(cert)],check=True)
print("Key saved only in the selected private encrypted vault. Make a separate encrypted backup. Keep password in your password manager. Do not copy it to notes.")
print("Verify GitHub Secrets and rerun Google Play workflow on google-play. No publication has occurred.")
