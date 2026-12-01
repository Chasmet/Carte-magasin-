"""Reject unexpected manifest SDK/package/permissions and native dependencies before Play upload."""
import os
import sys
import xml.etree.ElementTree as ET
import zipfile

bundle, manifest = sys.argv[1:3]
root = ET.parse(manifest).getroot()
android = "{http://schemas.android.com/apk/res/android}"
def require(condition, message):
    if not condition:
        raise SystemExit(message)
require(root.get("package") == "com.sync30.cartesfidelite", "Incorrect package")
sdk = root.find("uses-sdk")
require(sdk is not None, "Missing SDK manifest")
require(sdk.get(android + "minSdkVersion") == "24", "minSdk must be 24")
require(sdk.get(android + "targetSdkVersion") == "36", "targetSdk must be 36")
require(root.get(android + "versionCode") == os.environ["SYNC_VERSION_CODE"], "Wrong versionCode")
permissions = {p.get(android + "name") for p in root if p.tag.startswith("uses-permission")}
print("Final AAB permissions:", sorted(permissions))
require("android.permission.CAMERA" in permissions, "Camera permission missing")
forbidden = {"android.permission.INTERNET", "android.permission.REQUEST_INSTALL_PACKAGES", "android.permission.MANAGE_EXTERNAL_STORAGE", "com.google.android.gms.permission.AD_ID"}
require(not (forbidden & permissions), "Unexpected permission: " + repr(forbidden & permissions))
with zipfile.ZipFile(bundle) as archive:
    native = [n for n in archive.namelist() if n.endswith(".so")]
require(not native, "Native libraries found; explicit 16 KiB alignment audit required: " + repr(native))
print("Verified package, versionCode, minSdk 24, targetSdk 36, permissions, no native libraries.")
