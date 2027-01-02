import { registerExtraTranslations } from "@vesper/ui/i18n";

const EN_STANDARD = {
  "p2p.off_label": "P2P OFF · Direct Only",
  "p2p.on_label": "P2P ON · Torrent Enabled",
  "p2p.setting_title": "P2P / Torrent Streaming",
  "p2p.setting_desc": "Recommended on webOS: keep P2P off to show only direct HTTP / Debrid streams",
  "sources.empty_p2p_hint": "P2P is currently off. Turn on P2P above to check torrent streams.",
  "settings.server_url_title": "External Streaming Server URL (Optional)",
  "settings.server_url_desc": "Only needed if P2P is enabled and you run Stremio Server on another device on your LAN",
  "settings.platform_desc": "Vesper for webOS v{version} · Target: LG CineBeam Q (HU710PB-GL, webOS 6.0 / Chromium 79)",
} as const;

const EN_NOP2P = {
  "sources.subtitle": "Direct HTTP/HTTPS streams ranked for LG webOS hardware decoders",
  "sources.empty_p2p_hint": "No direct HTTP / Debrid streams were returned by your addons.",
  "settings.direct_only_title": "Direct HTTP/HTTPS Streams Only",
  "settings.direct_only_desc": "This edition ships without any peer-to-peer streaming engine or settings",
  "settings.direct_only_badge": "Direct Only",
  "settings.platform_desc": "Vesper Direct for webOS v{version} · Target: LG CineBeam Q (HU710PB-GL, webOS 6.0 / Chromium 79)",
} as const;

const KO_STANDARD = {
  "p2p.off_label": "P2P 꺼짐 · 직접 스트림만",
  "p2p.on_label": "P2P 켜짐 · 토렌트 허용",
  "p2p.setting_title": "P2P / 토렌트 스트리밍",
  "p2p.setting_desc": "webOS 권장: P2P를 꺼두면 안정적인 직접 HTTP / 디브리드 스트림만 표시합니다",
  "sources.empty_p2p_hint": "현재 P2P가 꺼져 있습니다. 토렌트 스트림도 보려면 위에서 P2P를 켜주세요.",
  "settings.server_url_title": "외부 스트리밍 서버 주소 (선택)",
  "settings.server_url_desc": "P2P를 켜고 다른 PC/NAS에서 Stremio 서버를 돌릴 때만 필요합니다",
  "settings.platform_desc": "Vesper webOS v{version} · 대상 기기: LG 시네빔 Q (HU710PB-GL, webOS 6.0 / Chromium 79)",
} as const;

const KO_NOP2P = {
  "sources.subtitle": "LG webOS 하드웨어 디코더에 최적화된 직접 HTTP/HTTPS 스트림 목록",
  "sources.empty_p2p_hint": "설치된 애드온에서 직접 HTTP / 디브리드 스트림을 찾지 못했습니다.",
  "settings.direct_only_title": "직접 HTTP/HTTPS 스트림 전용",
  "settings.direct_only_desc": "이 버전은 안전한 시청을 위해 직접 스트림만 지원하며, 관련 설정이 아예 포함되지 않습니다",
  "settings.direct_only_badge": "직접 스트림 전용",
  "settings.platform_desc": "Vesper Direct webOS v{version} · 대상 기기: LG 시네빔 Q (HU710PB-GL, webOS 6.0 / Chromium 79)",
} as const;

registerExtraTranslations({
  en: __NO_P2P__ ? EN_NOP2P : EN_STANDARD,
  ko: __NO_P2P__ ? KO_NOP2P : KO_STANDARD,
});

export * from "@vesper/ui/i18n";
