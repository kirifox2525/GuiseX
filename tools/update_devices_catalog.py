#!/usr/bin/env python3
"""Update Guise's single JSON device catalog from MobileModels-csv."""

import argparse
import csv
import json
from pathlib import Path

EXCLUDED_BRANDS = {"apple"}
# Some upstream phone, tablet and watch entries are laptops or accessories.
EXCLUDED_MODEL_KEYWORDS = {
    "honor": ("magicbook", "笔记本", "游戏本"),
    "zhixuan": ("hi matebook",),
    "xiaomi": ("buds", "airdots", "耳机", "cyberdog"),
}
# Match exact regional SKUs, not product families shared with Android devices.
EXCLUDED_MODELS = {
    "samsung": {"SM-W700", "SCH-W699", "SCH-W799"},  # Windows TabPro S and feature phones
    "oppo": {
        "OWW206", "OWW208", "OWW262", "OWWE201", "OWWE262",
    },
    "mitv": {
        "P27UDA-RGP", "P27UEA-RGP", "P32UEA-RGP",
    },
    "meizu": {
        "M460A", "M465A", "M578A", "M578CA", "M578MA", "M8",
        "M8SE",
    },
    "honor": {
        "HBE-B19", "HBE-B39", "MNS-B19", "MNS-B39",  # MagicWatch 2
        "HES-B19", "HES-B59", "MUS-B19", "KAN-B19", "KAN-B39", "WTS-B19", "TLS-B19", "TMA-L19",
    },
    "oneplus": {"OPBBE221", "W301CN", "W301GB", "W501CN"},  # Nord Watch and first-gen Watch
    "huawei": {
        # Watches without confirmed Android support
        "AND-B19", "ARA-B19", "ATM-B19", "ATM-B29", "CHT-B19", "ELA-B19",
        "FRG-B19", "FTN-B19", "HCT-B19", "JNA-B19", "JNA-B29", "JPT-B19",
        "JPT-B29", "KSU-B19", "KSU-B29", "LCA-B10", "LCA-B11", "LCA-B29",
        "MIL-B19", "MLY-B10", "MLY-B11", "NKI-B19", "NKI-B29", "OCF-B29",
        "ODN-B19", "PNX-B19", "RUN-B19", "RUN-B29", "SLO-B19", "SYA-B19",
        "SYA-B29", "TIA-B19", "TIA-B29", "TIA-B39", "VLI-B19", "VLI-B29",
        "YDA-B09S", "YDA-B19S", "YDA-B19V",
        # WATCH GT 2 and GT 2 Pro
        "DAN-B19", "LTN-B19", "VID-B19", "VID-B99",
        # MateTV, MateTV Max and MateTV Pro
        "HD65EDIH", "HD75EDIH", "HD8XEDIH", "HD98EDIH", "HD1XEDIJ", "HD75EDIJ", "HD8XEDIJ", "HD98EDIJ",
    },
    "xiaomi": {
        # Xiaomi RTOS watches and health trackers
        "REDMIWT02", "XMWT06", "XMWTCL01", "XMWTCL02", "M2106W1", "M2108W1", "M2112W1",
        "M2134W1", "M2135W1", "M2116W1", "M2206W1", "M2207W1", "M2313W1", "M2311W1",
        "M2323W1", "M2425W1", "M2424W1", "M2426W1", "M2312W1", "M2502W1", "M2230W1",
        "M2412W1", "M2530W1", "M2517W1",
        # Redmi and POCO RTOS watches
        "REDMIWT01", "M2102W1", "M2109W1", "M2215W1", "M2216W1", "M2309W1", "M2235W1",
        "M2314W1", "M2315W1", "M2427W1", "M2428W1", "M2351W1", "M2352W1", "M2460W1",
        "M2523W1", "M2131W1",
        # Air3 SE and Air4 SE earbuds
        "M2301E1", "M2419E1",
    },
    "vivo": {
        # Watches without confirmed Android support
        "WA2052", "WA2056", "WA2156A",
        # BlueOS watches, including iQOO
        "WA2356A", "WA2356C", "WA2556A", "WA2556B", "WA2456A", "WA2456C", "WA2536A", "WA2536B",
        "IWA2356A", "IWA2356C", "IWA2556A", "IWA2556B", "IWA2456A", "IWA2456C", "IWA2536A", "IWA2536C",
    },
}
# Exact watch and TV SKUs lacking confirmed Android support at review time.
# This is not a claim that every excluded model runs a different OS.
UNVERIFIED_MEDIA_MODELS = {
    "honor": {
        "HAL-L19", "HN43DNTA", "HN43DNTH", "HN55BYRA", "HN55DNTA", "HN55DNTS", "HN55LOKS",
        "HN65BYRA", "HN65DNTA", "HN65DNTS", "HN65LOKS", "HN65TAG", "HN75BYRA", "HN75TAG", "IVY-B39",
        "LOK-330", "LOK-350", "LOK-350C", "LOK-350S", "LOK-360", "LOK-360C", "LOK-360S", "LOK-370",
        "LWS-WB10", "OSCA-550", "OSCA-550A", "OSCA-550AX", "OSCA-550X", "ROM-B19", "STL-L19",
        "TUM-L19", "TUR-L19",
    },
    "huawei": {
        "AHP-AL10", "ALA-AL10", "ALX-AL10", "ARC-AL00", "ARC-AL2B", "ASN-AL10", "ATM-B19B",
        "CHC-AL00", "CLB-B19", "DRA-L10", "DRP-L10", "EDD-B39", "GLL-AL00", "GLL-AL01", "GLL-AL08",
        "GLL-AL09", "GLL-AL09B", "GLL-AL30", "GLL-AL30B", "HD1XAJMS", "HD1XQINA", "HD43KHAA",
        "HD55AJMA", "HD55DESA", "HD55DESB", "HD55DESS", "HD55DESU", "HD55DESV", "HD55DESY",
        "HD55DESZ", "HD55KANB", "HD55KANC", "HD55KANS", "HD55KANY", "HD55KHAA", "HD55KHAS",
        "HD55KLY26A", "HD55KLY26B", "HD55KLY26E", "HD55KULU", "HD55KULX", "HD55KUNA", "HD55KUNL",
        "HD55THAA", "HD65AJMA", "HD65AJMN", "HD65AJMS", "HD65ARIN", "HD65DESA", "HD65DESB",
        "HD65DESU", "HD65DESV", "HD65DESY", "HD65DESZ", "HD65FRUA", "HD65FRUB", "HD65FRUC",
        "HD65FRUN", "HD65KANA", "HD65KANS", "HD65KANY", "HD65KHAA", "HD65KHAS", "HD65KLY26A",
        "HD65KLY26B", "HD65KLY26E", "HD65KULU", "HD65KULX", "HD65KUNA", "HD65KUNL", "HD65MILA",
        "HD65NEWN", "HD65QINA", "HD65THAA", "HD65WATN", "HD6XAJMN", "HD6XAJMS", "HD6XNEWN",
        "HD6XQINA", "HD6XWATN", "HD75AJMA", "HD75AJMN", "HD75AJMS", "HD75ARIC", "HD75ARIN",
        "HD75ARKA", "HD75ARKB", "HD75ARQD", "HD75DESA", "HD75FREA", "HD75FRUA", "HD75FRUB",
        "HD75FRUC", "HD75FRUN", "HD75KANA", "HD75KANS", "HD75KLY26A", "HD75KLY26B", "HD75KLY26E",
        "HD75KULU", "HD75KULX", "HD75KUNA", "HD75KUNL", "HD75MILA", "HD75NEWN", "HD75QINA",
        "HD75THAA", "HD75WATN", "HD77AJMS", "HD77QINA", "HD7XAJMN", "HD7XAJMS", "HD7XNEWN",
        "HD7XQINA", "HD7XWATN", "HD85AJMS", "HD85ARIC", "HD85ARKA", "HD85ARKB", "HD85ARQD",
        "HD85KLY26A", "HD85KLY26B", "HD85KULU", "HD85KULX", "HD85KUNL", "HD85KUNM", "HD85NEWN",
        "HD85QINA", "HD85THAA", "HD86AJMN", "HD86AJMS", "HD86ARIN", "HD86FRUN", "HD86KEPA",
        "HD86KHAA", "HD86QINA", "HD86WATN", "HD8XAJMN", "HD8XAJMS", "HD8XNEWN", "HD8XQINA",
        "HD8XWATN", "HD98AJMS", "HD98ARIC", "HD98ARKA", "HD98ARKB", "HD98QINA", "HD98SOKA",
        "HD9XAJMN", "HD9XAJMS", "HD9XNEWN", "HD9XWATN", "HDB325A7", "HDB326A7", "HDB5256H",
        "HDB525A9", "HDB525G6", "HDB5266H", "HDB526A9", "HDB526G6", "HDB5276H", "HDB527A9",
        "HDB527G6", "HDB5286H", "HDB729A7", "HDC0ARIA", "HEGE-550", "HEGE-550AX", "HEGE-550B",
        "HEGE-550X", "HEGE-560", "HEGE-560B", "HEGE-560S", "HEGE-570", "JPT-B29B", "KTY-L10",
        "KTY-L10D", "LBA-B19", "LCA-B12", "LNG-AL00", "MCH-AL00", "MDS-AL00", "MDS-AL10",
        "MIL-B29B", "NEO-AL10", "NIK-AL00", "ODN-B99", "PLAT-760", "PNX-B19B", "RTS-AL00",
        "RTS-AL2B", "SGA-B19", "SIM-AL00", "SOC-AL00", "SYA-B19B", "TGR-L10", "VLI-B19B",
        "VLI-B29B", "WDS-B19",
    },
    "mitv": {
        "L100MA-MAXEA", "L100MA-MAXME", "L100MA-SP", "L100MB-SP", "L100MC-S", "L100MC-SD",
        "L100R8-MAX", "L100RA-MAX", "L100RA-MAXE", "L100RC-AP", "L100RC-MAXE", "L32M5-AI",
        "L32M5-AZ", "L32M5-EC", "L32M6-ES", "L32M6-INC", "L32M7-EA", "L32M8A2T", "L32MA-A",
        "L32MA-E", "L32MB-AEA", "L32MB-AID", "L32MB-AME", "L32MB-AMX", "L32MB-APEA", "L32MB-APPH",
        "L32MB-FAEU", "L32R6-A", "L32R8-A", "L32RA-RA", "L32RA-RAE", "L40M2-AA", "L40M5-4C",
        "L40M5-AD", "L40M5-FA", "L40M5-RA", "L40M7-EA", "L42R7-RA", "L43M3-AA", "L43M3-AR",
        "L43M5-4X", "L43M5-5A", "L43M5-5S", "L43M5-AD", "L43M5-AU", "L43M5-AX", "L43M5-AZ",
        "L43M5-EC", "L43M5-EK", "L43M5-ES", "L43M5-EX", "L43M5-FA", "L43M6-RA", "L43M7-EA",
        "L43M7-EAID", "L43M7-EATWN", "L43M7-ES", "L43M7-ESEA", "L43M7-ETH", "L43M7-RA",
        "L43M8-A2ID", "L43M8-A2TWN", "L43M8-P2EU", "L43M8-P2ID", "L43M8-P2SEA", "L43M8A2T",
        "L43MA-A", "L43MA-AFTWN", "L43MA-AME", "L43MA-AP", "L43MA-APH", "L43MA-ASEA", "L43MA-E",
        "L43MB-AFEA", "L43MB-AFMX", "L43MB-APMX", "L43MB-APTR", "L43MB-APTWN", "L43MB-FPEU",
        "L43R6-A", "L43R8-A", "L43RA-RA", "L43RA-RAE", "L43RB-AP", "L43RB-APE", "L43RC-AP",
        "L48M3-AA", "L48M3-AF", "L48M3-AR", "L49M5-AB", "L49M5-AZ", "L50M5-5A", "L50M5-5S",
        "L50M5-RK", "L50M7-EA", "L50M7-Q2EU", "L50M8-A2KR", "L50M8-P2EU", "L50MA-A", "L50MA-AKR",
        "L50MA-EA", "L50MB-AEA", "L50MB-AORU", "L50MB-APID", "L50MB-APMX", "L50MB-APPH",
        "L50MB-APSEA", "L50MB-APTR", "L50MB-APTWN", "L50MB-FPEU", "L50R6-A", "L50R8-A", "L50R8-X",
        "L50RA-RA", "L50RB-AP", "L50RB-APE", "L50RB-RA", "L50RB-RAD", "L50RB-RAE", "L50RC-AP",
        "L55M4-AA", "L55M4-AR", "L55M5-5A", "L55M5-5ARU", "L55M5-5S", "L55M5-AA", "L55M5-AB",
        "L55M5-AD", "L55M5-AI", "L55M5-AQ", "L55M5-EC", "L55M5-ES", "L55M5-EX", "L55M5-RK",
        "L55M6-5", "L55M6-ESG", "L55M6-TM", "L55M7-EATWN", "L55M7-EAUKR", "L55M7-ES", "L55M7-Q2EU",
        "L55M7-Z1", "L55M7-Z2", "L55M8-A2KR", "L55M8-A2TWN", "L55M8-P2EU", "L55M8-P2ID", "L55M8-SP",
        "L55M8A2T", "L55M9-EP", "L55M9-S", "L55M9-SP", "L55MA-A", "L55MA-AC", "L55MA-AP",
        "L55MA-EA", "L55MA-SPL", "L55MA-XT", "L55MB-AEA", "L55MB-AMX", "L55MB-APSEA", "L55MB-APTWN",
        "L55MB-ATR", "L55MB-S", "L55MB-SMX", "L55MB-SPH", "L55MB-STWN", "L55MC-S", "L55MC-SAU",
        "L55MC-SD", "L55MC-SHK", "L55MC-SJP", "L55MC-SMX", "L55MC-STWN", "L55R6-A", "L55R8-A",
        "L55R8-X", "L55R9-XT", "L55RA-RA", "L55RA-XT", "L55RB-AP", "L55RB-APE", "L55RB-RA",
        "L55RB-RAE", "L55RB-RX", "L55RB-RXE", "L55RB-XT", "L55RC-AP", "L55RC-RX", "L58M5-4A",
        "L58M5-4C", "L58M7-EA", "L58M7-EAEU", "L58R8-A", "L60M4-AR", "L60M5-4A", "L60M5-AA",
        "L60M7-EA", "L65M4-AQ", "L65M5-4", "L65M5-4C", "L65M5-4X", "L65M5-5A", "L65M5-5S",
        "L65M5-AA", "L65M5-AB", "L65M5-AD", "L65M5-BH", "L65M5-EA", "L65M5-EC", "L65M5-ES",
        "L65M5-OD", "L65M5-RK", "L65M6-5", "L65M7-EA", "L65M7-ES", "L65M7-Q2TWN", "L65M7-Z2",
        "L65M8-A2EU", "L65M8-A2KR", "L65M8-A2SEA", "L65M8-A2TWN", "L65M8A2T", "L65M9-EP", "L65M9-S",
        "L65M9-SP", "L65MA-A", "L65MA-AC", "L65MA-AP", "L65MA-ATWN", "L65MA-EA", "L65MA-EP",
        "L65MA-SM", "L65MA-XT", "L65MB-AEA", "L65MB-AMX", "L65MB-AORU", "L65MB-ATR", "L65MB-FPEU",
        "L65MB-S", "L65MB-SMX", "L65MB-SP", "L65MB-SPH", "L65MB-STWN", "L65MC-S", "L65MC-SD",
        "L65MC-SP", "L65R8-A", "L65R8-X", "L65R9-XP", "L65R9-XT", "L65RA-RA", "L65RA-XT",
        "L65RB-AP", "L65RB-APE", "L65RB-RA", "L65RB-RAE", "L65RB-RXE", "L65RB-XT", "L65RC-AP",
        "L65RC-RX", "L70M4-AA", "L70M5-4A", "L70M5-4S", "L70M7-EA", "L70M7-ES", "L70MA-A",
        "L70MA-EA", "L70R8-A", "L70RA-RA", "L70RB-AP", "L70RB-APD", "L70RB-RA", "L70RB-RAE",
        "L75M5-AB", "L75M5-BH", "L75M5-ES", "L75M6-5", "L75M6-5P", "L75M7-EA", "L75M7-ES",
        "L75M7-Z1", "L75M9-EP", "L75M9-S", "L75M9-SP", "L75MA-A", "L75MA-AP", "L75MA-EA",
        "L75MA-EP", "L75MA-RA", "L75MA-SM", "L75MA-SPH", "L75MA-SPL", "L75MA-STWN", "L75MA-XT",
        "L75MB-APMX", "L75MB-APTWN", "L75MB-S", "L75MB-SMX", "L75MB-SP", "L75MB-SPH", "L75MB-STWN",
        "L75MC-S", "L75MC-SD", "L75MC-SP", "L75R8-A", "L75R8-X", "L75R9-XP", "L75R9-XT", "L75RA-XT",
        "L75RB-APE", "L75RB-RX", "L75RB-XT", "L75RC-AP", "L75RC-RX", "L82M6-4K", "L82M6-8KP",
        "L85MA-S", "L85MA-SM", "L85MA-SPL", "L85MB-S", "L85MB-SP", "L85MC-S", "L85MC-SD",
        "L85MC-SP", "L85RA-EP", "L85RA-RX", "L85RB-MAX", "L85RB-MAXE", "L85RB-RX", "L85RB-RXE",
        "L85RC-AP", "L85RC-MAXE", "L85RC-RX", "L86M7-ESTWN", "L86M8-ES", "L86M9-EP", "L86M9-MAS",
        "L86R9-X", "L90M9-EP", "L90R9-MAX", "L98M6-RK", "L98MB-S", "L98RC-RX", "MDZ-06-AA",
        "MDZ-06-AB", "MDZ-09-AK", "MDZ-15-AA", "MDZ-16-AA", "MDZ-18-AA", "MDZ-18-DA", "MDZ-19-AA",
        "MDZ-23-AA", "O77M8-MAS",
    },
    "oneplus": {
        "OPWW234",
    },
    "oppo": {
        "OR19R1", "OW19W2", "OW19W3", "OW20W2", "OW20W3", "OWW211", "OWW213", "OWW235", "OWW242",
    },
}
SUPPORTED_TYPES = {"mob", "pad", "tv", "tv_hub", "watch"}
REQUIRED_COLUMNS = {
    "model", "dtype", "brand", "brand_title", "code", "code_alias",
    "model_name", "ver_name",
}


def optional(value: str):
    value = value.strip()
    return value or None


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("csv", type=Path, help="MobileModels-csv models.csv")
    parser.add_argument("catalog", type=Path, help="Existing devices.json to update")
    parser.add_argument("--source-revision", required=True)
    args = parser.parse_args()

    catalog = json.loads(args.catalog.read_text(encoding="utf-8"))
    brands = [
        brand for brand in catalog.get("brands", [])
        if brand["key"].strip().casefold() not in EXCLUDED_BRANDS
    ]
    catalog["brands"] = brands
    identities = {brand["key"]: brand for brand in brands}
    if not identities or len(identities) != len(brands):
        raise ValueError("Catalog must contain unique brand keys")

    with args.csv.open(encoding="utf-8-sig", newline="") as source:
        reader = csv.DictReader(source)
        if set(reader.fieldnames or ()) != REQUIRED_COLUMNS:
            raise ValueError("Unexpected MobileModels CSV schema")
        rows = list(reader)

    models_by_brand = {key: {} for key in identities}
    unknown_brands = set()
    for row in rows:
        key = row["brand"].strip()
        if key.casefold() in EXCLUDED_BRANDS:
            continue
        model = row["model"].strip()
        name = row["model_name"].strip()
        dtype = row["dtype"].strip()
        if not key or not model or not name or dtype not in SUPPORTED_TYPES:
            continue
        if model.upper() in EXCLUDED_MODELS.get(key, ()):
            continue
        if dtype in {"watch", "tv", "tv_hub"} and model.upper() in UNVERIFIED_MEDIA_MODELS.get(key, ()):
            continue
        folded_name = name.casefold()
        if any(word in folded_name for word in EXCLUDED_MODEL_KEYWORDS.get(key, ())):
            continue
        if key not in identities:
            unknown_brands.add(key)
            continue
        version = optional(row["ver_name"].removeprefix("#"))
        # Xiaomi lists MDZ-34-AA as HD, not the 4K MDZ-33-AA (FAQ KA-686090).
        if key == "mitv" and model.upper() == "MDZ-34-AA":
            name, version = "Xiaomi TV Stick HD", "2nd Gen"
        code = optional(row["code"])
        alias = optional(row["code_alias"]) or code
        # Match the former SQLite query: one entry for each brand/model pair.
        models_by_brand[key].setdefault(model, {
            "model": model,
            "name": name,
            # Keep the legacy code/device fields while storing the preferred
            # Build.DEVICE codename (or code fallback) in alias.
            "device": code or "",
            "code": code,
            "type": dtype,
            "versionName": version,
            "alias": alias,
        })

    if unknown_brands:
        raise ValueError(
            "Add identities for new MobileModels brands before updating: "
            + ", ".join(sorted(unknown_brands))
        )

    for brand in brands:
        brand["models"] = sorted(
            models_by_brand[brand["key"]].values(),
            key=lambda item: (item["name"], item["model"]),
        )

    catalog["sourceRevision"] = args.source_revision
    temporary = args.catalog.with_suffix(".json.tmp")
    temporary.write_text(
        json.dumps(catalog, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    temporary.replace(args.catalog)
    print(
        "Wrote %d models across %d brands to %s"
        % (sum(len(brand["models"]) for brand in brands), len(brands), args.catalog)
    )


if __name__ == "__main__":
    main()