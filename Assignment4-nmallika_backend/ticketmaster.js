import fetch from "node-fetch";

const TM_BASE = "https://app.ticketmaster.com/discovery/v2";

export async function tmSuggest(keyword, apiKey) {
  const url = new URL(`${TM_BASE}/suggest`);
  url.searchParams.set("apikey", apiKey);
  url.searchParams.set("keyword", keyword || "");

  const r = await fetch(url);
  if (!r.ok) throw new Error(`TM suggest failed ${r.status}`);
  return r.json();
}

export async function tmEvents(
  { keyword, segmentId, radius = 10, lat, lon, unit = "miles" },
  apiKey
) {
  const url = new URL(`${TM_BASE}/events.json`);
  url.searchParams.set("apikey", apiKey);

  if (keyword) url.searchParams.set("keyword", keyword);
  if (segmentId) url.searchParams.set("segmentId", segmentId);
  if (radius) url.searchParams.set("radius", radius);
  if (unit) url.searchParams.set("unit", unit);

  // ✅ Correct and guaranteed valid lat/long handling
  const finalLat =
    typeof lat === "number" && !isNaN(lat) ? lat : 34.0522; // default: LA
  const finalLon =
    typeof lon === "number" && !isNaN(lon) ? lon : -118.2437;

  url.searchParams.set("latlong", `${finalLat},${finalLon}`);
  url.searchParams.set("size", "20");

  console.log("📍 TM API Request →", url.toString());

  const r = await fetch(url);
  if (!r.ok) {
    const text = await r.text().catch(() => "");
    throw new Error(`TM events failed ${r.status}: ${text}`);
  }
  return r.json();
}



export async function tmEventById(id, apiKey) {
  const url = new URL(`${TM_BASE}/events/${id}.json`);
  url.searchParams.set("apikey", apiKey);

  const r = await fetch(url);
  if (!r.ok) throw new Error(`TM event failed ${r.status}`);
  return r.json();
}
