export {
  VOLUME_STEP,
  VOLUME_HUD_DURATION_MS,
  getVolumeTier,
  formatVolumeHudLabel,
  formatVolumeBarLabel,
  volumeFillPercent,
  type VolumeTier,
} from "@vesper/core/volume";
import { clampVolume as coreClampVolume } from "@vesper/core/volume";

export const MAX_VOLUME = 100;

export function clampVolume(volume: number, max: number = MAX_VOLUME): number {
  return coreClampVolume(volume, max);
}
