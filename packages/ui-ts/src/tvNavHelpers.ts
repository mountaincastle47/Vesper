/**
 * Lightweight Chromium-79-safe focus and Back-key helpers shared by @vesper/ui components.
 */
export function isUiBackKey(e: KeyboardEvent): boolean {
  const kc = e.keyCode || 0;
  return (
    e.key === "Escape" ||
    e.key === "GoBack" ||
    e.key === "BrowserBack" ||
    kc === 461 ||
    kc === 27 ||
    kc === 10009
  );
}

export function focusInitialInUiScope(root?: Element | null): boolean {
  if (typeof document === "undefined") return false;
  const scope = root || document.body;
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
