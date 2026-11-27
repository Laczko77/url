import { useState } from 'react';
import {
  Activity,
  BarChart2,
  Chrome,
  Clock,
  ExternalLink,
  MousePointerClick,
  TrendingUp,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { ShortUrlStatsResponse } from '../types/shortener';
import { formatDateTime, formatShortDate, isLinkExpired } from '../utils/formatters';

interface StatsPanelProps {
  stats: ShortUrlStatsResponse | null;
  loading: boolean;
  error: string | null;
}

const CHART_PALETTE = [
  '#38bdf8',
  '#818cf8',
  '#34d399',
  '#f472b6',
  '#fbbf24',
  '#a78bfa',
];

export function StatsPanel({ stats, loading, error }: StatsPanelProps) {
  const [chartType, setChartType] = useState<'area' | 'bar'>('area');

  if (loading && !stats) {
    return (
      <section className="card stats-card" aria-busy="true">
        <div className="skeleton-header" />
        <div className="skeleton-chart" />
      </section>
    );
  }

  if (error) {
    return (
      <section className="card stats-card">
        <div className="empty-state">
          <p>{error}</p>
        </div>
      </section>
    );
  }

  if (!stats) {
    return (
      <section className="card stats-card">
        <div className="empty-state">
          <Activity size={28} className="empty-state__icon" />
          <p>Válassz ki egy linket a táblázatból a részletes statisztika megtekintéséhez.</p>
        </div>
      </section>
    );
  }

  const dailyData = stats.dailyClicks.map((entry) => ({
    ...entry,
    label: formatShortDate(entry.date),
  }));

  const browserTotal = stats.browserBreakdown.reduce((sum, item) => sum + item.clicks, 0);
  const expired = isLinkExpired(stats.expiresAt);

  return (
    <section className="card stats-card" aria-labelledby="stats-heading">
      <div className="stats-header">
        <div className="stats-header__title-wrap">
          <div className="stats-header__badges">
            <span className="badge badge-accent">/{stats.shortCode}</span>
            {expired && <span className="badge badge-danger">Lejárt</span>}
            {loading && <span className="badge badge-muted">Frissítés...</span>}
          </div>
          <h2 id="stats-heading" className="card-title">
            Kattintási statisztika
          </h2>
          <a
            href={stats.originalUrl}
            target="_blank"
            rel="noreferrer"
            className="stats-origin-link"
            title={stats.originalUrl}
          >
            <span>{stats.originalUrl}</span>
            <ExternalLink size={13} />
          </a>
        </div>

        <div className="stats-meta-pills">
          <div className="meta-pill">
            <MousePointerClick size={15} />
            <div>
              <span className="meta-pill__label">Összes kattintás</span>
              <strong className="meta-pill__value">
                {stats.totalClicks.toLocaleString('hu-HU')}
              </strong>
            </div>
          </div>
          <div className="meta-pill">
            <Clock size={15} />
            <div>
              <span className="meta-pill__label">Létrehozva</span>
              <strong className="meta-pill__value">{formatDateTime(stats.createdAt)}</strong>
            </div>
          </div>
        </div>
      </div>

      {stats.dailyClicks.length === 0 && stats.browserBreakdown.length === 0 ? (
        <div className="empty-state empty-state--compact">
          <TrendingUp size={26} className="empty-state__icon" />
          <p>
            Ehhez a linkhez még nem érkezett kattintás. Nyisd meg a rövid linket, majd frissíts!
          </p>
        </div>
      ) : (
        <div className="charts-grid">
          <div className="chart-box">
            <div className="chart-box__header">
              <div className="chart-box__title">
                <TrendingUp size={16} />
                <h3>Napi kattintások</h3>
              </div>
              <div className="segmented-control" role="group" aria-label="Diagram típus">
                <button
                  type="button"
                  className={chartType === 'area' ? 'active' : ''}
                  onClick={() => setChartType('area')}
                >
                  Vonal
                </button>
                <button
                  type="button"
                  className={chartType === 'bar' ? 'active' : ''}
                  onClick={() => setChartType('bar')}
                >
                  <BarChart2 size={13} />
                  Oszlop
                </button>
              </div>
            </div>

            <div className="chart-canvas">
              <ResponsiveContainer width="100%" height={250}>
                {chartType === 'area' ? (
                  <AreaChart data={dailyData} margin={{ top: 10, right: 12, left: -16, bottom: 0 }}>
                    <defs>
                      <linearGradient id="clickAreaGradient" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#38bdf8" stopOpacity={0.45} />
                        <stop offset="95%" stopColor="#818cf8" stopOpacity={0.02} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(148, 163, 184, 0.14)" />
                    <XAxis
                      dataKey="label"
                      stroke="#94a3b8"
                      fontSize={12}
                      tickLine={false}
                      axisLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      stroke="#94a3b8"
                      fontSize={12}
                      tickLine={false}
                      axisLine={false}
                    />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'rgba(15, 23, 42, 0.94)',
                        border: '1px solid rgba(148, 163, 184, 0.22)',
                        borderRadius: '10px',
                        color: '#f8fafc',
                        fontSize: '13px',
                      }}
                      formatter={(value: number) => [`${value} kattintás`, 'Napi forgalom']}
                      labelFormatter={(label) => `Dátum: ${label}`}
                    />
                    <Area
                      type="monotone"
                      dataKey="clicks"
                      stroke="#38bdf8"
                      strokeWidth={2.5}
                      fillOpacity={1}
                      fill="url(#clickAreaGradient)"
                      activeDot={{ r: 5, fill: '#38bdf8', stroke: '#0f172a', strokeWidth: 2 }}
                    />
                  </AreaChart>
                ) : (
                  <BarChart data={dailyData} margin={{ top: 10, right: 12, left: -16, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(148, 163, 184, 0.14)" />
                    <XAxis
                      dataKey="label"
                      stroke="#94a3b8"
                      fontSize={12}
                      tickLine={false}
                      axisLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      stroke="#94a3b8"
                      fontSize={12}
                      tickLine={false}
                      axisLine={false}
                    />
                    <Tooltip
                      cursor={{ fill: 'rgba(56, 189, 248, 0.08)' }}
                      contentStyle={{
                        backgroundColor: 'rgba(15, 23, 42, 0.94)',
                        border: '1px solid rgba(148, 163, 184, 0.22)',
                        borderRadius: '10px',
                        color: '#f8fafc',
                        fontSize: '13px',
                      }}
                      formatter={(value: number) => [`${value} kattintás`, 'Napi forgalom']}
                      labelFormatter={(label) => `Dátum: ${label}`}
                    />
                    <Bar dataKey="clicks" fill="#6366f1" radius={[6, 6, 0, 0]} maxBarSize={42} />
                  </BarChart>
                )}
              </ResponsiveContainer>
            </div>
          </div>

          <div className="chart-box">
            <div className="chart-box__header">
              <div className="chart-box__title">
                <Chrome size={16} />
                <h3>Böngésző megoszlás</h3>
              </div>
            </div>

            <div className="browser-layout">
              <div className="donut-wrap">
                <ResponsiveContainer width="100%" height={200}>
                  <PieChart>
                    <Pie
                      data={stats.browserBreakdown}
                      dataKey="clicks"
                      nameKey="browser"
                      innerRadius={52}
                      outerRadius={78}
                      paddingAngle={3}
                      stroke="none"
                    >
                      {stats.browserBreakdown.map((entry, idx) => (
                        <Cell
                          key={entry.browser}
                          fill={CHART_PALETTE[idx % CHART_PALETTE.length]}
                        />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={{
                        backgroundColor: 'rgba(15, 23, 42, 0.94)',
                        border: '1px solid rgba(148, 163, 184, 0.22)',
                        borderRadius: '10px',
                        color: '#f8fafc',
                        fontSize: '13px',
                      }}
                      formatter={(value: number, name: string) => [`${value} kattintás`, name]}
                    />
                  </PieChart>
                </ResponsiveContainer>
              </div>

              <ul className="browser-legend">
                {stats.browserBreakdown.map((item, idx) => {
                  const pct = browserTotal > 0 ? Math.round((item.clicks / browserTotal) * 100) : 0;
                  const color = CHART_PALETTE[idx % CHART_PALETTE.length];

                  return (
                    <li key={item.browser} className="browser-legend__item">
                      <div className="browser-legend__row">
                        <span className="browser-legend__name">
                          <span className="color-dot" style={{ backgroundColor: color }} />
                          {item.browser}
                        </span>
                        <span className="browser-legend__count">
                          {item.clicks} ({pct}%)
                        </span>
                      </div>
                      <div className="progress-track">
                        <div
                          className="progress-fill"
                          style={{ width: `${pct}%`, backgroundColor: color }}
                        />
                      </div>
                    </li>
                  );
                })}
              </ul>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
