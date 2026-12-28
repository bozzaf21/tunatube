import { spawnSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

const ROOT = process.cwd();
const steps = [];

function check(name, ok, detail = "") {
  steps.push({ name, ok, detail });
  if (!ok) {
    console.error(`[FAIL] ${name}${detail ? `: ${detail}` : ""}`);
    process.exit(1);
  }
  console.log(`[PASS] ${name}${detail ? ` (${detail})` : ""}`);
}

const gRes = spawnSync(process.execPath, ["scripts/guardrails.mjs"], { encoding: "utf8" });
check("guardrails", gRes.status === 0, (gRes.stdout + gRes.stderr).trim());

const manifestPath = path.join(ROOT, "app", "src", "main", "AndroidManifest.xml");
const manifest = fs.readFileSync(manifestPath, "utf8");
const requiredManifest = [
  "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
  'supportsPictureInPicture="true"',
  "MediaSessionService",
  ".features.background.PlaybackService",
];
const missingManifest = requiredManifest.filter((token) => !manifest.includes(token));
check("manifest-media-invariants", missingManifest.length === 0, missingManifest.join(", "));

const rawDir = path.join(ROOT, "app", "src", "main", "res", "raw");
const rawFiles = fs.existsSync(rawDir) ? fs.readdirSync(rawDir).filter((f) => f.endsWith(".mp4")) : [];
check("sample-media-assets", rawFiles.length >= 3, `${rawFiles.length} mp4 files in res/raw`);

const gradlew = path.join(ROOT, "gradlew.bat");
const hasJdk = Boolean(process.env.JAVA_HOME) || spawnSync("where", ["java"], { encoding: "utf8" }).status === 0;
const hasSdk = Boolean(process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT);

let gradleStatus = "SKIPPED";
if (fs.existsSync(gradlew) && hasJdk && hasSdk) {
  const build = spawnSync(gradlew, ["testDebugUnitTest", "assembleDebug"], {
    encoding: "utf8",
    shell: true,
  });
  check("gradle-test-and-assemble", build.status === 0, build.status === 0 ? "APK built" : build.stderr.slice(0, 600));
  gradleStatus = "PASS";
} else {
  console.log(
    `[SKIP] gradle-build (gradlew=${fs.existsSync(gradlew)}, jdk=${hasJdk}, androidSdk=${hasSdk}). Open this folder in Android Studio to sync Gradle wrapper & build APK.`
  );
}

const artifactDir = path.join(ROOT, ".agents", "artifacts");
fs.mkdirSync(artifactDir, { recursive: true });
fs.writeFileSync(
  path.join(artifactDir, "last-verify.json"),
  JSON.stringify(
    {
      verifiedAt: new Date().toISOString(),
      status: gradleStatus === "PASS" ? "PASS" : "STATIC_PASS_SDK_MISSING",
      steps,
      gradleStatus,
    },
    null,
    2
  )
);
console.log(gradleStatus === "PASS" ? "VERIFY: PASS" : "VERIFY: STATIC PASS (Gradle APK build pending JDK/Android SDK)");
