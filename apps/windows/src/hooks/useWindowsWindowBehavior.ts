import { useCallback, useEffect, useState } from "react";
import { isTauri } from "../services/http";
import { desktopApi } from "../services/mpv";
import { normalizeUiScale } from "../services/profiles";
import { checkForUpdate } from "../services/updater";
import type { Profile } from "../services/types";

export function useWindowsWindowBehavior(opts: {
  activeProfile: Profile | null;
  showToast: (msg: string) => void;
}) {
  const { activeProfile, showToast } = opts;
  const [isFullscreen, setIsFullscreen] = useState(false);

  const toggleFullscreen = useCallback(async () => {
    try {
      const { getCurrentWindow } = await import("@tauri-apps/api/window");
      const win = getCurrentWindow();
      const next = !(await win.isFullscreen());
      await win.setFullscreen(next);
      setIsFullscreen(next);
    } catch {
      // ignore in browser mode
    }
  }, []);

  useEffect(() => {
    if (!isTauri()) return;
    import("@tauri-apps/api/window")
      .then(({ getCurrentWindow }) => getCurrentWindow().isFullscreen())
      .then(setIsFullscreen)
      .catch(() => {});
  }, []);

  useEffect(() => {
    const onGlobalKey = (e: KeyboardEvent) => {
      if (e.code === "F11") {
        e.preventDefault();
        toggleFullscreen();
      }
    };
    window.addEventListener("keydown", onGlobalKey);
    return () => window.removeEventListener("keydown", onGlobalKey);
  }, [toggleFullscreen]);

  useEffect(() => {
    document.body.classList.toggle("oled-mode", Boolean(activeProfile?.settings.oledMode));
  }, [activeProfile?.settings.oledMode]);

  useEffect(() => {
    const pct = normalizeUiScale(activeProfile?.settings.uiScale);
    desktopApi.setUiScale(pct).catch(() => {});
  }, [activeProfile?.settings.uiScale]);

  useEffect(() => {
    checkForUpdate()
      .then((res) => {
        if (res.hasUpdate) {
          showToast(`Update available: v${res.latestVersion} — open Settings → Desktop to download`);
        }
      })
      .catch(() => {});
  }, [showToast]);

  return { isFullscreen, setIsFullscreen, toggleFullscreen };
}
