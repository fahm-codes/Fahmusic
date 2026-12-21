/* Fahmusic — Spotify-style English Mobile Preview */
(() => {
  "use strict";

  const STORAGE_KEYS = {
    playlists: "fahmusic_playlists_v1",
    liked: "fahmusic_liked_v1",
    recent: "fahmusic_recent_v1",
    messages: "fahmusic_messages_v1",
    apiBase: "fahmusic_api_base",
    settings: "fahmusic_settings_v1",
  };

  const BROWSE_CATEGORIES = [
    ["Bangla Hits", "#E8115B"],
    ["Band & Rock", "#148A08"],
    ["Rabindra", "#8D67AB"],
    ["Nazrul Geeti", "#BC5900"],
    ["Lo-Fi Chill", "#509BF5"],
    ["Hindi Hits", "#DC148C"],
    ["Audiobooks", "#0284C7"],
    ["Islamic", "#477D95"],
  ];

  const THEMES = [
    { id: "coral-sunset", name: "Coral Sunset", desc: "Warm coral & peach glow", swatch: "linear-gradient(135deg,#f43f5e,#ff6b6b,#ff9e68)", meta: "#0b0608", logo: "logo-coral-sunset.png?v=20" },
    { id: "electric-indigo", name: "Electric Indigo", desc: "Midnight obsidian & indigo", swatch: "linear-gradient(135deg,#4f46e5,#6366f1,#818cf8)", meta: "#07070c", logo: "logo-electric-indigo.png?v=20" },
    { id: "sunset-amber", name: "Sunset Amber", desc: "Golden amber & espresso", swatch: "linear-gradient(135deg,#b45309,#f59e0b,#fcd34d)", meta: "#0c0804", logo: "logo-sunset-amber.png?v=20" },
    { id: "cobalt-tangerine", name: "Cobalt Tangerine", desc: "Electric blue & tangerine", swatch: "linear-gradient(135deg,#2563eb,#3b82f6,#f97316)", meta: "#050814", logo: "logo-cobalt-tangerine.png?v=20" },
  ];

  function currentLogo() {
    return (THEMES.find((t) => t.id === state.settings.theme) || THEMES[0]).logo;
  }

  const WRAPPED_GRADIENTS = {
    purple: "linear-gradient(135deg,#a855f7,#60a5fa)",
    blue: "linear-gradient(135deg,#3b82f6,#4ade80)",
    green: "linear-gradient(135deg,#4ade80,#facc15)",
    yellow: "linear-gradient(135deg,#facc15,#a855f7)",
  };

  const SECTION_ENGLISH = {
    "বাংলা জনপ্রিয় গান": "Made For You",
    "বাংলা আধুনিক ও ব্যান্ড": "Jump back in",
    "রবীন্দ্র ও নজরুল সংগীত": "Peaceful & Acoustic",
    "হিন্দি ও আন্তর্জাতিক হিটস": "Trending now",
  };

  const REGIONS = [
    ["GLOBAL", "Global (Worldwide)"],
    ["BD", "Bangladesh"],
    ["IN", "India"],
    ["PK", "Pakistan"],
    ["GB", "United Kingdom"],
    ["US", "United States"],
    ["CA", "Canada"],
    ["AU", "Australia"],
    ["AE", "United Arab Emirates"],
    ["JP", "Japan"],
    ["KR", "South Korea"],
  ];

  const APP_VIEWS = new Set(["home", "search", "library", "downloads", "history", "playlist", "artist", "profile", "stats", "updates", "messages", "settings"]);

  const state = {
    view: "home",
    homeFilter: "all",
    libraryTab: "playlists",
    activePlaylistId: null,
    homeData: null,
    audiobooks: null,
    wrappedEditorial: null,
    radioMode: "song",
    radioSeedLabel: "",
    radioTracks: [],
    searchResults: [],
    playlists: loadJSON(STORAGE_KEYS.playlists, []),
    liked: loadJSON(STORAGE_KEYS.liked, []),
    recent: loadJSON(STORAGE_KEYS.recent, []),
    messages: loadJSON(STORAGE_KEYS.messages, [
      { from: "Fahmusic Team", text: "Welcome to Fahmusic! Invite friends to try Collaborative Playlists & Blend.", ts: Date.now() },
    ]),
    offlineMeta: [],
    settings: { autoRadio: true, saveOfflineCopy: true, theme: "coral-sunset", lightMode: false, userAge: 0, region: "BD", ...loadJSON(STORAGE_KEYS.settings, {}) },
    queue: [],
    queueIndex: -1,
    currentTrack: null,
    currentObjectUrl: null,
    shuffle: false,
    repeat: "off",
    radioLoading: false,
    lyricsLines: [],
    lyricsPlain: "",
    activeLyricIdx: -1,
    sleepTimerId: null,
    isLiveRadio: false,
    searchTimer: null,
  };

  const $ = (id) => document.getElementById(id);
  const audio = $("audioEl");

  function loadJSON(key, fallback) {
    try { const raw = localStorage.getItem(key); return raw ? JSON.parse(raw) : fallback; } catch { return fallback; }
  }
  function saveJSON(key, val) {
    try { localStorage.setItem(key, JSON.stringify(val)); } catch { toast("Storage is full."); }
  }
  function esc(str) {
    return String(str ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  }
  function apiBase() {
    const saved = (localStorage.getItem(STORAGE_KEYS.apiBase) || "").trim().replace(/\/+$/, "");
    if (saved) return saved;
    return (location.protocol === "http:" || location.protocol === "https:") ? location.origin : "http://127.0.0.1:8000";
  }
  function apiUrl(path) { return `${apiBase()}${path}`; }
  function fmtTime(sec) {
    if (!Number.isFinite(sec) || sec < 0) return "0:00";
    const s = Math.floor(sec);
    return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
  }
  function fmtBytes(b) { return b ? `${(b / (1024 * 1024)).toFixed(1)} MB` : "0 MB"; }
  let toastTimer = null;
  function toast(msg, ms = 2400) {
    const el = $("toast");
    el.textContent = msg;
    el.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.hidden = true; }, ms);
  }
  const isLiked = (id) => state.liked.some((t) => t.id === id);
  const isOffline = (id) => state.offlineMeta.some((t) => t.id === id);

  function computeStats() {
    const artistCount = {};
    let totalSec = 0;
    for (const t of state.recent) {
      totalSec += Number(t.duration) || 180;
      const a = t.artist || "Unknown Artist";
      artistCount[a] = (artistCount[a] || 0) + 1;
    }
    const topArtists = Object.entries(artistCount).sort((a, b) => b[1] - a[1]).slice(0, 5);
    return {
      playedCount: state.recent.length,
      minutes: Math.round(totalSec / 60),
      likedCount: state.liked.length,
      downloadCount: state.offlineMeta.length,
      playlistCount: state.playlists.length,
      topArtists,
      topTracks: state.recent.slice(0, 5),
    };
  }

  // ---------- IndexedDB ----------
  function openOfflineDB() {
    return new Promise((resolve, reject) => {
      const req = indexedDB.open("fahmusic_offline", 1);
      req.onupgradeneeded = () => { if (!req.result.objectStoreNames.contains("tracks")) req.result.createObjectStore("tracks", { keyPath: "id" }); };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
  }
  async function saveOfflineTrack(track, blob) {
    const db = await openOfflineDB();
    return new Promise((res, rej) => {
      const tx = db.transaction("tracks", "readwrite");
      tx.objectStore("tracks").put({
        id: track.id,
        track: { id: track.id, title: track.title, artist: track.artist, duration: track.duration || 0, thumbnail: track.thumbnail || "logo-mark.png" },
        blob, size: blob.size, savedAt: Date.now(),
      });
      tx.oncomplete = res; tx.onerror = () => rej(tx.error);
    });
  }
  async function getOfflineTrack(id) {
    const db = await openOfflineDB();
    return new Promise((res, rej) => {
      const req = db.transaction("tracks", "readonly").objectStore("tracks").get(id);
      req.onsuccess = () => res(req.result || null); req.onerror = () => rej(req.error);
    });
  }
  async function listOfflineTracks() {
    const db = await openOfflineDB();
    return new Promise((res, rej) => {
      const req = db.transaction("tracks", "readonly").objectStore("tracks").getAll();
      req.onsuccess = () => res((req.result || []).sort((a, b) => (b.savedAt || 0) - (a.savedAt || 0)).map((x) => ({ ...x.track, size: x.size || 0 })));
      req.onerror = () => rej(req.error);
    });
  }
  async function deleteOfflineTrack(id) {
    const db = await openOfflineDB();
    return new Promise((res, rej) => {
      const tx = db.transaction("tracks", "readwrite");
      tx.objectStore("tracks").delete(id);
      tx.oncomplete = res; tx.onerror = () => rej(tx.error);
    });
  }
  async function clearAllOffline() {
    const db = await openOfflineDB();
    return new Promise((res, rej) => {
      const tx = db.transaction("tracks", "readwrite");
      tx.objectStore("tracks").clear();
      tx.oncomplete = res; tx.onerror = () => rej(tx.error);
    });
  }
  async function refreshOfflineMeta() {
    try { state.offlineMeta = await listOfflineTracks(); } catch { state.offlineMeta = []; }
    updateStorageStats();
  }

  // ---------- Health & Home ----------
  async function checkHealth() {
    const dot = $("serverStatus");
    try {
      const res = await fetch(apiUrl("/api/health"), { cache: "no-store" });
      if (!res.ok) throw new Error();
      dot.className = "status-dot ok";
      return { ok: true };
    } catch {
      dot.className = "status-dot err";
      return { ok: false };
    }
  }

  async function loadHome() {
    renderQuickGrid();
    try {
      const res = await fetch(apiUrl(`/api/home?region=${encodeURIComponent(state.settings.region || "BD")}`));
      if (!res.ok) throw new Error();
      state.homeData = await res.json();
      renderHomeSections(state.homeData.sections || []);
      applyHomeFilter();
    } catch {
      $("homeSectionsContainer").innerHTML = `<div class="empty-state"><p>Could not connect to server.</p><button class="sp-green-btn" style="margin-top:10px" id="retryHomeBtn">Try again</button></div>`;
      const btn = $("retryHomeBtn");
      if (btn) btn.onclick = loadHome;
    }
  }

  async function loadAudiobooks() {
    const box = $("audiobooksContainer");
    if (state.audiobooks) {
      renderTrackList(box, state.audiobooks, { showDownload: true, showAdd: true });
      return;
    }
    box.innerHTML = `<div class="loading-box">Loading audiobooks...</div>`;
    try {
      const res = await fetch(apiUrl(`/api/search?q=${encodeURIComponent("bangla audiobook golpo full audio")}&limit=16`));
      const data = await res.json();
      state.audiobooks = data.tracks || [];
      renderTrackList(box, state.audiobooks, { showDownload: true, showAdd: true });
    } catch {
      box.innerHTML = `<div class="empty-state"><p>Could not load audiobooks.</p></div>`;
    }
  }

  async function loadAutoRadioTab(seedTrack = null, mode = null) {
    const box = $("radioAutoContainer");
    if (!box) return;
    if (mode) state.radioMode = mode;
    const seed = seedTrack || state.currentTrack || state.recent[0] || state.homeData?.sections?.[0]?.tracks?.[0] || null;
    const seedLabel = state.radioMode === "artist"
      ? (seed?.artist || "Global Artists")
      : (seed?.title || "Your Personalized Mix");
    state.radioSeedLabel = seedLabel;
    box.innerHTML = `
      <div class="radio-hero-card">
        <div class="small muted" style="font-weight:700;letter-spacing:0.06em">AUTO-GENERATED RADIO</div>
        <h3 style="margin-top:4px">${state.radioMode === "artist" ? "Artist Radio" : "Song Radio"}: ${esc(seedLabel)}</h3>
        <p class="muted small" style="margin-top:4px">Endless single-track queue tuned to your seed &amp; taste. Covers, live &amp; long mixes filtered out.</p>
        <div class="radio-mode-row">
          <button class="sp-pill ${state.radioMode === "song" ? "active" : ""}" id="rmSongBtn">Song Radio</button>
          <button class="sp-pill ${state.radioMode === "artist" ? "active" : ""}" id="rmArtistBtn">Artist Radio</button>
          <button class="sp-green-btn" id="rmStartBtn" style="margin-left:auto">Start Radio</button>
        </div>
      </div>
      <div id="radioAutoList"><div class="loading-box">Generating similar tracks...</div></div>`;
    $("rmSongBtn").onclick = () => loadAutoRadioTab(seed, "song");
    $("rmArtistBtn").onclick = () => loadAutoRadioTab(seed, "artist");
    $("rmStartBtn").onclick = () => {
      if (state.radioTracks.length) playFromList(state.radioTracks, 0);
      else loadAutoRadioTab(seed, state.radioMode);
    };
    try {
      const qs = new URLSearchParams({
        seed_id: seed?.id && !seed.id.startsWith("spotify_") ? seed.id : "",
        q: seed?.title || "",
        artist: seed?.artist || "",
        mode: state.radioMode,
        region: state.settings.region || "BD",
        limit: "35",
      });
      const res = await fetch(apiUrl(`/api/radio/auto?${qs.toString()}`));
      if (!res.ok) throw new Error();
      const data = await res.json();
      state.radioTracks = data.tracks || [];
      const listEl = $("radioAutoList");
      if (listEl) renderTrackList(listEl, state.radioTracks, { showDownload: true, showAdd: true });
    } catch {
      const listEl = $("radioAutoList");
      if (listEl) listEl.innerHTML = `<div class="empty-state"><p>Could not generate radio queue right now.</p></div>`;
    }
  }

  function inferTopGenres() {
    const text = state.recent.map((t) => `${t.title} ${t.artist}`).join(" ").toLowerCase();
    const pairs = [
      ["Bangla Indie & Rock", /bagdhara|warfaze|shironamhin|odd signature|shunno|ashes|bangla/g],
      ["Pop & Crossover", /weeknd|dua lipa|bruno|ariana|billie|pop/g],
      ["Hindi & OSTs", /arijit|pritam|vishal|anuv|hindi|bollywood/g],
      ["Coke Studio & Fusion", /coke studio|jhol|kaavish|atif|pakistan/g],
    ];
    const ranked = pairs.map(([g, re]) => [g, (text.match(re) || []).length]).filter((x) => x[1] > 0).sort((a, b) => b[1] - a[1]);
    return ranked.length ? ranked.map((x) => x[0]) : ["Bangla Indie", "Global Pop", "Melodic Fusion"];
  }

  function openWrappedStory(startSlide = 0) {
    const s = computeStats();
    const genres = inferTopGenres();
    const slides = [
      { tag: "YOUR 2026 WRAPPED", title: "Ready for your year in sound?", body: `<p style="opacity:0.86;margin-top:8px">Every track, repeat, and late-night session tracked privately on your device.</p>` },
      { tag: "LISTENING TIME", title: `${s.minutes} minutes`, body: `<p style="font-size:1.15rem;font-weight:700;margin-top:6px">${s.playedCount} songs played</p><p class="small" style="opacity:0.8;margin-top:6px">${s.likedCount} liked • ${s.downloadCount} offline downloads</p>` },
      { tag: "YOUR TOP SONGS 2026", title: s.topTracks[0]?.title || "Start playing!", body: s.topTracks.length ? s.topTracks.slice(0, 5).map((t, i) => `<div style="margin-top:6px;font-size:0.88rem"><strong>${i + 1}.</strong> ${esc(t.title)} <span style="opacity:0.7">— ${esc(t.artist)}</span></div>`).join("") : `<p class="small" style="opacity:0.8">Play tracks to build your Top Songs 2026.</p>` },
      { tag: "YOUR TOP ARTISTS", title: s.topArtists[0]?.[0] || "Discovering your sound", body: s.topArtists.length ? s.topArtists.slice(0, 5).map(([a, c], i) => `<div style="margin-top:6px;font-size:0.9rem"><strong>#${i + 1}</strong> ${esc(a)} <span style="opacity:0.7">(${c})</span></div>`).join("") : `<p class="small" style="opacity:0.8">Your top artists appear here automatically.</p>` },
      { tag: "TOP GENRES", title: genres[0], body: genres.map((g, i) => `<div style="margin-top:6px;font-size:0.9rem"><strong>${i + 1}.</strong> ${esc(g)}</div>`).join("") },
      { tag: "FAHMUSIC 2026", title: `${s.minutes} min • ${s.playedCount} plays`, body: `<p class="small" style="opacity:0.85;margin-top:8px">Top genre: ${esc(genres[0])}. Keep listening to grow your Wrapped!</p>` },
    ];
    let idx = startSlide;
    let paused = false;
    let autoTimer = null;
    const clearAuto = () => { if (autoTimer) { clearTimeout(autoTimer); autoTimer = null; } };
    const scheduleAuto = () => {
      clearAuto();
      if (paused || $("dialogModal").hidden) return;
      autoTimer = setTimeout(() => {
        if ($("dialogModal").hidden) return;
        if (idx < slides.length - 1) { idx += 1; draw(); }
      }, 5000);
    };
    const draw = () => {
      const cur = slides[idx];
      openDialog("Your 2026 Wrapped", `
        <div class="wrapped-story-card">
          <div>
            <div class="story-bars">${slides.map((_, i) => `<div class="story-bar ${i < idx ? "done" : i === idx ? `active ${paused ? "paused" : ""}` : ""}"></div>`).join("")}</div>
            <div style="display:flex;justify-content:space-between;align-items:center">
              <div class="small" style="font-weight:800;letter-spacing:0.08em;opacity:0.85">${cur.tag}</div>
              <button type="button" class="text-white-btn" id="stPauseBtn" style="font-size:0.74rem;color:#fff;opacity:0.85">${paused ? "Resume" : "Pause"}</button>
            </div>
            <h2 style="font-size:1.5rem;font-weight:900;margin-top:10px;line-height:1.15">${esc(cur.title)}</h2>
            <div style="margin-top:10px">${cur.body}</div>
          </div>
          <div style="display:flex;justify-content:space-between;align-items:center;margin-top:18px">
            <button class="sp-outline-btn" id="stPrev" style="color:#fff;border-color:rgba(255,255,255,0.35)" ${idx === 0 ? "disabled" : ""}>Prev</button>
            <span class="small" style="opacity:0.75">${idx + 1} / ${slides.length}</span>
            <button class="wrapped-lets-go" id="stNext">${idx === slides.length - 1 ? "Done" : "Next"}</button>
          </div>
        </div>`, () => {
        $("stPrev").onclick = () => { if (idx > 0) { idx -= 1; draw(); } };
        $("stNext").onclick = () => { clearAuto(); if (idx < slides.length - 1) { idx += 1; draw(); } else closeDialog(); };
        $("stPauseBtn").onclick = () => { paused = !paused; draw(); };
        scheduleAuto();
      });
    };
    draw();
  }

  function openWrappedPartyDialog() {
    const s = computeStats();
    const code = `WRAP-${String(s.minutes + s.playedCount * 7).padStart(3, "0")}-${(state.settings.region || "BD")}`;
    openDialog("Wrapped Party", `
      <div class="wrapped-story-card" style="min-height:220px">
        <div>
          <div class="small" style="font-weight:800;opacity:0.8">LISTEN &amp; COMPARE</div>
          <h3 style="margin-top:6px;font-size:1.3rem">Challenge a friend</h3>
          <p class="small" style="opacity:0.85;margin-top:6px">Share your 2026 Wrapped code and compare listening minutes, top artists &amp; overlap.</p>
          <div style="margin-top:14px;padding:10px 12px;border-radius:12px;background:rgba(255,255,255,0.12);font-weight:800">${code} • ${s.minutes} min</div>
        </div>
        <div style="text-align:right;margin-top:14px">
          <button class="wrapped-lets-go" id="copyPartyBtn">Copy Party Code</button>
        </div>
      </div>`, () => {
      $("copyPartyBtn").onclick = () => {
        navigator.clipboard?.writeText(`Join my Fahmusic 2026 Wrapped Party! Code: ${code}`).catch(() => {});
        toast("Wrapped Party code copied!");
      };
    });
  }

  function openEditorBucket(title, tracks) {
    openDialog(title, `<div id="editorBucketList"></div>`, () => {
      renderTrackList($("editorBucketList"), tracks || [], { showDownload: true, showAdd: true });
    });
  }

  async function loadWrappedEditorial() {
    if (state.wrappedEditorial) return state.wrappedEditorial;
    try {
      const res = await fetch(apiUrl(`/api/wrapped/2026?region=${encodeURIComponent(state.settings.region || "BD")}`));
      if (!res.ok) throw new Error();
      state.wrappedEditorial = await res.json();
    } catch {
      state.wrappedEditorial = { top_tracks_global: [], top_artists_global: [], best_videos_2026: [] };
    }
    return state.wrappedEditorial;
  }

  async function renderWrapped() {
    const s = computeStats();
    const el = $("wrappedSection");
    const quickCards = [
      { label: "Your Wrapped", icon: "★", grad: WRAPPED_GRADIENTS.purple, action: () => openWrappedStory(0) },
      { label: "Wrapped Party", icon: "◎", grad: WRAPPED_GRADIENTS.blue, action: openWrappedPartyDialog },
      { label: "Your Top Songs 2026", icon: "♫", grad: WRAPPED_GRADIENTS.green, action: () => openEditorBucket("Your Top Songs 2026", s.topTracks) },
      { label: "2026 in Music", icon: "✦", grad: WRAPPED_GRADIENTS.yellow, action: () => openWrappedStory(2) },
      { label: "Top Tracks of 2026 Global", icon: "1", grad: WRAPPED_GRADIENTS.blue, action: () => openEditorBucket("Top Tracks of 2026 Global", state.wrappedEditorial?.top_tracks_global || []) },
      { label: "Top Artists of 2026 Global", icon: "A", grad: WRAPPED_GRADIENTS.purple, action: () => openEditorBucket("Top Artists of 2026 Global", state.wrappedEditorial?.top_artists_global || []) },
      { label: "Best Videos of 2026", icon: "▶", grad: WRAPPED_GRADIENTS.green, span2: true, action: () => openEditorBucket("Best Videos of 2026", state.wrappedEditorial?.best_videos_2026 || []) },
    ];
    el.innerHTML = `
      <div class="wrapped-surface">
        <div class="wrapped-quick-grid">
          ${quickCards.map((c, i) => `
            <button class="wrapped-quick-card ${c.span2 ? "span-2" : ""}" data-wq="${i}">
              <span class="wrapped-quick-thumb" style="background:${c.grad}">${c.icon}</span>
              <span>${esc(c.label)}</span>
            </button>`).join("")}
        </div>

        <div class="wrapped-hero-2026">
          <div class="small" style="font-weight:800;letter-spacing:0.08em;color:#d8b4fe">2026 WRAPPED</div>
          <h2>Your 2026 Wrapped</h2>
          <p>Dive into your year in listening.</p>
          <button class="wrapped-lets-go" id="btnWrappedLetsGo">Let's go</button>
        </div>

        <div class="section-head" style="margin-bottom:10px"><h2 style="color:#fff;font-size:1.15rem">Made for you</h2></div>
        <div class="wrapped-made-row" style="margin-bottom:20px">
          <button class="wrapped-made-card" id="btnMadeParty">
            <div class="wrapped-made-art" style="background:${WRAPPED_GRADIENTS.blue}">◎</div>
            <strong style="font-size:0.86rem">Wrapped Party</strong>
            <div class="small" style="color:rgba(255,255,255,0.65);margin-top:2px">Compare listening stats</div>
          </button>
          <button class="wrapped-made-card" id="btnMadeTopSongs">
            <div class="wrapped-made-art" style="background:${WRAPPED_GRADIENTS.green}">♫</div>
            <strong style="font-size:0.86rem">Your Top Songs 2026</strong>
            <div class="small" style="color:rgba(255,255,255,0.65);margin-top:2px">${s.topTracks.length} local top tracks</div>
          </button>
        </div>

        <div class="section-head" style="margin-bottom:10px"><h2 style="color:#fff;font-size:1.15rem">Our Editors on 2026 in Music</h2></div>
        <div class="wrapped-editors-row" id="wrappedEditorsRow">
          <button class="wrapped-editor-card" data-ed="top_tracks_global" style="background:radial-gradient(circle at 20% 20%,#60a5fa,transparent 65%),#11121a">
            <strong>Top Tracks of 2026 Global</strong>
            <small id="edCountTracks">Loading...</small>
          </button>
          <button class="wrapped-editor-card" data-ed="top_artists_global" style="background:radial-gradient(circle at 80% 18%,#c084fc,transparent 65%),#14101c">
            <strong>Top Artists of 2026 Global</strong>
            <small id="edCountArtists">Loading...</small>
          </button>
          <button class="wrapped-editor-card" data-ed="best_videos_2026" style="background:radial-gradient(circle at 30% 82%,#4ade80,transparent 62%),radial-gradient(circle at 85% 20%,#facc15,transparent 50%),#101614">
            <strong>Best Videos of 2026</strong>
            <small id="edCountVideos">Loading...</small>
          </button>
        </div>
      </div>`;

    el.querySelectorAll("[data-wq]").forEach((b) => { b.onclick = () => quickCards[Number(b.dataset.wq)].action(); });
    $("btnWrappedLetsGo").onclick = () => openWrappedStory(0);
    $("btnMadeParty").onclick = openWrappedPartyDialog;
    $("btnMadeTopSongs").onclick = () => openEditorBucket("Your Top Songs 2026", s.topTracks);

    const editorial = await loadWrappedEditorial();
    if ($("edCountTracks")) $("edCountTracks").textContent = `${(editorial.top_tracks_global || []).length} tracks`;
    if ($("edCountArtists")) $("edCountArtists").textContent = `${(editorial.top_artists_global || []).length} tracks`;
    if ($("edCountVideos")) $("edCountVideos").textContent = `${(editorial.best_videos_2026 || []).length} videos`;
    el.querySelectorAll("[data-ed]").forEach((b) => {
      const k = b.dataset.ed;
      const titles = { top_tracks_global: "Top Tracks of 2026 Global", top_artists_global: "Top Artists of 2026 Global", best_videos_2026: "Best Videos of 2026" };
      b.onclick = () => openEditorBucket(titles[k], editorial[k] || []);
    });
  }

  function renderStats() {
    const s = computeStats();
    const el = $("statsContainer");
    el.innerHTML = `
      <div class="stats-grid">
        <div class="stat-box"><div class="stat-num">${s.minutes}</div><div class="muted small">Minutes listened</div></div>
        <div class="stat-box"><div class="stat-num">${s.playedCount}</div><div class="muted small">Tracks played</div></div>
        <div class="stat-box"><div class="stat-num">${s.likedCount}</div><div class="muted small">Liked songs</div></div>
        <div class="stat-box"><div class="stat-num">${s.downloadCount}</div><div class="muted small">Offline downloads</div></div>
      </div>
      <h3 class="sub-heading">Top Artists</h3>
      <div class="update-list">
        ${s.topArtists.length ? s.topArtists.map(([a, c], i) => `<div class="update-card" style="flex-direction:row;justify-content:space-between"><span><strong>${i + 1}.</strong> ${esc(a)}</span><span class="muted small">${c} plays</span></div>`).join("") : `<p class="muted small">Start listening to build your stats.</p>`}
      </div>`;
  }

  function renderMessages() {
    const el = $("messagesContainer");
    el.innerHTML = `
      <div class="form-row" style="margin-bottom:14px">
        <input id="msgInput" class="dialog-input" placeholder="Write a note or paste a playlist code..." />
        <button class="sp-green-btn" id="sendMsgBtn">Send</button>
      </div>
      <div class="update-list">
        ${state.messages.map((m) => `
          <div class="update-card">
            <strong style="color:var(--green);font-size:0.84rem">${esc(m.from)}</strong>
            <p class="small">${esc(m.text)}</p>
          </div>`).join("")}
      </div>`;
    $("sendMsgBtn").onclick = () => {
      const txt = $("msgInput").value.trim();
      if (!txt) return;
      state.messages.unshift({ from: "You", text: txt, ts: Date.now() });
      saveJSON(STORAGE_KEYS.messages, state.messages);
      renderMessages();
      toast("Message saved");
    };
  }

  function applyHomeFilter() {
    const f = state.homeFilter;
    $("homeAllContent").hidden = (f === "audiobooks" || f === "wrapped");
    $("audiobooksSection").hidden = f !== "audiobooks";
    $("wrappedSection").hidden = f !== "wrapped";
    if (f === "all" || f === "music" || f === "radio") {
      $("quickGrid").style.display = f === "all" ? "grid" : "none";
      const homeLib = $("homeLibrarySection");
      if (homeLib) homeLib.hidden = !(f === "all" && state.playlists.length > 0);
      $("radioSection").hidden = f !== "radio";
      $("radioSection").style.display = f === "radio" ? "block" : "none";
      $("homeSectionsContainer").style.display = (f === "all" || f === "music") ? "block" : "none";
      if (f === "all") renderHomeLibrary();
      if (f === "radio") loadAutoRadioTab();
    } else if (f === "audiobooks") {
      loadAudiobooks();
    } else if (f === "wrapped") {
      renderWrapped();
    }
  }

  function renderHomeLibrary() {
    const grid = $("homeLibraryGrid");
    const sec = $("homeLibrarySection");
    if (!grid || !sec) return;
    sec.hidden = !(state.homeFilter === "all" && state.playlists.length > 0);
    if (sec.hidden) return;
    grid.innerHTML = state.playlists.map((p) => `
      <article class="sp-card" data-home-pl="${esc(p.id)}" style="width:136px">
        <img class="sp-card-art" src="${esc(p.tracks[0]?.thumbnail || currentLogo())}" alt="" />
        <div class="sp-card-title">${esc(p.name)}</div>
        <div class="muted small">${p.tracks.length} songs</div>
      </article>`).join("");
    grid.querySelectorAll("[data-home-pl]").forEach((el) => {
      el.onclick = () => openPlaylist(el.dataset.homePl);
    });
  }

  function renderRegionPicker() {
    const list = $("regionPickerList");
    if (!list) return;
    const cur = state.settings.region || "BD";
    list.innerHTML = REGIONS.map(([code, label]) => `
      <button class="dialog-item" data-region-code="${code}" style="${cur === code ? "border-color:var(--accent-soft);font-weight:700" : ""}">
        <span>${esc(label)}</span><span class="muted small">${code}</span>
      </button>`).join("");
    list.querySelectorAll("[data-region-code]").forEach((btn) => {
      btn.onclick = () => {
        state.settings.region = btn.dataset.regionCode;
        renderRegionPicker();
      };
    });
    const label = (REGIONS.find(([c]) => c === cur) || REGIONS[1])[1];
    if ($("profileRegionSummary")) $("profileRegionSummary").textContent = `Global Access • ${label}`;
    if ($("settingsRegionLabel")) $("settingsRegionLabel").textContent = `${cur} →`;
    if ($("profileAgeInput")) $("profileAgeInput").value = state.settings.userAge > 0 ? state.settings.userAge : "";
  }

  function openFeedbackDialog(fromShake = false) {
    openDialog(
      fromShake ? "Shake detected — Report & Feedback" : "Report & Feedback",
      `<p class="muted small" style="margin-bottom:10px">Opens a pre-filled GitHub issue on fahm-codes/Fahmusic with v1.1.8 diagnostics.</p>
       <input class="dialog-input" id="fbTitle" placeholder="Short title" style="width:100%;margin-bottom:8px" />
       <textarea class="dialog-input" id="fbDesc" rows="3" placeholder="Describe the bug or suggestion..." style="width:100%;border-radius:14px;resize:vertical"></textarea>
       <div style="text-align:right;margin-top:12px"><button class="sp-green-btn" id="fbSendBtn">Submit Issue</button></div>`,
      () => {
        $("fbSendBtn").onclick = () => {
          const title = ($("fbTitle").value || "").trim();
          const desc = ($("fbDesc").value || "").trim();
          if (!title || !desc) { toast("Enter title and description"); return; }
          const body = `${desc}\n\n---\nApp: Fahmusic v1.1.8 (Preview)\nRegion: ${state.settings.region || "BD"}\nTheme: ${state.settings.theme}${fromShake ? "\nTriggered by: 3x Shake-to-Report" : ""}`;
          const url = `https://github.com/fahm-codes/Fahmusic/issues/new?title=${encodeURIComponent("[Bug] " + title)}&body=${encodeURIComponent(body)}`;
          window.open(url, "_blank", "noopener");
          closeDialog();
          toast("Report prepared for GitHub Issues");
        };
      },
    );
  }

  function applyTheme(themeId) {
    const valid = THEMES.find((t) => t.id === themeId) || THEMES[0];
    document.documentElement.dataset.theme = valid.id;
    document.documentElement.dataset.mode = state.settings.lightMode ? "light" : "dark";
    if ($("settingLightMode")) $("settingLightMode").checked = !!state.settings.lightMode;
    if ($("splashLogo")) $("splashLogo").src = valid.logo;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute("content", valid.meta);
    document.querySelectorAll("img.avatar, img.drawer-avatar").forEach((img) => { img.src = valid.logo; });
    const fav = document.querySelector('link[rel="icon"]');
    if (fav) fav.setAttribute("href", valid.logo);
    if (!state.currentTrack || state.currentTrack.isRadio) {
      if (state.currentTrack) state.currentTrack.thumbnail = valid.logo;
      $("playerThumb").src = valid.logo;
      $("sheetThumb").src = valid.logo;
    }
    try {
      if (window.parent && window.parent !== window) {
        window.parent.postMessage({ type: "fahmusic-theme-logo", logo: valid.logo, theme: valid.id }, "*");
      }
    } catch { /* ignore cross-origin */ }
    renderThemePicker();
  }

  function renderThemePicker() {
    const el = $("themeGrid");
    if (!el) return;
    el.innerHTML = THEMES.map((t) => `
      <button class="theme-card ${state.settings.theme === t.id ? "active" : ""}" data-theme-pick="${t.id}">
        <div class="theme-swatch-row">
          <img class="theme-logo-preview" src="${t.logo}" alt="${esc(t.name)}" />
          <div class="theme-swatch" style="background:${t.swatch}"></div>
        </div>
        <div>
          <strong>${esc(t.name)}${t.id === "coral-sunset" ? " (Default)" : ""}</strong>
          <small>${esc(t.desc)}</small>
        </div>
      </button>`).join("");
    el.querySelectorAll("[data-theme-pick]").forEach((btn) => {
      btn.onclick = () => {
        state.settings.theme = btn.dataset.themePick;
        saveJSON(STORAGE_KEYS.settings, state.settings);
        applyTheme(state.settings.theme);
        const picked = THEMES.find((x) => x.id === state.settings.theme);
        if (picked) toast(`Theme: ${picked.name}`);
      };
    });
  }

  function renderQuickGrid() {
    const tiles = [
      { title: "Liked Songs", icon: "♥", bg: "var(--tile-1)", action: () => openLibraryTab("liked") },
      { title: "Downloads", icon: "↓", bg: "var(--tile-2)", action: () => openLibraryTab("offline") },
      { title: "History", icon: "↺", bg: "var(--tile-3)", action: () => navigate("history") },
      { title: "Wrapped", icon: "★", bg: "var(--tile-4)", action: () => setHomeFilter("wrapped") },
    ];
    state.playlists.slice(0, 2).forEach((p) => {
      tiles.push({ title: p.name, icon: "♫", bg: "linear-gradient(135deg,#282828,#404040)", action: () => openPlaylist(p.id) });
    });
    const el = $("quickGrid");
    el.innerHTML = tiles.map((t, i) => `
      <button class="quick-card" data-qidx="${i}">
        <span class="quick-thumb" style="background:${t.bg}">${t.icon}</span>
        <strong>${esc(t.title)}</strong>
      </button>`).join("");
    el.querySelectorAll("[data-qidx]").forEach((b) => { b.onclick = () => tiles[Number(b.dataset.qidx)].action(); });
  }

  function renderRadioStations() { /* live FM removed; auto radio renders inside Radio tab */ }

  async function openArtistProfile(artistName) {
    const clean = String(artistName || "").split(/[,•|]/)[0].trim();
    if (!clean || /unknown artist|fahmusic|tap a song/i.test(clean)) return;
    $("nowPlayingModal").hidden = true;
    document.body.classList.remove("np-open");
    navigate("artist");
    if ($("artistPageTitle")) $("artistPageTitle").textContent = clean;
    const box = $("artistProfileContainer");
    if (!box) return;
    box.innerHTML = `<div class="loading-box">Loading songs by ${esc(clean)}...</div>`;
    try {
      const res = await fetch(apiUrl(`/api/artist?name=${encodeURIComponent(clean)}&region=${encodeURIComponent(state.settings.region || "BD")}`));
      if (!res.ok) throw new Error();
      const data = await res.json();
      const songs = data.all_songs || data.top_songs || [];
      const albums = data.albums || [];
      const singles = data.singles || [];
      const thumb = data.thumbnail || songs[0]?.thumbnail || currentLogo();
      if ($("artistPageTitle")) $("artistPageTitle").textContent = data.name || clean;
      box.innerHTML = `
        <div class="artist-hero">
          <img class="artist-hero-img" src="${esc(thumb)}" alt="${esc(data.name || clean)}" />
          <h2>${esc(data.name || clean)}</h2>
          <p class="muted small">${songs.length} official songs${albums.length ? ` • ${albums.length} albums` : ""}${singles.length ? ` • ${singles.length} singles` : ""}</p>
          <div class="artist-hero-actions">
            <button class="sp-green-btn" id="artistPlayAllBtn">Play All</button>
            <button class="sp-outline-btn" id="artistRadioBtn">Start Radio</button>
          </div>
        </div>
        <div class="section-head"><h2>All Songs</h2></div>
        <div id="artistSongsList"></div>
        ${albums.length ? `<div class="section-block" style="margin-top:18px"><div class="section-head"><h2>Albums</h2></div><div class="h-scroll">${albums.map((a) => `<article class="sp-card" data-alb="${esc(a.title)}"><img class="sp-card-art" src="${esc(a.thumbnail || thumb)}" alt="" /><div class="sp-card-title">${esc(a.title)}</div></article>`).join("")}</div></div>` : ""}
        ${singles.length ? `<div class="section-block" style="margin-top:18px"><div class="section-head"><h2>Singles</h2></div><div class="h-scroll">${singles.map((sg) => `<article class="sp-card" data-sng="${esc(sg.title)}"><img class="sp-card-art" src="${esc(sg.thumbnail || thumb)}" alt="" /><div class="sp-card-title">${esc(sg.title)}</div></article>`).join("")}</div></div>` : ""}`;
      renderTrackList($("artistSongsList"), songs, { showDownload: true, showAdd: true });
      $("artistPlayAllBtn").onclick = () => { if (songs.length) playFromList(songs, 0); };
      $("artistRadioBtn").onclick = () => {
        const seed = songs[0] || { id: "", title: clean, artist: data.name || clean, thumbnail: thumb };
        startSongRadio(seed, "artist");
      };
      box.querySelectorAll("[data-alb],[data-sng]").forEach((card) => {
        card.onclick = () => {
          const q = `${data.name || clean} ${card.dataset.alb || card.dataset.sng}`;
          navigate("search");
          $("searchInput").value = q;
          $("clearSearchBtn").hidden = false;
          doSearch(q);
        };
      });
    } catch {
      box.innerHTML = `<div class="empty-state"><p>Could not load songs for ${esc(clean)}.</p></div>`;
    }
  }

  function renderHomeSections(sections) {
    const el = $("homeSectionsContainer");
    if (!sections.length) { el.innerHTML = `<div class="empty-state"><p>No songs available right now.</p></div>`; return; }
    el.innerHTML = sections.map((sec, sIdx) => `
      <div class="section-block">
        <div class="section-head"><h2>${esc(SECTION_ENGLISH[sec.title] || sec.title)}</h2></div>
        <div class="h-scroll">
          ${sec.tracks.map((t, tIdx) => `
            <article class="sp-card" data-sec="${sIdx}" data-idx="${tIdx}">
              <img class="sp-card-art" src="${esc(t.thumbnail)}" alt="" loading="lazy" />
              <div class="sp-card-title">${esc(t.title)}</div>
              <div class="muted small ellipsis artist-link" data-open-artist="${esc(t.artist)}">${esc(t.artist)}</div>
            </article>`).join("")}
        </div>
      </div>`).join("");
    el.querySelectorAll(".sp-card").forEach((card) => {
      card.onclick = (e) => {
        const art = e.target.closest("[data-open-artist]");
        if (art) { e.stopPropagation(); openArtistProfile(art.dataset.openArtist); return; }
        playFromList(sections[Number(card.dataset.sec)].tracks, Number(card.dataset.idx));
      };
    });
  }

  function setHomeFilter(filter) {
    navigate("home");
    state.homeFilter = filter;
    document.querySelectorAll("#homeFilterPills .sp-pill").forEach((b) => b.classList.toggle("active", b.dataset.homeFilter === filter));
    applyHomeFilter();
  }

  // ---------- Search ----------
  function renderBrowseGrid() {
    const el = $("browseGrid");
    el.innerHTML = BROWSE_CATEGORIES.map(([name, color]) => `<button class="browse-tile" style="background:${color}" data-cat="${esc(name)}">${esc(name)}</button>`).join("");
    el.querySelectorAll("[data-cat]").forEach((b) => {
      b.onclick = () => {
        if (b.dataset.cat === "Audiobooks") { setHomeFilter("audiobooks"); return; }
        $("searchInput").value = b.dataset.cat;
        $("clearSearchBtn").hidden = false;
        doSearch(b.dataset.cat);
      };
    });
  }

  async function doSearch(query) {
    const q = query.trim();
    const resBox = $("searchResultsContainer");
    const browse = $("browseSection");
    if (!q) { browse.hidden = false; resBox.hidden = true; return; }
    browse.hidden = true; resBox.hidden = false;
    resBox.innerHTML = `<div class="loading-box">Searching “${esc(q)}”...</div>`;
    try {
      const res = await fetch(apiUrl(`/api/search?q=${encodeURIComponent(q)}&limit=30`));
      const data = await res.json();
      state.searchResults = data.tracks || [];
      renderTrackList(resBox, state.searchResults, { showDownload: true, showAdd: true });
    } catch { resBox.innerHTML = `<div class="empty-state"><p>Search failed.</p></div>`; }
  }

  function renderTrackList(container, tracks, opts = {}) {
    if (!tracks || !tracks.length) { container.innerHTML = `<div class="empty-state"><p>Nothing here yet.</p></div>`; return; }
    container.innerHTML = `<div class="track-list">${tracks.map((t, i) => {
      const active = state.currentTrack && state.currentTrack.id === t.id;
      const liked = isLiked(t.id);
      const offline = isOffline(t.id);
      return `
      <div class="track-row ${active ? "playing" : ""}" data-tidx="${i}" data-track-id="${esc(t.id)}">
        <img class="track-thumb" src="${esc(t.thumbnail || "logo-mark.png")}" alt="" loading="lazy" />
        <div class="track-info">
          <div class="track-title ellipsis">${esc(t.title)}</div>
          <div class="muted small ellipsis"><span class="artist-link" data-open-artist="${esc(t.artist)}">${esc(t.artist)}</span>${offline ? " • Offline" : ""}${t.duration ? ` • ${fmtTime(t.duration)}` : ""}</div>
        </div>
        <div class="track-actions">
          <button class="icon-btn" data-act="radio" title="Start Radio">◉</button>
          <button class="icon-btn ${liked ? "active" : ""}" data-act="like">${liked ? "♥" : "♡"}</button>
          ${opts.showDownload !== false ? `<button class="icon-btn" data-act="download">↓</button>` : ""}
          ${opts.showAdd !== false ? `<button class="icon-btn" data-act="add">+</button>` : ""}
          ${opts.onRemove ? `<button class="icon-btn" data-act="remove">×</button>` : ""}
        </div>
      </div>`;
    }).join("")}</div>`;

    container.querySelectorAll(".track-row").forEach((row) => {
      const idx = Number(row.dataset.tidx);
      const track = tracks[idx];
      row.onclick = (e) => {
        const artBtn = e.target.closest("[data-open-artist]");
        if (artBtn) { e.stopPropagation(); openArtistProfile(artBtn.dataset.openArtist); return; }
        const actBtn = e.target.closest("[data-act]");
        if (actBtn) {
          e.stopPropagation();
          const act = actBtn.dataset.act;
          if (act === "radio") { startSongRadio(track); return; }
          else if (act === "like") toggleLike(track);
          else if (act === "download") downloadTrack(track);
          else if (act === "add") openAddToPlaylistDialog(track);
          else if (act === "remove" && opts.onRemove) opts.onRemove(track, idx);
          return;
        }
        playFromList(tracks, idx);
      };
    });
  }

  // ---------- Playback ----------
  function revokeObjectUrl() { if (state.currentObjectUrl) { URL.revokeObjectURL(state.currentObjectUrl); state.currentObjectUrl = null; } }
  async function playFromList(list, idx) { state.queue = list.map((t) => ({ ...t })); state.queueIndex = idx; await playTrack(state.queue[idx]); }
  async function resolveSpotifyTrack(track) {
    if (!track.id.startsWith("spotify_")) return track;
    const response = await fetch(apiUrl(`/api/search?q=${encodeURIComponent(`${track.title} ${track.artist}`)}&limit=1`));
    if (!response.ok) throw new Error("Could not resolve this Spotify track for playback.");
    const result = await response.json();
    const match = result.tracks?.[0];
    if (!match) throw new Error("Could not find this Spotify track for playback.");
    return {
      ...match,
      title: track.title,
      artist: track.artist,
      duration: track.duration || match.duration,
      thumbnail: track.thumbnail || match.thumbnail,
    };
  }
  async function playTrack(track) {
    if (!track) return;
    state.isLiveRadio = false; state.currentTrack = track; revokeObjectUrl();
    updatePlayerUI(); highlightPlayingRows(); renderQueue(); addRecent(track);
    try {
      const playableTrack = await resolveSpotifyTrack(track);
      state.currentTrack = playableTrack;
      updatePlayerUI();
      const offline = await getOfflineTrack(playableTrack.id);
      if (offline && offline.blob) { state.currentObjectUrl = URL.createObjectURL(offline.blob); audio.src = state.currentObjectUrl; toast("Playing from Downloads"); }
      else { audio.src = apiUrl(`/api/stream/${encodeURIComponent(playableTrack.id)}`); }
      await audio.play(); updatePlayButtons();
      fetchLyrics(playableTrack);
      fetchCredits(playableTrack);
      if (state.settings.autoRadio && state.queue.length - state.queueIndex <= 3) fetchRadioQueue(playableTrack, false);
    } catch (error) {
      toast(error instanceof Error ? error.message : "Could not play this track.");
      updatePlayButtons();
    }
  }
  async function startSongRadio(seedTrack, mode = "song") {
    if (!seedTrack) return;
    state.radioMode = mode;
    toast(`Starting ${mode === "artist" ? "Artist" : "Song"} Radio: ${mode === "artist" ? seedTrack.artist : seedTrack.title}`);
    state.queue = [seedTrack];
    state.queueIndex = 0;
    await playTrack(seedTrack);
    await fetchRadioQueue(seedTrack, true, mode);
  }
  async function fetchRadioQueue(seedTrack, replace = false, mode = state.radioMode) {
    if (!seedTrack || state.radioLoading) return;
    state.radioLoading = true;
    try {
      const exclude = replace ? "" : state.queue.map((t) => t.id).join(",");
      const qs = new URLSearchParams({
        seed_id: seedTrack.id && !seedTrack.id.startsWith("spotify_") ? seedTrack.id : "",
        q: seedTrack.title || "",
        artist: seedTrack.artist || "",
        mode: mode || "song",
        region: state.settings.region || "BD",
        limit: "30",
        exclude,
      });
      const res = await fetch(apiUrl(`/api/radio/auto?${qs.toString()}`));
      if (!res.ok) return;
      const data = await res.json();
      const existing = new Set(state.queue.map((t) => t.id));
      const fresh = (data.tracks || []).filter((t) => !existing.has(t.id));
      if (replace) { state.queue = [seedTrack, ...(data.tracks || [])]; state.queueIndex = 0; toast("Radio queue refreshed"); }
      else if (fresh.length) state.queue.push(...fresh);
      renderQueue();
    } catch { /* ignore */ } finally { state.radioLoading = false; }
  }
  function playNext(auto = false) {
    if (state.isLiveRadio || !state.queue.length) return;
    if (auto && state.repeat === "one") { audio.currentTime = 0; audio.play().catch(() => {}); return; }
    if (state.shuffle && state.queue.length > 1) {
      let n = state.queueIndex; while (n === state.queueIndex) n = Math.floor(Math.random() * state.queue.length);
      state.queueIndex = n; playTrack(state.queue[n]); return;
    }
    if (state.queueIndex + 1 < state.queue.length) { state.queueIndex += 1; playTrack(state.queue[state.queueIndex]); }
    else if (state.repeat === "all") { state.queueIndex = 0; playTrack(state.queue[0]); }
    else if (state.settings.autoRadio && state.currentTrack) {
      fetchRadioQueue(state.currentTrack, false).then(() => { if (state.queueIndex + 1 < state.queue.length) { state.queueIndex += 1; playTrack(state.queue[state.queueIndex]); } });
    }
  }
  function playPrev() {
    if (audio.currentTime > 4) { audio.currentTime = 0; return; }
    if (state.queueIndex > 0) { state.queueIndex -= 1; playTrack(state.queue[state.queueIndex]); }
  }
  function togglePlayPause() { if (state.currentTrack) { if (audio.paused) audio.play().catch(() => {}); else audio.pause(); } }

  // ---------- Download ----------
  async function downloadTrack(track) {
    if (!track || track.isRadio) { toast("Live radio cannot be downloaded."); return; }
    toast(`Downloading: ${track.title}`);
    try {
      const res = await fetch(apiUrl(`/api/download/${encodeURIComponent(track.id)}?title=${encodeURIComponent(track.title)}`));
      if (!res.ok) throw new Error();
      const blob = await res.blob();
      if (state.settings.saveOfflineCopy) { await saveOfflineTrack(track, blob); await refreshOfflineMeta(); if (state.view === "library" && state.libraryTab === "offline") renderLibrary(); if (state.view === "downloads") renderDownloads(); }
      const ext = blob.type.includes("webm") ? "webm" : "m4a";
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a"); a.href = url; a.download = `${track.title.replace(/[\\/:*?"<>|]+/g, " ").trim() || track.id}.${ext}`;
      document.body.appendChild(a); a.click(); a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 4000);
      toast("Saved for offline playback");
    } catch { toast("Download failed."); }
  }

  // ---------- Lyrics (Duration-Matched + Multi-Timestamp + 120ms Smooth Sync) ----------
  let lyricOffsetSec = 0;
  let lyricSyncTimer = null;
  function updateOffsetUi() {
    const el = $("lyricOffsetVal");
    if (el) el.textContent = `${lyricOffsetSec > 0 ? "+" : ""}${lyricOffsetSec.toFixed(1)}s`;
  }
  function startLyricSyncLoop() {
    if (lyricSyncTimer) return;
    lyricSyncTimer = setInterval(() => {
      if (audio.paused || !state.lyricsLines.length) return;
      syncLyricsHighlight(audio.currentTime || 0);
    }, 120);
  }
  function stopLyricSyncLoop() {
    if (lyricSyncTimer) { clearInterval(lyricSyncTimer); lyricSyncTimer = null; }
  }
  audio.addEventListener("play", startLyricSyncLoop);
  audio.addEventListener("pause", stopLyricSyncLoop);
  audio.addEventListener("ended", stopLyricSyncLoop);
  audio.addEventListener("seeked", () => syncLyricsHighlight(audio.currentTime || 0));
  if ($("btnLyricMinus")) $("btnLyricMinus").onclick = () => { lyricOffsetSec = Math.round((lyricOffsetSec - 0.5) * 10) / 10; updateOffsetUi(); syncLyricsHighlight(audio.currentTime || 0); };
  if ($("btnLyricPlus")) $("btnLyricPlus").onclick = () => { lyricOffsetSec = Math.round((lyricOffsetSec + 0.5) * 10) / 10; updateOffsetUi(); syncLyricsHighlight(audio.currentTime || 0); };

  function parseLrc(lrc) {
    if (!lrc) return [];
    let offsetSec = 0;
    const lines = [];
    const tagRe = /\[(\d+):(\d+(?:\.\d+)?)\]/g;
    for (const raw of lrc.split("\n")) {
      const off = raw.match(/\[offset:([+-]?\d+)\]/i);
      if (off) { offsetSec = Number(off[1]) / 1000; continue; }
      const matches = [...raw.matchAll(tagRe)];
      if (!matches.length) continue;
      const text = raw.replace(tagRe, "").trim();
      if (!text) continue;
      for (const m of matches) {
        lines.push({ time: Math.max(0, Number(m[1]) * 60 + Number(m[2]) + offsetSec), text });
      }
    }
    return lines.sort((a, b) => a.time - b.time);
  }
  async function fetchLyrics(track) {
    lyricOffsetSec = 0; updateOffsetUi();
    state.lyricsLines = []; state.lyricsPlain = ""; state.activeLyricIdx = -1;
    const liveEl = $("npLiveLyric"); if (liveEl) liveEl.textContent = "";
    $("lyricsContainer").innerHTML = `<p class="muted">Loading lyrics...</p>`;
    if ($("inlineLyricsContainer")) $("inlineLyricsContainer").innerHTML = `<p class="muted small">Loading lyrics...</p>`;
    try {
      const dur = Math.round(track.duration || audio.duration || 0);
      const res = await fetch(apiUrl(`/api/lyrics?title=${encodeURIComponent(track.title)}&artist=${encodeURIComponent(track.artist || "")}&duration=${dur}`));
      const data = await res.json();
      if (!data.found) {
        $("lyricsContainer").innerHTML = `<p class="muted">Lyrics not available for this track</p>`;
        if ($("inlineLyricsContainer")) $("inlineLyricsContainer").innerHTML = `<p class="muted small">Lyrics not available for this track</p>`;
        return;
      }
      state.lyricsLines = parseLrc(data.syncedLyrics); state.lyricsPlain = data.plainLyrics || ""; renderLyrics();
      if (!audio.paused) startLyricSyncLoop();
    } catch {
      $("lyricsContainer").innerHTML = `<p class="muted">Lyrics not available for this track</p>`;
      if ($("inlineLyricsContainer")) $("inlineLyricsContainer").innerHTML = `<p class="muted small">Lyrics not available for this track</p>`;
    }
  }
  function renderLyrics() {
    const targets = [$("lyricsContainer"), $("inlineLyricsContainer")].filter(Boolean);
    targets.forEach((el) => {
      if (state.lyricsLines.length) {
        el.innerHTML = state.lyricsLines.map((l) => `<div class="lyric-line" data-ltime="${l.time}">${esc(l.text)}</div>`).join("");
        el.querySelectorAll(".lyric-line").forEach((n) => { n.onclick = () => { audio.currentTime = Math.max(0, Number(n.dataset.ltime) - lyricOffsetSec); }; });
      } else if (state.lyricsPlain) {
        el.innerHTML = state.lyricsPlain.split("\n").map((l) => `<div class="lyric-line active">${esc(l || " ")}</div>`).join("");
      } else {
        el.innerHTML = `<p class="muted">Lyrics not available for this track</p>`;
      }
    });
    if (state.lyricsLines.length) syncLyricsHighlight(audio.currentTime || 0);
  }
  function syncLyricsHighlight(t) {
    if (!state.lyricsLines.length) return;
    const adj = Math.max(0, t + lyricOffsetSec);
    let idx = -1;
    for (let i = 0; i < state.lyricsLines.length; i++) { if (adj >= state.lyricsLines[i].time) idx = i; else break; }
    if (idx === state.activeLyricIdx) return;
    state.activeLyricIdx = idx;
    const liveEl = $("npLiveLyric");
    if (liveEl) {
      const nextText = idx >= 0 && state.lyricsLines[idx] ? state.lyricsLines[idx].text : "";
      if (liveEl.textContent !== nextText) {
        liveEl.classList.remove("swap");
        void liveEl.offsetWidth;
        liveEl.textContent = nextText;
        if (nextText) liveEl.classList.add("swap");
      }
    }
    const fullBox = $("lyricsContainer");
    if (fullBox) {
      const nodes = fullBox.querySelectorAll(".lyric-line");
      nodes.forEach((n, i) => n.classList.toggle("active", i === idx));
      if (idx >= 0 && nodes[idx] && $("sheetTabLyrics") && !$("sheetTabLyrics").hidden) {
        nodes[idx].scrollIntoView({ behavior: "smooth", block: "center" });
      }
    }
    const inlineBox = $("inlineLyricsContainer");
    if (inlineBox) {
      inlineBox.querySelectorAll(".lyric-line").forEach((n, i) => n.classList.toggle("active", i === idx));
    }
  }

  // ---------- Instagram Story Share Card ----------
  function openStoryShareModal() {
    const track = state.currentTrack;
    if (!track) return;
    const lyric = state.activeLyricIdx >= 0 && state.lyricsLines[state.activeLyricIdx] ? state.lyricsLines[state.activeLyricIdx].text : "";
    const cs = getComputedStyle(document.documentElement);
    const accent = cs.getPropertyValue("--accent").trim() || "#ff6b6b";
    const accentDeep = cs.getPropertyValue("--accent-deep").trim() || "#f43f5e";
    openDialog(
      "Share to Instagram Story",
      `<div class="story-share-wrap">
        <canvas id="storyCanvas" width="1080" height="1920" class="story-share-preview"></canvas>
        <div class="btn-group">
          <button class="sp-green-btn" id="btnStoryDownload">Download Story PNG</button>
          <button class="sp-outline-btn" id="btnStoryNativeShare">Share</button>
        </div>
      </div>`,
      () => {
        const canvas = $("storyCanvas");
        if (!canvas) return;
        const ctx = canvas.getContext("2d");
        const grad = ctx.createLinearGradient(0, 0, 1080, 1920);
        grad.addColorStop(0, accent);
        grad.addColorStop(0.55, accentDeep);
        grad.addColorStop(1, "#0a080c");
        ctx.fillStyle = grad;
        ctx.fillRect(0, 0, 1080, 1920);

        ctx.fillStyle = "rgba(0,0,0,0.28)";
        ctx.beginPath();
        ctx.roundRect(88, 460, 904, 1000, 48);
        ctx.fill();

        ctx.fillStyle = "rgba(255,255,255,0.78)";
        ctx.font = "700 30px Inter, sans-serif";
        ctx.fillText("NOW PLAYING", 148, 560);

        ctx.fillStyle = "#ffffff";
        ctx.font = "800 58px Inter, sans-serif";
        ctx.fillText((track.title || "").slice(0, 28), 148, 700);
        ctx.fillStyle = "rgba(255,255,255,0.82)";
        ctx.font = "500 38px Inter, sans-serif";
        ctx.fillText((track.artist || "").slice(0, 38), 148, 770);

        if (lyric) {
          ctx.fillStyle = "#ffffff";
          ctx.font = "700 52px Inter, sans-serif";
          const words = lyric.split(" ");
          const lines = []; let cur = "";
          for (const w of words) {
            const cand = cur ? `${cur} ${w}` : w;
            if (cand.length > 24 && cur) { lines.push(cur); cur = w; } else cur = cand;
          }
          if (cur) lines.push(cur);
          lines.slice(0, 4).forEach((ln, i) => ctx.fillText(ln, 148, 960 + i * 78));
        }

        ctx.fillStyle = "rgba(255,255,255,0.78)";
        ctx.font = "700 30px Inter, sans-serif";
        ctx.fillText("Listening on Fahmusic", 148, 1380);

        $("btnStoryDownload").onclick = () => {
          const a = document.createElement("a");
          a.href = canvas.toDataURL("image/png");
          a.download = `fahmusic-story-${(track.title || "song").replace(/[^a-z0-9]+/gi, "-").toLowerCase()}.png`;
          a.click();
          toast("Story card saved — upload to Instagram Story!");
        };
        $("btnStoryNativeShare").onclick = () => {
          canvas.toBlob(async (blob) => {
            if (!blob) return;
            const file = new File([blob], "fahmusic-story.png", { type: "image/png" });
            if (navigator.canShare && navigator.canShare({ files: [file] })) {
              try { await navigator.share({ files: [file], title: track.title, text: `${track.title} — ${track.artist}` }); return; } catch { /* cancelled */ }
            }
            toast("Use Download Story PNG to post to Instagram Story.");
          }, "image/png");
        };
      }
    );
  }
  if ($("sheetShareBtn")) $("sheetShareBtn").onclick = openStoryShareModal;

  // ---------- Song Credits ----------
  const creditsClientCache = new Map();
  function renderCreditsRows(c, full = false) {
    const rows = [];
    if (c.audio_quality) rows.push(`<div class="quality-pill">${esc(c.audio_quality)}</div>`);
    if (c.performed_by?.length) rows.push(`<div class="credit-row"><span class="credit-label">Performed by</span><span class="credit-value">${esc(c.performed_by.join(", "))}</span></div>`);
    if (c.written_by?.length) rows.push(`<div class="credit-row"><span class="credit-label">Written by</span><span class="credit-value">${esc(c.written_by.join(", "))}</span></div>`);
    if (c.produced_by?.length) rows.push(`<div class="credit-row"><span class="credit-label">Produced by</span><span class="credit-value">${esc(c.produced_by.join(", "))}</span></div>`);
    const srcParts = full
      ? [c.album && `Album: ${c.album}`, c.release_date && `Released: ${c.release_date}`, c.label, c.source && `Source: ${c.source}`].filter(Boolean)
      : [c.album, c.release_date ? c.release_date.slice(0, 4) : "", c.label].filter(Boolean);
    if (srcParts.length) rows.push(`<div class="credit-row"><span class="credit-label">Source / Label</span><span class="credit-value">${srcParts.map(esc).join(full ? "<br>" : " • ")}</span></div>`);
    return rows.join("");
  }
  async function fetchCredits(track) {
    const card = $("inlineCreditsCard");
    const body = $("inlineCreditsBody");
    if (!card || !body || !track || track.isRadio || !track.id || track.id.startsWith("spotify_")) {
      if (card) card.hidden = true;
      return;
    }
    state.currentCredits = null;
    if (creditsClientCache.has(track.id)) {
      const c = creditsClientCache.get(track.id);
      state.currentCredits = c;
      const html = renderCreditsRows(c, false);
      if (html) { body.innerHTML = html; card.hidden = false; }
      return;
    }
    card.hidden = false;
    body.innerHTML = `<p class="muted small">Loading credits...</p>`;
    try {
      const res = await fetch(apiUrl(`/api/credits/${encodeURIComponent(track.id)}?title=${encodeURIComponent(track.title || "")}&artist=${encodeURIComponent(track.artist || "")}&region=${encodeURIComponent(state.settings.region || "BD")}`));
      if (!res.ok) throw new Error();
      const c = await res.json();
      creditsClientCache.set(track.id, c);
      if (state.currentTrack?.id !== track.id) return;
      state.currentCredits = c;
      const html = renderCreditsRows(c, false);
      if (html) { body.innerHTML = html; card.hidden = false; }
      else { card.hidden = true; }
    } catch {
      card.hidden = true;
    }
  }
  const btnAllCredits = $("btnShowAllCredits");
  if (btnAllCredits) {
    btnAllCredits.onclick = () => {
      if (!state.currentCredits) return;
      openDialog("Song Credits", `<div class="credits-body">${renderCreditsRows(state.currentCredits, true)}</div>`);
    };
  }

  // ---------- Library / Playlists / Collab / Blend ----------
  function toggleLike(track) {
    if (!track || track.isRadio) return;
    const idx = state.liked.findIndex((t) => t.id === track.id);
    if (idx >= 0) { state.liked.splice(idx, 1); toast("Removed from Liked Songs"); }
    else { state.liked.unshift({ id: track.id, title: track.title, artist: track.artist, duration: track.duration || 0, thumbnail: track.thumbnail || "logo-mark.png" }); toast("Added to Liked Songs"); }
    saveJSON(STORAGE_KEYS.liked, state.liked); updatePlayerUI();
    if (state.view === "library") renderLibrary();
    if (state.view === "history") renderTrackList($("historyContainer"), state.recent, { showDownload: true, showAdd: true });
    if (state.view === "search" && !$("searchResultsContainer").hidden) renderTrackList($("searchResultsContainer"), state.searchResults);
    renderQueue();
  }
  function addRecent(track) {
    if (!track || track.isRadio) return;
    state.recent = [{ id: track.id, title: track.title, artist: track.artist, duration: track.duration || 0, thumbnail: track.thumbnail || "logo-mark.png" }, ...state.recent.filter((t) => t.id !== track.id)].slice(0, 60);
    saveJSON(STORAGE_KEYS.recent, state.recent);
  }
  function createPlaylist(name, kind = "playlist", autoTracks = []) {
    const clean = name.trim();
    if (!clean) return null;
    const code = kind !== "playlist" ? `FAH-${Math.random().toString(36).slice(2, 7).toUpperCase()}` : "";
    const pl = { id: `pl_${Date.now()}`, name: clean, kind, inviteCode: code, cover: "", tracks: [...autoTracks] };
    state.playlists.unshift(pl);
    saveJSON(STORAGE_KEYS.playlists, state.playlists);
    renderQuickGrid();
    toast(code ? `Created ${kind} • Code: ${code}` : `Created “${clean}”`);
    return pl;
  }
  function addTrackToPlaylist(plId, track) {
    const pl = state.playlists.find((p) => p.id === plId);
    if (!pl || !track || track.isRadio) return false;
    if (pl.tracks.some((t) => t.id === track.id)) { toast("Already in playlist"); return false; }
    pl.tracks.push({ id: track.id, title: track.title, artist: track.artist, duration: track.duration || 0, thumbnail: track.thumbnail || "logo-mark.png" });
    saveJSON(STORAGE_KEYS.playlists, state.playlists);
    toast(`Added to “${pl.name}”`);
    return true;
  }
  function openLibraryTab(tab) { state.libraryTab = tab; navigate("library"); renderLibrary(); }
  function renderLibrary() {
    document.querySelectorAll("#libraryTabs .sp-pill").forEach((b) => b.classList.toggle("active", b.dataset.tab === state.libraryTab));
    const el = $("libraryContainer");
    if (state.libraryTab === "playlists") {
      el.innerHTML = `
        <div class="lib-row" id="pinLiked">
          <div class="lib-art" style="background:var(--tile-1)">♥</div>
          <div class="track-info"><div class="track-title">Liked Songs</div><div class="muted small">Playlist • ${state.liked.length} songs</div></div>
        </div>
        <div class="lib-row" id="pinOffline">
          <div class="lib-art" style="background:var(--tile-2)">↓</div>
          <div class="track-info"><div class="track-title">Downloads</div><div class="muted small">Offline • ${state.offlineMeta.length} songs</div></div>
        </div>
        ${state.playlists.map((p) => {
          const kindLabel = p.kind === "collab" ? "Collaborative" : p.kind === "blend" ? "Blend" : "Playlist";
          return `
          <div class="lib-row" data-open-pl="${esc(p.id)}">
            <img class="lib-art" src="${esc(p.cover || p.tracks[0]?.thumbnail || "logo-mark.png")}" alt="" />
            <div class="track-info">
              <div class="track-title">${esc(p.name)}${p.kind && p.kind !== "playlist" ? `<span class="badge-pill">${kindLabel}</span>` : ""}</div>
            <div class="muted small">${kindLabel} • ${p.tracks.length} ${p.tracks.length === 1 ? "song" : "songs"}</div>
            </div>
          </div>`;
        }).join("")}`;
      $("pinLiked").onclick = () => openLibraryTab("liked");
      $("pinOffline").onclick = () => openLibraryTab("offline");
      el.querySelectorAll("[data-open-pl]").forEach((r) => { r.onclick = () => openPlaylist(r.dataset.openPl); });
    } else if (state.libraryTab === "liked") {
      renderTrackList(el, state.liked, { showDownload: true, showAdd: true });
    } else {
      renderTrackList(el, state.offlineMeta, {
        showDownload: false, showAdd: true,
        onRemove: async (t) => { await deleteOfflineTrack(t.id); await refreshOfflineMeta(); renderLibrary(); toast("Removed from Downloads"); },
      });
    }
  }
  function openPlaylist(plId) {
    const pl = state.playlists.find((p) => p.id === plId);
    if (!pl) return;
    state.activePlaylistId = plId;
    navigate("playlist");
    const kindLabel = pl.kind === "collab" ? "Collaborative Playlist" : pl.kind === "blend" ? "Blend" : "Playlist";
    const el = $("playlistDetailContainer");
    el.innerHTML = `
      <div class="sp-top-bar" style="margin-bottom:4px">
        <button class="icon-btn" id="plBackBtn" style="color:var(--text)">←</button>
        <div style="margin-left:auto;display:flex;gap:4px">
          ${pl.inviteCode ? `<button class="text-green-btn" id="plCopyCodeBtn">Copy code</button>` : ""}
          <button class="icon-btn" id="plRenameBtn">✎</button>
          <button class="icon-btn" id="plDeleteBtn">🗑</button>
        </div>
      </div>
      <div class="pl-header">
        <div class="pl-cover-wrap">
          <img class="pl-cover" src="${esc(pl.cover || pl.tracks[0]?.thumbnail || "logo-mark.png")}" alt="${esc(pl.name)} cover" />
          <button class="pl-cover-change" id="plCoverBtn" type="button" aria-label="Change playlist cover" title="Change cover">✎</button>
        </div>
        <h2>${esc(pl.name)}</h2>
        <p class="muted small">${kindLabel} • ${pl.tracks.length} ${pl.tracks.length === 1 ? "song" : "songs"}${pl.inviteCode ? ` • ${esc(pl.inviteCode)}` : ""}</p>
      </div>
      <div class="pl-bar">
        <button class="icon-btn ${state.shuffle ? "active" : ""}" id="plShuffleBtn" style="font-size:1.4rem">⇄</button>
        <button class="pl-add-songs-btn" id="plAddSongsBtn" type="button">＋ Add songs</button>
        <button class="green-play-fab" id="plPlayBtn">▶</button>
      </div>
      <div id="plTracks"></div>`;
    $("plBackBtn").onclick = () => {
      if (history.length > 1) history.back();
      else openLibraryTab("playlists");
    };
    $("plCoverBtn").onclick = () => $("playlistCoverPicker").click();
    $("playlistCoverPicker").onchange = async (event) => {
      const file = event.target.files?.[0];
      if (!file) return;
      try {
        pl.cover = await resizePlaylistCover(file);
        saveJSON(STORAGE_KEYS.playlists, state.playlists);
        renderQuickGrid();
        openPlaylist(pl.id);
        toast("Playlist cover updated");
      } catch (error) {
        toast(error instanceof Error ? error.message : "Could not update playlist cover.");
      } finally {
        event.target.value = "";
      }
    };
    $("plAddSongsBtn").onclick = () => openPlaylistSongSearch(pl);
    $("plCopyCodeBtn")?.addEventListener("click", () => {
      navigator.clipboard?.writeText(pl.inviteCode).catch(() => {});
      toast(`Copied invite code: ${pl.inviteCode}`);
    });
    $("plPlayBtn").onclick = () => { if (pl.tracks.length) playFromList(pl.tracks, 0); };
    $("plShuffleBtn").onclick = () => { if (!pl.tracks.length) return; state.shuffle = true; updateControlStates(); playFromList(pl.tracks, Math.floor(Math.random() * pl.tracks.length)); };
    $("plRenameBtn").onclick = () => openDialog("Rename playlist", `<input class="dialog-input" id="rnInput" value="${esc(pl.name)}" style="width:100%" /><div style="text-align:right;margin-top:12px"><button class="sp-green-btn" id="rnSave">Save</button></div>`, () => {
      $("rnSave").onclick = () => { const v = $("rnInput").value.trim(); if (v) { pl.name = v; saveJSON(STORAGE_KEYS.playlists, state.playlists); renderQuickGrid(); openPlaylist(pl.id); } closeDialog(); };
    });
    $("plDeleteBtn").onclick = () => { state.playlists = state.playlists.filter((p) => p.id !== pl.id); saveJSON(STORAGE_KEYS.playlists, state.playlists); renderQuickGrid(); openLibraryTab("playlists"); toast("Playlist deleted"); };
    renderTrackList($("plTracks"), pl.tracks, { showDownload: true, showAdd: false, onRemove: (_, i) => { pl.tracks.splice(i, 1); saveJSON(STORAGE_KEYS.playlists, state.playlists); openPlaylist(pl.id); } });
  }

  function resizePlaylistCover(file) {
    return new Promise((resolve, reject) => {
      if (!file.type.startsWith("image/")) {
        reject(new Error("Choose an image file for the playlist cover."));
        return;
      }
      if (file.size > 10 * 1024 * 1024) {
        reject(new Error("Choose an image smaller than 10 MB."));
        return;
      }
      const reader = new FileReader();
      reader.onerror = () => reject(new Error("Could not read the selected image."));
      reader.onload = () => {
        const image = new Image();
        image.onerror = () => reject(new Error("The selected image could not be opened."));
        image.onload = () => {
          const scale = Math.min(1, 512 / image.width, 512 / image.height);
          const canvas = document.createElement("canvas");
          canvas.width = Math.max(1, Math.round(image.width * scale));
          canvas.height = Math.max(1, Math.round(image.height * scale));
          const context = canvas.getContext("2d");
          if (!context) {
            reject(new Error("Could not process the selected image."));
            return;
          }
          context.drawImage(image, 0, 0, canvas.width, canvas.height);
          canvas.toBlob((blob) => {
            if (!blob) {
              reject(new Error("Could not compress the selected image."));
              return;
            }
            const coverReader = new FileReader();
            coverReader.onerror = () => reject(new Error("Could not save the selected image."));
            coverReader.onload = () => resolve(coverReader.result);
            coverReader.readAsDataURL(blob);
          }, "image/jpeg", 0.82);
        };
        image.src = String(reader.result);
      };
      reader.readAsDataURL(file);
    });
  }

  function openPlaylistSongSearch(playlist) {
    openDialog(`Add songs to ${playlist.name}`, `
      <input class="dialog-input" id="playlistSongQuery" type="search" placeholder="Search songs or artists" autocomplete="off" style="width:100%" />
      <p class="muted small" id="playlistSongSearchStatus" role="status" style="margin-top:8px">Start typing to see song suggestions.</p>
      <div class="dialog-list" id="playlistSongResults"></div>
    `, () => {
      const input = $("playlistSongQuery");
      const status = $("playlistSongSearchStatus");
      const results = $("playlistSongResults");
      let debounceId;
      let requestId = 0;
      input.focus();
      const search = async (query, currentRequestId) => {
        if (query.length < 2) {
          return;
        }
        try {
          const response = await fetch(apiUrl(`/api/search?q=${encodeURIComponent(query)}&limit=12`));
          const payload = await response.json();
          if (!response.ok) throw new Error(payload.detail || "Search failed.");
          if (currentRequestId !== requestId) return;
          const tracks = payload.tracks || [];
          if (!tracks.length) {
            status.textContent = "No songs found.";
            return;
          }
          status.textContent = "Choose a song to add it.";
          results.innerHTML = tracks.map((track, index) => `
            <button class="dialog-item playlist-search-item" type="button" data-song-index="${index}">
              <img src="${esc(track.thumbnail || "logo-mark.png")}" alt="" />
              <span><strong>${esc(track.title)}</strong><small>${esc(track.artist)}</small></span>
              <span aria-hidden="true">＋</span>
            </button>
          `).join("");
          results.querySelectorAll("[data-song-index]").forEach((button) => {
            button.onclick = () => {
              const track = tracks[Number(button.dataset.songIndex)];
              if (addTrackToPlaylist(playlist.id, track)) {
                closeDialog();
                openPlaylist(playlist.id);
              }
            };
          });
        } catch (error) {
          if (currentRequestId !== requestId) return;
          status.textContent = error instanceof Error ? error.message : "Search failed.";
        }
      };
      input.oninput = () => {
        clearTimeout(debounceId);
        const query = input.value.trim();
        const currentRequestId = ++requestId;
        results.innerHTML = "";
        if (query.length < 2) {
          status.textContent = query ? "Type at least 2 characters." : "Start typing to see song suggestions.";
          return;
        }
        status.textContent = "Searching…";
        debounceId = setTimeout(() => search(query, currentRequestId), 300);
      };
    });
  }

  // ---------- Dialogs & Sheets ----------
  function openDialog(title, html, onMount) { $("dialogTitle").textContent = title; $("dialogBody").innerHTML = html; $("dialogModal").hidden = false; if (onMount) onMount(); }
  function closeDialog() { $("dialogModal").hidden = true; }
  function openCreateDialog(kind = "playlist", autoAdd = null) {
    const title = kind === "collab" ? "New Collaborative Playlist" : kind === "blend" ? "Create a Blend" : "Give your playlist a name";
    const placeholder = kind === "blend" ? "Friend's name or Blend name" : "My Playlist";
    openDialog(title, `<input class="dialog-input" id="newPlInput" placeholder="${placeholder}" style="width:100%" /><div style="text-align:right;margin-top:12px"><button class="sp-green-btn" id="newPlBtn">Create</button></div>`, () => {
      const inp = $("newPlInput"); inp.focus();
      const sub = () => {
        const seed = autoAdd ? [autoAdd] : (kind === "blend" ? [...state.liked.slice(0, 5), ...state.recent.slice(0, 5)].filter((t, i, arr) => arr.findIndex((x) => x.id === t.id) === i) : []);
        const pl = createPlaylist(inp.value, kind, seed);
        closeDialog();
        if (pl) openPlaylist(pl.id);
        else if (state.view === "library") renderLibrary();
      };
      $("newPlBtn").onclick = sub;
      inp.onkeydown = (e) => { if (e.key === "Enter") sub(); };
    });
  }
  function openSpotifyImportDialog() {
    openDialog("Import Playlist", `
      <p class="muted small" style="margin-bottom:12px">Paste a public Spotify playlist link to add it to Your Library.</p>
      <input class="dialog-input" id="spotifyPlaylistUrl" type="url" placeholder="https://open.spotify.com/playlist/…" style="width:100%" />
      <p class="muted small" id="spotifyImportStatus" role="status" style="margin-top:8px"></p>
      <div style="text-align:right;margin-top:12px"><button class="sp-green-btn" id="spotifyImportBtn">Import Playlist</button></div>
    `, () => {
      const input = $("spotifyPlaylistUrl");
      const button = $("spotifyImportBtn");
      const status = $("spotifyImportStatus");
      input.focus();
      const submit = async () => {
        const url = input.value.trim();
        if (!/^https:\/\/open\.spotify\.com\/playlist\/[A-Za-z0-9]+(?:[/?#].*)?$/i.test(url)) {
          status.textContent = "Paste a valid public Spotify playlist URL.";
          return;
        }
        button.disabled = true;
        status.textContent = "Importing playlist…";
        try {
          const response = await fetch(apiUrl(`/api/spotify/playlist?url=${encodeURIComponent(url)}`));
          const result = await response.json();
          if (!response.ok) throw new Error(result.detail || "Could not import this Spotify playlist.");
          const playlist = {
            id: `spotify_${result.id}_${Date.now()}`,
            name: result.name,
            kind: "playlist",
            inviteCode: "",
            cover: result.cover,
            tracks: result.tracks,
          };
          state.playlists.unshift(playlist);
          saveJSON(STORAGE_KEYS.playlists, state.playlists);
          renderQuickGrid();
          if (state.view === "library") renderLibrary();
          closeDialog();
          toast(`Added ${playlist.name} with ${playlist.tracks.length} ${playlist.tracks.length === 1 ? "song" : "songs"} to Your Library`);
        } catch (error) {
          status.textContent = error instanceof Error ? error.message : "Could not import this Spotify playlist.";
          button.disabled = false;
        }
      };
      button.onclick = submit;
      input.onkeydown = (event) => { if (event.key === "Enter") submit(); };
    });
  }
  function openAddToPlaylistDialog(track) {
    if (!track || track.isRadio) return;
    openDialog("Add to playlist", `<div class="dialog-list"><button class="dialog-item" id="dlgNewPl" style="color:var(--green);font-weight:700">+ New playlist</button>${state.playlists.map((p) => `<button class="dialog-item" data-pick="${esc(p.id)}"><span>${esc(p.name)}</span><span class="muted small">${p.tracks.length}</span></button>`).join("")}</div>`, () => {
      $("dlgNewPl").onclick = () => openCreateDialog("playlist", track);
      $("dialogBody").querySelectorAll("[data-pick]").forEach((b) => { b.onclick = () => { addTrackToPlaylist(b.dataset.pick, track); closeDialog(); }; });
    });
  }
  function openSleepTimerDialog() {
    const mins = [0, 10, 15, 30, 45, 60];
    openDialog("Sleep timer", `<div class="dialog-list">${mins.map((m) => `<button class="dialog-item" data-sleep="${m}"><span>${m === 0 ? "Turn off timer" : `${m} minutes`}</span></button>`).join("")}</div>`, () => {
      $("dialogBody").querySelectorAll("[data-sleep]").forEach((b) => { b.onclick = () => { setSleepTimer(Number(b.dataset.sleep)); closeDialog(); }; });
    });
  }
  function setSleepTimer(m) {
    clearTimeout(state.sleepTimerId);
    if (m <= 0) { toast("Sleep timer off"); return; }
    state.sleepTimerId = setTimeout(() => { audio.pause(); toast("Sleep timer ended"); }, m * 60000);
    toast(`Sleep timer set for ${m} min`);
  }
  function inviteFriend() {
    const text = "Join me on Fahmusic — free ad-less music, radio, playlists & offline downloads!";
    if (navigator.share) { navigator.share({ title: "Fahmusic", text }).catch(() => {}); }
    else { navigator.clipboard?.writeText(text).catch(() => {}); toast("Invite link text copied!"); }
  }

  // ---------- Navigation & UI ----------
  function renderDownloads() {
    renderTrackList($("downloadsContainer"), state.offlineMeta, {
      showDownload: false,
      showAdd: true,
      onRemove: async (t) => { await deleteOfflineTrack(t.id); await refreshOfflineMeta(); renderDownloads(); toast("Removed from Downloads"); },
    });
  }
  function navigate(view, { pushHistory = true } = {}) {
    if (!APP_VIEWS.has(view)) return;
    if (pushHistory && view !== state.view) history.pushState({ fahmusicView: view }, "", location.href);
    state.view = view;
    document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
    $(`view-${view}`)?.classList.add("active");
    document.querySelectorAll(".bnav-item").forEach((b) => b.classList.toggle("active", b.dataset.nav === view));
    if (view === "library") renderLibrary();
    if (view === "home") renderHomeLibrary();
    if (view === "profile") renderRegionPicker();
    if (view === "downloads") renderDownloads();
    if (view === "history") renderTrackList($("historyContainer"), state.recent, { showDownload: true, showAdd: true });
    if (view === "stats") renderStats();
    if (view === "messages") renderMessages();
    if (view === "settings") { updateStorageStats(); renderRegionPicker(); }
    $("contentScroll").scrollTop = 0;
  }
  function updatePlayerUI() {
    const t = state.currentTrack;
    const title = t ? t.title : "Not playing";
    const artist = t ? t.artist : "Tap a song to listen";
    const thumb = (t && t.thumbnail) || currentLogo();
    const liked = t && isLiked(t.id);
    $("playerTitle").textContent = title; $("playerArtist").textContent = artist; $("playerThumb").src = thumb;
    $("sheetTitle").textContent = title; $("sheetArtist").textContent = artist; $("sheetThumb").src = thumb;
    $("sheetArtist").classList.toggle("artist-link", !!t && !t.isRadio);
    $("sheetArtist").onclick = t && !t.isRadio ? () => openArtistProfile(t.artist) : null;
    $("playingFromLabel").textContent = t && t.isRadio ? "Live Radio" : "Fahmusic";
    $("btnLikeCurrent").textContent = liked ? "♥" : "♡"; $("btnLikeCurrent").classList.toggle("active", !!liked);
    $("sheetLikeBtn").textContent = liked ? "♥" : "♡"; $("sheetLikeBtn").classList.toggle("active", !!liked);
  }
  function updatePlayButtons() { const icon = audio.paused ? "▶" : "❚❚"; $("btnPlayPause").textContent = icon; $("sheetPlayBtn").textContent = icon; }
  function updateControlStates() {
    $("sheetShuffleBtn").classList.toggle("active", state.shuffle);
    $("sheetRepeatBtn").textContent = state.repeat === "one" ? "↻₁" : "↻";
    $("sheetRepeatBtn").classList.toggle("active", state.repeat !== "off");
    $("sheetRadioBtn").classList.toggle("active", state.settings.autoRadio);
    $("sheetRadioBtn").title = state.settings.autoRadio ? "Auto Radio ON" : "Auto Radio OFF";
  }
  function highlightPlayingRows() {
    const id = state.currentTrack && state.currentTrack.id;
    document.querySelectorAll(".track-row").forEach((r) => r.classList.toggle("playing", !!id && r.dataset.trackId === id));
  }
  function renderQueue() { renderTrackList($("queueList"), state.queue, { showDownload: false, showAdd: true }); }
  function updateStorageStats() {
    const bytes = state.offlineMeta.reduce((s, x) => s + (x.size || 0), 0);
    $("storageStats").textContent = `Playlists: ${state.playlists.length} • Liked: ${state.liked.length} • Downloads: ${state.offlineMeta.length} (${fmtBytes(bytes)})`;
  }
  function switchSheetTab(tab) {
    $("sheetTabPlayer").hidden = tab !== "player";
    $("sheetTabLyrics").hidden = tab !== "lyrics";
    $("sheetTabQueue").hidden = tab !== "queue";
  }

  function bindEvents() {
    document.querySelectorAll("[data-nav]").forEach((b) => { b.onclick = () => navigate(b.dataset.nav); });
    document.querySelectorAll("#homeFilterPills .sp-pill").forEach((b) => { b.onclick = () => setHomeFilter(b.dataset.homeFilter); });
    document.querySelectorAll("#libraryTabs .sp-pill").forEach((b) => { b.onclick = () => { state.libraryTab = b.dataset.tab; renderLibrary(); }; });
    document.querySelectorAll("[data-sheet-tab]").forEach((b) => { b.onclick = () => switchSheetTab(b.dataset.sheetTab); });

    // Profile Drawer
    document.querySelectorAll("[data-open-profile]").forEach((el) => { el.onclick = () => { $("profileDrawer").hidden = false; }; });
    $("profileDrawer").onclick = (e) => { if (e.target === $("profileDrawer")) $("profileDrawer").hidden = true; };
    document.querySelectorAll("[data-profile-action]").forEach((btn) => {
      btn.onclick = () => {
        $("profileDrawer").hidden = true;
        const a = btn.dataset.profileAction;
        if (a === "profile") navigate("profile");
        else if (a === "feedback") openFeedbackDialog(false);
        else if (a === "stats") navigate("stats");
        else if (a === "recents") navigate("history");
        else if (a === "updates") navigate("updates");
        else if (a === "settings") navigate("settings");
        else if (a === "invite") inviteFriend();
        else if (a === "messages") navigate("messages");
      };
    });

    // Create Bottom Sheet
    $("btnNavCreate").onclick = () => { $("createSheet").hidden = false; };
    $("btnNewPlaylistLib").onclick = () => { $("createSheet").hidden = false; };
    $("createSheet").onclick = (e) => { if (e.target === $("createSheet")) $("createSheet").hidden = true; };
    document.querySelectorAll("[data-create-type]").forEach((btn) => {
      btn.onclick = () => {
        $("createSheet").hidden = true;
        if (btn.dataset.createType === "import") openSpotifyImportDialog();
        else openCreateDialog(btn.dataset.createType);
      };
    });

    $("btnClearDownloadsTop").onclick = async () => {
      await clearAllOffline(); await refreshOfflineMeta(); renderDownloads(); toast("Downloads cleared");
    };
    $("btnClearHistoryTop").onclick = () => {
      state.recent = []; saveJSON(STORAGE_KEYS.recent, []);
      renderTrackList($("historyContainer"), state.recent);
      updateStorageStats(); toast("History cleared");
    };

    $("sheetSleepBtn").onclick = openSleepTimerDialog;
    $("closeDialogBtn").onclick = closeDialog;
    $("dialogModal").onclick = (e) => { if (e.target === $("dialogModal")) closeDialog(); };

    const si = $("searchInput");
    si.addEventListener("input", () => { $("clearSearchBtn").hidden = !si.value; clearTimeout(state.searchTimer); state.searchTimer = setTimeout(() => doSearch(si.value), 420); });
    $("topbarSearchForm").onsubmit = (e) => { e.preventDefault(); doSearch(si.value); };
    $("clearSearchBtn").onclick = () => { si.value = ""; $("clearSearchBtn").hidden = true; doSearch(""); };

    $("btnPlayPause").onclick = (e) => { e.stopPropagation(); togglePlayPause(); };
    $("sheetPlayBtn").onclick = togglePlayPause;
    $("sheetNextBtn").onclick = () => playNext(false);
    $("sheetPrevBtn").onclick = playPrev;
    $("sheetShuffleBtn").onclick = () => { state.shuffle = !state.shuffle; updateControlStates(); };
    $("sheetRepeatBtn").onclick = () => { state.repeat = state.repeat === "off" ? "all" : state.repeat === "all" ? "one" : "off"; updateControlStates(); };
    $("btnLikeCurrent").onclick = (e) => { e.stopPropagation(); toggleLike(state.currentTrack); };
    $("sheetLikeBtn").onclick = () => toggleLike(state.currentTrack);
    $("sheetRadioBtn").onclick = () => {
      state.settings.autoRadio = !state.settings.autoRadio; saveJSON(STORAGE_KEYS.settings, state.settings);
      $("settingAutoRadio").checked = state.settings.autoRadio; updateControlStates(); toast(state.settings.autoRadio ? "Autoplay ON" : "Autoplay OFF");
    };
    $("btnRefreshRadio").onclick = () => fetchRadioQueue(state.currentTrack, true);
    $("btnRadioRefreshTop")?.addEventListener("click", () => loadAutoRadioTab(state.currentTrack, state.radioMode));
    $("sheetDownloadBtn").onclick = () => downloadTrack(state.currentTrack);
    $("sheetPlaylistBtn").onclick = () => openAddToPlaylistDialog(state.currentTrack);
    $("openNowPlayingBtn").onclick = () => { $("nowPlayingModal").hidden = false; document.body.classList.add("np-open"); switchSheetTab("player"); };
    $("closeNowPlayingBtn").onclick = () => { $("nowPlayingModal").hidden = true; document.body.classList.remove("np-open"); };

    $("sheetSeekBar").oninput = (e) => { if (!state.isLiveRadio && Number.isFinite(audio.duration)) audio.currentTime = (Number(e.target.value) / 100) * audio.duration; };
    audio.addEventListener("play", updatePlayButtons);
    audio.addEventListener("pause", updatePlayButtons);
    audio.addEventListener("ended", () => playNext(true));
    audio.addEventListener("timeupdate", () => {
      if (state.isLiveRadio) { $("sheetCurrentTime").textContent = "LIVE"; $("sheetDurationTime").textContent = ""; $("miniProgressFill").style.width = "100%"; return; }
      const cur = audio.currentTime || 0, dur = audio.duration || state.currentTrack?.duration || 0;
      const pct = dur > 0 ? Math.min(100, (cur / dur) * 100) : 0;
      $("sheetSeekBar").value = pct; $("miniProgressFill").style.width = `${pct}%`;
      $("sheetCurrentTime").textContent = fmtTime(cur); $("sheetDurationTime").textContent = fmtTime(dur);
      syncLyricsHighlight(cur);
    });

    $("apiBaseInput").value = localStorage.getItem(STORAGE_KEYS.apiBase) || "";
    $("settingAutoRadio").checked = state.settings.autoRadio;
    $("settingSaveOfflineCopy").checked = state.settings.saveOfflineCopy;
    $("saveApiBaseBtn").onclick = async () => {
      const v = $("apiBaseInput").value.trim().replace(/\/+$/, "");
      if (v) localStorage.setItem(STORAGE_KEYS.apiBase, v); else localStorage.removeItem(STORAGE_KEYS.apiBase);
      const res = await checkHealth();
      $("apiTestResult").textContent = res.ok ? "Connected!" : "Connection failed.";
      if (res.ok) loadHome();
    };
    $("settingLightMode")?.addEventListener("change", (e) => {
      state.settings.lightMode = e.target.checked;
      saveJSON(STORAGE_KEYS.settings, state.settings);
      applyTheme(state.settings.theme);
    });
    $("btnOpenProfileSettings")?.addEventListener("click", () => navigate("profile"));
    $("saveProfileBtn")?.addEventListener("click", () => {
      state.settings.userAge = Math.max(0, Math.min(120, Number($("profileAgeInput")?.value) || 0));
      saveJSON(STORAGE_KEYS.settings, state.settings);
      renderRegionPicker();
      loadHome();
      toast(`Profile saved (${state.settings.region})`);
    });
    $("btnOpenFeedback")?.addEventListener("click", () => openFeedbackDialog(false));
    $("btnSimulateShake")?.addEventListener("click", () => openFeedbackDialog(true));
    $("settingAutoRadio").onchange = (e) => { state.settings.autoRadio = e.target.checked; saveJSON(STORAGE_KEYS.settings, state.settings); updateControlStates(); };
    $("settingSaveOfflineCopy").onchange = (e) => { state.settings.saveOfflineCopy = e.target.checked; saveJSON(STORAGE_KEYS.settings, state.settings); };
    $("btnClearHistory").onclick = () => { state.recent = []; saveJSON(STORAGE_KEYS.recent, []); updateStorageStats(); toast("History cleared"); };
    $("btnClearOffline").onclick = async () => { await clearAllOffline(); await refreshOfflineMeta(); if (state.view === "library") renderLibrary(); if (state.view === "downloads") renderDownloads(); toast("Downloads cleared"); };
  }

  async function init() {
    history.replaceState({ fahmusicView: state.view }, "", location.href);
    window.addEventListener("popstate", (event) => {
      const view = APP_VIEWS.has(event.state?.fahmusicView) ? event.state.fahmusicView : "home";
      navigate(view, { pushHistory: false });
    });
    applyTheme(state.settings.theme || "coral-sunset");
    const splash = $("splashOverlay");
    if (splash) {
      setTimeout(() => splash.classList.add("fade-out"), 450);
      setTimeout(() => { splash.hidden = true; }, 900);
    }
    renderBrowseGrid(); renderRegionPicker(); updateControlStates(); bindEvents();
    await refreshOfflineMeta(); checkHealth(); loadHome();
    if ("serviceWorker" in navigator && (location.protocol === "https:" || location.hostname === "localhost" || location.hostname === "127.0.0.1")) {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    }
  }
  init();
})();
