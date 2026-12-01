import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AlertCircle, ArrowUpRight, RefreshCw } from 'lucide-react';
import {
  SWAGGER_UI_URL,
  deleteShortUrl,
  fetchShortUrlStats,
  fetchShortUrls,
  formatApiError,
} from './api/shortenerApi';
import { LinksTable } from './components/LinksTable';
import { ShortenerForm } from './components/ShortenerForm';
import { StatsPanel } from './components/StatsPanel';
import type { ShortUrlResponse, ShortUrlStatsResponse } from './types/shortener';

export function App() {
  const [links, setLinks] = useState<ShortUrlResponse[]>([]);
  const [linksLoading, setLinksLoading] = useState(true);
  const [linksError, setLinksError] = useState<string | null>(null);

  const [selectedShortCode, setSelectedShortCode] = useState<string | null>(null);
  const [selectedStats, setSelectedStats] = useState<ShortUrlStatsResponse | null>(null);
  const [statsLoading, setStatsLoading] = useState(false);
  const [statsError, setStatsError] = useState<string | null>(null);
  const [deletingCode, setDeletingCode] = useState<string | null>(null);

  const statsSectionRef = useRef<HTMLDivElement | null>(null);

  const loadStats = useCallback(async (shortCode: string) => {
    setStatsLoading(true);
    setStatsError(null);
    try {
      const data = await fetchShortUrlStats(shortCode);
      setSelectedStats(data);
    } catch (err) {
      setStatsError(formatApiError(err).detail);
      setSelectedStats(null);
    } finally {
      setStatsLoading(false);
    }
  }, []);

  const loadLinks = useCallback(
    async (preferredCode?: string | null) => {
      setLinksLoading(true);
      setLinksError(null);
      try {
        const items = await fetchShortUrls();
        setLinks(items);

        const candidate =
          preferredCode && items.some((item) => item.shortCode === preferredCode)
            ? preferredCode
            : items[0]?.shortCode ?? null;

        setSelectedShortCode(candidate);
        if (candidate) {
          await loadStats(candidate);
        } else {
          setSelectedStats(null);
        }
      } catch (err) {
        setLinksError(formatApiError(err).detail);
      } finally {
        setLinksLoading(false);
      }
    },
    [loadStats],
  );

  useEffect(() => {
    void loadLinks();
  }, [loadLinks]);

  function handleCreated(created: ShortUrlResponse) {
    void loadLinks(created.shortCode);
  }

  function handleSelectStats(shortCode: string) {
    setSelectedShortCode(shortCode);
    void loadStats(shortCode);
    if (window.innerWidth < 1200) {
      statsSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }

  async function handleDelete(shortCode: string) {
    setDeletingCode(shortCode);
    try {
      await deleteShortUrl(shortCode);
      const nextPreferred = selectedShortCode === shortCode ? null : selectedShortCode;
      await loadLinks(nextPreferred);
    } catch (err) {
      setLinksError(formatApiError(err).detail);
    } finally {
      setDeletingCode(null);
    }
  }

  const metrics = useMemo(() => {
    const totalClicks = links.reduce((sum, item) => sum + item.clickCount, 0);
    const customAliases = links.filter((item) => item.customAlias).length;
    const base62Count = links.length - customAliases;
    const aliasShare = links.length > 0 ? Math.round((customAliases / links.length) * 100) : 0;
    const topLink = links[0] ?? null;
    return {
      totalLinks: links.length,
      totalClicks,
      customAliases,
      base62Count,
      aliasShare,
      topLink,
    };
  }, [links]);

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="container topbar__inner">
          <div className="brand">
            <div className="brand__mark" aria-hidden="true">
              <svg width="34" height="34" viewBox="0 0 32 32" fill="none">
                <rect width="32" height="32" rx="7" fill="#181715" />
                <path
                  d="M10.5 22.5L19 9.5"
                  stroke="#F4F2ED"
                  strokeWidth="2.6"
                  strokeLinecap="round"
                />
                <circle cx="22" cy="21" r="3" fill="#C84323" />
              </svg>
            </div>
            <div className="brand__text">
              <h1 className="brand__name">LinkPulse</h1>
              <span className="brand__divider" aria-hidden="true" />
              <p className="brand__tagline">URL-rövidítő és forgalmi analitika</p>
            </div>
          </div>

          <div className="topbar__actions">
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => void loadLinks(selectedShortCode)}
              disabled={linksLoading}
            >
              <RefreshCw size={14} className={linksLoading ? 'spin' : ''} />
              Frissítés
            </button>
            <a
              href={SWAGGER_UI_URL}
              target="_blank"
              rel="noreferrer"
              className="btn btn-ghost"
            >
              Swagger API
              <ArrowUpRight size={14} />
            </a>
          </div>
        </div>
      </header>

      <main className="container main-content">
        <ShortenerForm onCreated={handleCreated} />

        <section className="metrics-strip" aria-label="Összesített mutatók">
          <div className="metric-cell">
            <span className="metric-cell__label">Rövidített linkek</span>
            <strong className="metric-cell__value">{metrics.totalLinks}</strong>
            <span className="metric-cell__meta">
              {metrics.base62Count} Base62 · {metrics.customAliases} egyedi
            </span>
          </div>

          <div className="metric-cell">
            <span className="metric-cell__label">Összes kattintás</span>
            <strong className="metric-cell__value">
              {metrics.totalClicks.toLocaleString('hu-HU')}
            </strong>
            <span className="metric-cell__meta">rögzített átirányítás</span>
          </div>

          <div className="metric-cell">
            <span className="metric-cell__label">Egyedi aliasok</span>
            <strong className="metric-cell__value">{metrics.customAliases}</strong>
            <span className="metric-cell__meta">{metrics.aliasShare}% arány az összesből</span>
          </div>

          {metrics.topLink ? (
            <button
              type="button"
              className="metric-cell metric-cell--interactive"
              onClick={() => handleSelectStats(metrics.topLink!.shortCode)}
              title="Legnépszerűbb link statisztikájának megnyitása"
            >
              <span className="metric-cell__label">Legaktívabb link</span>
              <strong className="metric-cell__value metric-cell__value--mono">
                /{metrics.topLink.shortCode}
              </strong>
              <span className="metric-cell__meta">
                {metrics.topLink.clickCount.toLocaleString('hu-HU')} kattintás
              </span>
            </button>
          ) : (
            <div className="metric-cell">
              <span className="metric-cell__label">Legaktívabb link</span>
              <strong className="metric-cell__value metric-cell__value--mono">—</strong>
              <span className="metric-cell__meta">még nincs adat</span>
            </div>
          )}
        </section>

        {linksError && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={17} className="alert__icon" />
            <div className="alert__content">
              <strong>Hiba az adatok betöltésekor</strong>
              <p>{linksError}</p>
            </div>
          </div>
        )}

        <div className="workspace-split">
          <div className="workspace-split__table">
            <LinksTable
              links={links}
              loading={linksLoading}
              selectedShortCode={selectedShortCode}
              deletingCode={deletingCode}
              onSelectStats={handleSelectStats}
              onDelete={handleDelete}
            />
          </div>

          <div ref={statsSectionRef} className="workspace-split__stats">
            <StatsPanel
              stats={selectedStats}
              loading={statsLoading}
              error={statsError}
            />
          </div>
        </div>
      </main>

      <footer className="site-footer">
        <div className="container site-footer__inner">
          <span className="site-footer__mono">LinkPulse · Base62 · Redis · PostgreSQL</span>
          <a
            href={SWAGGER_UI_URL}
            target="_blank"
            rel="noreferrer"
            className="site-footer__link"
          >
            OpenAPI dokumentáció
            <ArrowUpRight size={13} />
          </a>
        </div>
      </footer>
    </div>
  );
}

export default App;
