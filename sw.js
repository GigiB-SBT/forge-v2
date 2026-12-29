const CACHE = 'forge-v2-25';
const CORE = ['./', './index.html', './manifest.json'];

self.addEventListener('install', (e) => {
  e.waitUntil(
    caches.open(CACHE)
      .then((c) => c.addAll(CORE))
      .catch(() => {})
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys()
      .then((ks) => Promise.all(ks.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (e) => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const u = req.url;

  const isNav = req.mode === 'navigate' || u.endsWith('.html') || u.endsWith('/');
  if (isNav) {
    e.respondWith(
      fetch(req, { cache: 'no-store' })
        .then((r) => {
          if (r && r.status === 200) {
            const cl = r.clone();
            caches.open(CACHE).then((ca) => ca.put(req, cl));
          }
          return r;
        })
        .catch(() => caches.match(req).then((m) => m || caches.match('./index.html')))
    );
    return;
  }

  if (u.includes('youtube') || u.includes('generativelanguage.googleapis.com')) {
    e.respondWith(fetch(req));
    return;
  }

  e.respondWith(
    caches.match(req).then((cached) =>
      cached ||
      fetch(req).then((r) => {
        if (r && (r.status === 200 || r.type === 'opaque')) {
          const cl = r.clone();
          caches.open(CACHE).then((ca) => ca.put(req, cl));
        }
        return r;
      })
    )
  );
});
