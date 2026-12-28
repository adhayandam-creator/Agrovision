# AGROVISION v4.2 Dataset Audit & Upgrade Report
**Generated:** 2026-12-27 17:07:51 UTC
**Total Images (`splits_v4.csv` -> `splits_v4_2.csv`):** `168,894` -> **`172,352`**
**Frozen Test Split Integrity:** `16,898` test rows (`100%` unchanged)

## 1. Stage-1 Cleanup (Train & Validation Only)
- Exact SHA256 leaks vs test removed: `0`
- Near-pHash (`<=4` Hamming) leaks vs test removed: `160`
- Cross-class contradictory pHash duplicates removed: `216`
- White-paper / herbarium / microscope-slide artifacts removed (`>0.68`): `191`
- Corrupt / <64px images removed: `62`
- `tungro_viral` iNaturalist insect photos moved to `planthopper_leafhopper`: **`382`**

## 2. Stage-2/3 Real Agricultural Harvest & Semantic Leak Filter
- HuggingFace clean datasets added: `{"leaf_spot": 138, "rice_blast": 73, "leaf_scorch": 74, "sheath_blight": 187, "tungro_viral": 73, "citrus_canker": 241, "healthy_leaf": 76, "purple_blotch_blight": 700}`
- iNaturalist + GBIF (`HUMAN_OBSERVATION` only) added: `{"sclerotinia_stem_rot": 551, "clubroot_crown_gall": 1050, "peach_leaf_curl": 500, "botrytis_gray_mold": 21, "purple_blotch_blight": 229, "black_sigatoka": 33, "coffee_leaf_rust": 86, "white_rust": 5}`
- Stage-3 GPU embedding near-duplicates vs test removed (`cosine >= 0.96`): `0`

## 3. Per-Class Changes (Changed Classes + Bottom 15)
| Class | Old Train+Val | New Train+Val | Frozen Test | Net Delta |
|---|---:|---:|---:|---:|
| `black_sigatoka` | 302 | **335** | 33 | +33 |
| `tungro_viral` | 727 | **401** | 77 | -326 |
| `red_rot_stalk_rot` | 559 | **541** | 62 | -18 |
| `coffee_leaf_rust` | 487 | **573** | 58 | +86 |
| `citrus_canker` | 347 | **586** | 38 | +239 |
| `sheath_blight` | 546 | **733** | 61 | +187 |
| `smut_bunt` | 765 | **748** | 83 | -17 |
| `botrytis_gray_mold` | 799 | **819** | 80 | +20 |
| `sclerotinia_stem_rot` | 327 | **888** | 27 | +561 |
| `sooty_mold` | 922 | **918** | 102 | -4 |
| `yellow_mosaic` | 1035 | **983** | 115 | -52 |
| `brown_fruit_rot` | 1034 | **1022** | 129 | -12 |
| `purple_blotch_blight` | 108 | **1037** | 17 | +929 |
| `peach_leaf_curl` | 536 | **1048** | 58 | +512 |
| `slug_snail_pest` | 1093 | **1091** | 124 | -2 |
| `esca_black_measles` | 1222 | **1221** | 136 | -1 |
| `rice_blast` | 1181 | **1252** | 131 | +71 |
| `apple_scab` | 1272 | **1271** | 138 | -1 |
| `fusarium_wilt` | 1308 | **1278** | 144 | -30 |
| `leaf_miner_pest` | 1296 | **1294** | 141 | -2 |
| `nitrogen_deficiency` | 1404 | **1392** | 156 | -12 |
| `blister_gray_blight` | 1423 | **1417** | 156 | -6 |
| `stem_borer` | 1727 | **1714** | 191 | -13 |
| `white_rust` | 1740 | **1744** | 213 | +4 |
| `clubroot_crown_gall` | 672 | **1750** | 73 | +1078 |
| `bollworm_pod_borer` | 1859 | **1849** | 211 | -10 |
| `grasshopper_locust` | 1881 | **1869** | 196 | -12 |
| `leaf_scorch` | 1961 | **2034** | 225 | +73 |
| `thrips_pest` | 2232 | **2172** | 240 | -60 |
| `downy_mildew` | 2625 | **2621** | 299 | -4 |
| `whitefly_vector` | 2684 | **2678** | 300 | -6 |
| `armyworm` | 3122 | **3105** | 349 | -17 |
| `planthopper_leafhopper` | 2819 | **3161** | 314 | +342 |
| `spider_mites` | 3217 | **3213** | 359 | -4 |
| `anthracnose` | 3424 | **3394** | 388 | -30 |
| `late_blight` | 3469 | **3466** | 386 | -3 |
| `alternaria_blight` | 3683 | **3649** | 414 | -34 |
| `leaf_rust` | 3971 | **3965** | 433 | -6 |
| `aphids` | 4047 | **4014** | 457 | -33 |
| `powdery_mildew` | 5627 | **5626** | 639 | -1 |
| `citrus_greening` | 5671 | **5664** | 610 | -7 |
| `mosaic_virus` | 6258 | **6245** | 703 | -13 |
| `leaf_curl_virus` | 6728 | **6672** | 748 | -56 |
| `bacterial_blight` | 9849 | **9834** | 1092 | -15 |
| `leaf_spot` | 10360 | **10455** | 1163 | +95 |
| `non_crop` | 12325 | **12323** | 1369 | -2 |
| `healthy_leaf` | 17430 | **17467** | 1937 | +37 |
