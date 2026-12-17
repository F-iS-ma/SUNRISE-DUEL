"""Check project metadata and, if supplied, a reobfuscated Forge release JAR."""
import json
import re
import sys
import tomllib
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parent
readme = (root / "README.md").read_text(encoding="utf8")
header = readme.split("## 실행 기반", 1)[0]
if not header.startswith("# SUNRISE Duel\n\n[![AI 사용 내역]") or "AI 도구를 사용했습니다" not in header:
    raise ValueError("AI disclosure missing from header")
if header.count("](./AI_USAGE.md)") < 2 or "](./AI_USAGE.md)" not in readme.split("## 릴리스 노트 예시")[-1]:
    raise ValueError("AI disclosure links")
for path in re.findall(r"\]\(\./([^)]+)\)", readme):
    if not (root / path).is_file():
        raise ValueError(path)
table = readme.split("## 실행 기반")[1].split("## 빌드")[0]
for name in ["Minecraft Forge", "Epic Fight", "Better Combat", "PlayerRevive"]:
    if f"[{name}](https://github.com/" not in table:
        raise ValueError(name)
if (root / "config/sunrise_duel.properties").read_text() != readme.split("```properties\n")[1].split("```")[0]:
    raise ValueError("sample configuration")
base = root / "src/main/resources"
meta = tomllib.loads((base / "META-INF/mods.toml").read_text())
mod = meta["mods"][0]
if mod["modId"] != "sunrise_duel" or mod["displayTest"] != "IGNORE_SERVER_VERSION":
    raise ValueError("mod metadata")
mixins = json.loads((base / "sunrise_duel.mixins.json").read_text())
classes = ["dev/sunrise/duel/" + name for name in ("Arena", "Rules", "SunriseDuel")]
for name in mixins["server"]:
    cls = mixins["package"].replace(".", "/") + "/" + name
    if not (root / "src/main/java" / (cls + ".java")).is_file():
        raise ValueError(cls)
    classes.append(cls)
print("PASS: README, disclosure, dependencies, settings, Forge and Mixin metadata")
if len(sys.argv) == 2:
    with zipfile.ZipFile(sys.argv[1]) as jar:
        if jar.testzip() or b"MixinConfigs: sunrise_duel.mixins.json" not in jar.read("META-INF/MANIFEST.MF"):
            raise ValueError("JAR manifest or CRC")
        for path in ("META-INF/mods.toml", "sunrise_duel.mixins.json", "pack.mcmeta"):
            if jar.read(path) != (base / path).read_bytes():
                raise ValueError(path)
        for cls in classes:
            if jar.read(cls + ".class")[:8] != bytes.fromhex("CAFEBABE0000003D"):
                raise ValueError(cls)
        if b"m_20148_" not in jar.read("dev/sunrise/duel/SunriseDuel.class"):
            raise ValueError("Missing reobfuscated Entity.getUUID")
    print("PASS: Java 17 Forge JAR structure and SRG marker")
