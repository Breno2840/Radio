const JSON_HEADERS = {
  "content-type": "application/json; charset=utf-8",
  "cache-control": "no-store, private",
  "x-content-type-options": "nosniff",
  "referrer-policy": "no-referrer",
  "content-security-policy": "default-src 'none'; frame-ancestors 'none'",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: JSON_HEADERS,
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method !== "GET") {
      return json({ error: "method_not_allowed" }, 405);
    }

    if (url.pathname !== "/v1/stations") {
      return json({ error: "not_found" }, 404);
    }

    // A rate-limit binding is required in the deployed Worker configuration.
    if (!env.API_LIMITER) {
      return json({ error: "temporarily_unavailable" }, 503);
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    const limit = await env.API_LIMITER.limit({ key: clientIp });
    if (!limit.success) {
      return json({ error: "rate_limited" }, 429);
    }

    if (!env.SUPABASE_URL || !env.SUPABASE_SERVICE_ROLE_KEY) {
      return json({ error: "temporarily_unavailable" }, 503);
    }

    try {
      const endpoint = new URL("/rest/v1/stations", env.SUPABASE_URL);
      endpoint.searchParams.set(
        "select",
        "id,name,description,cover_url,stream_url,category,sort_order"
      );
      endpoint.searchParams.set("enabled", "eq.true");
      endpoint.searchParams.set("order", "sort_order.asc");

      const upstream = await fetch(endpoint, {
        headers: {
          apikey: env.SUPABASE_SERVICE_ROLE_KEY,
          authorization: `Bearer ${env.SUPABASE_SERVICE_ROLE_KEY}`,
          accept: "application/json",
        },
        signal: AbortSignal.timeout(8000),
      });

      if (!upstream.ok) {
        return json({ error: "catalog_unavailable" }, 502);
      }

      const rows = await upstream.json();
      if (!Array.isArray(rows)) {
        return json({ error: "invalid_catalog" }, 502);
      }

      // Only fields required by the app are returned. No database metadata,
      // credentials, or administrative fields are exposed.
      const stations = rows.map((row) => ({
        id: row.id,
        name: row.name,
        description: row.description,
        coverUrl: row.cover_url,
        streamUrl: row.stream_url,
        category: row.category,
        sortOrder: row.sort_order,
      }));

      return json({ version: 1, stations });
    } catch {
      return json({ error: "catalog_unavailable" }, 502);
    }
  },
};
