import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AlertCircle,
  BookOpen,
  Link as LinkIcon,
  MousePointerClick,
  RefreshCw,
  Sparkles,
  Trophy,
  Zap,
} from 'lucide-react';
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
    if (window.innerWidth < 1024) {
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
    const topLink = links[0] ?? null;
    return {
      totalLinks: links.length,
      totalClicks,
      customAliases,
      topLink,
    };
  }, [links]);

  return (
    <div className="app-shell">
      <div className="ambient-glow ambient-glow--top" aria-hidden="true" />
      <div className="ambient-glow ambient-glow--right" aria-hidden="true" />

      <header className="topbar">
        <div className="container topbar__inner">
          <div className="brand">
            <div className="brand__logo">
              <Zap size={20} />
            </div>
            <div>
              <h1 className="brand__name">LinkPulse</h1>
              <p className="brand__tagline">URL-rövidítő &amp; valós idejű forgalmi analitika</p>
            </div>
          </div>

          <div className="topbar__actions">
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => void loadLinks(selectedShortCode)}
              disabled={linksLoading}
            >
              <RefreshCw size={15} className={linksLoading ? 'spin' : ''} />
              Frissítés
            </button>
            <a
              href={SWAGGER_UI_URL}
              target="_blank"
              rel="noreferrer"
              className="btn btn-ghost"
            >
              <BookOpen size={15} />
              Swagger API
            </a>
          </div>
        </div>
      </header>

      <main className="container main-content">
        <ShortenerForm onCreated={handleCreated} />

        <section className="kpi-grid" aria-label="Összesített mutatók">
          <article className="kpi-card">
            <div className="kpi-card__icon kpi-card__icon--blue">
              <LinkIcon size={18} />
            </div>
            <div>
              <span className="kpi-card__label">Rövidített linkek</span>
              <strong className="kpi-card__value">{metrics.totalLinks}</strong>
            </div>
          </article>

          <article className="kpi-card">
            <div className="kpi-card__icon kpi-card__icon--cyan">
              <MousePointerClick size={18} />
            </div>
            <div>
              <span className="kpi-card__label">Összes kattintás</span>
              <strong className="kpi-card__value">
                {metrics.totalClicks.toLocaleString('hu-HU')}
              </strong>
            </div>
          </article>

          <article className="kpi-card">
            <div className="kpi-card__icon kpi-card__icon--purple">
              <Sparkles size={18} />
            </div>
            <div>
              <span className="kpi-card__label">Egyedi aliasok</span>
              <strong className="kpi-card__value">{metrics.customAliases}</strong>
            </div>
          </article>

          <article className="kpi-card">
            <div className="kpi-card__icon kpi-card__icon--emerald">
              <Trophy size={18} />
            </div>
            <div>
              <span className="kpi-card__label">Legnépszerűbb link</span>
              <strong className="kpi-card__value kpi-card__value--mono">
                {metrics.topLink ? `/${metrics.topLink.shortCode}` : '—'}
              </strong>
            </div>
          </article>
        </section>

        {linksError && (
          <div className="alert alert-error" role="alert">
            <AlertCircle size={18} className="alert__icon" />
            <div className="alert__content">
              <strong>Hiba az adatok betöltésekor</strong>
              <p>{linksError}</p>
            </div>
          </div>
        )}

        <div className="dashboard-grid">
          <LinksTable
            links={links}
            loading={linksLoading}
            selectedShortCode={selectedShortCode}
            deletingCode={deletingCode}
            onSelectStats={handleSelectStats}
            onDelete={handleDelete}
          />

          <div ref={statsSectionRef}>
            <StatsPanel
              stats={selectedStats}
              loading={statsLoading}
              error={statsError}
            />
          </div>
        </div>
      </main>
    </div>
  );
}

export default App;
