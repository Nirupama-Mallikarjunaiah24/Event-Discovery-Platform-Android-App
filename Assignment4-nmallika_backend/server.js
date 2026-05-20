// ------------------ IMPORTS ------------------
import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import path from "path";
import { fileURLToPath } from "url";
import fetch from "node-fetch";

import { tmSuggest, tmEvents, tmEventById } from "./ticketmaster.js";
import { searchArtist } from "./spotify.js";
import { createFavoritesRepo } from "./favorites.js";

dotenv.config();

// ------------------ APP SETUP ------------------
const app = express();
app.use(express.json());
app.use(cors());

// ------------------ MONGODB ------------------
let repo;
async function initMongo() {
  try {
    repo = await createFavoritesRepo({
      uri: process.env.MONGODB_URI,
      dbName: process.env.MONGODB_DB,
      collName: process.env.MONGODB_COLLECTION,
    });
    console.log("✅ Connected to MongoDB");
  } catch (e) {
    console.error("❌ Mongo error", e);
  }
}
initMongo();

// ------------------ SUGGEST ------------------
app.get("/api/suggest", async (req, res) => {
  try {
    const data = await tmSuggest(
      req.query.keyword || "",
      process.env.TM_API_KEY
    );
    res.json(data);
  } catch (e) {
    console.error("❌ TM Suggest error:", e.message);
    res.status(500).json({ error: e.message });
  }
});

// ------------------ EVENTS (✅ GENRE + LOCATION WORKING) ------------------
app.get("/api/events", async (req, res) => {
  try {
    console.log("🧪 RAW QUERY:", req.query);

    const {
      keyword,
      segmentId,   // ✅ READ DIRECTLY FROM ANDROID
      radius = 10,
      unit = "miles",
      lat,
      lon,
      location,
    } = req.query;

    if (!keyword || !keyword.trim()) {
      return res.status(400).json({ error: "Keyword is required" });
    }

    let finalLat = Number(lat);
    let finalLon = Number(lon);

    // ✅ If location string provided → geocode
    if (location && location.trim().length > 2) {
      const geoUrl = `https://maps.googleapis.com/maps/api/geocode/json?address=${encodeURIComponent(
        location.trim()
      )}&key=${process.env.GOOGLE_API_KEY}`;

      const geoData = await fetch(geoUrl).then(r => r.json());
      if (geoData.status === "OK") {
        finalLat = geoData.results[0].geometry.location.lat;
        finalLon = geoData.results[0].geometry.location.lng;
      }
    }

    // ✅ Fallback (LA)
    if (isNaN(finalLat) || isNaN(finalLon)) {
      finalLat = 34.0522;
      finalLon = -118.2437;
    }

    console.log("🎯 TM Search:", {
      keyword,
      segmentId,
      radius,
      lat: finalLat,
      lon: finalLon,
    });

    const data = await tmEvents(
      {
        keyword,
        segmentId: segmentId || undefined, // ✅ PASS THROUGH
        radius,
        unit,
        lat: finalLat,
        lon: finalLon,
      },
      process.env.TM_API_KEY
    );

    res.json(data);
  } catch (e) {
    console.error("❌ TM Events error:", e.message);
    res.status(500).json({ error: "Failed to fetch events" });
  }
});

// ------------------ EVENT BY ID ------------------
app.get("/api/event/:id", async (req, res) => {
  try {
    const data = await tmEventById(req.params.id, process.env.TM_API_KEY);
    res.json(data);
  } catch (e) {
    console.error("❌ EventById error:", e.message);
    res.status(500).json({ error: "Failed to fetch event" });
  }
});

// ------------------ SPOTIFY ------------------
app.get("/api/spotify/artist", async (req, res) => {
  try {
    const data = await searchArtist(
      req.query.q,
      process.env.SPOTIFY_CLIENT_ID,
      process.env.SPOTIFY_CLIENT_SECRET
    );
    res.json(data);
  } catch (e) {
    console.error("❌ Spotify error:", e.message);
    res.status(500).json({ error: e.message });
  }
});

// ------------------ FAVORITES ------------------
app.get("/api/favorites", async (req, res) => {
  res.json(await repo.all());
});

app.post("/api/favorites", async (req, res) => {
  await repo.add(req.body);
  res.json({ ok: true });
});

app.delete("/api/favorites/:id", async (req, res) => {
  await repo.remove(req.params.id);
  res.json({ ok: true });
});

// ------------------ STATIC ------------------
const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const distPath = path.resolve(__dirname, "./dist");
app.use(express.static(distPath));

app.get(/^\/(?!api).*/, (req, res) => {
  res.sendFile(path.join(distPath, "index.html"));
});

// ------------------ START ------------------
const PORT = process.env.PORT || 8080;
app.listen(PORT, () =>
  console.log(`✅ Server listening on ${PORT}`)
);
