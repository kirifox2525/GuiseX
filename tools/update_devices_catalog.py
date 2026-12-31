#!/usr/bin/env python3
"""Update Guise's single JSON device catalog from MobileModels-csv."""

import argparse
import csv
import json
import re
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
        "M518Q",  # AI Cube, not a confirmed Android phone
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
    "xiaomi": {
        "M2564W1", "M2606W1", "M2607W1",
    },
    "vivo": {
        "WA2656A", "WA2656B",
    },
    "honor": {
        "HLO-B19", "RIO-B09", "WSS-B19",
        "HAL-L19", "HN43DNTA", "HN43DNTH", "HN55BYRA", "HN55DNTA", "HN55DNTS", "HN55LOKS",
        "HN65BYRA", "HN65DNTA", "HN65DNTS", "HN65LOKS", "HN65TAG", "HN75BYRA", "HN75TAG", "IVY-B39",
        "LOK-330", "LOK-350", "LOK-350C", "LOK-350S", "LOK-360", "LOK-360C", "LOK-360S", "LOK-370",
        "LWS-WB10", "OSCA-550", "OSCA-550A", "OSCA-550AX", "OSCA-550X", "ROM-B19", "STL-L19",
        "TUM-L19", "TUR-L19",
    },
    "huawei": {
        "HD1XARIN", "HD1XEDIM", "HD1XWATN", "HD55KLY26C", "HD65EDIN", "HD65FARN", "HD65KLY26C",
        "HD75ARIA", "HD75EDIM", "HD75EDIN", "HD75FARN", "HD75KLY26C", "HD77ARIN", "HD77WATN",
        "HD85ARIA", "HD85ARIN", "HD85WATN", "HD8XEDIM", "HD8XEDIN", "HD8XFARN", "HD98ARIA",
        "HD98ARIN", "HD98EDIM", "HD98EDIN", "HD98WATN", "HDB525A7", "HDB526A7", "HDB527A7",
        "KTA-B19", "LEB-AL00", "LEB-AL10", "MCH-B39", "NIZ-AL00", "NKI-B19B", "NSU-B39",
        "RIV-B10", "RIV-B11", "RIV-B12", "TUM-B39", "TUM-B49",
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
        "L100RD-AP", "L100RD-APD", "L43RD-AP", "L50RD-AP",
        "L55RD-AP", "L55RD-APD", "L55RD-RAE", "L55RD-RX",
        "L65MD-SP", "L65MD-SPD", "L65RD-AP", "L65RD-APD",
        "L65RD-RAE", "L65RD-RX", "L75MD-SP", "L75MD-SPD",
        "L75RD-AP", "L75RD-APD", "L75RD-RAE", "L75RD-RX", "L85MD-SP", "L85MD-SPD", "L85RD-AP",
        "L85RD-APD", "L85RD-RX", "L98MD-SP", "L98MD-SPD",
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
        "OWW265", "OWW266",
        "OR19R1", "OW19W2", "OW19W3", "OW20W2", "OW20W3", "OWW211", "OWW213", "OWW235", "OWW242",
    },
}
# Model-specific Build.DEVICE values checked against Google Play supported_devices.csv.
# A single MobileModels family can cover several regional device codenames.
DEVICE_OVERRIDES = {
    "honor": {
        "BSN-NX1M": "HNBSN-Q1", "BSN-NX3": "HNBSN-Q1",
    },
    "lenovo": {
        "Lenovo TB-J606F": "J606F", "Lenovo TB-J616F": "TB-J616F", "Lenovo TB-J616N": "TB-J616N",
        "Lenovo TB-J6C6F": "TB-J6C6F",
    },
    "nubia": {
        "NX819J": "NX819J_A", "Z2357N": "P720F09", "Z2572N": "P658F01", "Z2575": "P620F02",
        "Z2576": "P620F01", "Z2581": "P615F03", "Z2582": "P615F04",
    },
    "oneplus": {
        "CPH2551": "OP5973L1", "CPH2993": "OP68FB", "OPD2403": "OP5DAAL1", "OPD2404": "OP5D77L1",
        "OPD2607": "OP695CL1", "OPD2608": "OP695CL1", "OPD2621": "OP695CL1", "OPWE242": "OPWE242",
        "OPWWE251": "OPWWE251",
    },
    "oppo": {
        "CPH2625": "OP5ADDL1", "CPH2629": "OP5AE1L1", "CPH2637": "OP5AF2L1", "CPH2689": "OP5E9EL1",
        "CPH2697": "OP5EC5L1", "CPH2699": "OP5EC7L1", "CPH2701": "OP5ECBL1", "CPH2737": "OP5F02L1",
        "CPH2739": "OP5F05L1", "CPH2743": "OP5F0FL1", "CPH2829": "OP62B7L1", "CPH2863": "OP62FDL1",
        "CPH2909": "OP6210L1", "CPH2931": "OP623EL1", "CPH3007": "OP632F", "CPH3009": "OP62B9L1",
        "OPD2605": "OP692CL1", "OWWE251": "OWWE251", "PJV110": "OP5A29L1", "PJW110": "OP5A2BL1",
        "PKK110": "OP5DD5L1", "PKM110": "OP5DD7L1", "PKP110": "OP5DF3", "PKZ110": "OP5E07L1",
        "PLA110": "OP5E0BL1",
    },
    "realme": {
        "RMX3310": "RE5471", "RMX3551": "RE5465", "RMX5125": "RE6472L1", "RMX5270": "RE6491L1",
        "RMX5363": "RE6802", "RMX5398": "RE6810",
    },
    "vivo": {
        "I2606": "I2606", "J2608": "J2608", "J2612": "J2612", "V2343": "V2343", "V2624": "V2624",
        "V2638": "V2638", "V2641": "V2638", "V2642": "V2638",
    },
    "xiaomi": {
        "2013022": "HM2013022", "2013023": "HM2013023", "2014011": "HM2014011",
        "2014501": "HM2014501", "2014811": "HM2014811", "2014812": "HM2014812",
        "2014813": "HM2014813", "2014817": "HM2014817", "2014818": "HM2014818",
        "2014819": "HM2014819", "21061119DG": "eos", "21081111RG": "amber",
        "21091116I": "pissarroin", "21091116UC": "pissarropro", "21091116UG": "pissarropro",
        "21091116UI": "pissarroinpro", "22011119UY": "eos", "2201116PI": "peux",
        "2201116SI": "peux", "2201117PI": "miel", "2201117SG": "miel", "2201117SI": "miel",
        "2201117SL": "miel", "220233L2C": "dandelion", "220233L2G": "dandelion",
        "220233L2I": "dandelion", "220333QL": "wind", "220333QNY": "rain", "22041216I": "xagain",
        "22041216UC": "xagapro", "22041219NY": "thunder", "22041219PG": "thunder",
        "2207117BPG": "rosemary", "22071219CG": "stone", "220733SFG": "snow", "220733SPI": "snow",
        "220743FI": "snow", "22087RA4DI": "secret", "2209116AG": "sweet", "22101316UC": "rubyplus",
        "22101316UCP": "rubypro", "22101316UG": "rubypro", "22101316UP": "rubypro",
        "22101320I": "redwoodin", "22126RN91Y": "aether", "23026RN54G": "cloud",
        "23028RN4DG": "cloud", "2303CRA44A": "ocean", "2303ERA42L": "ocean", "23053RN02Y": "heat",
        "23076RA4BR": "river", "23076RN8DY": "river", "23108RN04Y": "gust", "2310FPCA4G": "gust",
        "23124RN87G": "atmos", "2312DRAABG": "iron", "24049RN28L": "tides", "2404ARN45A": "tides",
        "24094RAD4G": "citrine", "2409BRN2CA": "pond", "2409BRN2CG": "pond", "2409BRN2CL": "pond",
        "2409FPCC4G": "citrine", "2502FRA65G": "emerald", "A401XM": "river",
        "M2003J15SG": "merlinnfc", "M2006C3MI": "angelicain", "M2006C3MII": "cattail",
        "M2007J17C": "gauguinpro", "M2007J17I": "gauguininpro", "M2007J20CI": "karna",
        "M2010J19SL": "pomelo", "M2010J19SY": "lemon", "M2012K11AI": "aliothin",
        "M2012K11I": "haydnin", "M2101K7BG": "secret", "M2101K7BI": "secret", "M2102J20SI": "bhima",
        "M2102K1AC": "mars", "M2104K10I": "aresin", "XIG03": "XIG03",
    },
}

# Multiple retail names share these identifiers. Prefer the Google Play listing
# when present, keeping the associated code and version from the same CSV row.
PREFERRED_NAMES = {
    ("honor", "LNA-NX3"): "HONOR 600e",
    ("honor", "MEL-LX2"): "HONOR Play20C",
    ("realme", "RMX5366"): "C100x",
    ("realme", "RMX5313"): "Note 70",
}

# A domestic source file alone is insufficient for imported/shared SKUs.
NON_EXCLUSIVE_MAINLAND = {
    "nubia": {"A404ZT", "Z8900CA"},
    "samsung": {"SM-X840", "SM-X940"},
}

SUPPORTED_TYPES = {"mob", "pad", "tv", "tv_hub", "watch"}
REQUIRED_COLUMNS = {
    "model", "dtype", "brand", "brand_title", "code", "code_alias",
    "model_name", "ver_name",
}


def optional(value: str):
    value = value.strip()
    return value or None


# 仅更正已知的上游分类错误；其他设备保留更具体的类型（如电视、电视盒子）。
TYPE_ORDER = {"mob": 0, "pad": 1, "watch": 2}
TYPE_FIXES = {
    "oneplus": {"CPH2551": "mob"},
    "google": {"C1502W": "pad"},
    "nokia": {"TA-1392": "pad"},
    "smartisan": {"DT2003A": "other", "DT2003C": "other"},
    "huawei": {"BLM-00": "other"},
    "xiaomi": {
        "2503CVPC6C": "other", "2405AVPB7C": "other",
        "25033VP3FC": "other", "FYJ01QP": "other",
    },
}


def corrected_type(key, item):
    name = item["name"].casefold()
    if key == "samsung" and name.startswith("galaxy tab"):
        return "pad"
    if key == "mitv" and ("box" in name or "stick" in name):
        return "tv_hub"
    return TYPE_FIXES.get(key, {}).get(item["model"].upper(), item["type"])


# 每个品牌按产品线定位排列，分号分隔系列，先匹配更具体的名称。
# 只用于排序，不改动目录中显示的名称、版本和型号。
SERIES = {
    "360": "手机 q;手机奇酷旗舰;手机 n;手机 f;手机 c;奇少年;os;大神;手机",
    "asus": "rog;zenfone [0-9];smartphone;zenfone ar;zenfone zoom;zenfone max;zenfone",
    "blackshark": "黑鲨",
    "coolpad": "大观;cool changer;cool [0-9];cool m;酷玩;大神;锋尚;x;y;金世纪;coolpad",
    "google": "pixel;fold;tablet;c;watch",
    "honor": r"magic(?! v|pad);magic v(?! flip);magic v flip;magicpad;v purse;win;gt;view|v;note;\d+(?![\dacxs]);\d;power;x;play;畅玩;pad gt;pad v;pad(?! [xz]);pad x;pad z;waterplay;honor;shotx;四核;真八核",
    "huawei": r"mate xt;mate x;matepad edge;matepad pro;matepad air;matepad mini;matepad(?! se| t);matepad se;matepad t;mate;pura x;pura;p\d|p pocket;pocket;d\d;nova(?! flip| y);nova flip;nova y;麦芒 \d;麦芒;畅享(?!平板);p smart;g;y;mediapad m|平板 m|揽阅;mediapad;擎云;平板;畅享平板;小精灵;watch",
    "lenovo": "拯救者;zuk;z;k;乐檬;s;thinkbook;yoga;小新.*pro;小新;昭阳;启天;天骄;平板;tab;m;a",
    "letv": r"乐 max;乐 pro;乐 \d;乐 s;letv s;letv y;未知机型",
    "meizu": r"魅族 \d;魅族 pro;魅族 mx;魅族 x;魅族 note;魅族;魅蓝 note;魅蓝 e;魅蓝;hongqi",
    "xiaomi": r"mi \d;mix fold;mix flip;mix;mi note;mi max;mi civi;mi cc;mi a;mi play;mi pad;redmi k pad;redmi k;redmi turbo;poco f;poco x;redmi note;redmi pro;redmi \d;poco m;redmi [sy];redmi a;poco c;redmi pad;redmi;poco pad;mi watch;mi 澎湃;mi 汽车;mi 米家;mi",
    "mitv": r".*oled;.*tv s pro|小米电视 s pro;.*tv s |小米电视 s;.*qled|.*tv q;.*tv x|小米电视 es;.*(?:tv|电视) max;.*电视 x;小米电视 ea;.*tv a pro;.*tv a|.*电视 a;.*tv f;.*(box|盒子);.*stick;mi tv;小米电视;redmi;xiaomi;小米家庭影院",
    "motorola": "razr fold;razr;x|edge x;edge;s;z;g;m;p;青柚;e",
    "nokia": r"\d;x;g;c;t",
    "nothing": r"nothing phone \(\d+\);nothing;cmf",
    "nubia": r"z;fold;flip;红魔;x;neo;focus;air;m;n;play;v;s;小牛;music;a;pad",
    "oneplus": r"\d|^$;open;ace;turbo;nord(?! [cn]);nord ce;nord n;n\d;x;平板(?! go);平板 go;手表",
    "oppo": r"find x;find n;ace|reno ace;reno;r;f;k;ax;a[1-9]\d;a;pad(?! air);pad air;watch x;watch",
    "realme": r"gt(?! neo);(gt )?neo;x;\d;p\d;q;narzo n;narzo;v;u;c;note;pad|平板",
    "samsung": r"s\d|s$;z trifold;z fold|fold$;z flip;w\d;note;alpha;quantum;a;f\d;m;c;e;j;on;folder;s ;tab s;tab pro;tab a;tab;watch ultra;watch",
    "smartisan": "坚果 r;smartisan m;smartisan t;坚果 pro;坚果",
    "sony": r"1\b;pro;5\b;xz;z;x\b;10\b;8\b;xa;ace;m;c;l;e",
    "vivo": r"x\d;x fold;x flip;x note;nex;iqoo( \d| pro|$);iqoo neo;s;v;iqoo z;t;z;y;iqoo u;u;g;jovi;pad;iqoo pad",
    "zhixuan": "td tech p;td tech m;td tech n;hi 畅享;wiko;雷鸟;hi matepad",
    "zte": "axon;天机;s;远航;blade v;blade a;blade;zte|v;畅行;小鲜;云电脑",
}

SERIES_RULES = {key: [re.compile(p) for p in groups.split(";")] for key, groups in SERIES.items()}

PREFIX = re.compile(
    r"^(?:porsche design )?(?:huawei|华为|荣耀|honor|一加(?:手机)?|oppo|真我|腾讯|"
    r"asus|galaxy|三星|xperia|nokia|moto |联想|中兴|酷派|pixel\b)\s*"
)
EDITION = [
    r"非凡大师|至臻|保时捷|rsr|\brs\b", r"ultra|至尊|infinity|ultimate design", r"pro max|pro\+|pro xl|pro fold",
    r"pro|premium|旗舰|deluxe", r"max|plus|\+|\bxl\b|performance", r"gt|电竞|turbo",
]


def series_name(key, name):
    name = PREFIX.sub("", name.casefold()).strip()
    name = name.removeprefix("ascend ")
    if key == "google" and not name.startswith(("watch", "tablet", "c", "fold")):
        name = "pixel " + name
    if key == "realme":
        name = re.sub(r"^(gt|neo) *(?=\d)", r"\1 ", name)
    if key == "xiaomi":
        name = re.sub(r"^(?:xiaomi|小米)\s*", "mi ", name)
        name = re.sub(r"^红米\s*", "redmi ", name)
        name = name.replace("mi mix", "mix").replace("平板", "pad").replace("手表", "watch")
    if key == "honor":
        name = name.replace("平板", "pad ").replace("pad magicpad", "magicpad")
    if key == "lenovo":
        name = name.removeprefix("ai 平板 ")
    return name.replace("游戏手机", "").strip()


def generation(key, name):
    # 5G、尺寸和芯片编号不是产品代数。
    text = re.sub(r"\b[345]g\b|\b20[12]\d\b|\d+\.\d+", "", name)
    if key == "sony":
        mark = re.fullmatch(r"(?:1|5|10|ace) ([ivx]+)", text)
        if mark and mark[1] in ROMAN:
            return ROMAN.index(mark[1]) + 1
        if re.match(r"(?:1|5|10|ace)\b", text):
            return 1
    if name.startswith("mate xt"):
        return 2 if name.startswith("mate xts") else 1
    if name == "mate xs":
        return 1
    if key == "motorola" and name == "razr 2022":
        return 30
    if key == "lenovo" and name == "k320t":
        return 0
    if key == "samsung":
        if re.fullmatch(r"w20[0-9]{2}", name):
            return int(name[-2:])
        if name in ("w899", "w999"):
            return 0
        if name == "z fold special edition":
            return 6
    if name.startswith(("iqoo neo 855", "reno 10x", "reno 10 倍")):
        return 1
    if name.startswith("matepad"):
        # 尺寸不是代数；按子系列、年份和版本排列。
        return int(name == "matepad pro max")
    match = re.search(r"\d+", text)
    return int(match[0]) if match else 0


ROMAN = "i ii iii iv v vi vii viii ix x".split()


def model_sort_key(key, item):
    name = series_name(key, item["name"])
    version = (item["versionName"] or "").casefold()
    kind = item["type"]
    rules = SERIES_RULES.get(key, ())
    series = next((i for i, pattern in enumerate(rules) if pattern.match(name)), len(rules))
    gen = generation(key, name)
    year = max((int(y) for y in re.findall(r"\b20[12]\d\b", name)), default=0)
    if key == "mitv":
        year = max((int(y) for y in re.findall(r"\b20[12]\d\b", name + " " + version)), default=0)
        if kind == "tv_hub":
            generation_match = re.search(r"(\d+)(?:nd|rd|th) gen", version)
            gen = int(generation_match[1]) if generation_match else int(name.startswith("xiaomi"))
        if name == "小米盒子":
            gen = generation(key, version)
            name += " " + version
    if name.startswith("拯救者") and "y700" in name:
        # 目录既有年份命名也有直接标注代数的 Y700。
        year = {"五代": 5, "四代": 4}.get(name.split()[-1], {2025: 3, 2023: 2}.get(year, year))
    if key == "samsung" and re.match(r"[amf]\d{2}", name):
        # Galaxy A57 中 5 是定位、7 是代数，不让早期 A90 排在新款 A57 前面。
        gen = 10 + int(name[2])
        year = int(name[1])
    if key == "sony" and name == "pro-i":
        gen = 1
    if key == "samsung" and name.startswith("tab s "):
        gen = 1
    tier = next((i for i, p in enumerate(EDITION) if re.search(p, name)), 6)
    if re.search(r"lite|\bfe\b|\bse\b|青春|活力|core", name):
        tier = 10
    elif re.search(r"mini|compact|轻奢|轻薄", name) and tier == 6:
        tier = 9
    elif re.search(r"\d[aercix]\b", name) and tier == 6:
        tier = 8
    if name == "mi 澎湃智能座舱" and "新一代" in version:
        gen = 2
    if key == "xiaomi" and re.match(r"mi \d+t", name):
        tier += 4
    if key == "google" and re.match(r"pixel \d+a", name):
        tier = 10
    if re.search(r"\d+s\b|新一代|第二代", name) and key not in ("oppo", "oneplus"):
        tier -= 0.5
    # 电视用年份区分代际，盒子/电视棒另按版本中的代数排列。
    if kind == "tv":
        gen, year = year, gen
    return (
        TYPE_ORDER.get(kind, 3), kind,
        series, -gen, -year, tier, name, item["name"],
        -int("国行" in version or "全网通" in version), version, item["model"],
    )


def order_models(key, models):
    corrected = (dict(item, type=corrected_type(key, item)) for item in models)
    return sorted(corrected, key=lambda item: model_sort_key(key, item))


def mainland_models(root, key):
    """Use only model identifiers from mainland lists or explicitly labelled rows."""
    folder = root / "brands"
    source = folder / (key + "_cn.md")
    if not source.exists():
        source = folder / (("360shouji" if key == "360" else key) + ".md")
    if not source.exists():
        return set()
    lines = source.read_text(encoding="utf-8").splitlines()
    domestic = source.stem.endswith("_cn") or "- 是否包含海外机型: ❌" in lines[:6]
    result = set()
    sku_prefix = re.compile(r"^((?:`[^`]+` *)+)[:：]")
    for line in lines:
        # Only leading SKU fields, never headings, codenames or struck-out models.
        match = sku_prefix.match(line)
        if not match or re.search(r"国际|海外|港版|香港|台湾|印度|日版|美版|欧版|未知|未上市|未发布|取消|疑似|待确认|[?？~]", line):
            continue
        if domestic or "国行" in line or "中国大陆" in line:
            result.update(re.findall(r"`([^`]+)`", match[1]))
    # Some global lists also repeat the explicitly labelled China SKU.
    # Exclude shared identifiers where the foreign listing is ambiguous.
    overseas = folder / (key + "_global_en.md")
    if overseas.exists():
        for line in overseas.read_text(encoding="utf-8").splitlines():
            match = sku_prefix.match(line)
            if match and not re.search(r"\bChina\s*$", line):
                result.difference_update(re.findall(r"`([^`]+)`", match[1]))
    return result


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("csv", type=Path, help="MobileModels-csv models.csv")
    parser.add_argument("catalog", type=Path, help="Existing devices.json to update")
    parser.add_argument("--source-revision", required=True)
    parser.add_argument("--mobile-models", type=Path, help="Matching MobileModels checkout for mainland SKU verification")
    args = parser.parse_args()
    if args.mobile_models and not (args.mobile_models / "brands/vivo_cn.md").is_file():
        parser.error("Expected a MobileModels checkout with brands/vivo_cn.md")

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
        # Recent exports also identify the upstream Markdown file.
        if set(reader.fieldnames or ()) - {"source_file"} != REQUIRED_COLUMNS:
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
        if key == "xiaomi" and model == "26062PC92I":
            name, version = "POCO M8x 5G", "印度版"
        if key == "vivo" and model == "J2608":
            name, version = "JOVI Y600 Pro 5G", None
        if key == "huawei" and model == "AGS6-W10":
            name, version = "HUAWEI MatePad SE 11 英寸", "活力版 Wi-Fi 版"
        code = optional(row["code"])
        # Build.DEVICE is one identifier, not the complete family alias list.
        alias = optional(row["code_alias"].split(",", 1)[0]) or code
        alias = DEVICE_OVERRIDES.get(key, {}).get(model, alias)
        if model in models_by_brand[key] and name != PREFERRED_NAMES.get((key, model)):
            continue
        models_by_brand[key][model] = {
            "model": model,
            "name": name,
            # Keep the legacy code/device fields while storing the preferred
            # Build.DEVICE codename (or code fallback) in alias.
            "device": code or "",
            "code": code,
            "type": dtype,
            "versionName": version,
            "alias": alias,
        }

    if unknown_brands:
        raise ValueError(
            "Add identities for new MobileModels brands before updating: "
            + ", ".join(sorted(unknown_brands))
        )

    for brand in brands:
        key = brand["key"]
        if args.mobile_models:
            confirmed = mainland_models(args.mobile_models, key)
        else:
            # CSV has no region column. Preserve only unchanged verified identities.
            previous = set(brand.get("mainlandModels", []))
            confirmed = {
                m["model"] for m in brand["models"] if m["model"] in previous
                and all(models_by_brand[key].get(m["model"], {}).get(f) == m.get(f)
                        for f in ("name", "versionName"))
            }
        brand["models"] = order_models(key, models_by_brand[key].values())
        confirmed.difference_update(NON_EXCLUSIVE_MAINLAND.get(key, ()))
        brand["mainlandModels"] = [
            m["model"] for m in brand["models"] if m["model"] in confirmed
            and not re.search(r"未知|国际版|海外|港版|台版|印度版|Asia Pacific", m["versionName"] or "")
        ]

    catalog["sourceRevision"] = args.source_revision
    temporary = args.catalog.with_suffix(".json.tmp")
    temporary.write_bytes(
        (json.dumps(catalog, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    )
    temporary.replace(args.catalog)
    print(
        "Wrote %d models across %d brands to %s"
        % (sum(len(brand["models"]) for brand in brands), len(brands), args.catalog)
    )


if __name__ == "__main__":
    main()
