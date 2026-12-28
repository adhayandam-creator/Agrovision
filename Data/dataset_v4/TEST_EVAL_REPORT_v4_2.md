# AGROVISION Vision v4.2 — Verified Candidate Evaluation (`320x320`, `beta=0.30`, `T=0.9346`)
- **Candidate Checkpoint:** `pest_vision_v4_2_candidate.pt` (v4.1 `pest_vision_v4.pt` kept untouched until promotion approval)
- **Untouched Frozen Test (`N=16,898`):** Accuracy **`92.91%`** | Macro-F1 **`89.52%`** | Weighted-F1 **`92.95%`** | ECE **`0.0262`**
- **Bug-Corrected Test (`N=16,898`, 46 iNat leafhoppers scored as `planthopper_leafhopper`):** Accuracy **`93.16%`** | Macro-F1 **`90.24%`** | Weighted-F1 **`93.24%`**

| Class | v4.1 F1 | v4.2 Precision | v4.2 Recall | v4.2 F1 | Test Support (Cleaned) |
|---|---:|---:|---:|---:|---:|
| `alternaria_blight` | 93.3% | 93.4% | 92.5% | **93.0%** | 414 |
| `anthracnose` | 89.6% | 89.2% | 91.5% | **90.3%** | 388 |
| `aphids` | 83.1% | 84.5% | 80.1% | **82.2%** | 457 |
| `apple_scab` | 82.6% | 89.6% | 87.0% | **88.2%** | 138 |
| `armyworm` | 92.3% | 93.7% | 93.1% | **93.4%** | 349 |
| `ascochyta_blight` | 79.9% | 77.6% | 81.5% | **79.5%** | 162 |
| `bacterial_blight` | 96.3% | 97.1% | 95.6% | **96.4%** | 1092 |
| `black_rot` | 97.0% | 96.5% | 99.0% | **97.8%** | 310 |
| `black_sigatoka` | 89.9% | 91.4% | 97.0% | **94.1%** | 33 |
| `blister_gray_blight` | 94.2% | 94.8% | 92.9% | **93.9%** | 156 |
| `bollworm_pod_borer` | 92.8% | 94.2% | 92.4% | **93.3%** | 211 |
| `botrytis_gray_mold` | 71.6% | 79.7% | 78.8% | **79.2%** | 80 |
| `brown_fruit_rot` | 83.6% | 82.0% | 88.4% | **85.1%** | 129 |
| `citrus_canker` | 93.7% | 87.8% | 94.7% | **91.1%** | 38 |
| `citrus_greening` | 97.8% | 98.8% | 97.4% | **98.1%** | 610 |
| `clubroot_crown_gall` | 85.7% | 69.3% | 95.9% | **80.5%** | 73 |
| `coffee_leaf_rust` | 96.5% | 94.9% | 96.6% | **95.7%** | 58 |
| `downy_mildew` | 92.0% | 94.1% | 90.3% | **92.2%** | 299 |
| `early_blight` | 92.2% | 91.1% | 91.7% | **91.4%** | 303 |
| `esca_black_measles` | 100.0% | 100.0% | 100.0% | **100.0%** | 136 |
| `fusarium_wilt` | 94.4% | 93.3% | 96.5% | **94.9%** | 144 |
| `grasshopper_locust` | 87.2% | 94.8% | 83.7% | **88.9%** | 196 |
| `healthy_leaf` | 93.8% | 94.8% | 93.1% | **94.0%** | 1937 |
| `late_blight` | 96.1% | 95.6% | 95.9% | **95.7%** | 386 |
| `leaf_beetle` | 89.1% | 89.3% | 89.9% | **89.6%** | 168 |
| `leaf_curl_virus` | 99.1% | 99.7% | 99.2% | **99.5%** | 748 |
| `leaf_miner_pest` | 86.5% | 87.9% | 87.9% | **87.9%** | 141 |
| `leaf_mold` | 97.6% | 97.1% | 97.1% | **97.1%** | 104 |
| `leaf_rust` | 94.8% | 95.0% | 96.1% | **95.5%** | 433 |
| `leaf_scorch` | 94.0% | 95.6% | 95.6% | **95.6%** | 225 |
| `leaf_spot` | 93.1% | 94.7% | 92.8% | **93.7%** | 1163 |
| `mealybug_scale` | 87.5% | 90.4% | 90.4% | **90.4%** | 302 |
| `mosaic_virus` | 89.7% | 90.7% | 88.6% | **89.6%** | 703 |
| `nitrogen_deficiency` | 89.0% | 79.5% | 96.8% | **87.3%** | 156 |
| `non_crop` | 98.9% | 98.1% | 99.6% | **98.8%** | 1369 |
| `peach_leaf_curl` | 90.7% | 89.8% | 91.4% | **90.6%** | 58 |
| `phytophthora_blight_rot` | 93.1% | 92.5% | 92.5% | **92.5%** | 174 |
| `planthopper_leafhopper` | 88.5% | 93.3% | 88.9% | **91.0%** | 360 |
| `powdery_mildew` | 94.0% | 94.4% | 94.2% | **94.3%** | 639 |
| `purple_blotch_blight` | 64.3% | 41.0% | 94.1% | **57.1%** | 17 |
| `red_rot_stalk_rot` | 91.9% | 93.8% | 96.8% | **95.2%** | 62 |
| `rice_blast` | 93.3% | 94.1% | 97.7% | **95.9%** | 131 |
| `sclerotinia_stem_rot` | 60.0% | 32.3% | 74.1% | **44.9%** | 27 |
| `sheath_blight` | 96.6% | 100.0% | 93.4% | **96.6%** | 61 |
| `slug_snail_pest` | 91.0% | 96.4% | 86.3% | **91.1%** | 124 |
| `smut_bunt` | 86.4% | 92.5% | 89.2% | **90.8%** | 83 |
| `sooty_mold` | 96.2% | 95.2% | 97.1% | **96.1%** | 102 |
| `spider_mites` | 91.7% | 94.5% | 90.3% | **92.3%** | 359 |
| `stem_borer` | 94.4% | 94.4% | 96.9% | **95.6%** | 191 |
| `thrips_pest` | 88.1% | 84.3% | 89.6% | **86.9%** | 240 |
| `tungro_viral` | 82.5% | 73.7% | 90.3% | **81.2%** | 31 |
| `white_rust` | 84.2% | 87.4% | 84.5% | **85.9%** | 213 |
| `whitefly_vector` | 87.1% | 87.7% | 90.0% | **88.8%** | 300 |
| `yellow_mosaic` | 92.2% | 91.5% | 93.0% | **92.2%** | 115 |
