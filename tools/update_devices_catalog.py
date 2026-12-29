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
        folded_name = name.casefold()
        if any(word in folded_name for word in EXCLUDED_MODEL_KEYWORDS.get(key, ())):
            continue
        if key not in identities:
            unknown_brands.add(key)
            continue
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
            "versionName": optional(row["ver_name"][1:] if row["ver_name"].startswith("#") else row["ver_name"]),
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