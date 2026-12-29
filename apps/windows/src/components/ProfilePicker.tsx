import React from "react";
import { ProfilePicker as SharedProfilePicker, type ProfilePickerProps } from "@vesper/ui/components/ProfilePicker";

export const ProfilePicker: React.FC<Omit<ProfilePickerProps, "platformOption">> = (props) => (
  <SharedProfilePicker
    {...props}
    showLangToggle={false}
    platformOption={{
      settingKey: "rtxVsrEnabled",
      title: "NVIDIA RTX Video Super Resolution",
      subtitle: "AI-upscale 1080p and below streams on RTX 20/30/40/50 GPUs",
      defaultChecked: false,
    }}
  />
);
