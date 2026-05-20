import fetch from "node-fetch";

let cached = { token: null, exp: 0 };

// ------------------ TOKEN ------------------
async function fetchToken(clientId, clientSecret) {
  const now = Date.now();

  if (cached.token && now < cached.exp) return cached.token;

  const r = await fetch("https://accounts.spotify.com/api/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "client_credentials",
      client_id: clientId,
      client_secret: clientSecret
    })
  });

  const j = await r.json();
  cached = {
    token: j.access_token,
    exp: now + (j.expires_in - 60) * 1000
  };

  return cached.token;
}

// ------------------ FULL ARTIST + ALBUM SEARCH ------------------
export async function searchArtist(q, clientId, clientSecret) {
  const token = await fetchToken(clientId, clientSecret);

  // 1. Search the artist
  const searchURL = new URL("https://api.spotify.com/v1/search");
  searchURL.searchParams.set("q", q);
  searchURL.searchParams.set("type", "artist");
  searchURL.searchParams.set("limit", "1");

  const r = await fetch(searchURL, {
    headers: { Authorization: `Bearer ${token}` }
  });

  if (!r.ok) throw new Error(`Spotify search failed ${r.status}`);

  const data = await r.json();

  if (!data.artists.items.length) {
    return { artist: null, albums: [] };
  }

  const artist = data.artists.items[0];

  // 2. Fetch the artist’s albums
  const albumsURL = `https://api.spotify.com/v1/artists/${artist.id}/albums?include_groups=album,single&limit=10`;

  const r2 = await fetch(albumsURL, {
    headers: { Authorization: `Bearer ${token}` }
  });

  const albums = await r2.json();

  return {
    artist: {
      id: artist.id,
      name: artist.name,
      followers: artist.followers.total,
      popularity: artist.popularity,
      image: artist.images?.[0]?.url || null,
      spotify_url: artist.external_urls.spotify
    },
    albums: albums.items.map(a => ({
      id: a.id,
      name: a.name,
      image: a.images?.[0]?.url || null,
      release_date: a.release_date,
      spotify_url: a.external_urls.spotify
    }))
  };
}
