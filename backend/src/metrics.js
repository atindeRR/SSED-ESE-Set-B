const BUCKETS = [0.005, 0.01, 0.025, 0.05, 0.1, 0.25, 0.5, 1, 2.5, 5, 10];

const requestCounts = new Map();
const requestDurations = new Map();

function escapeLabel(value) {
  return String(value).replace(/\\/g, '\\\\').replace(/"/g, '\\"').replace(/\n/g, '\\n');
}

function routeOf(req) {
  if (req.route && req.route.path) return `${req.baseUrl || ''}${req.route.path}`;
  return 'unmatched';
}

function formatLabels(labels) {
  return Object.entries(labels)
    .map(([key, value]) => `${key}="${escapeLabel(value)}"`)
    .join(',');
}

export function metricsMiddleware(req, res, next) {
  if (req.path === '/metrics') return next();
  const startedAt = process.hrtime.bigint();

  res.on('finish', () => {
    const durationSeconds = Number(process.hrtime.bigint() - startedAt) / 1e9;
    const method = req.method;
    const route = routeOf(req);
    const status = String(res.statusCode);
    const countKey = `${method}|${route}|${status}`;

    requestCounts.set(countKey, (requestCounts.get(countKey) || 0) + 1);

    const durationKey = `${method}|${route}`;
    let histogram = requestDurations.get(durationKey);
    if (!histogram) {
      histogram = {
        method,
        route,
        count: 0,
        sum: 0,
        buckets: BUCKETS.map(() => 0)
      };
      requestDurations.set(durationKey, histogram);
    }

    histogram.count += 1;
    histogram.sum += durationSeconds;
    BUCKETS.forEach((bound, index) => {
      if (durationSeconds <= bound) histogram.buckets[index] += 1;
    });
  });

  next();
}

export function renderMetrics() {
  const lines = [
    '# HELP http_requests_total Total number of HTTP requests handled',
    '# TYPE http_requests_total counter'
  ];

  for (const [key, value] of requestCounts.entries()) {
    const [method, route, status] = key.split('|');
    lines.push(`http_requests_total{${formatLabels({ method, route, status })}} ${value}`);
  }

  lines.push(
    '# HELP http_request_duration_seconds HTTP request duration in seconds',
    '# TYPE http_request_duration_seconds histogram'
  );

  for (const histogram of requestDurations.values()) {
    const baseLabels = { method: histogram.method, route: histogram.route };
    BUCKETS.forEach((bound, index) => {
      lines.push(
        `http_request_duration_seconds_bucket{${formatLabels({ ...baseLabels, le: String(bound) })}} ${histogram.buckets[index]}`
      );
    });
    lines.push(
      `http_request_duration_seconds_bucket{${formatLabels({ ...baseLabels, le: '+Inf' })}} ${histogram.count}`,
      `http_request_duration_seconds_sum{${formatLabels(baseLabels)}} ${histogram.sum}`,
      `http_request_duration_seconds_count{${formatLabels(baseLabels)}} ${histogram.count}`
    );
  }

  return `${lines.join('\n')}\n`;
}
