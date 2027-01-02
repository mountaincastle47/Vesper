import React, { useEffect, useRef } from "react";
import { useI18n } from "../i18n";
import { focusInitialInUiScope, isUiBackKey } from "../tvNavHelpers";

export interface ConfirmModalProps {
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  danger?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

/**
 * Shared Chromium-79-safe, focus-trapped confirmation modal (no flex gap).
 */
export const ConfirmModal: React.FC<ConfirmModalProps> = ({
  title,
  message,
  confirmLabel,
  cancelLabel,
  danger = false,
  onConfirm,
  onCancel,
}) => {
  const { t } = useI18n();
  const cardRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const timer = window.setTimeout(() => focusInitialInUiScope(cardRef.current), 20);
    const onKey = (e: KeyboardEvent) => {
      if (isUiBackKey(e)) {
        e.preventDefault();
        e.stopPropagation();
        onCancel();
      }
    };
    window.addEventListener("keydown", onKey, true);
    return () => {
      window.clearTimeout(timer);
      window.removeEventListener("keydown", onKey, true);
    };
  }, [onCancel]);

  return (
    <div className="modal-backdrop" onClick={onCancel}>
      <div
        ref={cardRef}
        className="modal-card"
        role="dialog"
        aria-modal="true"
        aria-label={title}
        style={{ maxWidth: 460 }}
        onClick={(e) => e.stopPropagation()}
      >
        <h2 style={{ margin: 0, fontFamily: "var(--font-serif)", fontSize: 28, fontWeight: 400 }}>
          {title}
        </h2>
        <p style={{ margin: "12px 0 24px", fontSize: 14.5, lineHeight: 1.5, color: "var(--text-muted)" }}>
          {message}
        </p>
        <div style={{ display: "flex", justifyContent: "flex-end", flexWrap: "wrap" }}>
          <button
            type="button"
            className="btn-secondary"
            data-autofocus="true"
            style={{ marginRight: 10 }}
            onClick={onCancel}
          >
            {cancelLabel || t("common.cancel")}
          </button>
          <button
            type="button"
            className="btn-primary"
            style={
              danger
                ? { background: "#dc2626", color: "#ffffff", borderColor: "#ef4444" }
                : undefined
            }
            onClick={onConfirm}
          >
            {confirmLabel || t("common.confirm")}
          </button>
        </div>
      </div>
    </div>
  );
};
