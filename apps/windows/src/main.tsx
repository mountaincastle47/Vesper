import React from "react";
import ReactDOM from "react-dom/client";
import { configureHttpClient } from "@vesper/core/httpClient";
import { nativeFetch, fetchJson } from "./services/http";
configureHttpClient({ nativeFetch, fetchJson });
import { App } from "./App";
import { ErrorBoundary } from "./components/ErrorBoundary";
import "./styles/vesper.css";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <ErrorBoundary>
      <App />
    </ErrorBoundary>
  </React.StrictMode>
);
