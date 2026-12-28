import { configureHttpClient } from "@vesper/core/httpClient";
import { checkForUpdate as coreCheckForUpdate, compareSemver, type UpdateCheckResult } from "@vesper/core/updater";
import { nativeFetch, fetchJson } from "./http";

configureHttpClient({ nativeFetch, fetchJson });

export const CURRENT_VERSION = __APP_VERSION__;
const IPK_PREFIX = __NO_P2P__
  ? "com.mountaincastle47.vesperdirect_"
  : "com.mountaincastle47.vesper_";

export { compareSemver, type UpdateCheckResult };

export interface WebOsUpdateCheckResult extends UpdateCheckResult {
  ipkUrl?: string;
}

export async function checkForUpdate(): Promise<WebOsUpdateCheckResult> {
  const res = await coreCheckForUpdate({
    repo: "mountaincastle47/Vesper",
    currentVersion: CURRENT_VERSION,
    assetMatch: (name) => name.startsWith(IPK_PREFIX) && name.endsWith(".ipk"),
  });
  return {
    ...res,
    ipkUrl: res.downloadUrl,
  };
}
