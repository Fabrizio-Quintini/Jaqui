const http = require("node:http");
const path = require("node:path");

const { openDatabase } = require("../shared/db");
const { handleOptions, sendJson } = require("../shared/http");

const PORT = Number(process.env.PORT || 8081);
const API_GOOGLE = "https://translate.googleapis.com/translate_a/single";
const API_MYMEMORY = "https://api.mymemory.translated.net/get";

const db = openDatabase(
  path.join(__dirname, "data", "contenido.db"),
  `CREATE TABLE IF NOT EXISTS palabras (
     turco TEXT PRIMARY KEY,
     espanol TEXT NOT NULL,
     imagen TEXT NOT NULL,
     actualizado_en TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
   )`
);

const semilla = [
  ["Araba", "Auto", "🚗"],
  ["Otobüs", "Autobús", "🚌"],
  ["Tren", "Tren", "🚆"],
  ["Uçak", "Avión", "✈️"],
  ["Bisiklet", "Bicicleta", "🚲"],
  ["Gemi", "Barco", "🚢"],
  ["Kitap", "Libro", "📚"],
  ["Elma", "Manzana", "🍎"],
  ["Su", "Agua", "💧"],
  ["Kedi", "Gato", "🐱"],
  ["Köpek", "Perro", "🐶"],
  ["Anne", "Madre", "👩"],
  ["Baba", "Padre", "👨"],
  ["Ev", "Casa", "🏠"],
  ["Güneş", "Sol", "☀️"]
];

const insertar = db.prepare(
  "INSERT OR IGNORE INTO palabras (turco, espanol, imagen) VALUES (?, ?, ?)"
);
for (const palabra of semilla) insertar.run(...palabra);

async function traducirConGoogle(turco) {
  const url = `${API_GOOGLE}?client=gtx&sl=tr&tl=es&dt=t&q=${encodeURIComponent(turco)}`;
  const respuesta = await fetch(url, { signal: AbortSignal.timeout(5000) });
  if (!respuesta.ok) throw new Error(`Google Translate respondió ${respuesta.status}`);

  const datos = await respuesta.json();
  const texto = String(datos?.[0]?.[0]?.[0] || "").trim();
  if (!texto) throw new Error("Google Translate no devolvió una traducción válida");
  return texto;
}

async function traducirConMyMemory(turco) {
  const url = `${API_MYMEMORY}?q=${encodeURIComponent(turco)}&langpair=tr%7Ces`;
  const respuesta = await fetch(url, { signal: AbortSignal.timeout(5000) });
  if (!respuesta.ok) throw new Error(`MyMemory respondió ${respuesta.status}`);

  const datos = await respuesta.json();
  const texto = String(datos?.responseData?.translatedText || "").trim();
  if (!texto || /MYMEMORY WARNING/i.test(texto)) {
    throw new Error("MyMemory no devolvió una traducción válida");
  }
  return texto;
}

async function traducirConApiExterna(turco) {
  try {
    return { texto: await traducirConGoogle(turco), proveedor: "google-translate" };
  } catch (errorGoogle) {
    return { texto: await traducirConMyMemory(turco), proveedor: "mymemory" };
  }
}

async function obtenerTraduccion(turco, forzar = false) {
  const fila = db.prepare("SELECT turco, espanol, imagen FROM palabras WHERE turco = ?").get(turco);
  if (!fila) return null;

  if (!forzar && fila.espanol) {
    return { ...fila, fuente: "base de datos" };
  }

  try {
    const { texto, proveedor } = await traducirConApiExterna(turco);
    db.prepare("UPDATE palabras SET espanol = ?, actualizado_en = CURRENT_TIMESTAMP WHERE turco = ?")
      .run(texto, turco);
    return { turco, espanol: texto, imagen: fila.imagen, fuente: "api-externa", proveedor };
  } catch (error) {
    return {
      ...fila,
      fuente: "copia-local",
      aviso: String(error && error.message ? error.message : error)
    };
  }
}

const server = http.createServer(async (req, res) => {
  if (handleOptions(req, res)) return;

  const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);

  try {
    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { servicio: "contenido-service", estado: "ok" });
    }

    if (req.method === "GET" && url.pathname === "/palabras") {
      const palabras = db.prepare(
        "SELECT turco, espanol, imagen FROM palabras ORDER BY rowid"
      ).all();
      return sendJson(res, 200, palabras);
    }

    if (req.method === "GET" && url.pathname === "/traduccion") {
      const turco = String(url.searchParams.get("turco") || "").trim();
      if (!turco) return sendJson(res, 400, { error: "Falta el parámetro turco" });

      const traduccion = await obtenerTraduccion(turco, url.searchParams.get("forzar") === "1");
      if (!traduccion) return sendJson(res, 404, { error: "Palabra no encontrada" });
      return sendJson(res, 200, traduccion);
    }

    if (req.method === "GET" && url.pathname === "/palabras/actualizar") {
      const palabras = db.prepare("SELECT turco FROM palabras").all();
      const resultados = [];
      for (const { turco } of palabras) {
        resultados.push(await obtenerTraduccion(turco, true));
      }
      return sendJson(res, 200, { actualizadas: resultados.length, resultados });
    }

    return sendJson(res, 404, { error: "Endpoint no encontrado" });
  } catch (error) {
    return sendJson(res, 500, {
      error: "Error interno",
      detalle: String(error && error.message ? error.message : error)
    });
  }
});

server.listen(PORT, () => {
  console.log(`contenido-service escuchando en http://localhost:${PORT}`);
});
