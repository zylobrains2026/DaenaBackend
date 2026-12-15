/**
 * Daena Harlandé — Full Database Seed Script
 * Run: node seed.js
 * 
 * Seeds: 3 categories, 7 subcategories, 15 products, 60+ variants, 20 orders
 */

const BASE = "http://localhost:8080/api";
const ADMIN_EMAIL    = "admin@ecommerce.com";
const ADMIN_PASSWORD = "admin123";

// ── Helpers ────────────────────────────────────────────────────────────────

async function req(method, path, body, token) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers["Authorization"] = `Bearer ${token}`;
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  if (!res.ok) {
    console.error(`  ✗ ${method} ${path} → ${res.status}: ${text.slice(0, 200)}`);
    return null;
  }
  try { return JSON.parse(text); } catch { return text; }
}

function sleep(ms) { return new Promise(r => setTimeout(r, ms)); }

function daysAgo(n) {
  const d = new Date();
  d.setDate(d.getDate() - n);
  return d.toISOString();
}

function rand(min, max) { return Math.floor(Math.random() * (max - min + 1)) + min; }
function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }

// ── Step 1: Login ──────────────────────────────────────────────────────────

async function login() {
  console.log("\n── Step 1: Logging in as admin ──");
  const data = await req("POST", "/auth/login", {
    email: ADMIN_EMAIL,
    password: ADMIN_PASSWORD,
  });
  if (!data?.token) { console.error("Login failed"); process.exit(1); }
  console.log("  ✓ Logged in:", data.email);
  return data.token;
}

// ── Step 2: Categories & Subcategories ────────────────────────────────────

const CATEGORIES = [
  { name: "Knitwear",    slug: "knitwear",    description: "Luxury cashmere and merino knitwear",        displayOrder: 1 },
  { name: "Trousers",    slug: "trousers",    description: "Tailored and casual bottoms",                displayOrder: 2 },
  { name: "Accessories", slug: "accessories", description: "Scarves, hats, and leather accessories",    displayOrder: 3 },
];

const SUBCATEGORIES = [
  { name: "Cashmere Jumpers",    slug: "cashmere-jumpers",    categorySlug: "knitwear",    displayOrder: 1 },
  { name: "Merino Cardigans",    slug: "merino-cardigans",    categorySlug: "knitwear",    displayOrder: 2 },
  { name: "Polo Knits",          slug: "polo-knits",          categorySlug: "knitwear",    displayOrder: 3 },
  { name: "Denim Trousers",      slug: "denim-trousers",      categorySlug: "trousers",    displayOrder: 1 },
  { name: "Wool Trousers",       slug: "wool-trousers",       categorySlug: "trousers",    displayOrder: 2 },
  { name: "Cashmere Scarves",    slug: "cashmere-scarves",    categorySlug: "accessories", displayOrder: 1 },
  { name: "Leather Accessories", slug: "leather-accessories", categorySlug: "accessories", displayOrder: 2 },
];

async function seedCategories(token) {
  console.log("\n── Step 2: Seeding categories & subcategories ──");
  const catMap = {}; // slug → id

  // Check existing
  const existing = await req("GET", "/categories", null, token) || [];
  for (const c of existing) catMap[c.slug] = c.id;

  for (const cat of CATEGORIES) {
    if (catMap[cat.slug]) {
      console.log(`  ↷ Category exists: ${cat.name}`);
    } else {
      const created = await req("POST", "/categories", { ...cat, isActive: true }, token);
      if (created) { catMap[cat.slug] = created.id; console.log(`  ✓ Category: ${cat.name}`); }
    }
  }

  // Subcategories
  const subMap = {}; // slug → id
  const existingSubs = await req("GET", "/subcategories", null, token) || [];
  for (const s of existingSubs) subMap[s.slug] = s.id;

  for (const sub of SUBCATEGORIES) {
    if (subMap[sub.slug]) {
      console.log(`  ↷ Subcategory exists: ${sub.name}`);
    } else {
      const categoryId = catMap[sub.categorySlug];
      if (!categoryId) { console.error(`  ✗ No category for ${sub.categorySlug}`); continue; }
      const created = await req("POST", "/subcategories", {
        name: sub.name, slug: sub.slug, categoryId,
        displayOrder: sub.displayOrder, isActive: true,
      }, token);
      if (created) { subMap[sub.slug] = created.id; console.log(`  ✓ Subcategory: ${sub.name}`); }
    }
  }

  return subMap;
}

// ── Step 3: Products ───────────────────────────────────────────────────────

function products(subMap) {
  return [
    // ── Cashmere Jumpers ──
    {
      name: "Mongolian Cashmere Crewneck",
      slug: "mongolian-cashmere-crewneck",
      description: "Crafted from pure Grade-A Mongolian cashmere, this crewneck sweater offers unparalleled softness and warmth. The relaxed silhouette drapes beautifully with a natural hand-feel that only improves with age. A cornerstone of the Deana Harlandé wardrobe.",
      subcategoryId: subMap["cashmere-jumpers"],
      basePrice: 18500,
      material: "100% Grade-A Mongolian Cashmere",
      careInstructions: "Hand wash cold. Dry flat away from direct sunlight. Do not tumble dry.",
      fitNotes: "Relaxed fit. We recommend sizing down for a closer silhouette.",
      weightGrams: 420,
      isActive: true, isFeatured: true, isBestSeller: true,
      variants: [
        { size: "S",  color: "Ivory",       colorHex: "#FFFFF0", stock: 8  },
        { size: "M",  color: "Ivory",       colorHex: "#FFFFF0", stock: 12 },
        { size: "L",  color: "Ivory",       colorHex: "#FFFFF0", stock: 10 },
        { size: "XL", color: "Ivory",       colorHex: "#FFFFF0", stock: 6  },
        { size: "S",  color: "Charcoal",    colorHex: "#36454F", stock: 7  },
        { size: "M",  color: "Charcoal",    colorHex: "#36454F", stock: 15 },
        { size: "L",  color: "Charcoal",    colorHex: "#36454F", stock: 11 },
        { size: "XL", color: "Charcoal",    colorHex: "#36454F", stock: 5  },
      ],
    },
    {
      name: "Cashmere Turtleneck Pullover",
      slug: "cashmere-turtleneck-pullover",
      description: "A refined turtleneck in pure Mongolian cashmere. The high ribbed neck provides warmth without bulk, while the slim body maintains a clean silhouette. Available in a carefully edited palette of neutral tones suited to the modern gentleman's wardrobe.",
      subcategoryId: subMap["cashmere-jumpers"],
      basePrice: 21500,
      material: "100% Grade-A Mongolian Cashmere",
      careInstructions: "Hand wash cold in mild detergent. Reshape and dry flat.",
      fitNotes: "Slim fit through body. True to size.",
      weightGrams: 390,
      isActive: true, isFeatured: true, isBestSeller: false,
      variants: [
        { size: "S",  color: "Camel",       colorHex: "#C19A6B", stock: 6  },
        { size: "M",  color: "Camel",       colorHex: "#C19A6B", stock: 9  },
        { size: "L",  color: "Camel",       colorHex: "#C19A6B", stock: 7  },
        { size: "XL", color: "Camel",       colorHex: "#C19A6B", stock: 4  },
        { size: "M",  color: "Navy",        colorHex: "#1B2A4A", stock: 10 },
        { size: "L",  color: "Navy",        colorHex: "#1B2A4A", stock: 8  },
      ],
    },
    {
      name: "Fine-Gauge Cashmere V-Neck",
      slug: "fine-gauge-cashmere-vneck",
      description: "A finely knitted V-neck in two-ply cashmere — lighter than our standard weight and suited to layering over shirts or wearing as a standalone piece in transitional weather. The ribbed neck, cuffs, and hem provide subtle definition.",
      subcategoryId: subMap["cashmere-jumpers"],
      basePrice: 16500,
      material: "100% Two-Ply Mongolian Cashmere",
      careInstructions: "Hand wash cold. Dry flat.",
      fitNotes: "Classic fit. Pairs well over a dress shirt.",
      weightGrams: 290,
      isActive: true, isFeatured: false, isBestSeller: true,
      variants: [
        { size: "S",  color: "Stone Grey",  colorHex: "#928E85", stock: 5  },
        { size: "M",  color: "Stone Grey",  colorHex: "#928E85", stock: 14 },
        { size: "L",  color: "Stone Grey",  colorHex: "#928E85", stock: 9  },
        { size: "XL", color: "Stone Grey",  colorHex: "#928E85", stock: 3  },
        { size: "M",  color: "Cream",       colorHex: "#F5F5DC", stock: 8  },
        { size: "L",  color: "Cream",       colorHex: "#F5F5DC", stock: 6  },
      ],
    },
    // ── Merino Cardigans ──
    {
      name: "Merino Wool Cardigan",
      slug: "merino-wool-cardigan",
      description: "A full-button cardigan in superfine Australian merino wool. The structured ribbing at the placket, cuffs and hem lends substance, while the natural temperature-regulation of merino keeps the wearer comfortable across seasons. An essential layer.",
      subcategoryId: subMap["merino-cardigans"],
      basePrice: 14500,
      material: "100% Superfine Australian Merino Wool",
      careInstructions: "Machine washable on wool cycle, 30°C. Dry flat.",
      fitNotes: "Relaxed, layering fit. Consider sizing up for a fuller drape.",
      weightGrams: 480,
      isActive: true, isFeatured: true, isBestSeller: true,
      variants: [
        { size: "S",  color: "Oatmeal",     colorHex: "#D3C9B6", stock: 7  },
        { size: "M",  color: "Oatmeal",     colorHex: "#D3C9B6", stock: 13 },
        { size: "L",  color: "Oatmeal",     colorHex: "#D3C9B6", stock: 10 },
        { size: "XL", color: "Oatmeal",     colorHex: "#D3C9B6", stock: 6  },
        { size: "M",  color: "Forest",      colorHex: "#355E3B", stock: 8  },
        { size: "L",  color: "Forest",      colorHex: "#355E3B", stock: 7  },
        { size: "XL", color: "Forest",      colorHex: "#355E3B", stock: 3  },
      ],
    },
    {
      name: "Merino Zip-Through",
      slug: "merino-zip-through",
      description: "A half-zip pullover in midweight Australian merino, with a clean neckline and minimal detailing. The underarm and side panels allow full range of movement. Equally suited to the city commute and weekend leisure.",
      subcategoryId: subMap["merino-cardigans"],
      basePrice: 12500,
      material: "100% Australian Merino Wool",
      careInstructions: "Machine wash on wool cycle. Tumble dry low.",
      fitNotes: "Athletic slim fit. True to size.",
      weightGrams: 410,
      isActive: true, isFeatured: false, isBestSeller: false,
      variants: [
        { size: "S",  color: "Navy",        colorHex: "#1B2A4A", stock: 8  },
        { size: "M",  color: "Navy",        colorHex: "#1B2A4A", stock: 15 },
        { size: "L",  color: "Navy",        colorHex: "#1B2A4A", stock: 12 },
        { size: "XL", color: "Navy",        colorHex: "#1B2A4A", stock: 7  },
        { size: "M",  color: "Burgundy",    colorHex: "#722F37", stock: 9  },
        { size: "L",  color: "Burgundy",    colorHex: "#722F37", stock: 5  },
      ],
    },
    // ── Polo Knits ──
    {
      name: "Fine Knit Polo Shirt",
      slug: "fine-knit-polo-shirt",
      description: "A finely knitted polo in a cashmere-merino blend — the ideal compromise between formality and comfort. The two-button placket, ribbed collar, and open hem create a silhouette that works equally well tucked or untucked.",
      subcategoryId: subMap["polo-knits"],
      basePrice: 13500,
      material: "70% Merino Wool, 30% Cashmere",
      careInstructions: "Hand wash cold. Dry flat.",
      fitNotes: "Classic polo fit. Slightly longer at back.",
      weightGrams: 300,
      isActive: true, isFeatured: true, isBestSeller: true,
      variants: [
        { size: "S",  color: "Ivory",       colorHex: "#FFFFF0", stock: 10 },
        { size: "M",  color: "Ivory",       colorHex: "#FFFFF0", stock: 18 },
        { size: "L",  color: "Ivory",       colorHex: "#FFFFF0", stock: 14 },
        { size: "XL", color: "Ivory",       colorHex: "#FFFFF0", stock: 8  },
        { size: "S",  color: "Sage",        colorHex: "#8F9779", stock: 7  },
        { size: "M",  color: "Sage",        colorHex: "#8F9779", stock: 11 },
        { size: "L",  color: "Sage",        colorHex: "#8F9779", stock: 9  },
      ],
    },
    // ── Denim Trousers ──
    {
      name: "Japanese Selvedge Denim",
      slug: "japanese-selvedge-denim",
      description: "Constructed from premium selvedge denim sourced from an Okayama mill with over a century of denim expertise. The raw indigo fabric has been lightly washed to soften the hand-feel while preserving the characteristic fade potential of a true selvedge cloth.",
      subcategoryId: subMap["denim-trousers"],
      basePrice: 22500,
      material: "100% Japanese Selvedge Denim (14oz)",
      careInstructions: "Wash inside out in cold water. Air dry. Do not tumble dry.",
      fitNotes: "Slim straight leg. Rises slightly above the natural waist.",
      weightGrams: 820,
      isActive: true, isFeatured: true, isBestSeller: true,
      variants: [
        { size: "30",  color: "Raw Indigo",   colorHex: "#1C3D6E", stock: 6  },
        { size: "31",  color: "Raw Indigo",   colorHex: "#1C3D6E", stock: 9  },
        { size: "32",  color: "Raw Indigo",   colorHex: "#1C3D6E", stock: 11 },
        { size: "33",  color: "Raw Indigo",   colorHex: "#1C3D6E", stock: 7  },
        { size: "34",  color: "Raw Indigo",   colorHex: "#1C3D6E", stock: 5  },
        { size: "32",  color: "One Wash",     colorHex: "#3A5A8C", stock: 8  },
        { size: "33",  color: "One Wash",     colorHex: "#3A5A8C", stock: 6  },
        { size: "34",  color: "One Wash",     colorHex: "#3A5A8C", stock: 4  },
      ],
    },
    {
      name: "Japanese Slim-Fit Chino",
      slug: "japanese-slim-fit-chino",
      description: "A tailored chino trouser in a tightly woven Japanese cotton twill. The fabric has a natural sheen and a slight structure that holds its shape through wear. Available in a palette of classic neutrals that complement the knitwear collection.",
      subcategoryId: subMap["denim-trousers"],
      basePrice: 16500,
      material: "98% Japanese Cotton Twill, 2% Elastane",
      careInstructions: "Machine wash at 30°C. Iron on medium heat.",
      fitNotes: "Slim through thigh and leg. Mid-rise.",
      weightGrams: 620,
      isActive: true, isFeatured: false, isBestSeller: false,
      variants: [
        { size: "30",  color: "Sand",         colorHex: "#C2B280", stock: 5  },
        { size: "31",  color: "Sand",         colorHex: "#C2B280", stock: 8  },
        { size: "32",  color: "Sand",         colorHex: "#C2B280", stock: 10 },
        { size: "33",  color: "Sand",         colorHex: "#C2B280", stock: 7  },
        { size: "32",  color: "Olive",        colorHex: "#6B6B2A", stock: 9  },
        { size: "33",  color: "Olive",        colorHex: "#6B6B2A", stock: 6  },
        { size: "34",  color: "Olive",        colorHex: "#6B6B2A", stock: 4  },
      ],
    },
    // ── Wool Trousers ──
    {
      name: "Tailored Wool Flannel Trouser",
      slug: "tailored-wool-flannel-trouser",
      description: "Cut from a mid-weight Italian wool flannel, these tailored trousers offer exceptional drape and warmth without excessive weight. A single forward pleat at the front provides comfort in movement, while the slim leg maintains a contemporary silhouette.",
      subcategoryId: subMap["wool-trousers"],
      basePrice: 24500,
      material: "100% Italian Wool Flannel",
      careInstructions: "Dry clean recommended. Lightly steam to refresh between wears.",
      fitNotes: "Single pleat, slim straight leg. Tailored through seat and thigh.",
      weightGrams: 710,
      isActive: true, isFeatured: true, isBestSeller: false,
      variants: [
        { size: "30",  color: "Charcoal",     colorHex: "#36454F", stock: 4  },
        { size: "32",  color: "Charcoal",     colorHex: "#36454F", stock: 7  },
        { size: "33",  color: "Charcoal",     colorHex: "#36454F", stock: 6  },
        { size: "34",  color: "Charcoal",     colorHex: "#36454F", stock: 3  },
        { size: "32",  color: "Medium Grey",  colorHex: "#808080", stock: 5  },
        { size: "33",  color: "Medium Grey",  colorHex: "#808080", stock: 4  },
      ],
    },
    // ── Cashmere Scarves ──
    {
      name: "Cashmere Travel Scarf",
      slug: "cashmere-travel-scarf",
      description: "A generously proportioned scarf in pure Mongolian cashmere — large enough to function as a lightweight travel blanket or shoulder wrap. The fringed ends and plain weave give it a refined simplicity that works with every piece in the collection.",
      subcategoryId: subMap["cashmere-scarves"],
      basePrice: 9500,
      material: "100% Mongolian Cashmere",
      careInstructions: "Hand wash cold. Dry flat away from sunlight.",
      fitNotes: "One size. 190cm × 70cm.",
      weightGrams: 210,
      isActive: true, isFeatured: false, isBestSeller: true,
      variants: [
        { size: "ONE SIZE", color: "Ivory",    colorHex: "#FFFFF0", stock: 20 },
        { size: "ONE SIZE", color: "Camel",    colorHex: "#C19A6B", stock: 18 },
        { size: "ONE SIZE", color: "Charcoal", colorHex: "#36454F", stock: 15 },
        { size: "ONE SIZE", color: "Navy",     colorHex: "#1B2A4A", stock: 12 },
      ],
    },
    {
      name: "Fringed Cashmere Blanket Scarf",
      slug: "fringed-cashmere-blanket-scarf",
      description: "An oversized blanket-weight scarf in heavyweight pure cashmere, hand-fringed at both ends. This piece transitions effortlessly from a neck wrap to a shoulder throw. Limited production ensures exclusivity.",
      subcategoryId: subMap["cashmere-scarves"],
      basePrice: 13500,
      material: "100% Heavyweight Mongolian Cashmere",
      careInstructions: "Hand wash cold or dry clean. Dry flat.",
      fitNotes: "One size. 220cm × 90cm. Oversized wrap style.",
      weightGrams: 380,
      isActive: true, isFeatured: false, isBestSeller: false,
      variants: [
        { size: "ONE SIZE", color: "Stone",    colorHex: "#928E85", stock: 8  },
        { size: "ONE SIZE", color: "Rust",     colorHex: "#B7410E", stock: 6  },
        { size: "ONE SIZE", color: "Cream",    colorHex: "#F5F5DC", stock: 7  },
      ],
    },
    // ── Leather Accessories ──
    {
      name: "Full-Grain Leather Belt",
      slug: "full-grain-leather-belt",
      description: "A single-stitched belt in vegetable-tanned full-grain leather from a tannery in Tuscany, Italy. The 35mm width and solid brass buckle make it equally appropriate for tailored trousers and casual denim. The leather will develop a rich patina with wear.",
      subcategoryId: subMap["leather-accessories"],
      basePrice: 8500,
      material: "Full-Grain Vegetable-Tanned Italian Leather",
      careInstructions: "Condition with leather balm every few months. Avoid prolonged moisture.",
      fitNotes: "Available in waist sizes 32–40. Order your trouser waist size.",
      weightGrams: 180,
      isActive: true, isFeatured: false, isBestSeller: false,
      variants: [
        { size: "32",  color: "Tan",          colorHex: "#D2B48C", stock: 10 },
        { size: "34",  color: "Tan",          colorHex: "#D2B48C", stock: 12 },
        { size: "36",  color: "Tan",          colorHex: "#D2B48C", stock: 8  },
        { size: "38",  color: "Tan",          colorHex: "#D2B48C", stock: 5  },
        { size: "32",  color: "Dark Brown",   colorHex: "#4A2C0A", stock: 9  },
        { size: "34",  color: "Dark Brown",   colorHex: "#4A2C0A", stock: 11 },
        { size: "36",  color: "Dark Brown",   colorHex: "#4A2C0A", stock: 7  },
      ],
    },
    {
      name: "Leather Card Holder",
      slug: "leather-card-holder",
      description: "A minimal four-card holder in full-grain calf leather. The slim profile sits flat in any trouser pocket. The exterior features a single slip pocket for quick-access cards, while the interior holds up to four cards in two slip pockets.",
      subcategoryId: subMap["leather-accessories"],
      basePrice: 5500,
      material: "Full-Grain Calf Leather",
      careInstructions: "Wipe with a dry cloth. Condition occasionally with leather balm.",
      fitNotes: "One size. 10cm × 7.5cm × 0.6cm when empty.",
      weightGrams: 40,
      isActive: true, isFeatured: false, isBestSeller: true,
      variants: [
        { size: "ONE SIZE", color: "Tan",       colorHex: "#D2B48C", stock: 25 },
        { size: "ONE SIZE", color: "Black",     colorHex: "#1A1A1A", stock: 20 },
        { size: "ONE SIZE", color: "Dark Brown",colorHex: "#4A2C0A", stock: 18 },
      ],
    },
    {
      name: "Cashmere Beanie",
      slug: "cashmere-beanie",
      description: "A double-layer ribbed beanie in pure Mongolian cashmere. The double construction provides exceptional warmth without bulk, while the folded cuff adds a relaxed versatility. Fits close to the head without constriction.",
      subcategoryId: subMap["cashmere-scarves"],
      basePrice: 7500,
      material: "100% Mongolian Cashmere",
      careInstructions: "Hand wash cold. Dry flat.",
      fitNotes: "One size fits most. Ribbed stretch construction.",
      weightGrams: 90,
      isActive: true, isFeatured: false, isBestSeller: false,
      variants: [
        { size: "ONE SIZE", color: "Ivory",     colorHex: "#FFFFF0", stock: 15 },
        { size: "ONE SIZE", color: "Charcoal",  colorHex: "#36454F", stock: 12 },
        { size: "ONE SIZE", color: "Camel",     colorHex: "#C19A6B", stock: 10 },
        { size: "ONE SIZE", color: "Black",     colorHex: "#1A1A1A", stock: 14 },
      ],
    },
  ];
}

async function seedProducts(token, subMap) {
  console.log("\n── Step 3: Seeding products & variants ──");
  const productMap = {}; // slug → { id, variantIds[] }

  // Check existing products
  const existing = await req("GET", "/products?page=0&size=100", null, token);
  const existingSlugs = new Set((existing?.content || []).map(p => p.slug));

  for (const p of products(subMap)) {
    if (!p.subcategoryId) {
      console.log(`  ✗ Skipping ${p.name}: subcategory not found`);
      continue;
    }

    let productId;
    if (existingSlugs.has(p.slug)) {
      console.log(`  ↷ Product exists: ${p.name}`);
      const ep = await req("GET", `/products/slug/${p.slug}`, null, token);
      productId = ep?.id;
    } else {
      const { variants, ...productData } = p;
      const created = await req("POST", "/products", productData, token);
      if (!created) continue;
      productId = created.id;
      console.log(`  ✓ Product: ${p.name} (NPR ${p.basePrice.toLocaleString()})`);
    }

    if (!productId) continue;

    // Seed variants
    const existingVariants = await req("GET", `/product-variants/product/${productId}`, null, token) || [];
    const existingVariantKeys = new Set(existingVariants.map(v => `${v.size}-${v.color}`));

    const variantIds = existingVariants.map(v => v.id);
    let newVariants = 0;

    for (const v of p.variants) {
      const key = `${v.size}-${v.color}`;
      if (existingVariantKeys.has(key)) continue;

      const sku = `DH-${p.slug.toUpperCase()}-${v.size}-${v.color.toUpperCase()}`.replace(/\s/g,"-").replace(/[^A-Z0-9-]/g,"");
      const created = await req("POST", "/product-variants", {
        productId,
        size:          v.size,
        color:         v.color,
        colorHex:      v.colorHex,
        stockQuantity: v.stock,
        isAvailable:   true,
        weightGrams:   p.weightGrams || 400,
        sku,
      }, token);
      if (created) { variantIds.push(created.id); newVariants++; }
    }

    if (newVariants > 0) console.log(`    + ${newVariants} variants`);
    productMap[p.slug] = { id: productId, variantIds, basePrice: p.basePrice, name: p.name };
    await sleep(50);
  }

  return productMap;
}

// ── Step 4: Orders ─────────────────────────────────────────────────────────

const CUSTOMERS = [
  { email: "nepal.test@deaneharlande.com", name: "Priya Shrestha" },
  { email: "us.test@deaneharlande.com",    name: "James Carter" },
  { email: "uk.test@deaneharlande.com",    name: "Emily Harrison" },
  { email: "arjun.sharma@gmail.com",       name: "Arjun Sharma",    password: "test123" },
  { email: "sita.rana@gmail.com",          name: "Sita Rana",       password: "test123" },
  { email: "david.lee@gmail.com",          name: "David Lee",       password: "test123" },
  { email: "sarah.jones@gmail.com",        name: "Sarah Jones",     password: "test123" },
];

const PAYMENT_METHODS = ["cash", "card", "bank_transfer"];
const ORDER_DATES_DAYS_AGO = [1, 2, 3, 5, 7, 8, 10, 12, 15, 18, 20, 22, 25, 28, 30, 35, 40, 50, 60, 75];

async function seedOrders(token, productMap) {
  console.log("\n── Step 4: Seeding orders ──");

  // Check existing order count
  const existingOrders = await req("GET", "/admin/orders?page=0&size=1", null, token);
  if (existingOrders?.totalElements >= 15) {
    console.log(`  ↷ ${existingOrders.totalElements} orders already exist, skipping order seeding`);
    return;
  }

  // Build a list of [productName, variantId, price] we can pick from
  const availableItems = [];
  for (const [slug, data] of Object.entries(productMap)) {
    for (const variantId of data.variantIds.slice(0, 3)) { // max 3 variants per product
      availableItems.push({ variantId, productId: data.id, price: data.basePrice, name: data.name });
    }
  }

  if (availableItems.length === 0) {
    console.log("  ✗ No variants available for order seeding");
    return;
  }

  let seeded = 0;
  for (const daysAgoN of ORDER_DATES_DAYS_AGO) {
    const customer = pick(CUSTOMERS);
    const numItems = rand(1, 3);
    const selectedItems = [];
    const usedVariants = new Set();

    for (let i = 0; i < numItems; i++) {
      let item;
      let attempts = 0;
      do { item = pick(availableItems); attempts++; }
      while (usedVariants.has(item.variantId) && attempts < 20);
      if (usedVariants.has(item.variantId)) continue;
      usedVariants.add(item.variantId);
      selectedItems.push({
        variantId: item.variantId,
        productId: item.productId,
        quantity:  rand(1, 2),
        unitPrice: item.price,
      });
    }

    if (selectedItems.length === 0) continue;

    const payload = {
      email:              customer.email,
      password:           customer.password || undefined,
      items:              selectedItems,
      paymentMethod:      pick(PAYMENT_METHODS),
      orderDate:          daysAgo(daysAgoN),
      notes:              `Seed order — ${customer.name}`,
      discountPercentage: rand(0, 1) === 1 ? rand(5, 15) : 0,
    };

    const result = await req("POST", "/admin/orders/manual", payload, token);
    if (result?.success || result?.order || result?.orderNumber) {
      const orderNum = result.order?.orderNumber || result.orderNumber || "?";
      console.log(`  ✓ Order ${orderNum} — ${customer.name} — ${selectedItems.length} item(s) — ${daysAgoN}d ago`);
      seeded++;
    }
    await sleep(80);
  }

  console.log(`  Total orders seeded: ${seeded}`);
}

// ── Main ───────────────────────────────────────────────────────────────────

async function main() {
  console.log("╔═══════════════════════════════════════════╗");
  console.log("║   Daena Harlandé — Database Seed Script   ║");
  console.log("╚═══════════════════════════════════════════╝");
  console.log(`  Target: ${BASE}`);

  try {
    const token   = await login();
    const subMap  = await seedCategories(token);
    const prodMap = await seedProducts(token, subMap);
    await seedOrders(token, prodMap);

    console.log("\n╔═══════════════════════════════════════════╗");
    console.log("║            Seeding Complete! ✓            ║");
    console.log("╚═══════════════════════════════════════════╝");
    console.log("  → Visit http://localhost:3000 to browse the shop");
    console.log("  → Visit http://localhost:3000/admin to see the dashboard");
    console.log("  → Login: admin@ecommerce.com / admin123\n");
  } catch (err) {
    console.error("\nSeed failed:", err.message);
    process.exit(1);
  }
}

main();
