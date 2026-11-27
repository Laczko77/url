import { FormEvent, useState } from 'react';
import {
  AlertCircle,
  CalendarClock,
  Check,
  Copy,
  ExternalLink,
  Link2,
  Loader2,
  Sparkles,
  Tag,
} from 'lucide-react';
import { createShortUrl, formatApiError } from '../api/shortenerApi';
import type { ShortUrlResponse } from '../types/shortener';
import { copyTextToClipboard } from '../utils/formatters';

interface ShortenerFormProps {
  onCreated: (created: ShortUrlResponse) => void;
}

export function ShortenerForm({ onCreated }: ShortenerFormProps) {
  const [originalUrl, setOriginalUrl] = useState('');
  const [customAlias, setCustomAlias] = useState('');
  const [expiresAt, setExpiresAt] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorState, setErrorState] = useState<{
    title: string;
    detail: string;
    fieldErrors: Record<string, string> | null;
  } | null>(null);
  const [createdLink, setCreatedLink] = useState<ShortUrlResponse | null>(null);
  const [copied, setCopied] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorState(null);

    const trimmedUrl = originalUrl.trim();
    if (!trimmedUrl) {
      setErrorState({
        title: 'Hiányzó URL',
        detail: 'Add meg a rövidíteni kívánt http:// vagy https:// webcímet.',
        fieldErrors: null,
      });
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        originalUrl: trimmedUrl,
        ...(customAlias.trim() ? { customAlias: customAlias.trim() } : {}),
        ...(expiresAt ? { expiresAt: new Date(expiresAt).toISOString() } : {}),
      };

      const created = await createShortUrl(payload);
      setCreatedLink(created);
      setCopied(false);
      setOriginalUrl('');
      setCustomAlias('');
      setExpiresAt('');
      onCreated(created);
    } catch (err) {
      setErrorState(formatApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCopyCreated() {
    if (!createdLink) {
      return;
    }
    const ok = await copyTextToClipboard(createdLink.shortUrl);
    if (ok) {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2200);
    }
  }

  return (
    <section className="card hero-card" aria-labelledby="shortener-heading">
      <div className="hero-card__header">
        <div>
          <span className="eyebrow">
            <Sparkles size={14} />
            Base62 + Egyedi alias motor
          </span>
          <h2 id="shortener-heading" className="card-title">
            Új rövid link létrehozása
          </h2>
          <p className="card-subtitle">
            Illeszd be a hosszú webcímet, válassz opcionálisan saját aliast és lejárati időt.
          </p>
        </div>
      </div>

      <form className="shortener-form" onSubmit={handleSubmit} noValidate>
        <div className="form-group">
          <label htmlFor="original-url" className="form-label">
            Hosszú URL <span className="required-mark">*</span>
          </label>
          <div className="input-with-icon">
            <Link2 size={18} className="input-icon" />
            <input
              id="original-url"
              type="url"
              className="form-input form-input--icon"
              placeholder="https://docs.spring.io/spring-boot/reference/web/index.html"
              value={originalUrl}
              onChange={(e) => setOriginalUrl(e.target.value)}
              disabled={submitting}
              required
            />
          </div>
          {errorState?.fieldErrors?.originalUrl && (
            <span className="field-error">{errorState.fieldErrors.originalUrl}</span>
          )}
        </div>

        <div className="form-row">
          <div className="form-group">
            <label htmlFor="custom-alias" className="form-label">
              Egyedi alias <span className="optional-tag">opcionális</span>
            </label>
            <div className="input-with-icon">
              <Tag size={16} className="input-icon" />
              <input
                id="custom-alias"
                type="text"
                maxLength={32}
                className="form-input form-input--icon mono-input"
                placeholder="pl. spring-guide-2026"
                value={customAlias}
                onChange={(e) => setCustomAlias(e.target.value)}
                disabled={submitting}
              />
            </div>
            {errorState?.fieldErrors?.customAlias && (
              <span className="field-error">{errorState.fieldErrors.customAlias}</span>
            )}
          </div>

          <div className="form-group">
            <label htmlFor="expires-at" className="form-label">
              Lejárati időpont <span className="optional-tag">opcionális</span>
            </label>
            <div className="input-with-icon">
              <CalendarClock size={16} className="input-icon" />
              <input
                id="expires-at"
                type="datetime-local"
                className="form-input form-input--icon"
                value={expiresAt}
                onChange={(e) => setExpiresAt(e.target.value)}
                disabled={submitting}
              />
            </div>
          </div>

          <div className="form-group form-group--submit">
            <button type="submit" className="btn btn-primary btn-submit" disabled={submitting}>
              {submitting ? (
                <>
                  <Loader2 size={18} className="spin" />
                  Rövidítés...
                </>
              ) : (
                <>
                  <Sparkles size={18} />
                  Rövidítés
                </>
              )}
            </button>
          </div>
        </div>
      </form>

      {errorState && (
        <div className="alert alert-error" role="alert">
          <AlertCircle size={18} className="alert__icon" />
          <div className="alert__content">
            <strong>{errorState.title}</strong>
            <p>{errorState.detail}</p>
          </div>
        </div>
      )}

      {createdLink && (
        <div className="created-banner" role="status" aria-live="polite">
          <div className="created-banner__info">
            <span className="created-banner__label">Sikeresen létrehozva</span>
            <a
              href={createdLink.shortUrl}
              target="_blank"
              rel="noreferrer"
              className="created-banner__url"
            >
              <span>{createdLink.shortUrl}</span>
              <ExternalLink size={15} />
            </a>
          </div>
          <button
            type="button"
            className={`btn ${copied ? 'btn-success' : 'btn-secondary'}`}
            onClick={handleCopyCreated}
          >
            {copied ? (
              <>
                <Check size={16} />
                Másolva!
              </>
            ) : (
              <>
                <Copy size={16} />
                Másolás
              </>
            )}
          </button>
        </div>
      )}
    </section>
  );
}
