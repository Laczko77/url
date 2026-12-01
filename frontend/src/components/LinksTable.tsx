import { MouseEvent, useMemo, useState } from 'react';
import {
  BarChart2,
  Check,
  Copy,
  ExternalLink,
  Search,
  Trash2,
} from 'lucide-react';
import type { ShortUrlResponse } from '../types/shortener';
import { copyTextToClipboard, formatDateTime, isLinkExpired } from '../utils/formatters';

interface LinksTableProps {
  links: ShortUrlResponse[];
  loading: boolean;
  selectedShortCode: string | null;
  deletingCode: string | null;
  onSelectStats: (shortCode: string) => void;
  onDelete: (shortCode: string) => void;
}

export function LinksTable({
  links,
  loading,
  selectedShortCode,
  deletingCode,
  onSelectStats,
  onDelete,
}: LinksTableProps) {
  const [searchQuery, setSearchQuery] = useState('');
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  const filteredLinks = useMemo(() => {
    const query = searchQuery.trim().toLowerCase();
    if (!query) {
      return links;
    }
    return links.filter(
      (item) =>
        item.shortCode.toLowerCase().includes(query) ||
        item.originalUrl.toLowerCase().includes(query),
    );
  }, [links, searchQuery]);

  async function handleCopy(item: ShortUrlResponse) {
    const ok = await copyTextToClipboard(item.shortUrl);
    if (ok) {
      setCopiedCode(item.shortCode);
      window.setTimeout(() => {
        setCopiedCode((prev) => (prev === item.shortCode ? null : prev));
      }, 2000);
    }
  }

  function handleRowClick(event: MouseEvent<HTMLTableRowElement>, shortCode: string) {
    const target = event.target as HTMLElement;
    if (target.closest('a, button')) {
      return;
    }
    onSelectStats(shortCode);
  }

  return (
    <section className="card table-card" aria-labelledby="top-links-heading">
      <div className="section-header">
        <div>
          <div className="section-title-row">
            <h2 id="top-links-heading" className="card-title">
              Top linkek
            </h2>
            <span className="count-chip">{links.length}</span>
          </div>
          <p className="card-subtitle">Kattintásszám szerint rendezve</p>
        </div>

        <div className="search-box">
          <Search size={14} className="search-box__icon" />
          <input
            type="search"
            className="search-box__input"
            placeholder="Keresés kódra vagy URL-re..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            aria-label="Linkek szűrése"
          />
        </div>
      </div>

      {loading && links.length === 0 ? (
        <div className="skeleton-list" aria-busy="true">
          <div className="skeleton-row" />
          <div className="skeleton-row" />
          <div className="skeleton-row" />
        </div>
      ) : filteredLinks.length === 0 ? (
        <div className="empty-state">
          <p>
            {links.length === 0
              ? 'Még nincs rövidített link. Hozz létre egyet a fenti űrlapon!'
              : 'Nincs a keresésnek megfelelő link.'}
          </p>
        </div>
      ) : (
        <div className="table-scroll">
          <table className="links-table">
            <thead>
              <tr>
                <th>Rövid URL</th>
                <th>Eredeti URL</th>
                <th className="text-right">Kattintás</th>
                <th>Lejárat</th>
                <th className="text-right">Műveletek</th>
              </tr>
            </thead>
            <tbody>
              {filteredLinks.map((item) => {
                const expired = isLinkExpired(item.expiresAt);
                const isSelected = selectedShortCode === item.shortCode;
                const isCopied = copiedCode === item.shortCode;
                const isDeleting = deletingCode === item.shortCode;

                return (
                  <tr
                    key={item.id}
                    className={`table-row ${isSelected ? 'table-row--selected' : ''}`}
                    onClick={(event) => handleRowClick(event, item.shortCode)}
                  >
                    <td>
                      <div className="short-cell">
                        <div className="short-cell__top">
                          <a
                            href={item.shortUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="short-link"
                            title={`Megnyitás: ${item.shortUrl}`}
                          >
                            <span>/{item.shortCode}</span>
                            <ExternalLink size={12} />
                          </a>
                          <button
                            type="button"
                            className={`icon-btn ${isCopied ? 'icon-btn--copied' : ''}`}
                            onClick={() => handleCopy(item)}
                            title="Rövid URL másolása"
                            aria-label={`${item.shortCode} másolása`}
                          >
                            {isCopied ? <Check size={13} /> : <Copy size={13} />}
                          </button>
                        </div>
                        <span className={`badge ${item.customAlias ? 'badge-accent' : 'badge-muted'}`}>
                          {item.customAlias ? 'Egyedi alias' : 'Base62'}
                        </span>
                      </div>
                    </td>

                    <td>
                      <a
                        href={item.originalUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="original-url"
                        title={item.originalUrl}
                      >
                        {item.originalUrl}
                      </a>
                    </td>

                    <td className="text-right">
                      <span className="click-count">{item.clickCount.toLocaleString('hu-HU')}</span>
                    </td>

                    <td>
                      {expired ? (
                        <span className="badge badge-danger" title={formatDateTime(item.expiresAt)}>
                          Lejárt
                        </span>
                      ) : item.expiresAt ? (
                        <span className="expiry-text">{formatDateTime(item.expiresAt)}</span>
                      ) : (
                        <span className="expiry-status">
                          <span className="status-dot" aria-hidden="true" />
                          Örökös
                        </span>
                      )}
                    </td>

                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className={`btn btn-sm ${isSelected ? 'btn-accent-active' : 'btn-secondary'}`}
                          onClick={() => onSelectStats(item.shortCode)}
                          aria-pressed={isSelected}
                        >
                          <BarChart2 size={13} />
                          Statisztika
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-danger-ghost"
                          onClick={() => onDelete(item.shortCode)}
                          disabled={isDeleting}
                          aria-label={`${item.shortCode} törlése`}
                          title="Link törlése"
                        >
                          <Trash2 size={14} />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
