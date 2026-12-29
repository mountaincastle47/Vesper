import "./polyfills";
import React from "react";
import ReactDOM from "react-dom/client";
import { configureHttpClient } from "@vesper/core/httpClient";
import { setDefaultTmdbKey } from "@vesper/core/metadata";
import { nativeFetch, fetchJson } from "./services/http";
configureHttpClient({ nativeFetch, fetchJson });
setDefaultTmdbKey((import.meta as any).env?.VITE_TMDB_API_KEY || "");
import { App } from "./App";
import { ErrorBoundary } from "./components/ErrorBoundary";
import { I18nProvider } from "./services/i18n";
import "./styles/vesper.css";

const rootEl = document.getElementById("root")!;
rootEl.setAttribute("data-mounted", "1");
ReactDOM.createRoot(rootEl).render(
  <React.StrictMode>
    <I18nProvider>
      <ErrorBoundary>
        <App />
      </ErrorBoundary>
    </I18nProvider>
  </React.StrictMode>
);
