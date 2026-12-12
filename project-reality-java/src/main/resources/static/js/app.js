// Project Reality — extreme cinematic motion, smooth like water (GPU transform/opacity)
(function () {
  var reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  // Film boot intro, once per session
  var boot = document.getElementById("bootSplash");
  if (boot) {
    var seen = false;
    try { seen = sessionStorage.getItem("pr-boot") === "1"; } catch (e) {}
    if (seen || reduced) {
      boot.classList.add("skip");
    } else {
      try { sessionStorage.setItem("pr-boot", "1"); } catch (e) {}
      setTimeout(function () { boot.classList.add("done"); }, 2100);
      setTimeout(function () { boot.classList.add("skip"); }, 3300);
      boot.addEventListener("click", function () { boot.classList.add("done"); });
    }
  }

  // Cursor glow trailing the mouse (lerped, desktop only)
  var glow = document.getElementById("cursorGlow");
  if (glow && !reduced && window.matchMedia("(pointer:fine)").matches) {
    var gx = innerWidth / 2, gy = innerHeight / 2, tx = gx, ty = gy, shown = false;
    addEventListener("pointermove", function (e) {
      tx = e.clientX; ty = e.clientY;
      if (!shown) { glow.style.opacity = "1"; shown = true; }
    }, { passive: true });
    (function loop() {
      gx += (tx - gx) * 0.08; gy += (ty - gy) * 0.08;
      glow.style.transform = "translate(" + (gx - 260) + "px," + (gy - 260) + "px)";
      requestAnimationFrame(loop);
    })();
  }

  // Scroll dolly-zoom reveals
  var revealEls = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window && !reduced) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (e.isIntersecting) { e.target.classList.add("in"); io.unobserve(e.target); }
      });
    }, { threshold: 0.1, rootMargin: "0px 0px -6% 0px" });
    revealEls.forEach(function (el) { io.observe(el); });
  } else {
    revealEls.forEach(function (el) { el.classList.add("in"); });
  }

  // Animated progress bars (when visible)
  var bars = document.querySelectorAll(".bar > i[data-width]");
  function fillBar(bar) {
    var w = Math.max(0, Math.min(100, parseFloat(bar.dataset.width) || 0));
    requestAnimationFrame(function () { bar.style.width = w + "%"; });
  }
  if ("IntersectionObserver" in window && !reduced) {
    var bio = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (e.isIntersecting) { fillBar(e.target); bio.unobserve(e.target); }
      });
    }, { threshold: 0.3 });
    bars.forEach(function (b) { bio.observe(b); });
  } else { bars.forEach(fillBar); }

  // Count-up numbers with clamped easing
  document.querySelectorAll("[data-count]").forEach(function (el) {
    var target = parseFloat(el.dataset.count);
    if (isNaN(target)) return;
    if (reduced) { el.textContent = Math.round(target).toLocaleString("en-US"); return; }
    var start = null, dur = 1700;
    function tick(ts) {
      if (!start) start = ts;
      var p = Math.max(0, Math.min(1, (ts - start) / dur));
      var eased = 1 - Math.pow(1 - p, 4);
      el.textContent = Math.round(target * eased).toLocaleString("en-US");
      if (p < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  });

  // 3D pointer tilt: project cards + hero map stage parallax
  if (!reduced && window.matchMedia("(pointer:fine)").matches) {
    document.querySelectorAll(".card, .map-tilt").forEach(function (el) {
      var raf = null;
      el.addEventListener("pointermove", function (e) {
        var r = el.getBoundingClientRect();
        var px = (e.clientX - r.left) / r.width - 0.5;
        var py = (e.clientY - r.top) / r.height - 0.5;
        var max = el.classList.contains("map-tilt") ? 5 : 7;
        if (raf) cancelAnimationFrame(raf);
        raf = requestAnimationFrame(function () {
          el.style.transform = "perspective(1100px) rotateY(" + (px * max) + "deg) rotateX("
            + (-py * max) + "deg) translateY(-4px)";
        });
      });
      el.addEventListener("pointerleave", function () {
        el.style.transition = "transform .7s cubic-bezier(.2,.8,.2,1)";
        el.style.transform = "";
        setTimeout(function () { el.style.transition = ""; }, 720);
      });
    });
  }

  // Tabs with glide transitions (project detail)
  var tabBtns = document.querySelectorAll(".tabs button[data-tab]");
  if (tabBtns.length) {
    tabBtns.forEach(function (btn) {
      btn.addEventListener("click", function () {
        tabBtns.forEach(function (b) { b.classList.toggle("active", b === btn); });
        document.querySelectorAll(".tab-panel").forEach(function (panel) {
          panel.classList.toggle("active", panel.id === "tab-" + btn.dataset.tab);
        });
        // re-fill bars inside the newly shown panel
        document.querySelectorAll("#tab-" + btn.dataset.tab + " .bar > i[data-width]")
          .forEach(fillBar);
      });
    });
  }

  // Copy tracking ID
  var copyBtn = document.getElementById("copyTracking");
  if (copyBtn) {
    copyBtn.addEventListener("click", function () {
      var id = document.getElementById("trackingIdText").textContent.trim();
      function done() { copyBtn.textContent = "Copied — the tracking ID is on your clipboard"; }
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(id).then(done).catch(fallback);
      } else { fallback(); }
      function fallback() {
        var ta = document.createElement("textarea");
        ta.value = id; document.body.appendChild(ta); ta.select();
        try { document.execCommand("copy"); done(); }
        catch (e) { copyBtn.textContent = "Select the ID above and copy it manually"; }
        document.body.removeChild(ta);
      }
    });
  }
})();
