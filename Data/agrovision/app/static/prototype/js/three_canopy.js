/**
 * FUTURE AGRITECH PROTOTYPE — 3D Digital Twin Engine (Three.js)
 * Option A Crisp Modern Botanical: #F8F7F5, #F3F5F0, #DCE2D5, #5E7F47, #88A76E, #3E4F47, #C98842, #252525
 */
window.initPrototypeThree = function(containerId) {
  const container = document.getElementById(containerId);
  if (!container || typeof THREE === "undefined") return null;

  // Clear previous canvas
  container.innerHTML = "";

  const width = container.clientWidth || 500;
  const height = container.clientHeight || 240;

  // Scene
  const scene = new THREE.Scene();
  scene.background = new THREE.Color("#F8F7F5");
  scene.fog = new THREE.FogExp2("#F8F7F5", 0.035);

  // Camera
  const camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 100);
  camera.position.set(0, 4.5, 8.5);
  camera.lookAt(0, 0.4, 0);

  // Lights
  const ambientLight = new THREE.AmbientLight(0xF8F7F5, 1.3);
  scene.add(ambientLight);

  const sunLight = new THREE.DirectionalLight(0xFFFFFF, 1.1);
  sunLight.position.set(6, 12, 7);
  scene.add(sunLight);

  const oliveLight = new THREE.DirectionalLight(0x5E7F47, 0.55);
  oliveLight.position.set(-6, 6, -5);
  scene.add(oliveLight);

  // Soil Ground
  const groundGeo = new THREE.PlaneGeometry(16, 16, 16, 16);
  const groundMat = new THREE.MeshStandardMaterial({
    color: 0xF3F5F0,
    roughness: 0.9,
    metalness: 0.1,
  });
  const ground = new THREE.Mesh(groundGeo, groundMat);
  ground.rotation.x = -Math.PI / 2;
  scene.add(ground);

  // Subtle Soil Grid in Warm Amber (#C98842)
  const grid = new THREE.GridHelper(14, 14, 0xC98842, 0xDCE2D5);
  grid.position.y = 0.01;
  scene.add(grid);

  // Procedural Crop Stalks (Wheat rows in Lush Leaf & Sage Green)
  const stalkGroup = new THREE.Group();
  const stalkGeo = new THREE.CylinderGeometry(0.02, 0.035, 1.0, 5);
  const stalkMat = new THREE.MeshStandardMaterial({ color: 0x5E7F47, roughness: 0.6 });
  const leafGeo = new THREE.ConeGeometry(0.12, 0.4, 4);
  const leafMat = new THREE.MeshStandardMaterial({ color: 0x88A76E, roughness: 0.5 });

  const rows = 6;
  const perRow = 12;
  for (let r = 0; r < rows; r++) {
    const z = (r - rows / 2) * 1.6;
    for (let c = 0; c < perRow; c++) {
      const x = (c - perRow / 2) * 1.0 + (Math.random() - 0.5) * 0.15;
      const stalk = new THREE.Mesh(stalkGeo, stalkMat);
      stalk.position.set(x, 0.5, z);

      const leaf1 = new THREE.Mesh(leafGeo, leafMat);
      leaf1.position.set(0, 0.25, 0.07);
      leaf1.rotation.x = 0.45;
      stalk.add(leaf1);

      const leaf2 = new THREE.Mesh(leafGeo, leafMat);
      leaf2.position.set(0, 0.38, -0.07);
      leaf2.rotation.x = -0.45;
      stalk.add(leaf2);

      stalk.userData = { baseX: x, baseZ: z, phase: Math.random() * Math.PI * 2 };
      stalkGroup.add(stalk);
    }
  }
  scene.add(stalkGroup);

  // IoT Sensor Telemetry Masts
  const sensors = [
    { name: "Root Sensor #1", val: "Moisture: 48.2%", x: -2.2, z: 0.5, color: 0xA6B37D },
    { name: "Canopy Vision Mast", val: "Health: 88/100", x: 1.8, z: -1.2, color: 0xC0C78C },
    { name: "Weather Station", val: "24.5°C • SGI 4.2", x: 0.2, z: 2.0, color: 0xB99470 },
  ];

  const sensorRings = [];
  sensors.forEach((s) => {
    const mast = new THREE.Mesh(
      new THREE.CylinderGeometry(0.03, 0.03, 1.7, 6),
      new THREE.MeshStandardMaterial({ color: 0x4D533C })
    );
    mast.position.set(s.x, 0.85, s.z);
    scene.add(mast);

    const beacon = new THREE.Mesh(
      new THREE.SphereGeometry(0.16, 16, 16),
      new THREE.MeshStandardMaterial({ color: s.color, emissive: s.color, emissiveIntensity: 0.6 })
    );
    beacon.position.set(s.x, 1.7, s.z);
    scene.add(beacon);

    const ring = new THREE.Mesh(
      new THREE.RingGeometry(0.2, 0.32, 16),
      new THREE.MeshBasicMaterial({ color: s.color, side: THREE.DoubleSide, transparent: true, opacity: 0.7 })
    );
    ring.rotation.x = -Math.PI / 2;
    ring.position.set(s.x, 1.7, s.z);
    scene.add(ring);
    sensorRings.push(ring);
  });

  // Renderer (with safe WebGL fallback)
  let renderer;
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    container.appendChild(renderer.domElement);
  } catch (err) {
    console.warn("WebGL not supported or disabled:", err);
    container.innerHTML = `
      <div style="display:flex;height:100%;align-items:center;justify-content:center;background:#F3F5F0;color:#646E62;font-size:12px;font-weight:600;padding:12px;text-align:center;">
        <div>
          <div style="font-size:24px;margin-bottom:6px;">🌾</div>
          <div>Digital Twin 3D View</div>
          <div style="font-size:10px;color:#5E7F47;margin-top:2px;">(Hardware acceleration recommended)</div>
        </div>
      </div>
    `;
    return null;
  }

  // Mouse / Touch Interaction
  let isDragging = false, prevMouse = { x: 0, y: 0 };
  container.addEventListener("mousedown", (e) => {
    isDragging = true;
    prevMouse = { x: e.clientX, y: e.clientY };
  });
  window.addEventListener("mouseup", () => { isDragging = false; });
  window.addEventListener("mousemove", (e) => {
    if (!isDragging) return;
    const dx = e.clientX - prevMouse.x;
    stalkGroup.rotation.y += dx * 0.006;
    prevMouse = { x: e.clientX, y: e.clientY };
  });

  // Animation Loop
  let clock = 0;
  let reqId;
  function animate() {
    reqId = requestAnimationFrame(animate);
    clock += 0.025;

    // Sway stalks in breeze
    stalkGroup.children.forEach((stalk) => {
      stalk.rotation.z = Math.sin(clock * 1.5 + stalk.userData.phase) * 0.04;
    });

    if (!isDragging) {
      stalkGroup.rotation.y += 0.001;
    }

    // Pulse sensor rings
    sensorRings.forEach((ring) => {
      const scale = 1 + Math.sin(clock * 3) * 0.25;
      ring.scale.set(scale, scale, scale);
      ring.material.opacity = 0.8 - (scale - 1) * 2;
    });

    renderer.render(scene, camera);
  }
  animate();

  // Resize Handler
  const handleResize = () => {
    if (!container || !renderer || !camera) return;
    const w = container.clientWidth;
    const h = container.clientHeight || 240;
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h);
  };
  window.addEventListener("resize", handleResize);

  return {
    destroy: () => {
      cancelAnimationFrame(reqId);
      window.removeEventListener("resize", handleResize);
      renderer.dispose();
      if (container.contains(renderer.domElement)) {
        container.removeChild(renderer.domElement);
      }
    }
  };
};
