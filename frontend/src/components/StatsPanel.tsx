import { useState } from 'react';
import {
  Activity,
  BarChart2,
  ExternalLink,
  Globe,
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
  '#181715',
  '#c84323',
  '#156d53',
  '#2e5d88',
  '#b7791f',
  '#7a756c',
];

const TOOLTIP_STYLE = {
  backgroundColor: '#ffffff',
  border: '1px solid #c9c3b6',
  borderRadius: '6px',
  color: '#181715',
  fontSize: '12px',
  boxShadow: '0 4px 12px rgba(24, 23, 21, 0.08)',
};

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
          <Activity size={24} className="empty-state__icon" />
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
            <ExternalLink size={12} />
          </a>
        </div>

        <div className="stats-meta-grid">
          <div className="meta-stat">
            <span className="meta-stat__label">Összes kattintás</span>
            <strong className="meta-stat__value">
              {stats.totalClicks.toLocaleString('hu-HU')}
            </strong>
          </div>
          <div className="meta-stat">
            <span className="meta-stat__label">Létrehozva</span>
            <strong className="meta-stat__value">{formatDateTime(stats.createdAt)}</strong>
          </div>
        </div>
      </div>

      {stats.dailyClicks.length === 0 && stats.browserBreakdown.length === 0 ? (
        <div className="empty-state empty-state--compact">
          <TrendingUp size={24} className="empty-state__icon" />
          <p>
            Ehhez a linkhez még nem érkezett kattintás. Nyisd meg a rövid linket, majd frissíts!
          </p>
        </div>
      ) : (
        <div className="charts-grid">
          <div className="chart-box">
            <div className="chart-box__header">
              <div className="chart-box__title">
                <TrendingUp size={15} />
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
                  <BarChart2 size={12} />
                  Oszlop
                </button>
              </div>
            </div>

            <div className="chart-canvas">
              <ResponsiveContainer width="100%" height={215}>
                {chartType === 'area' ? (
                  <AreaChart data={dailyData} margin={{ top: 8, right: 8, left: -22, bottom: 0 }}>
                    <defs>
                      <linearGradient id="clickAreaGradient" x1="0" y1="0" x2="0" y2="1">
                        <stop offset="5%" stopColor="#c84323" stopOpacity={0.2} />
                        <stop offset="95%" stopColor="#c84323" stopOpacity={0.01} />
                      </linearGradient>
                    </defs>
                    <CartesianGrid vertical={false} stroke="#e7e3da" />
                    <XAxis
                      dataKey="label"
                      stroke="#6f6b61"
                      fontSize={11}
                      tickLine={false}
                      axisLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      stroke="#6f6b61"
                      fontSize={11}
                      tickLine={false}
                      axisLine={false}
                    />
                    <Tooltip
                      contentStyle={TOOLTIP_STYLE}
                      formatter={(value: number) => [`${value} kattintás`, 'Napi forgalom']}
                      labelFormatter={(label) => `Dátum: ${label}`}
                    />
                    <Area
                      type="monotone"
                      dataKey="clicks"
                      stroke="#c84323"
                      strokeWidth={2.25}
                      fillOpacity={1}
                      fill="url(#clickAreaGradient)"
                      isAnimationActive={false}
                      activeDot={{ r: 4.5, fill: '#c84323', stroke: '#ffffff', strokeWidth: 2 }}
                    />
                  </AreaChart>
                ) : (
                  <BarChart data={dailyData} margin={{ top: 8, right: 8, left: -22, bottom: 0 }}>
                    <CartesianGrid vertical={false} stroke="#e7e3da" />
                    <XAxis
                      dataKey="label"
                      stroke="#6f6b61"
                      fontSize={11}
                      tickLine={false}
                      axisLine={false}
                    />
                    <YAxis
                      allowDecimals={false}
                      stroke="#6f6b61"
                      fontSize={11}
                      tickLine={false}
                      axisLine={false}
                    />
                    <Tooltip
                      cursor={{ fill: 'rgba(200, 67, 35, 0.08)' }}
                      contentStyle={TOOLTIP_STYLE}
                      formatter={(value: number) => [`${value} kattintás`, 'Napi forgalom']}
                      labelFormatter={(label) => `Dátum: ${label}`}
                    />
                    <Bar
                      dataKey="clicks"
                      fill="#181715"
                      radius={[4, 4, 0, 0]}
                      maxBarSize={36}
                      isAnimationActive={false}
                    />
                  </BarChart>
                )}
              </ResponsiveContainer>
            </div>
          </div>

          <div className="chart-box">
            <div className="chart-box__header">
              <div className="chart-box__title">
                <Globe size={15} />
                <h3>Böngésző megoszlás</h3>
              </div>
            </div>

            <div className="browser-layout">
              <div className="donut-wrap">
                <ResponsiveContainer width="100%" height={165}>
                  <PieChart>
                    <Pie
                      data={stats.browserBreakdown}
                      dataKey="clicks"
                      nameKey="browser"
                      innerRadius={46}
                      outerRadius={68}
                      paddingAngle={2}
                      stroke="#f8f7f3"
                      strokeWidth={2}
                      isAnimationActive={false}
                    >
                      {stats.browserBreakdown.map((entry, idx) => (
                        <Cell
                          key={entry.browser}
                          fill={CHART_PALETTE[idx % CHART_PALETTE.length]}
                        />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={TOOLTIP_STYLE}
                      formatter={(value: number, name: string) => [`${value} kattintás`, name]}
                    />
                  </PieChart>
                </ResponsiveContainer>
                <div className="donut-center" aria-hidden="true">
                  <span className="donut-center__value">
                    {browserTotal.toLocaleString('hu-HU')}
                  </span>
                  <span className="donut-center__label">összesen</span>
                </div>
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
