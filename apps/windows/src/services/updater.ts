import { configureHttpClient } from "@vesper/core/httpClient";
import { checkForUpdate as coreCheckForUpdate, compareSemver, type UpdateCheckResult } from "@vesper/core/updater";
import { nativeFetch, fetchJson } from "./http";
import pkg from "../../package.json";

configureHttpClient({ nativeFetch, fetchJson });

export const CURRENT_VERSION: string = pkg.version;
export { compareSemver, type UpdateCheckResult };

export function checkForUpdate(): Promise<UpdateCheckResult> {
  return coreCheckForUpdate({
    repo: "mountaincastle47/Vesper",
    currentVersion: CURRENT_VERSION,
    assetMatch: (name) => name.endsWith(".exe"),
  });
}
