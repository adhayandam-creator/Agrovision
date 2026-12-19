/**
 * FUTURE AGRITECH — 3D Digital Twin Canopy & Field Simulator (Three.js)
 * Colors: #C0C78C (Sage), #A6B37D (Olive), #FEFAE0 (Cream), #B99470 (Earth)
 */
(function() {
  let scene, camera, renderer, animId;
  let stalkMeshGroup, sensorNodes = [];
  let isDragging = false, prevMousePos = { x: 0, y: 0 };
  let rotationVelocity = { x: 0, y: 0.002 };

  function initAgri3D() {
    const container = document.getElementById("agriDigitalTwinCanvas");
    if (!container || typeof THREE === "undefined") return;

    // Clear previous canvas if any
    container.innerHTML = "";

    const width = container.clientWidth || 600;
    const height = container.clientHeight || 270;

    // Scene
    scene = new THREE.Scene();
    scene.background = new THREE.Color("#FCFAF2");
    scene.fog = new THREE.FogExp2("#FCFAF2", 0.035);

    // Camera
    camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 100);
    camera.position.set(0, 5, 9);
    camera.lookAt(0, 0.5, 0);

    // Lights
    const ambientLight = new THREE.AmbientLight(0xFEFAE0, 1.2);
    scene.add(ambientLight);

    const dirLight = new THREE.DirectionalLight(0xFFFFFF, 1.1);
    dirLight.position.set(5, 12, 7);
    scene.add(dirLight);

    const fillLight = new THREE.DirectionalLight(0xA6B37D, 0.6);
    fillLight.position.set(-5, 6, -5);
    scene.add(fillLight);

    // Terrain Ground Mesh (Earth Brown & Cream)
    const groundGeo = new THREE.PlaneGeometry(16, 16, 24, 24);
    const groundMat = new THREE.MeshStandardMaterial({
      color: 0xE8E0C5,
      roughness: 0.9,
      metalness: 0.1,
    });
    const ground = new THREE.Mesh(groundGeo, groundMat);
    ground.rotation.x = -Math.PI / 2;
    ground.position.y = -0.05;
    scene.add(ground);

    // Subtle Soil Beds Grid in Earth Brown (#B99470)
    const gridHelper = new THREE.GridHelper(14, 14, 0xB99470, 0xDFD8BE);
    gridHelper.position.y = 0.01;
    scene.add(gridHelper);

    // Crop Rows (Stylized Stalks & Leaves in Olive #A6B37D & Sage #C0C78C)
    stalkMeshGroup = new THREE.Group();
    const stalkGeo = new THREE.CylinderGeometry(0.02, 0.035, 1.1, 5);
    const stalkMat = new THREE.MeshStandardMaterial({
      color: 0x8F9D65,
      roughness: 0.6,
    });
    const leafGeo = new THREE.ConeGeometry(0.12, 0.45, 4);
    const leafMat = new THREE.MeshStandardMaterial({
      color: 0xC0C78C,
      roughness: 0.5,
    });

    const rows = 7;
    const plantsPerRow = 14;
    for (let r = 0; r < rows; r++) {
      const z = (r - rows / 2) * 1.5;
      for (let p = 0; p < plantsPerRow; p++) {
        const x = (p - plantsPerRow / 2) * 0.9 + (Math.random() - 0.5) * 0.15;
        const stalk = new THREE.Mesh(stalkGeo, stalkMat);
        stalk.position.set(x, 0.55, z);

        // Add 2-3 leaf nodes per stalk
        const leaf1 = new THREE.Mesh(leafGeo, leafMat);
        leaf1.position.set(0, 0.25, 0.08);
        leaf1.rotation.x = 0.45;
        stalk.add(leaf1);

        const leaf2 = new THREE.Mesh(leafGeo, leafMat);
        leaf2.position.set(0, 0.4, -0.08);
        leaf2.rotation.x = -0.45;
        stalk.add(leaf2);

        stalk.userData = {
          baseX: x,
          baseZ: z,
          phase: Math.random() * Math.PI * 2,
        };
        stalkMeshGroup.add(stalk);
      }
    }
    scene.add(stalkMeshGroup);

    // Interactive IoT Telemetry Sensor Beacons
    sensorNodes = [];
    const sensorsData = [
      { name: "Root-Zone Probe #1", type: "Soil N-P-K & Moisture", val: "Moisture: 48.2% • pH 6.7", x: -2.5, z: 0.5, color: 0xA6B37D },
      { name: "Canopy Vision Node", type: "Multispectral Health", val: "Health: 88/100 (Optimal)", x: 1.8, z: -1.2, color: 0xC0C78C },
      { name: "Microclimate Mast", type: "Temp / Spore Risk", val: "24.5°C • SGI 4.2 Low", x: 0.2, z: 2.2, color: 0xB99470 },
    ];

    sensorsData.forEach((sd) => {
      const nodeGroup = new THREE.Group();
      nodeGroup.position.set(sd.x, 0, sd.z);

      // Mast pole
      const mastGeo = new THREE.CylinderGeometry(0.03, 0.03, 1.8, 6);
      const mastMat = new THREE.MeshStandardMaterial({ color: 0x4D533C });
      const mast = new THREE.Mesh(mastGeo, mastMat);
      mast.position.y = 0.9;
      nodeGroup.add(mast);

      // Glowing Beacon Sphere
      const sphereGeo = new THREE.SphereGeometry(0.18, 16, 16);
      const sphereMat = new THREE.MeshStandardMaterial({
        color: sd.color,
        emissive: sd.color,
        emissiveIntensity: 0.6,
        roughness: 0.2,
      });
      const sphere = new THREE.Mesh(sphereGeo, sphereMat);
      sphere.position.y = 1.85;
      nodeGroup.add(sphere);

      // Pulse Ring
      const ringGeo = new THREE.RingGeometry(0.22, 0.35, 18);
      const ringMat = new THREE.MeshBasicMaterial({
        color: sd.color,
        side: THREE.DoubleSide,
        transparent: true,
        opacity: 0.7,
      });
      const ring = new THREE.Mesh(ringGeo, ringMat);
      ring.rotation.x = -Math.PI / 2;
      ring.position.y = 1.85;
      nodeGroup.add(ring);

      nodeGroup.userData = { ...sd, ring, sphere, baseScale: 1 };
      scene.add(nodeGroup);
      sensorNodes.push(nodeGroup);
    });

    // Renderer
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    renderer.setSize(width, height);
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    container.appendChild(renderer.domElement);

    // Mouse / Touch Drag Orbit
    container.addEventListener("mousedown", (e) => {
      isDragging = true;
      prevMousePos = { x: e.clientX, y: e.clientY };
    });
    window.addEventListener("mouseup", () => {
      isDragging = false;
    });
    window.addEventListener("mousemove", (e) => {
      if (!isDragging) return;
      const deltaX = e.clientX - prevMousePos.x;
      const deltaY = e.clientY - prevMousePos.y;
      stalkMeshGroup.rotation.y += deltaX * 0.005;
      scene.children.forEach(c => {
        if (c.isGroup && c !== stalkMeshGroup) c.rotation.y += deltaX * 0.005;
      });
      prevMousePos = { x: e.clientX, y: e.clientY };
    });

    // Touch support
    container.addEventListener("touchstart", (e) => {
      if (e.touches.length === 1) {
        isDragging = true;
        prevMousePos = { x: e.touches[0].clientX, y: e.touches[0].clientY };
      }
    });
    window.addEventListener("touchend", () => { isDragging = false; });
    window.addEventListener("touchmove", (e) => {
      if (!isDragging || e.touches.length !== 1) return;
      const deltaX = e.touches[0].clientX - prevMousePos.x;
      stalkMeshGroup.rotation.y += deltaX * 0.006;
      prevMousePos = { x: e.touches[0].clientX, y: e.touches[0].clientY };
    });

    // Handle Resize
    window.addEventListener("resize", onWindowResize);

    // Start Animation Loop
    animate();
  }

  function onWindowResize() {
    const container = document.getElementById("agriDigitalTwinCanvas");
    if (!container || !renderer || !camera) return;
    const width = container.clientWidth;
    const height = container.clientHeight || 270;
    camera.aspect = width / height;
    camera.updateProjectionMatrix();
    renderer.setSize(width, height);
  }

  let clock = 0;
  function animate() {
    animId = requestAnimationFrame(animate);
    clock += 0.025;

    // Wind animation on crops
    if (stalkMeshGroup) {
      stalkMeshGroup.children.forEach((stalk) => {
        const sway = Math.sin(clock * 1.5 + stalk.userData.phase) * 0.05;
        stalk.rotation.z = sway;
      });
      // Slow gentle auto-drift when not interacting
      if (!isDragging) {
        stalkMeshGroup.rotation.y += 0.001;
      }
    }

    // Pulse sensor rings
    sensorNodes.forEach((node) => {
      const scale = 1 + Math.sin(clock * 3) * 0.25;
      node.userData.ring.scale.set(scale, scale, scale);
      node.userData.ring.material.opacity = 0.8 - (scale - 1) * 2;
    });

    if (renderer && scene && camera) {
      renderer.render(scene, camera);
    }
  }

  // Export to global scope
  window.initAgri3D = initAgri3D;

  window.addEventListener("hashchange", () => {
    if (window.location.hash === "#dashboard" || !window.location.hash) {
      setTimeout(() => {
        if (!renderer) initAgri3D();
        else onWindowResize();
      }, 120);
    }
  });

  // Auto-init when DOM is ready
  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => {
      setTimeout(initAgri3D, 200);
    });
  } else {
    setTimeout(initAgri3D, 200);
  }
})();
