// AGROVISION — Complete REST API Client
const AgroAPI = {
  // Auth
  async signup(payload) {
    const res = await fetch("/api/auth/signup", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ detail: "Signup failed." }));
      throw new Error(err.detail || "Signup failed.");
    }
    return await res.json();
  },

  async login(phone) {
    const res = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ phone }),
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ detail: "Login failed." }));
      throw new Error(err.detail || "Login failed.");
    }
    return await res.json();
  },

  async getCurrentUser(phone) {
    const url = phone ? `/api/auth/me?phone=${encodeURIComponent(phone)}` : "/api/auth/me";
    const res = await fetch(url);
    if (!res.ok) return null;
    return await res.json();
  },

  // 104 Crops
  async getCrops() {
    const res = await fetch("/api/crops");
    if (!res.ok) throw new Error("Failed to load crops registry.");
    return await res.json();
  },

  async getCropDetails(cropName) {
    const res = await fetch(`/api/crops/${encodeURIComponent(cropName)}`);
    if (!res.ok) return null;
    return await res.json();
  },

  // Prediction & Diagnosis
  async predict(formData) {
    const response = await fetch("/api/predict", {
      method: "POST",
      body: formData,
    });
    if (!response.ok) {
      const err = await response.json().catch(() => ({ detail: "Network error occurred." }));
      throw new Error(err.detail || "Prediction request failed.");
    }
    return await response.json();
  },

  // Chat
  async chat(payload) {
    const response = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!response.ok) {
      throw new Error("Chat assistant failed to respond.");
    }
    return await response.json();
  },

  // Feedback
  async submitFeedback(payload) {
    const response = await fetch("/api/feedback", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!response.ok) {
      throw new Error("Feedback submission failed.");
    }
    return await response.json();
  },

  // Reports History
  async getReports() {
    const response = await fetch("/api/reports");
    if (!response.ok) {
      throw new Error("Failed to fetch reports.");
    }
    return await response.json();
  },

  // SMS Notifications
  async getSMSList() {
    const res = await fetch("/api/sms");
    if (!res.ok) return [];
    return await res.json();
  },

  async sendSMS(reportId, phoneNumber) {
    const res = await fetch("/api/sms/send", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ report_id: reportId, phone_number: phoneNumber }),
    });
    if (!res.ok) throw new Error("SMS delivery failed.");
    return await res.json();
  },

  // Farms
  async getFarms() {
    const res = await fetch("/api/farms");
    if (!res.ok) return [];
    return await res.json();
  },

  async registerFarm(payload) {
    const res = await fetch("/api/farms", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    if (!res.ok) throw new Error("Failed to register farm.");
    return await res.json();
  },

  // Geospatial Intelligence
  async getGeospatialFarms(params = {}) {
    const q = new URLSearchParams();
    if (params.state) q.set("state", params.state);
    if (params.district) q.set("district", params.district);
    if (params.risk_filter) q.set("risk_filter", params.risk_filter);
    if (params.crop) q.set("crop", params.crop);
    if (params.has_boundary !== undefined && params.has_boundary !== null) q.set("has_boundary", params.has_boundary);
    if (params.limit) q.set("limit", params.limit);
    const res = await fetch(`/api/geospatial/farms?${q.toString()}`);
    if (!res.ok) throw new Error("Failed to load GIS farm points.");
    return await res.json();
  },

  async getGeospatialSummary() {
    const res = await fetch("/api/geospatial/summary");
    if (!res.ok) throw new Error("Failed to load GIS summary.");
    return await res.json();
  },

  async getGeospatialLayers() {
    const res = await fetch("/api/geospatial/layers");
    if (!res.ok) throw new Error("Failed to load GIS layers status.");
    return await res.json();
  },

  async getNearestFarm(lat, lon) {
    const res = await fetch(`/api/geospatial/nearest?lat=${lat}&lon=${lon}`);
    if (!res.ok) return null;
    return await res.json();
  },

  // Predictive Analytics
  async getWeatherTrends(state = "West Bengal", year = "2026", crop = "") {
    let url = `/api/analytics/weather-trends?state=${encodeURIComponent(state)}&year=${encodeURIComponent(year)}`;
    if (crop) url += `&crop=${encodeURIComponent(crop)}`;
    const res = await fetch(url);
    if (!res.ok) throw new Error("Failed to load weather trends.");
    return await res.json();
  },

  async getMarketPrices(limit = 104) {
    const res = await fetch(`/api/analytics/market-prices?limit=${limit}`);
    if (!res.ok) return [];
    return await res.json();
  },

  async getWaterTable(state = null, limit = 50) {
    const url = state ? `/api/analytics/water-table?state=${encodeURIComponent(state)}&limit=${limit}` : `/api/analytics/water-table?limit=${limit}`;
    const res = await fetch(url);
    if (!res.ok) return [];
    return await res.json();
  },

  async simulateSporulation(temp_c, rh_pct, wet_hours = 8.0) {
    const res = await fetch(`/api/analytics/sporulation-sim?temp_c=${temp_c}&rh_pct=${rh_pct}&wet_hours=${wet_hours}`);
    if (!res.ok) throw new Error("Simulation failed.");
    return await res.json();
  },

  async getRiskSynthesis(params = {}) {
    const q = new URLSearchParams();
    if (params.crop) q.set("crop", params.crop);
    if (params.growth_stage) q.set("growth_stage", params.growth_stage);
    if (params.state) q.set("state", params.state);
    if (params.district) q.set("district", params.district);
    if (params.block) q.set("block", params.block);
    if (params.farm_id) q.set("farm_id", params.farm_id);
    if (params.year) q.set("year", params.year);
    const res = await fetch(`/api/analytics/risk-synthesis?${q.toString()}`);
    if (!res.ok) throw new Error("Failed to load risk synthesis.");
    return await res.json();
  },

  async getSoilIndicators(params = {}) {
    const q = new URLSearchParams();
    if (params.state) q.set("state", params.state);
    if (params.block) q.set("block", params.block);
    if (params.limit) q.set("limit", params.limit);
    const res = await fetch(`/api/analytics/soil-indicators?${q.toString()}`);
    if (!res.ok) return [];
    return await res.json();
  },
};

window.AgroAPI = AgroAPI;
