/**
 * FUTURE AGRITECH — React Ag-Intelligence Action & Telemetry Hub
 * Built with React 18 UMD.
 * Palette: #C0C78C, #A6B37D, #FEFAE0, #B99470
 */
(function() {
  if (typeof React === "undefined" || typeof ReactDOM === "undefined") {
    console.warn("React or ReactDOM not loaded.");
    return;
  }

  const { useState, useEffect } = React;
  const e = React.createElement;

  function AgriIntelligenceHub() {
    const [filter, setFilter] = useState("all");
    const [tasks, setTasks] = useState([
      {
        id: "task1",
        title: "Morning Foliar Spray Window",
        category: "spray",
        time: "06:30 AM – 10:00 AM",
        desc: "Optimal ambient RH (78%) and low wind (3.2 km/h). Apply bio-fungicide or neem oil preventative spray.",
        completed: true,
        priority: "High",
        badgeColor: "#A6B37D",
      },
      {
        id: "task2",
        title: "Pest Scouting: Aphid & Armyworm",
        category: "scouting",
        time: "11:30 AM – 01:00 PM",
        desc: "Inspect 20 random flag leaves in Quadrant 2. Flag any honeydew exudate or yellowing patches.",
        completed: false,
        priority: "Medium",
        badgeColor: "#B99470",
      },
      {
        id: "task3",
        title: "Sub-surface Moisture Sensor Audit",
        category: "irrigation",
        time: "03:00 PM – 04:30 PM",
        desc: "Current moisture holding at 48.2%. Confirm root turgidity before scheduling night drip cycle.",
        completed: false,
        priority: "Normal",
        badgeColor: "#C0C78C",
      },
      {
        id: "task4",
        title: "Stage Day 42 Nutrition Verification",
        category: "nutrition",
        time: "05:00 PM – 06:00 PM",
        desc: "Flag leaf emergence in 6 days. Prepare foliar potassium & zinc supplement formulation.",
        completed: false,
        priority: "Normal",
        badgeColor: "#A6B37D",
      },
    ]);

    const toggleTask = (id) => {
      setTasks((prev) =>
        prev.map((t) => (t.id === id ? { ...t, completed: !t.completed } : t))
      );
    };

    const completedCount = tasks.filter((t) => t.completed).length;
    const progressPercent = Math.round((completedCount / tasks.length) * 100);

    const filteredTasks = tasks.filter((t) => {
      if (filter === "all") return true;
      return t.category === filter;
    });

    // Circular SVG Progress calculation
    const radius = 28;
    const circumference = 2 * Math.PI * radius;
    const strokeDashoffset = circumference - (progressPercent / 100) * circumference;

    return e(
      "div",
      { className: "space-y-4" },
      // Header with Filter Pills and Circular Meter
      e(
        "div",
        { className: "flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-[#E5E0C4]" },
        e(
          "div",
          null,
          e("h3", { className: "text-sm sm:text-base font-bold text-[#282D1D] flex items-center gap-2" },
            e("span", { className: "w-2.5 h-2.5 rounded-full bg-[#A6B37D]" }),
            "Today's Agronomic Action Plan"
          ),
          e("p", { className: "text-xs text-[#747A64] mt-0.5" },
            "AI-prioritized daily agronomic interventions based on real-time microclimate."
          )
        ),
        // Mini Circular Progress Ring
        e(
          "div",
          { className: "flex items-center gap-2.5 bg-[#FCFAF2] px-3 py-1.5 rounded-xl border border-[#E5E0C4]" },
          e(
            "svg",
            { width: 36, height: 36, viewBox: "0 0 72 72", className: "transform -rotate-90" },
            e("circle", { cx: 36, cy: 36, r: radius, stroke: "#EFEBD4", strokeWidth: 6, fill: "none" }),
            e("circle", {
              cx: 36,
              cy: 36,
              r: radius,
              stroke: "#A6B37D",
              strokeWidth: 6,
              fill: "none",
              strokeDasharray: circumference,
              strokeDashoffset: strokeDashoffset,
              strokeLinecap: "round",
              style: { transition: "stroke-dashoffset 0.5s ease" },
            })
          ),
          e(
            "div",
            null,
            e("div", { className: "text-xs font-bold text-[#282D1D]" }, `${progressPercent}% Completed`),
            e("div", { className: "text-[10px] text-[#747A64]" }, `${completedCount} of ${tasks.length} actions`)
          )
        )
      ),

      // Filter tabs
      e(
        "div",
        { className: "flex flex-wrap items-center gap-1.5" },
        [
          { key: "all", label: "All Tasks" },
          { key: "spray", label: "Sprays" },
          { key: "scouting", label: "Pest Scouting" },
          { key: "irrigation", label: "Irrigation" },
          { key: "nutrition", label: "Nutrition" },
        ].map((tab) =>
          e(
            "button",
            {
              key: tab.key,
              type: "button",
              onClick: () => setFilter(tab.key),
              className: `px-3 py-1 text-xs font-semibold rounded-lg transition ${
                filter === tab.key
                  ? "bg-[#A6B37D] text-white shadow-xs"
                  : "bg-white text-[#4D533C] border border-[#E5E0C4] hover:bg-[#F6F3DF]"
              }`,
            },
            tab.label
          )
        )
      ),

      // Task Items List
      e(
        "div",
        { className: "space-y-2.5" },
        filteredTasks.map((t) =>
          e(
            "div",
            {
              key: t.id,
              onClick: () => toggleTask(t.id),
              className: `p-3.5 rounded-xl border cursor-pointer transition flex items-start gap-3.5 ${
                t.completed
                  ? "bg-[#F3F6E8]/70 border-[#C8D3A3]"
                  : "bg-white border-[#E5E0C4] hover:border-[#A6B37D] hover:shadow-xs"
              }`,
            },
            // Custom Styled Checkbox
            e(
              "div",
              {
                className: `w-5 h-5 rounded-md flex items-center justify-center shrink-0 mt-0.5 border transition ${
                  t.completed
                    ? "bg-[#A6B37D] border-[#A6B37D] text-white"
                    : "border-[#CEC7A2] bg-white hover:border-[#A6B37D]"
                }`,
              },
              t.completed &&
                e(
                  "svg",
                  { className: "w-3.5 h-3.5", fill: "none", stroke: "currentColor", viewBox: "0 0 24 24" },
                  e("path", { strokeLinecap: "round", strokeLinejoin: "round", strokeWidth: 3, d: "M5 13l4 4L19 7" })
                )
            ),
            // Task Content
            e(
              "div",
              { className: "flex-1 min-w-0" },
              e(
                "div",
                { className: "flex items-center justify-between gap-2" },
                e(
                  "span",
                  {
                    className: `text-xs font-bold leading-tight ${
                      t.completed ? "line-through text-[#747A64]" : "text-[#282D1D]"
                    }`,
                  },
                  t.title
                ),
                e(
                  "span",
                  {
                    className: "text-[10px] font-bold px-2 py-0.5 rounded-full",
                    style: { backgroundColor: "#FEFAE0", color: "#4D533C", border: "1px solid #E5E0C4" },
                  },
                  t.time
                )
              ),
              e(
                "p",
                { className: "text-xs text-[#747A64] mt-1 leading-relaxed" },
                t.desc
              )
            )
          )
        )
      )
    );
  }

  function mountReactHub() {
    const rootEl = document.getElementById("reactAgriHubRoot");
    if (!rootEl) return;
    const root = ReactDOM.createRoot(rootEl);
    root.render(e(AgriIntelligenceHub));
  }

  window.mountReactHub = mountReactHub;

  window.addEventListener("hashchange", () => {
    if (window.location.hash === "#dashboard" || !window.location.hash) {
      setTimeout(mountReactHub, 120);
    }
  });

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", mountReactHub);
  } else {
    mountReactHub();
  }
})();
