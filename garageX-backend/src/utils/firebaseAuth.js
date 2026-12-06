const https = require("https");
const jwt = require("jsonwebtoken");

const CERTS_URL = "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
const DEFAULT_PROJECT_ID = "garejx-5250c";

let cachedCerts = null;
let certsExpiryMs = 0;

function fetchGoogleCerts() {
  if (cachedCerts && Date.now() < certsExpiryMs) {
    return Promise.resolve(cachedCerts);
  }
  return new Promise((resolve, reject) => {
    https
      .get(CERTS_URL, (res) => {
        let raw = "";
        res.on("data", (c) => (raw += c));
        res.on("end", () => {
          try {
            if (res.statusCode !== 200) {
              return reject(new Error("Failed to fetch Firebase verification certificates"));
            }
            const parsed = JSON.parse(raw);
            const cc = res.headers["cache-control"] || "";
            const match = cc.match(/max-age=(\d+)/);
            const maxAgeSec = match ? Number(match[1]) : 3600;
            cachedCerts = parsed;
            certsExpiryMs = Date.now() + maxAgeSec * 1000;
            resolve(parsed);
          } catch (err) {
            reject(err);
          }
        });
      })
      .on("error", reject);
  });
}

async function verifyFirebaseIdToken(idToken) {
  if (typeof idToken !== "string" || !idToken.trim()) {
    throw new Error("Firebase ID token is required");
  }
  const projectId = process.env.FIREBASE_PROJECT_ID || DEFAULT_PROJECT_ID;
  const decodedHeader = jwt.decode(idToken, { complete: true });
  if (!decodedHeader || !decodedHeader.header || !decodedHeader.header.kid) {
    throw new Error("Malformed Firebase ID token");
  }

  const certs = await fetchGoogleCerts();
  const cert = certs[decodedHeader.header.kid];
  if (!cert) {
    throw new Error("Unable to match Firebase signing certificate");
  }

  const payload = jwt.verify(idToken, cert, {
    algorithms: ["RS256"],
    audience: projectId,
    issuer: `https://securetoken.google.com/${projectId}`
  });

  if (!payload.sub) {
    throw new Error("Invalid Firebase token subject");
  }
  return payload;
}

module.exports = { verifyFirebaseIdToken };
