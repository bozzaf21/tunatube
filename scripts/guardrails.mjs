import fs from "node:fs";
import path from "node:path";

const ROOT = process.cwd();
const SRC_DIR = path.join(ROOT, "app", "src", "main", "java");

const BANNED_PATTERNS = [
  {
    regex: /\b(Thread\.sleep|Handler\s*\([^)]*\)\.postDelayed)\s*\(/,
    allowIn: [],
    msg: "Avoid Thread.sleep or Handler.postDelayed polling hacks. Use Media3 Player.Listener callbacks or coroutines.",
  },
  {
    regex: /@Suppress(Lint)?\s*\(/,
    allowIn: [],
    msg: "Do not suppress lint/compiler warnings. Fix the underlying issue at its root cause.",
  },
  {
    regex: /android\.resource:\/\/[^"']+\/raw\//,
    allowIn: [],
    msg: "Use 'raw://<name>' in shared models and resolve via RawResourceDataSource.buildRawResourceUri(R.raw.<name>) in Android code.",
  },
  {
    regex: /\/\/\s*(TODO|FIXME|HACK|XXX|LATER|workaround)\b/i,
    allowIn: [],
    msg: "Remove excuse/placeholder comments. Implement the clean fix or document a calibrated limit with 'shortcut: <limit>, <when to upgrade>'.",
  },
];

function walkKotlin(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walkKotlin(full, out);
    else if (entry.name.endsWith(".kt")) out.push(full);
  }
  return out;
}

const files = walkKotlin(SRC_DIR);
const errors = [];

for (const file of files) {
  const norm = path.relative(ROOT, file).replace(/\\/g, "/");
  const content = fs.readFileSync(file, "utf8");

  for (const rule of BANNED_PATTERNS) {
    if (rule.allowIn.some((prefix) => norm.startsWith(prefix))) continue;
    if (rule.regex.test(content)) errors.push(`${norm}: ${rule.msg}`);
  }

  const featureMatch = norm.match(/\/features\/([^/]+)\//);
  if (featureMatch) {
    const currentFeature = featureMatch[1];
    const importRegex = /^\s*import\s+com\.streampremium\.app\.features\.([^.\s]+)/gm;
    for (const m of content.matchAll(importRegex)) {
      const targetFeature = m[1];
      if (targetFeature !== currentFeature) {
        errors.push(
          `${norm}: Cross-feature import '${targetFeature}' violates collocation boundary. Share contracts via com.streampremium.app.shared.`
        );
      }
    }
  }

  const lines = content.split(/\r?\n/).filter((l) => l.trim().length > 0);
  if (lines.length >= 10) {
    const commentLines = lines.filter((l) => {
      const t = l.trim();
      return (t.startsWith("//") || t.startsWith("*") || t.startsWith("/*")) && !t.includes("shortcut:");
    });
    if (commentLines.length / lines.length > 0.15) {
      errors.push(`${norm}: Comment density (${commentLines.length}/${lines.length} > 15%) exceeds ceiling.`);
    }
  }
}

if (errors.length > 0) {
  console.error("GUARDRAILS FAILED:");
  for (const err of errors) console.error(`  - ${err}`);
  process.exit(1);
}
console.log(`GUARDRAILS PASS (${files.length} Kotlin files checked)`);
