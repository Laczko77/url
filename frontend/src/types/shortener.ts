export interface CreateShortUrlRequest {
  originalUrl: string;
  customAlias?: string;
  expiresAt?: string | null;
}

export interface ShortUrlResponse {
  id: number;
  shortCode: string;
  shortUrl: string;
  originalUrl: string;
  customAlias: boolean;
  createdAt: string;
  expiresAt: string | null;
  clickCount: number;
}

export interface DailyClickStats {
  date: string;
  clicks: number;
}

export interface BrowserClickStats {
  browser: string;
  clicks: number;
}

export interface ShortUrlStatsResponse {
  id: number;
  shortCode: string;
  shortUrl: string;
  originalUrl: string;
  customAlias: boolean;
  createdAt: string;
  expiresAt: string | null;
  totalClicks: number;
  dailyClicks: DailyClickStats[];
  browserBreakdown: BrowserClickStats[];
}

export interface BackendErrorResponse {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string> | null;
}
