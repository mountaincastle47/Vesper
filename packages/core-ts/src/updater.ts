import { fetchJson } from "./httpClient";

export interface UpdateCheckOptions {
  repo: string;
  currentVersion: string;
  assetMatch: (name: string) => boolean;
}

export interface UpdateCheckResult {
  hasUpdate: boolean;
  currentVersion: string;
  latestVersion: string;
  releaseUrl: string;
  downloadUrl?: string;
}

export function compareSemver(a: string, b: string): number {
  const pa = a.replace(/^v/i, "").split(".").map((n) => parseInt(n, 10) || 0);
  const pb = b.replace(/^v/i, "").split(".").map((n) => parseInt(n, 10) || 0);
  const len = Math.max(pa.length, pb.length, 3);
  for (let i = 0; i < len; i++) {
    const da = pa[i] !== undefined ? pa[i] : 0;
    const db = pb[i] !== undefined ? pb[i] : 0;
    if (da > db) return 1;
    if (da < db) return -1;
  }
  return 0;
}

export async function checkForUpdate(opts: UpdateCheckOptions): Promise<UpdateCheckResult> {
  const apiUrl = `https://api.github.com/repos/${opts.repo}/releases/latest`;
  const data = await fetchJson<any>(apiUrl, {
    timeoutMs: 6000,
    headers: { Accept: "application/vnd.github+json" },
  });
  const tag = String(data?.tag_name || opts.currentVersion);
  const latestVersion = tag.replace(/^v/i, "");
  const releaseUrl =
    String(data?.html_url || "") || `https://github.com/${opts.repo}/releases/latest`;
  const assets: any[] = Array.isArray(data?.assets) ? data.assets : [];
  const asset = assets.find((a) => typeof a?.name === "string" && opts.assetMatch(a.name));
  return {
    hasUpdate: compareSemver(latestVersion, opts.currentVersion) > 0,
    currentVersion: opts.currentVersion,
    latestVersion,
    releaseUrl,
    downloadUrl: asset ? String(asset.browser_download_url) : undefined,
  };
}
