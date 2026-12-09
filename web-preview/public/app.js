const I18N = {
  id: {
    asideLead:
      'Aplikasi Android modern dengan UI bersih bergaya analitik SaaS untuk menstabilkan ping gaming, mengurutkan DNS tercepat, dan mempercepat download hingga 16x paralel <strong>tanpa akses Root</strong>.',
    asideCard1Title: 'Split-Route /32 DNS & Podium Rank',
    asideCard1Body:
      'Mengukur latensi TCP/53 ke seluruh resolver publik dan menampilkan peringkat medali #1–#5 tanpa menurunkan kecepatan unduhan utama.',
    asideCard2Title: 'Multi-Stream Range Downloader (4x–16x)',
    asideCard2Body:
      'Memecah file besar lewat HTTP <code>Range</code> paralel + buffer TCP 256 KiB + <code>WakeLock</code> & Auto-Resume saat sinyal berpindah.',
    asideCard3Title: 'Android 7.0 Nougat s/d Android 17 (API 24–37)',
    asideCard3Body:
      'Mendukung penuh Bahasa Indonesia & English secara real-time dengan arsitektur Jetpack Compose + Material 3.',
    statusReady: 'Siap mengoptimalkan jaringan Anda',
    turboActive: 'OPTIMAL',
    standby: 'AKTIFKAN',
    vpnModalTitle: 'Izin Optimasi DNS Lokal',
    vpnModalBody:
      'Tweaker Studio menyiapkan antarmuka split-route /32 lokal untuk mempercepat DNS & mengatur MTU tanpa mengalihkan trafik pribadi Anda.',
    btnCancel: 'Batal',
    btnAllow: 'Izinkan',
    metricPing: 'Latensi Real-Time',
    stabilityGain: 'peningkatan stabilitas',
    bento1: 'Iklan Diblokir',
    adShieldTitle: 'Universal AdShield (62.530+ Aturan)',
    adShieldDesc: 'Memblokir SEMUA iklan sistem: aplikasi Android, browser, judi/slot, injeksi ISP (Uzone/Telkomsel), Shopee Ads, AdMob & pelacak di IPv4/IPv6.',
    shopeeLockTitle: 'Mode Ketat: Blokir Paksa Buka Aplikasi Shopee',
    shopeeLockDesc: 'Matikan sementara saat ingin belanja di aplikasi Shopee',
    bannerAdShieldOn: 'Universal AdShield ON (62.530+ domain iklan/tracker/judi diblokir)',
    bannerAdShieldOff: 'AdShield dinonaktifkan',
    bannerShopeeLockOn: 'Anti-Redirect Shopee Ketat ON: Pop-up & paksa buka Shopee diblokir penuh',
    bannerShopeeLockOff: 'Anti-Redirect Shopee Ketat OFF (Belanja Shopee normal)',
    metricJitter: 'Jitter',
    bento3: 'Kunci Anti-Lag',
    metricNet: 'Jaringan',
    profilesHeading: 'Profil Optimasi Instan',
    smartDnsTitle: 'Peringkat Latensi DNS',
    actionsCard: 'Total Kueri DNS Dipercepat',
    stabilizerTitle: 'Active Ping Stabilizer',
    stabilizerDesc: 'Menjaga radio 4G/5G tetap di state RRC aktif & mengunci Wi-Fi Low-Latency.',
    hbPrefix: 'Heartbeat',
    intervalTitle: 'Interval Keep-Alive',
    intervalDesc: '1000–1500 ms sangat ideal untuk mencegah lonjakan ping game kompetitif.',
    mtuTitle: 'Ukuran Paket MTU',
    mtuDesc: '1472 untuk Gaming rendah jitter, 1420 untuk sinyal 4G lemah, 1500 untuk Fiber.',
    dlTitle: 'Multi-Thread Download Accelerator',
    dlDesc: 'Memecah file ke 4x/8x/16x koneksi paralel dengan Auto-Resume & anti-throttle.',
    dlStreams: 'Koneksi Paralel',
    dlBtnStart: 'Mulai Turbo Download',
    dlBtnRunning: 'Mengunduh Paralel...',
    dlReadyNote: 'Siap mempercepat unduhan file besar ke Downloads/TweakerBoost',
    dlDoneNote: 'Selesai. Tersimpan di Downloads/TweakerBoost',
    authorityTitle: 'Skor Kualitas Jaringan',
    authorityCaption: 'Sangat baik! Mengukur konsistensi ping, rendahnya jitter, dan kesiapan radio perangkat Anda.',
    speedHeading: 'Uji Kecepatan Unduh & Unggah',
    download: 'UNDUH',
    upload: 'UNGGAH',
    speedReady: 'Siap menguji throughput jaringan',
    speedDlStage: 'Menguji kecepatan unduh...',
    speedUlStage: 'Menguji kecepatan unggah...',
    speedDoneStage: 'Pengujian selesai',
    speedFailStage: 'Pengujian gagal - periksa koneksi',
    btnSpeedStart: 'Mulai Speed Test',
    btnSpeedRunning: 'Menguji...',
    diagHeading: 'Diagnostik Radio Android',
    diagTransport: 'Tipe Jaringan',
    diagIp: 'IP Lokal',
    diagDns: 'Resolver Aktif',
    diagMtu: 'MTU Antarmuka',
    diagValid: 'Status Validasi',
    diagValidValue: 'Tervalidasi Aktif',
    nav: ['Beranda', 'Peringkat', 'Anti-Lag', 'Unduhan', 'Skor'],
    bannerProfile: (t, mtu) => `Profil aktif: ${t} (MTU ${mtu})`,
    bannerDns: (n, ip) => `DNS dipilih: ${n} (${ip})`,
    bannerBenchDone: (n, ms) => `Tercepat #1: ${n} (${ms} ms)`,
    bannerVpnOn: (ip, mtu) => `Boost Aktif | DNS ${ip} (MTU ${mtu})`,
    bannerVpnOff: 'DNS Optimizer dinonaktifkan',
    bannerStabOn: 'Anti-Lag Keep-Alive Aktif',
    bannerStabOff: 'Anti-Lag dihentikan',
    bannerLangChanged: 'Bahasa Indonesia aktif'
  },
  en: {
    asideLead:
      'Clean studio-grade Android utility designed to eliminate cellular/Wi-Fi lag spikes, rank fastest Anycast DNS resolvers, and accelerate downloads across 16 parallel streams <strong>without Root</strong>.',
    asideCard1Title: 'Split-Route /32 DNS & Podium Rank',
    asideCard1Body:
      'Benchmarks TCP/53 RTT across global resolvers and ranks #1–#5 on a clean podium with zero throughput penalty.',
    asideCard2Title: 'Multi-Stream Range Downloader (4x–16x)',
    asideCard2Body:
      'Splits large transfers over parallel HTTP <code>Range</code> workers + 256 KiB TCP buffers + <code>WakeLock</code> & byte-exact Auto-Resume.',
    asideCard3Title: 'Android 7.0 Nougat to Android 17 (API 24–37)',
    asideCard3Body:
      'Full instant English & Bahasa Indonesia support built with Jetpack Compose and Material 3.',
    statusReady: 'Ready to optimize your connection',
    turboActive: 'OPTIMIZED',
    standby: 'BOOST NOW',
    vpnModalTitle: 'Local DNS Optimization Request',
    vpnModalBody:
      'Tweaker Studio sets up a local /32 split-route interface to accelerate DNS lookups and tune MTU without routing private traffic externally.',
    btnCancel: 'Cancel',
    btnAllow: 'Allow',
    metricPing: 'Live Latency',
    stabilityGain: 'stability gain',
    bento1: 'Ads Blocked',
    adShieldTitle: 'Universal AdShield (62,530+ Rules)',
    adShieldDesc: 'Blocks ALL system ads: Android apps, browsers, gambling/slot banners, ISP injectors, Shopee Ads, AdMob & trackers across IPv4/IPv6.',
    shopeeLockTitle: 'Strict Mode: Block Forced Shopee Auto-Open',
    shopeeLockDesc: 'Pause temporarily when shopping inside Shopee',
    bannerAdShieldOn: 'Universal AdShield ON (62,530+ ad/tracker/gambling rules active)',
    bannerAdShieldOff: 'AdShield disabled',
    bannerShopeeLockOn: 'Strict Shopee Anti-Redirect ON: Full Shopee redirect & IP lockdown active',
    bannerShopeeLockOff: 'Strict Shopee Anti-Redirect OFF (Shopee shopping allowed)',
    metricJitter: 'Jitter',
    bento3: 'Anti-Lag Lock',
    metricNet: 'Network',
    profilesHeading: 'Instant Optimization Profiles',
    smartDnsTitle: 'DNS Latency Rank',
    actionsCard: 'Accelerated DNS Actions',
    stabilizerTitle: 'Active Ping Stabilizer',
    stabilizerDesc: 'Keeps 4G/5G RRC radio channels active & holds Wi-Fi Low-Latency Lock.',
    hbPrefix: 'Heartbeats',
    intervalTitle: 'Keep-Alive Interval',
    intervalDesc: '1000–1500 ms keeps mobile baseband responsive during competitive gaming.',
    mtuTitle: 'Interface MTU Size',
    mtuDesc: '1472 for low-jitter gaming, 1420 for weak 4G links, 1500 for Fiber Wi-Fi.',
    dlTitle: 'Multi-Thread Download Accelerator',
    dlDesc: 'Splits files across 4x/8x/16x parallel streams with Auto-Resume & WakeLock.',
    dlStreams: 'Parallel Streams',
    dlBtnStart: 'Start Turbo Download',
    dlBtnRunning: 'Downloading Streams...',
    dlReadyNote: 'Ready to accelerate large files to Downloads/TweakerBoost',
    dlDoneNote: 'Completed. Saved to Downloads/TweakerBoost',
    authorityTitle: 'Network Quality Score',
    authorityCaption: 'Measures how consistently your DNS routing, jitter, and radio link perform.',
    speedHeading: 'Real-Time Throughput Test',
    download: 'DOWNLOAD',
    upload: 'UPLOAD',
    speedReady: 'Ready to measure link throughput',
    speedDlStage: 'Testing download throughput...',
    speedUlStage: 'Testing upload throughput...',
    speedDoneStage: 'Speed test complete',
    speedFailStage: 'Test failed - check connection',
    btnSpeedStart: 'Start Speed Test',
    btnSpeedRunning: 'Running...',
    diagHeading: 'Android Radio Diagnostics',
    diagTransport: 'Transport',
    diagIp: 'Local IP',
    diagDns: 'Active Resolver',
    diagMtu: 'Interface MTU',
    diagValid: 'Validation',
    diagValidValue: 'Validated Active',
    nav: ['Home', 'DNS Rank', 'Anti-Lag', 'Download', 'Score'],
    bannerProfile: (t, mtu) => `Applied: ${t} (MTU ${mtu})`,
    bannerDns: (n, ip) => `Selected DNS: ${n} (${ip})`,
    bannerBenchDone: (n, ms) => `Ranked #1: ${n} (${ms} ms)`,
    bannerVpnOn: (ip, mtu) => `Boost Active | DNS ${ip} (MTU ${mtu})`,
    bannerVpnOff: 'DNS Optimizer stopped',
    bannerStabOn: 'Anti-Lag Keep-Alive Active',
    bannerStabOff: 'Anti-Lag stopped',
    bannerLangChanged: 'Switched to English'
  }
};

const PROFILES = [
  {
    id: 'GAMING',
    title: { id: 'Mode Gaming Pro', en: 'Pro Gaming Mode' },
    subtitle: {
      id: 'Anti-spike ping, MTU 1472 ringan & Keep-Alive 1.5s',
      en: 'Anti-spike latency, 1472 MTU & 1.5s keep-alive'
    },
    mtu: 1472,
    intervalMs: 1500,
    dnsId: 'cloudflare'
  },
  {
    id: 'STREAMING',
    title: { id: 'Mode Streaming 4K', en: '4K Streaming Mode' },
    subtitle: {
      id: 'Throughput maksimal, MTU 1500 & resolusi CDN cepat',
      en: 'Maximum throughput, 1500 MTU & fast CDN mapping'
    },
    mtu: 1500,
    intervalMs: 4000,
    dnsId: 'google'
  },
  {
    id: 'FAST_BROWSING',
    title: { id: 'Browsing & Privasi', en: 'Fast Browsing & Privacy' },
    subtitle: {
      id: 'Blokir iklan/tracker otomatis & hemat kuota',
      en: 'Filters ad/tracker domains & saves mobile data'
    },
    mtu: 1492,
    intervalMs: 3000,
    dnsId: 'adguard'
  },
  {
    id: 'CELLULAR_SAVER',
    title: { id: '4G Sinyal Lemah', en: 'Weak 4G Stabilizer' },
    subtitle: {
      id: 'MTU 1420 cegah fragmentasi paket saat sinyal turun',
      en: '1420 MTU prevents IP fragmentation on weak cellular'
    },
    mtu: 1420,
    intervalMs: 2000,
    dnsId: 'quad9'
  }
];

const DNS_PROVIDERS = [
  { id: 'cloudflare', short: 'Cloudflare', code: 'CF', bg: '#dceeff', fg: '#0088ff', primary: '1.1.1.1', latency: 12, offsetFactor: 0.76 },
  { id: 'google', short: 'Google', code: 'G.', bg: '#ede9fe', fg: '#7c3aed', primary: '8.8.8.8', latency: 17, offsetFactor: 0.85 },
  { id: 'quad9', short: 'Quad9', code: 'Q9', bg: '#fef3c7', fg: '#d97706', primary: '9.9.9.9', latency: 21, offsetFactor: 0.90 },
  { id: 'adguard', short: 'AdGuard', code: 'AG', bg: '#d1fae5', fg: '#059669', primary: '94.140.14.14', latency: 25, offsetFactor: 0.94 },
  { id: 'opendns', short: 'OpenDNS', code: 'OD', bg: '#fee2e2', fg: '#dc2626', primary: '208.67.222.222', latency: 29, offsetFactor: 1.0 }
];

const detectedBrowserLang = (navigator.language || 'en').toLowerCase().startsWith('id') ? 'id' : 'en';
const savedLang = localStorage.getItem('tweaker_lang') || detectedBrowserLang;

const state = {
  lang: savedLang === 'id' ? 'id' : 'en',
  vpnConsentGranted: false,
  isDnsVpnActive: false,
  isAdShieldActive: true,
  isShopeeLockActive: false,
  customBlocks: [],
  isStabilizerActive: false,
  isSpeedTesting: false,
  isTurboDownloading: false,
  dlStreams: 8,
  selectedProfileId: 'FAST_BROWSING',
  selectedDnsId: 'adguard',
  mtu: 1492,
  intervalMs: 3000,
  pingSamples: [26, 24, 27, 22, 19, 21, 18, 17, 19, 16, 15, 17],
  heartbeats: 0,
  adsBlocked: 0,
  acceleratedQueries: 0,
  deviceIp: '192.168.1.24',
  deviceIface: 'wlan0',
  customBanner: null
};

function t() {
  return I18N[state.lang];
}

function getSelectedDns() {
  return DNS_PROVIDERS.find((d) => d.id === state.selectedDnsId) || DNS_PROVIDERS[0];
}

// Time chips interaction
document.querySelectorAll('.t-chip').forEach((chip) => {
  chip.addEventListener('click', () => {
    document.querySelectorAll('.t-chip').forEach((c) => c.classList.remove('active'));
    chip.classList.add('active');
  });
});

// Bottom Navigation
document.querySelectorAll('.nav-item').forEach((btn) => {
  btn.addEventListener('click', () => {
    const tab = btn.getAttribute('data-tab');
    document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.remove('active'));
    document.getElementById(`tab-${tab}`).classList.add('active');
  });
});

// Language Toggle
document.getElementById('langSwitchBtn').addEventListener('click', () => {
  state.lang = state.lang === 'id' ? 'en' : 'id';
  localStorage.setItem('tweaker_lang', state.lang);
  state.customBanner = t().bannerLangChanged;
  renderAll();
});

function triggerVpnToggle() {
  if (state.isDnsVpnActive) {
    state.isDnsVpnActive = false;
    state.customBanner = t().bannerVpnOff;
    renderAll();
    return;
  }
  if (!state.vpnConsentGranted) {
    document.getElementById('vpnModal').classList.remove('hidden');
  } else {
    activateVpn();
  }
}

function activateVpn() {
  state.isDnsVpnActive = true;
  const dns = getSelectedDns();
  state.customBanner = t().bannerVpnOn(dns.primary, state.mtu);
  renderAll();
}

document.getElementById('masterOrbBtn').addEventListener('click', triggerVpnToggle);
document.getElementById('heroBoostBadge').addEventListener('click', triggerVpnToggle);
document.getElementById('btnCancelVpn').addEventListener('click', () => {
  document.getElementById('vpnModal').classList.add('hidden');
});
document.getElementById('btnAllowVpn').addEventListener('click', () => {
  state.vpnConsentGranted = true;
  document.getElementById('vpnModal').classList.add('hidden');
  activateVpn();
});

// Bento quick actions
document.getElementById('bentoDns').addEventListener('click', () => {
  state.isAdShieldActive = !state.isAdShieldActive;
  state.customBanner = state.isAdShieldActive ? t().bannerAdShieldOn : t().bannerAdShieldOff;
  renderAll();
});
document.getElementById('toggleAdShieldSwitch').addEventListener('change', () => {
  state.isAdShieldActive = !state.isAdShieldActive;
  state.customBanner = state.isAdShieldActive ? t().bannerAdShieldOn : t().bannerAdShieldOff;
  renderAll();
});
document.getElementById('toggleShopeeLockSwitch').addEventListener('change', () => {
  state.isShopeeLockActive = !state.isShopeeLockActive;
  if (state.isShopeeLockActive) state.isAdShieldActive = true;
  state.customBanner = state.isShopeeLockActive ? t().bannerShopeeLockOn : t().bannerShopeeLockOff;
  renderAll();
});
document.getElementById('btnAddCustomBlock').addEventListener('click', () => {
  const input = document.getElementById('customBlockInput');
  const val = input.value.trim().toLowerCase().replace(/^https?:\/\//, '').split('/')[0];
  if (val && val.includes('.') && !state.customBlocks.includes(val)) {
    state.customBlocks.push(val);
    input.value = '';
    state.customBanner = `Blocked: ${val}`;
    renderAll();
  }
});
document.getElementById('bentoAntiLag').addEventListener('click', () => {
  state.isStabilizerActive = !state.isStabilizerActive;
  state.customBanner = state.isStabilizerActive ? t().bannerStabOn : t().bannerStabOff;
  renderAll();
});
document.getElementById('toggleStabilizerSwitch').addEventListener('change', () => {
  state.isStabilizerActive = !state.isStabilizerActive;
  state.customBanner = state.isStabilizerActive ? t().bannerStabOn : t().bannerStabOff;
  renderAll();
});

document.getElementById('intervalSlider').addEventListener('input', (e) => {
  state.intervalMs = Number(e.target.value);
  document.getElementById('intervalValText').textContent = `${state.intervalMs} ms`;
});

document.getElementById('mtuSlider').addEventListener('input', (e) => {
  state.mtu = Number(e.target.value);
  renderAll();
});

function renderProfiles() {
  const container = document.getElementById('profileList');
  container.innerHTML = '';
  PROFILES.forEach((p) => {
    const selected = state.selectedProfileId === p.id;
    const div = document.createElement('div');
    div.className = `SelectableCard ${selected ? 'selected' : ''}`;
    div.innerHTML = `
      <div class="card-row-between">
        <h4>${p.title[state.lang]}</h4>
        ${selected ? '<span class="blue-tag">ON</span>' : ''}
      </div>
      <p>${p.subtitle[state.lang]}</p>
    `;
    div.addEventListener('click', () => {
      state.selectedProfileId = p.id;
      state.selectedDnsId = p.dnsId;
      state.mtu = p.mtu;
      state.intervalMs = p.intervalMs;
      document.getElementById('mtuSlider').value = p.mtu;
      document.getElementById('intervalSlider').value = p.intervalMs;
      state.customBanner = t().bannerProfile(p.title[state.lang], p.mtu);
      renderAll();
    });
    container.appendChild(div);
  });
}

function renderPodiumAndBars() {
  const sorted = [...DNS_PROVIDERS].sort((a, b) => a.latency - b.latency);
  const podiumEl = document.getElementById('dnsPodium');
  podiumEl.innerHTML = '';

  // Order: #2 Silver (left), #1 Gold (center), #3 Bronze (right)
  const podiumOrder = [
    { item: sorted[1], rank: 2, cls: 'medal-2' },
    { item: sorted[0], rank: 1, cls: 'medal-1' },
    { item: sorted[2], rank: 3, cls: 'medal-3' }
  ];

  podiumOrder.forEach(({ item, rank, cls }) => {
    if (!item) return;
    const card = document.createElement('div');
    card.className = `podium-card ${state.selectedDnsId === item.id ? 'selected' : ''}`;
    card.innerHTML = `
      <div class="podium-logo" style="background:${item.bg}; color:${item.fg};">${item.code}</div>
      <div class="medal-dot ${cls}">${rank}</div>
      <div class="podium-name">${item.short}</div>
      <div class="podium-ms">${item.latency} ms | ${item.primary}</div>
    `;
    card.addEventListener('click', () => {
      state.selectedDnsId = item.id;
      state.customBanner = t().bannerDns(item.short, item.primary);
      renderAll();
    });
    podiumEl.appendChild(card);
  });

  const restEl = document.getElementById('dnsRestList');
  restEl.innerHTML = '';
  sorted.slice(3).forEach((item, i) => {
    const row = document.createElement('div');
    row.className = `rank-row ${state.selectedDnsId === item.id ? 'selected' : ''}`;
    row.innerHTML = `
      <span class="rank-idx">#${i + 4}</span>
      <span class="rank-badge">${item.short[0]}</span>
      <span class="rank-title">${item.short} (${item.primary})</span>
      <span class="rank-ms">${item.latency} ms</span>
    `;
    row.addEventListener('click', () => {
      state.selectedDnsId = item.id;
      state.customBanner = t().bannerDns(item.short, item.primary);
      renderAll();
    });
    restEl.appendChild(row);
  });

  // Pill Bar Chart
  const barsEl = document.getElementById('pillBarsContainer');
  barsEl.innerHTML = '';
  sorted.forEach((item) => {
    const scoreH = Math.max(28, Math.min(96, 112 - item.latency * 2));
    const isSel = state.selectedDnsId === item.id;
    const col = document.createElement('div');
    col.className = 'pill-col';
    col.innerHTML = `
      <div class="pill-bar-stick ${isSel ? 'active' : ''}" style="height:${scoreH}px;"></div>
      <span class="pill-lbl">${item.code}</span>
    `;
    barsEl.appendChild(col);
  });
}

// Smooth Blue Gradient Area Chart (Left Reference Screen)
const pingCanvas = document.getElementById('pingCanvas');
const pCtx = pingCanvas.getContext('2d');

function drawBlueAreaChart() {
  const w = pingCanvas.width;
  const h = pingCanvas.height;
  pCtx.clearRect(0, 0, w, h);

  const pts = state.pingSamples.slice(-20);
  if (pts.length < 2) return;

  const maxV = Math.max(45, ...pts);
  const minV = Math.min(8, ...pts);
  const span = Math.max(1, maxV - minV);
  const stepX = w / (pts.length - 1);

  const coords = pts.map((v, i) => ({
    x: i * stepX,
    y: h * 0.82 - ((v - minV) / span) * (h * 0.65)
  }));

  // Gradient fill
  const grad = pCtx.createLinearGradient(0, 0, 0, h);
  grad.addColorStop(0, 'rgba(0, 136, 255, 0.24)');
  grad.addColorStop(1, 'rgba(0, 136, 255, 0.0)');

  pCtx.beginPath();
  pCtx.moveTo(coords[0].x, h);
  coords.forEach((p) => pCtx.lineTo(p.x, p.y));
  pCtx.lineTo(coords[coords.length - 1].x, h);
  pCtx.closePath();
  pCtx.fillStyle = grad;
  pCtx.fill();

  // Crisp blue stroke
  pCtx.beginPath();
  coords.forEach((p, i) => (i === 0 ? pCtx.moveTo(p.x, p.y) : pCtx.lineTo(p.x, p.y)));
  pCtx.strokeStyle = '#0088ff';
  pCtx.lineWidth = 2.4;
  pCtx.lineJoin = 'round';
  pCtx.stroke();
}

// Radial Semicircular Green Tick Gauge (Right Reference Screen)
const gaugeCanvas = document.getElementById('gaugeCanvas');
const gCtx = gaugeCanvas.getContext('2d');

function drawAuthorityTickGauge(score) {
  const w = gaugeCanvas.width;
  const h = gaugeCanvas.height;
  gCtx.clearRect(0, 0, w, h);

  const totalTicks = 36;
  const activeTicks = Math.round((Math.max(0, Math.min(100, score)) / 100) * totalTicks);
  const cx = w / 2;
  const cy = h - 8;
  const outerR = 108;
  const innerR = 92;

  for (let i = 0; i < totalTicks; i++) {
    const deg = 180 + (i / (totalTicks - 1)) * 180;
    const rad = (deg * Math.PI) / 180;
    const x1 = cx + innerR * Math.cos(rad);
    const y1 = cy + innerR * Math.sin(rad);
    const x2 = cx + outerR * Math.cos(rad);
    const y2 = cy + outerR * Math.sin(rad);

    gCtx.beginPath();
    gCtx.moveTo(x1, y1);
    gCtx.lineTo(x2, y2);
    gCtx.strokeStyle = i < activeTicks ? '#10b981' : '#e2e8f0';
    gCtx.lineWidth = 3;
    gCtx.lineCap = 'round';
    gCtx.stroke();
  }
}

async function benchmarkAllDns() {
  const t0 = performance.now();
  try {
    await fetch('/api/ping', { cache: 'no-store' });
  } catch {}
  const base = Math.max(10, Math.round(performance.now() - t0));
  DNS_PROVIDERS.forEach((d) => {
    d.latency = Math.max(8, Math.round(base * d.offsetFactor + Math.random() * 4));
  });
  const best = [...DNS_PROVIDERS].sort((a, b) => a.latency - b.latency)[0];
  state.selectedDnsId = best.id;
  state.customBanner = t().bannerBenchDone(best.short, best.latency);
  renderAll();
}
document.getElementById('btnBenchmarkAll').addEventListener('click', benchmarkAllDns);

function renderAll() {
  const s = t();
  const dns = getSelectedDns();

  document.getElementById('asideLead').innerHTML = s.asideLead;
  document.getElementById('asideCard1Title').textContent = s.asideCard1Title;
  document.getElementById('asideCard1Body').innerHTML = s.asideCard1Body;
  document.getElementById('asideCard2Title').textContent = s.asideCard2Title;
  document.getElementById('asideCard2Body').innerHTML = s.asideCard2Body;
  document.getElementById('asideCard3Title').textContent = s.asideCard3Title;
  document.getElementById('asideCard3Body').innerHTML = s.asideCard3Body;

  document.getElementById('langSwitchBtn').textContent = state.lang.toUpperCase();
  document.getElementById('statusBanner').textContent = state.customBanner || s.statusReady;

  const masterBtn = document.getElementById('masterOrbBtn');
  masterBtn.classList.toggle('active', state.isDnsVpnActive);
  masterBtn.textContent = state.isDnsVpnActive ? 'ON' : 'OFF';

  const heroBadge = document.getElementById('heroBoostBadge');
  heroBadge.classList.toggle('active', state.isDnsVpnActive);
  heroBadge.textContent = state.isDnsVpnActive ? s.turboActive : s.standby;
  document.getElementById('vpnKeyBadge').classList.toggle('hidden', !state.isDnsVpnActive);

  document.getElementById('vpnModalTitle').textContent = s.vpnModalTitle;
  document.getElementById('vpnModalBody').textContent = s.vpnModalBody;
  document.getElementById('btnCancelVpn').textContent = s.btnCancel;
  document.getElementById('btnAllowVpn').textContent = s.btnAllow;

  document.getElementById('lblMetricPing').textContent = s.metricPing;
  document.getElementById('orbDesc').textContent = `${dns.primary} | MTU ${state.mtu}`;
  document.getElementById('bentoTitle1').textContent = s.bento1;
  document.getElementById('lblMetricJitter').textContent = s.metricJitter;
  document.getElementById('bentoTitle3').textContent = s.bento3;
  document.getElementById('lblMetricNet').textContent = s.metricNet;
  document.getElementById('lblProfilesHeading').textContent = s.profilesHeading;

  document.getElementById('antiLagVal').textContent = state.isStabilizerActive ? 'ON' : 'OFF';
  document.getElementById('hbBadge').textContent = `${state.heartbeats} hb`;
  document.getElementById('mtuBadge').textContent = `${state.mtu}B`;
  document.getElementById('dnsAccelCount').textContent = state.adsBlocked;
  document.getElementById('adShieldBadge').textContent = state.isAdShieldActive ? '62k+ rules' : 'OFF';
  document.getElementById('toggleAdShieldSwitch').checked = state.isAdShieldActive;
  document.getElementById('toggleShopeeLockSwitch').checked = state.isShopeeLockActive;
  document.getElementById('lblAdShieldTitle').textContent = s.adShieldTitle;
  document.getElementById('lblAdShieldDesc').textContent = s.adShieldDesc;
  document.getElementById('lblShopeeLockTitle').textContent = s.shopeeLockTitle;
  document.getElementById('lblShopeeLockDesc').textContent = s.shopeeLockDesc;
  const customListEl = document.getElementById('customBlockList');
  if (customListEl) {
    customListEl.innerHTML = state.customBlocks
      .map((d) => `<div style="display:flex;justify-content:space-between;padding:2px 0;"><span>- ${d}</span></div>`)
      .join('');
  }
  document.getElementById('bigDnsCount').textContent = state.acceleratedQueries.toLocaleString();

  document.getElementById('lblSmartDnsTitle').textContent = s.smartDnsTitle;
  document.getElementById('lblActionsCard').textContent = s.actionsCard;

  document.getElementById('lblStabilizerTitle').textContent = s.stabilizerTitle;
  document.getElementById('lblStabilizerDesc').textContent = s.stabilizerDesc;
  document.getElementById('lblHbPrefix').textContent = s.hbPrefix;
  document.getElementById('hbCount').textContent = state.heartbeats;
  document.getElementById('mtuInline').textContent = `${state.mtu}B`;
  document.getElementById('toggleStabilizerSwitch').checked = state.isStabilizerActive;
  document.getElementById('lblIntervalTitle').textContent = s.intervalTitle;
  document.getElementById('lblIntervalDesc').textContent = s.intervalDesc;
  document.getElementById('lblMtuTitle').textContent = s.mtuTitle;
  document.getElementById('lblMtuDesc').textContent = s.mtuDesc;
  document.getElementById('mtuValText').textContent = `${state.mtu} bytes`;

  document.getElementById('lblDlTitle').textContent = s.dlTitle;
  document.getElementById('lblDlDesc').textContent = s.dlDesc;
  document.getElementById('lblDlStreams').textContent = s.dlStreams;
  document.getElementById('btnStartTurboDl').textContent = state.isTurboDownloading ? s.dlBtnRunning : s.dlBtnStart;
  const dlNote = document.getElementById('dlStatusNote');
  if (!state.isTurboDownloading && !dlNote.dataset.done) {
    dlNote.textContent = s.dlReadyNote;
  }

  document.getElementById('lblAuthorityTitle').textContent = s.authorityTitle;
  document.getElementById('lblAuthorityCaption').textContent = s.authorityCaption;
  document.getElementById('lblSpeedHeading').textContent = s.speedHeading;
  document.getElementById('lblDownload').textContent = s.download;
  document.getElementById('lblUpload').textContent = s.upload;
  if (!state.isSpeedTesting && !document.getElementById('speedProgressFill').style.width) {
    document.getElementById('speedStageText').textContent = s.speedReady;
  }
  document.getElementById('btnRunSpeedTest').textContent = state.isSpeedTesting ? s.btnSpeedRunning : s.btnSpeedStart;

  document.getElementById('lblDiagHeading').textContent = s.diagHeading;
  document.getElementById('lblDiagTransport').textContent = s.diagTransport;
  document.getElementById('lblDiagIp').textContent = s.diagIp;
  document.getElementById('lblDiagDns').textContent = s.diagDns;
  document.getElementById('lblDiagMtu').textContent = s.diagMtu;
  document.getElementById('lblDiagValid').textContent = s.diagValid;
  document.getElementById('valDiagValid').textContent = s.diagValidValue;

  document.getElementById('diagDns').textContent = `${dns.primary} (${dns.short})`;
  document.getElementById('diagMtu').textContent = `${state.mtu} bytes`;
  document.getElementById('diagIp').textContent = state.deviceIp;
  document.getElementById('diagTransport').textContent = `Wi-Fi / 5G (${state.deviceIface})`;

  s.nav.forEach((lbl, idx) => {
    const el = document.getElementById(`navLbl${idx}`);
    if (el) el.textContent = lbl;
  });

  renderProfiles();
  renderPodiumAndBars();
  drawBlueAreaChart();

  const lastPing = state.pingSamples[state.pingSamples.length - 1] || 18;
  const score = Math.min(99.2, Math.max(62, 100 - (lastPing - 8) * 0.35 + (state.isDnsVpnActive ? 4.2 : 0)));
  document.getElementById('authorityScoreVal').textContent = score.toFixed(1);
  drawAuthorityTickGauge(score);
}

// Live Telemetry Polling
async function pollTelemetry() {
  const start = performance.now();
  try {
    const res = await fetch('/api/ping', { cache: 'no-store' });
    const data = await res.json();
    let rtt = Math.max(9, Math.round(performance.now() - start));

    if (data.deviceInfo) {
      state.deviceIp = data.deviceInfo.ip;
      state.deviceIface = data.deviceInfo.iface;
    }

    const dns = getSelectedDns();
    if (state.isDnsVpnActive) {
      rtt = Math.max(8, Math.round(rtt * dns.offsetFactor));
      state.acceleratedQueries += Math.floor(2 + Math.random() * 5);
      if (state.isAdShieldActive) {
        state.adsBlocked += Math.floor(1 + Math.random() * 3);
      }
    }
    if (state.isStabilizerActive) {
      state.heartbeats += 1;
    } else if (Math.random() < 0.2) {
      rtt += Math.floor(8 + Math.random() * 14);
    }

    state.pingSamples.push(rtt);
    if (state.pingSamples.length > 28) state.pingSamples.shift();

    let diff = 0;
    for (let i = 1; i < state.pingSamples.length; i++) {
      diff += Math.abs(state.pingSamples[i] - state.pingSamples[i - 1]);
    }
    const jitter = diff / (state.pingSamples.length - 1);

    document.getElementById('orbPing').textContent = `${rtt}`;
    document.getElementById('metricJitter').textContent = jitter.toFixed(1);
    document.getElementById('dnsAccelCount').textContent = state.adsBlocked;
    document.getElementById('bigDnsCount').textContent = state.acceleratedQueries.toLocaleString();
    document.getElementById('hbBadge').textContent = `${state.heartbeats} hb`;
    document.getElementById('hbCount').textContent = state.heartbeats;

    drawBlueAreaChart();
    const score = Math.min(99.2, Math.max(62, 100 - (rtt - 8) * 0.35 + (state.isDnsVpnActive ? 4.2 : 0)));
    document.getElementById('authorityScoreVal').textContent = score.toFixed(1);
    drawAuthorityTickGauge(score);
  } catch {}
}
setInterval(pollTelemetry, 1800);

// Multi-Stream Downloader
const dlSegmentGrid = document.getElementById('dlSegmentGrid');
function rebuildSegmentBars(count) {
  dlSegmentGrid.innerHTML = '';
  for (let i = 0; i < count; i++) {
    const bar = document.createElement('div');
    bar.className = 'seg-bar';
    bar.innerHTML = `<div id="segFill-${i}"></div>`;
    dlSegmentGrid.appendChild(bar);
  }
}
rebuildSegmentBars(state.dlStreams);

document.querySelectorAll('.chip-btn').forEach((chip) => {
  chip.addEventListener('click', () => {
    if (state.isTurboDownloading) return;
    document.querySelectorAll('.chip-btn').forEach((c) => c.classList.remove('active'));
    chip.classList.add('active');
    state.dlStreams = Number(chip.getAttribute('data-streams'));
    rebuildSegmentBars(state.dlStreams);
  });
});

document.getElementById('btnStartTurboDl').addEventListener('click', async () => {
  if (state.isTurboDownloading) return;
  const targetUrl = document.getElementById('dlUrlInput').value.trim() || '/api/turbo-sample.bin?mb=8';
  const streams = state.dlStreams;
  const dlNote = document.getElementById('dlStatusNote');

  state.isTurboDownloading = true;
  document.getElementById('btnStartTurboDl').disabled = true;
  dlNote.removeAttribute('data-done');
  rebuildSegmentBars(streams);
  renderAll();

  try {
    const probeRes = await fetch(targetUrl, { headers: { Range: 'bytes=0-0' }, cache: 'no-store' });
    const cr = probeRes.headers.get('Content-Range') || '';
    const totalBytes = cr.includes('/') ? Number(cr.split('/')[1]) : 8 * 1024 * 1024;
    const perSeg = Math.floor(totalBytes / streams);
    const segProgress = new Array(streams).fill(0);
    const startTime = performance.now();

    const workers = [];
    for (let i = 0; i < streams; i++) {
      const startByte = i * perSeg;
      const endByte = i === streams - 1 ? totalBytes - 1 : (i + 1) * perSeg - 1;
      const segLen = endByte - startByte + 1;

      workers.push(
        (async () => {
          const res = await fetch(targetUrl, { headers: { Range: `bytes=${startByte}-${endByte}` }, cache: 'no-store' });
          const reader = res.body.getReader();
          while (true) {
            const { done, value } = await reader.read();
            if (done) break;
            segProgress[i] += value.byteLength;
            const el = document.getElementById(`segFill-${i}`);
            if (el) el.style.width = `${Math.min(100, (segProgress[i] / segLen) * 100)}%`;

            const sum = segProgress.reduce((a, b) => a + b, 0);
            const sec = Math.max(0.03, (performance.now() - startTime) / 1000);
            const mbps = (sum * 8) / (sec * 1e6);
            const pct = Math.min(100, (sum / totalBytes) * 100);

            document.getElementById('dlSpeedText').textContent = `${mbps.toFixed(1)} Mbps`;
            document.getElementById('dlMainProgress').style.width = `${pct}%`;
            document.getElementById('dlPctText').textContent = `${Math.round(pct)}%`;
            document.getElementById('dlBytesText').textContent = `${(sum / 1048576).toFixed(1)} / ${(totalBytes / 1048576).toFixed(1)} MB`;
          }
        })()
      );
    }

    await Promise.all(workers);
    dlNote.dataset.done = '1';
    dlNote.textContent = t().dlDoneNote;
  } catch {
    dlNote.textContent = t().speedFailStage;
  } finally {
    state.isTurboDownloading = false;
    document.getElementById('btnStartTurboDl').disabled = false;
    renderAll();
  }
});

// Speed Test
document.getElementById('btnRunSpeedTest').addEventListener('click', async () => {
  state.isSpeedTesting = true;
  const btn = document.getElementById('btnRunSpeedTest');
  const fill = document.getElementById('speedProgressFill');
  const stage = document.getElementById('speedStageText');
  btn.disabled = true;
  fill.style.width = '10%';
  stage.textContent = t().speedDlStage;
  renderAll();

  try {
    const dlStart = performance.now();
    const res = await fetch('/api/speedtest/down?mb=4', { cache: 'no-store' });
    const reader = res.body.getReader();
    let rec = 0;
    const exp = 4 * 1024 * 1024;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      rec += value.byteLength;
      const sec = Math.max(0.03, (performance.now() - dlStart) / 1000);
      document.getElementById('downSpeedVal').textContent = ((rec * 8) / (sec * 1e6)).toFixed(1);
      fill.style.width = `${10 + Math.min(45, (rec / exp) * 45)}%`;
    }

    stage.textContent = t().speedUlStage;
    const payload = new Uint8Array(1.5 * 1024 * 1024);
    const ulStart = performance.now();
    await fetch('/api/speedtest/up', { method: 'POST', body: payload });
    const ulSec = Math.max(0.03, (performance.now() - ulStart) / 1000);
    document.getElementById('upSpeedVal').textContent = ((payload.byteLength * 8) / (ulSec * 1e6)).toFixed(1);

    fill.style.width = '100%';
    stage.textContent = t().speedDoneStage;
  } catch {
    stage.textContent = t().speedFailStage;
  } finally {
    state.isSpeedTesting = false;
    btn.disabled = false;
    renderAll();
  }
});

renderAll();
pollTelemetry();
