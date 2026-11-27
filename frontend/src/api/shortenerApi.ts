import type {
  BackendErrorResponse,
  CreateShortUrlRequest,
  ShortUrlResponse,
  ShortUrlStatsResponse,
} from '../types/shortener';

const rawBaseUrl = (import.meta.env.VITE_API_BASE_URL as string | undefined) ?? '';
export const API_BASE_URL = rawBaseUrl.trim().replace(/\/+$/, '');
export const SWAGGER_UI_URL = `${API_BASE_URL || 'http://localhost:8080'}/swagger-ui.html`;

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string> | null;
  readonly retryAfterSeconds: number | null;

  constructor(
    status: number,
    message: string,
    fieldErrors: Record<string, string> | null = null,
    retryAfterSeconds: number | null = null,
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.retryAfterSeconds = retryAfterSeconds;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const url = `${API_BASE_URL}${path}`;
  let response: Response;

  try {
    response = await fetch(url, {
      ...init,
      headers: {
        Accept: 'application/json',
        ...(init?.body ? { 'Content-Type': 'application/json' } : {}),
        ...init?.headers,
      },
    });
  } catch {
    throw new ApiError(
      0,
      'Nem sikerült kapcsolódni a backend szerverhez. Ellenőrizd, hogy az API fut-e.',
    );
  }

  if (!response.ok) {
    const retryAfterRaw = response.headers.get('Retry-After');
    const retryAfterSeconds = retryAfterRaw ? Number.parseInt(retryAfterRaw, 10) : null;
    let payload: Partial<BackendErrorResponse> | null = null;

    try {
      payload = (await response.json()) as Partial<BackendErrorResponse>;
    } catch {
      payload = null;
    }

    const fallbackMessage = getFallbackMessage(response.status);
    throw new ApiError(
      response.status,
      payload?.message || fallbackMessage,
      payload?.fieldErrors ?? null,
      Number.isFinite(retryAfterSeconds) ? retryAfterSeconds : null,
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

function getFallbackMessage(status: number): string {
  switch (status) {
    case 400:
      return 'Érvénytelen kérésadatok.';
    case 404:
      return 'A keresett rövid link nem található.';
    case 409:
      return 'Ez az egyedi alias már foglalt.';
    case 410:
      return 'Ez a rövid link már lejárt.';
    case 429:
      return 'Túl sok kérést küldtél rövid időn belül.';
    default:
      return `Váratlan szerverhiba történt (HTTP ${status}).`;
  }
}

export function formatApiError(err: unknown): {
  title: string;
  detail: string;
  fieldErrors: Record<string, string> | null;
} {
  if (err instanceof ApiError) {
    if (err.status === 429) {
      const waitInfo = err.retryAfterSeconds
        ? ` Próbáld újra ${err.retryAfterSeconds} másodperc múlva.`
        : ' Próbáld újra egy perc múlva.';
      return {
        title: 'Rate limit elérve (429)',
        detail: `${err.message}${waitInfo}`,
        fieldErrors: null,
      };
    }
    if (err.status === 409) {
      return {
        title: 'Foglalt alias (409)',
        detail: err.message,
        fieldErrors: err.fieldErrors,
      };
    }
    if (err.status === 400) {
      return {
        title: 'Érvénytelen adatok (400)',
        detail: err.message,
        fieldErrors: err.fieldErrors,
      };
    }
    return {
      title: err.status > 0 ? `Hiba (${err.status})` : 'Kapcsolódási hiba',
      detail: err.message,
      fieldErrors: err.fieldErrors,
    };
  }

  return {
    title: 'Ismeretlen hiba',
    detail: err instanceof Error ? err.message : 'Váratlan hiba történt.',
    fieldErrors: null,
  };
}

export function fetchShortUrls(): Promise<ShortUrlResponse[]> {
  return request<ShortUrlResponse[]>('/api/urls');
}

export function createShortUrl(payload: CreateShortUrlRequest): Promise<ShortUrlResponse> {
  return request<ShortUrlResponse>('/api/urls', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function fetchShortUrlStats(shortCode: string): Promise<ShortUrlStatsResponse> {
  return request<ShortUrlStatsResponse>(`/api/urls/${encodeURIComponent(shortCode)}/stats`);
}

export function deleteShortUrl(shortCode: string): Promise<void> {
  return request<void>(`/api/urls/${encodeURIComponent(shortCode)}`, {
    method: 'DELETE',
  });
}
