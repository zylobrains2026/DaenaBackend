/**
 * fix-image-urls.js
 *
 * Fixes product image URLs that were saved as:
 *   "http://localhost:8080https://res.cloudinary.com/..."
 * and strips the bad prefix, leaving only the Cloudinary URL.
 *
 * Run from the backend/backend directory:
 *   node fix-image-urls.js
 *
 * Reads DB credentials from application-local.properties automatically.
 * Or pass a connection string as an argument:
 *   node fix-image-urls.js "postgresql://user:pass@host:5432/db"
 */

const { Client } = require("pg");
const fs = require("fs");
const path = require("path");

// ── Resolve connection string ─────────────────────────────────────────────────

function getConnectionString() {
  // 1. CLI argument takes priority
  if (process.argv[2]) return process.argv[2];

  // 2. Read from application-local.properties
  const propsPath = path.join(
    __dirname,
    "src/main/resources/application-local.properties"
  );

  if (!fs.existsSync(propsPath)) {
    console.error("Could not find application-local.properties");
    process.exit(1);
  }

  const lines = fs.readFileSync(propsPath, "utf-8").split("\n");
  const get = (key) => {
    const line = lines.find((l) => l.trim().startsWith(key + "="));
    return line ? line.split("=").slice(1).join("=").trim() : null;
  };

  const url      = get("spring.datasource.url");      // jdbc:postgresql://host:5432/db
  const username = get("spring.datasource.username");
  const password = get("spring.datasource.password");

  if (!url) { console.error("spring.datasource.url not found"); process.exit(1); }

  // Convert jdbc:postgresql:// → postgresql://
  const pgUrl = url.replace(/^jdbc:/, "");
  return `${pgUrl.split("://")[0]}://${username}:${encodeURIComponent(password)}@${pgUrl.split("://")[1]}`;
}

// ── Main ──────────────────────────────────────────────────────────────────────

async function main() {
  const connStr = getConnectionString();
  console.log("\n🔌 Connecting to database…");

  const client = new Client({
    connectionString: connStr,
    ssl: { rejectUnauthorized: false },
  });

  await client.connect();
  console.log("✅ Connected\n");

  // Find all broken URLs
  const findRes = await client.query(`
    SELECT id, url
    FROM product_images
    WHERE url LIKE 'http://localhost:8080https://%'
       OR url LIKE 'http://localhost:8080http://%'
  `);

  if (findRes.rowCount === 0) {
    console.log("✅ No broken image URLs found — nothing to fix.");
    await client.end();
    return;
  }

  console.log(`Found ${findRes.rowCount} broken image(s):\n`);
  findRes.rows.forEach((row) => {
    const fixed = row.url.replace(/^http:\/\/localhost:8080/, "");
    console.log(`  ID: ${row.id}`);
    console.log(`  OLD: ${row.url}`);
    console.log(`  NEW: ${fixed}\n`);
  });

  // Fix them
  const fixRes = await client.query(`
    UPDATE product_images
    SET url = REGEXP_REPLACE(url, '^http://localhost:8080', '')
    WHERE url LIKE 'http://localhost:8080https://%'
       OR url LIKE 'http://localhost:8080http://%'
    RETURNING id, url
  `);

  console.log(`✅ Fixed ${fixRes.rowCount} image URL(s):\n`);
  fixRes.rows.forEach((row) => console.log(`  ✓ ${row.id} → ${row.url}`));

  await client.end();
  console.log("\n🎉 Done.\n");
}

main().catch((err) => {
  console.error("❌ Error:", err.message);
  process.exit(1);
});
