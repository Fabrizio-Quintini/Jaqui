const crypto = require("node:crypto");
const http = require("node:http");
const path = require("node:path");

const { openDatabase } = require("../shared/db");
const { handleOptions, readJsonBody, sendJson } = require("../shared/http");

const PORT = Number(process.env.PORT || 8080);

const db = openDatabase(
  path.join(__dirname, "data", "auth.db"),
  `CREATE TABLE IF NOT EXISTS usuarios (
     correo TEXT PRIMARY KEY,
     nombre TEXT NOT NULL,
     password_hash TEXT NOT NULL,
     creado_en TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
   )`
);

function normalizarCorreo(correo) {
  return String(correo || "").trim().toLowerCase();
}

function hashPassword(password) {
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return `${salt}:${hash}`;
}

function verificarPassword(password, guardado) {
  const [salt, hash] = String(guardado || "").split(":");
  if (!salt || !hash) return false;
  const esperado = Buffer.from(hash, "hex");
  const actual = crypto.scryptSync(password, salt, esperado.length);
  return esperado.length === actual.length && crypto.timingSafeEqual(esperado, actual);
}

const server = http.createServer(async (req, res) => {
  if (handleOptions(req, res)) return;

  const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);

  try {
    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { servicio: "auth-service", estado: "ok" });
    }

    if (req.method === "POST" && url.pathname === "/register") {
      const body = await readJsonBody(req);
      const correo = normalizarCorreo(body.correo);
      const nombre = String(body.nombre || "").trim();
      const password = String(body.password || "");

      if (!nombre || !correo.includes("@") || password.length < 8) {
        return sendJson(res, 400, { error: "Datos de registro inválidos" });
      }

      const existe = db.prepare("SELECT correo FROM usuarios WHERE correo = ?").get(correo);
      if (existe) {
        return sendJson(res, 409, { error: "El correo ya está registrado" });
      }

      db.prepare(
        "INSERT INTO usuarios (correo, nombre, password_hash) VALUES (?, ?, ?)"
      ).run(correo, nombre, hashPassword(password));

      return sendJson(res, 201, { correo, nombre, mensaje: "Usuario registrado" });
    }

    if (req.method === "POST" && url.pathname === "/login") {
      const body = await readJsonBody(req);
      const correo = normalizarCorreo(body.correo);
      const password = String(body.password || "");

      const usuario = db.prepare(
        "SELECT correo, nombre, password_hash FROM usuarios WHERE correo = ?"
      ).get(correo);

      if (!usuario || !verificarPassword(password, usuario.password_hash)) {
        return sendJson(res, 401, { error: "Credenciales inválidas" });
      }

      return sendJson(res, 200, {
        correo: usuario.correo,
        nombre: usuario.nombre,
        mensaje: "Login correcto"
      });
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
  console.log(`auth-service escuchando en http://localhost:${PORT}`);
});
