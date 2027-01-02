/**
 * Lightweight Chromium-79-safe focus and Back-key helpers shared by @vesper/ui components.
 */
export function isUiBackKey(e: KeyboardEvent): boolean {
  const kc = e.keyCode || 0;
  return (
    e.key === "Escape" ||
    e.key === "Back" ||
    e.key === "GoBack" ||
    e.key === "BrowserBack" ||
    kc === 461 ||
    kc === 27 ||
    kc === 10009
  );
}

const TOPMOST_SCOPE_SELECTOR =
  ".tv-select-menu, .meta-lang-dropdown-menu, .lang-dropdown-menu, .player-drawer, .modal-card";

export function focusInitialInUiScope(root?: Element | null): boolean {
  if (typeof document === "undefined") return false;
  let scope: Element | null = root || null;
  if (!scope) {
    const overlays = document.querySelectorAll(TOPMOST_SCOPE_SELECTOR);
    if (overlays.length > 0) {
      scope = overlays[overlays.length - 1];
    } else {
      scope = document.body;
    }
  }
  if (!scope) return false;
  const auto = scope.querySelector<HTMLElement>('[data-autofocus="true"]:not([disabled])');
  if (auto) {
    auto.focus();
    return true;
  }
  const first = scope.querySelector<HTMLElement>(
    'button:not([disabled]):not([tabindex="-1"]), [data-focusable="true"]:not([disabled]), input:not([disabled])'
  );
  if (first) {
    first.focus();
    return true;
  }
  return false;
}
