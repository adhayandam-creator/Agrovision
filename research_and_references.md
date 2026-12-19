# 📚 FUTURE AGRITECH — AGROVISION
## Research Foundation, Theoretical Grounding & Academic References

---

### Executive Overview
The **Future Agritech (AGROVISION)** architecture bridges fundamental physical thermodynamics, edge sensor telemetry, neural vision diagnostics, and agro-ecological bio-rational interventions. Every architectural decision is grounded in established, peer-reviewed scientific literature across agricultural engineering, plant pathology, computer science, and microclimate physics.

---

## 1. Thermodynamic Microclimate & Virtual Leaf Wetness Duration (LWD)

### Theoretical Foundation
Physical resistance leaf wetness sensors (printed circuit grids) suffer from high failure rates in field conditions due to chemical oxidation, mud splatters, and mineral fouling. AGROVISION replaces physical grids with first-principles thermodynamic models combining the **Magnus-Tetens boundary layer approximation** with dew point depression criteria.

* **Dew Point Depression Threshold ($DPD \le 2.0^\circ\text{C}$)**:
  Liquid film condensation and capillary dew formation on foliar surfaces occur when the boundary ambient temperature approaches dew point temperature.
* **Continuous LWD Integration**:
  $$\mathbb{I}_{\text{wet}}(t) = \begin{cases} 1 & \text{if } DPD(t) \le 2.0^\circ\text{C} \lor RH(t) \ge 88.0\% \\ 0 & \text{otherwise} \end{cases}$$

### Key References
1. **Rowlandson, T. L., et al. (2015)**. *Comparing methods for estimating leaf wetness duration in horticultural crops.* **Agricultural and Forest Meteorology**, 198, 14–24. [DOI: 10.1016/j.agrformet.2014.07.012]
   * *Project Application*: Validates using dry-bulb temperature and relative humidity depression as an accurate surrogate for foliar wetness without surface sensors.
2. **Sentelhas, P. C., Gillespie, T. J., & Santos, E. A. (2008)**. *Evaluation of operational methods for estimating leaf wetness duration in different crops and climates.* **International Journal of Biometeorology**, 52(4), 263–272.
   * *Project Application*: Grounds the boundary layer $RH \ge 88\%$ and $DPD \le 2^\circ\text{C}$ condensation threshold on sub-canopy foliage.
3. **Monteith, J. L., & Unsworth, M. H. (2013)**. *Principles of Environmental Physics: Plants, Animals, and the Atmosphere (4th ed.)*. Academic Press.
   * *Project Application*: Provides the microclimate boundary layer thermodynamic equations governing boundary layer heat and mass flux.

---

## 2. Pre-Symptomatic Plant Pathology & Fungal Degree-Hour Modeling

### Theoretical Foundation
Fungal pathogens (*Phytophthora infestans* / Late Blight, *Rhizoctonia solani* / Sheath Blight) require sustained liquid surface moisture and temperature intervals ($\theta_{\min} \le T \le \theta_{\max}$) to complete spore germination, germ tube elongation, and cuticular penetration. By tracking cumulative sporulation degree-hours, AGROVISION predicts outbreaks **48 to 72 hours before visible necrosis occurs**.

### Key References
4. **Wallin, J. R. (1962)**. *Summary of recent progress in predicting late blight of potato.* **American Potato Journal**, 39(8), 306–312.
   * *Project Application*: Established the empirical temperature-moisture severity value system adapted for the AGROVISION Degree-Hour Spore Germination Index ($SGI$).
5. **Krause, R. A., Massie, L. B., & Hyre, R. A. (1975)**. *BLITECAST: A computerized forecast of potato late blight.* **Plant Disease Reporter**, 59(2), 95–98.
   * *Project Application*: Proves the viability of algorithmic degree-hour accumulation for preemptive fungal spray scheduling.
6. **Savary, S., Willocquet, L., Pethybridge, S. J., Esker, P., McRoberts, N., & Nelson, A. (2019)**. *The global burden of pathogens and pests on major food crops.* **Nature Ecology & Evolution**, 3(3), 430–439. [DOI: 10.1038/s41559-018-0793-y]
   * *Project Application*: Quantifies crop yield losses (20–40% globally in rice, wheat, and potato), directly defining AGROVISION's target impact metrics.

---

## 3. Computer Vision, Neural Networks & Biometric Filtering

### Theoretical Foundation
High-precision disease detection in rural conditions requires models that are computationally lightweight for edge execution yet robust against variable sunlight, camera blur, and complex crop canopies. AGROVISION utilizes **MobileNetV2** (Inverted Residuals & Linear Bottlenecks), fine-tuned on **69,600 field images** across 12 balanced classes, preceded by deterministic biological guards.

### Key References
7. **Sandler, M., Howard, A., Zhu, M., Zhmoginov, A., & Chen, L. C. (2018)**. *MobileNetV2: Inverted Residuals and Linear Bottlenecks.* **IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR)**, 4510–4520.
   * *Project Application*: Selected for edge deployment on Raspberry Pi / mobile nodes due to low FLOP count (300M) and sub-10 MB model footprint (`pest_vision_model.keras`).
8. **Akyon, F. C., Altinuc, S. O., & Temizel, A. (2022)**. *Slicing Aided Hyper Inference and Fine-tuning for Small Object Detection.* **IEEE International Conference on Image Processing (ICIP)**, 966–970.
   * *Project Application*: Grounds the SAHI sliding-window inference used in AGROVISION to identify microscopic fungal pustules and aphids without downsampling high-res field photos.
9. **Viola, P., & Jones, M. (2001)**. *Rapid object detection using a boosted cascade of simple features.* **IEEE/CVF Conference on Computer Vision and Pattern Recognition (CVPR)**, 1, 511–518.
   * *Project Application*: Forms the foundation of the multi-cascade pre-inference filter (`haarcascade_frontalface`, `upperbody`, `profile`, `eye`) that eliminates human selfies and skin from being misdiagnosed as crop necrosis.
10. **Hughes, D., & Salathé, M. (2015)**. *An open access repository of images on plant health to enable the development of mobile disease diagnostics.* **arXiv preprint arXiv:1511.08060 (PlantVillage)**.
    * *Project Application*: Serves as baseline benchmark dataset for plant disease image validation alongside regional field-collected samples.

---

## 4. Edge Computing, IoT Telemetry & Sensor Drift Filtering

### Theoretical Foundation
In-field soil sensors operating in rural soils experience analog noise, ground loops, and electrolyte drift from fertilizer shocks. AGROVISION applies a **1D Discrete Kalman Filter** on the edge node to produce smooth, true-state telemetry, coupled with an offline FIFO queue to survive intermittent rural connectivity.

### Key References
11. **Kalman, R. E. (1960)**. *A New Approach to Linear Filtering and Prediction Problems.* **Journal of Basic Engineering**, 82(1), 35–45.
    * *Project Application*: Supplies the recursive state-estimation equations ($\hat{x}_{k|k} = \hat{x}_{k|k-1} + K_k (z_k - \hat{x}_{k|k-1})$) implemented on the edge node to eliminate sensor noise.
12. **Ray, P. P. (2017)**. *Internet of Things for smart agriculture: Technologies, practices and future direction.* **Journal of Ambient Intelligence and Smart Environments**, 9(4), 395–420.
    * *Project Application*: Provides architectural blueprints for RS-485 Modbus telemetry, low-power edge microcontrollers, and multi-tier IoT fog networks in agriculture.
13. **Vasisht, D., et al. (2017)**. *FarmBeats: An IoT Platform for Data-Driven Agriculture.* **14th USENIX Symposium on Networked Systems Design and Implementation (NSDI 17)**, 515–529.
    * *Project Application*: Validates duty-cycled edge telemetry, offline local buffering, and sparse gateway synchronization in harsh rural environments.

---

## 5. Human-in-the-Loop (HITL) & Integrated Pest Management (Bio-IPM)

### Theoretical Foundation
Autonomous AI diagnostics can suffer from hallucination or ambiguity under extreme edge cases (e.g., co-infections, nutrient chlorosis combined with viral stunting). AGROVISION couples model inference with a **15-Minute Human-in-the-Loop Triage SLA** that escalates low-confidence cases to university agronomists, followed by bio-rational interventions instead of chemical dumping.

### Key References
14. **Amershi, S., et al. (2014)**. *Power to the people: The role of humans in interactive machine learning.* **AI Magazine**, 35(4), 105–120.
    * *Project Application*: Grounds the fallback mechanism routing diagnostic confidences below 60% to certified agronomic experts.
15. **Food and Agriculture Organization (FAO) (2020)**. *The International Code of Conduct on Pesticide Management: Guidance on Integrated Pest Management.* **United Nations FAO & WHO**, Rome.
    * *Project Application*: Defines the ecological hierarchy prioritizing bio-rational inputs (neem azadirachtin, *Trichoderma*, pheromone traps) before recommending chemical intervention.
16. **Indian Council of Agricultural Research (ICAR) (2022)**. *Handbook of Agriculture (6th ed.)*. Directorate of Knowledge Management in Agriculture, New Delhi.
    * *Project Application*: Supplies the crop feasibility and agrochemical threshold standards used in AGROVISION's soil chemistry feasibility engine.
