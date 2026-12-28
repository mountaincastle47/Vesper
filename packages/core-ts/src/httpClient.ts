export interface HttpResponse {
  status: number;
  body: string;
}

export interface HttpRequestOptions {
  timeoutMs?: number;
  headers?: Record<string, string>;
  method?: string;
  body?: string;
}

export interface CoreHttpClient {
  nativeFetch: (url: string, opts?: HttpRequestOptions) => Promise<HttpResponse>;
  fetchJson: <T = any>(url: string, opts?: HttpRequestOptions) => Promise<T>;
}

let activeClient: CoreHttpClient | null = null;

export function configureHttpClient(client: CoreHttpClient): void {
  activeClient = client;
}

function getClient(): CoreHttpClient {
  if (!activeClient) {
    throw new Error("@vesper/core: HttpClient not configured. Call configureHttpClient(...) at app startup.");
  }
  return activeClient;
}

export function nativeFetch(url: string, opts?: HttpRequestOptions): Promise<HttpResponse> {
  return getClient().nativeFetch(url, opts);
}

export function fetchJson<T = any>(url: string, opts?: HttpRequestOptions): Promise<T> {
  return getClient().fetchJson<T>(url, opts);
}
