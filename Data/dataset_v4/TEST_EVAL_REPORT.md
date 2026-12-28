# AGROVISION Vision v4.1 (Weak-Class Boosted) — Untouched Test Set Evaluation
- **Backbone:** `tf_efficientnetv2_s.in21k_ft_in1k` (`256x256` AMP FP16)
- **Subject-Grouped Split (80/10/10):** Train=`135,143` | Val=`16,853` | Test=`16,898`
- **Test Accuracy:** **92.80%** | **Macro Precision:** **90.10%** | **Macro Recall:** **90.17%** | **Macro F1:** **90.02%**

| # | Class | Precision | Recall | F1-Score | Test Support |
|---:|---|---:|---:|---:|---:|
| 1 | `alternaria_blight` | 93.7% | 93.0% | 93.3% | 414 |
| 2 | `anthracnose` | 89.1% | 90.2% | 89.6% | 388 |
| 3 | `aphids` | 81.9% | 84.2% | 83.1% | 457 |
| 4 | `apple_scab` | 82.6% | 82.6% | 82.6% | 138 |
| 5 | `armyworm` | 92.0% | 92.6% | 92.3% | 349 |
| 6 | `ascochyta_blight` | 76.7% | 83.3% | 79.9% | 162 |
| 7 | `bacterial_blight` | 97.0% | 95.6% | 96.3% | 1092 |
| 8 | `black_rot` | 95.9% | 98.1% | 97.0% | 310 |
| 9 | `black_sigatoka` | 86.1% | 93.9% | 89.9% | 33 |
| 10 | `blister_gray_blight` | 94.8% | 93.6% | 94.2% | 156 |
| 11 | `bollworm_pod_borer` | 94.6% | 91.0% | 92.8% | 211 |
| 12 | `botrytis_gray_mold` | 70.7% | 72.5% | 71.6% | 80 |
| 13 | `brown_fruit_rot` | 77.5% | 90.7% | 83.6% | 129 |
| 14 | `citrus_canker` | 90.2% | 97.4% | 93.7% | 38 |
| 15 | `citrus_greening` | 99.2% | 96.4% | 97.8% | 610 |
| 16 | `clubroot_crown_gall` | 85.1% | 86.3% | 85.7% | 73 |
| 17 | `coffee_leaf_rust` | 98.2% | 94.8% | 96.5% | 58 |
| 18 | `downy_mildew` | 95.3% | 89.0% | 92.0% | 299 |
| 19 | `early_blight` | 92.7% | 91.7% | 92.2% | 303 |
| 20 | `esca_black_measles` | 100.0% | 100.0% | 100.0% | 136 |
| 21 | `fusarium_wilt` | 95.7% | 93.1% | 94.4% | 144 |
| 22 | `grasshopper_locust` | 89.3% | 85.2% | 87.2% | 196 |
| 23 | `healthy_leaf` | 95.3% | 92.4% | 93.8% | 1937 |
| 24 | `late_blight` | 97.1% | 95.1% | 96.1% | 386 |
| 25 | `leaf_beetle` | 86.1% | 92.3% | 89.1% | 168 |
| 26 | `leaf_curl_virus` | 99.3% | 98.9% | 99.1% | 748 |
| 27 | `leaf_miner_pest` | 86.5% | 86.5% | 86.5% | 141 |
| 28 | `leaf_mold` | 98.1% | 97.1% | 97.6% | 104 |
| 29 | `leaf_rust` | 92.9% | 96.8% | 94.8% | 433 |
| 30 | `leaf_scorch` | 93.4% | 94.7% | 94.0% | 225 |
| 31 | `leaf_spot` | 94.0% | 92.3% | 93.1% | 1163 |
| 32 | `mealybug_scale` | 85.7% | 89.4% | 87.5% | 302 |
| 33 | `mosaic_virus` | 89.4% | 90.0% | 89.7% | 703 |
| 34 | `nitrogen_deficiency` | 83.2% | 95.5% | 89.0% | 156 |
| 35 | `non_crop` | 98.0% | 99.8% | 98.9% | 1369 |
| 36 | `peach_leaf_curl` | 98.0% | 84.5% | 90.7% | 58 |
| 37 | `phytophthora_blight_rot` | 93.6% | 92.5% | 93.1% | 174 |
| 38 | `planthopper_leafhopper` | 88.5% | 88.5% | 88.5% | 314 |
| 39 | `powdery_mildew` | 95.2% | 92.8% | 94.0% | 639 |
| 40 | `purple_blotch_blight` | 81.8% | 52.9% | 64.3% | 17 |
| 41 | `red_rot_stalk_rot` | 91.9% | 91.9% | 91.9% | 62 |
| 42 | `rice_blast` | 90.6% | 96.2% | 93.3% | 131 |
| 43 | `sclerotinia_stem_rot` | 65.2% | 55.6% | 60.0% | 27 |
| 44 | `sheath_blight` | 100.0% | 93.4% | 96.6% | 61 |
| 45 | `slug_snail_pest` | 92.5% | 89.5% | 91.0% | 124 |
| 46 | `smut_bunt` | 84.9% | 88.0% | 86.4% | 83 |
| 47 | `sooty_mold` | 94.3% | 98.0% | 96.2% | 102 |
| 48 | `spider_mites` | 92.6% | 90.8% | 91.7% | 359 |
| 49 | `stem_borer` | 92.0% | 96.9% | 94.4% | 191 |
| 50 | `thrips_pest` | 86.7% | 89.6% | 88.1% | 240 |
| 51 | `tungro_viral` | 79.5% | 85.7% | 82.5% | 77 |
| 52 | `white_rust` | 84.8% | 83.6% | 84.2% | 213 |
| 53 | `whitefly_vector` | 84.4% | 90.0% | 87.1% | 300 |
| 54 | `yellow_mosaic` | 91.5% | 93.0% | 92.2% | 115 |
