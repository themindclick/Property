import { Building2, Home, TreePine } from 'lucide-react';
import { useState } from 'react';

const API_BASE = (
  import.meta.env.VITE_API_BASE_URL ??
  import.meta.env.VITE_API_URL ??
  'http://localhost:8080'
).replace(/\/+$/, '');

const placeholders = {
  land: { icon: TreePine, bg: 'from-emerald-100 via-emerald-200 to-lime-300', fg: 'text-emerald-700' },
  apartment: { icon: Building2, bg: 'from-sky-100 via-sky-200 to-indigo-300', fg: 'text-indigo-700' },
  house: { icon: Home, bg: 'from-amber-100 via-amber-200 to-orange-300', fg: 'text-orange-700' },
};

function resolveImageSrc(src) {
  if (!src) return '';
  const trimmed = String(src).trim();
  if (/^(https?:|data:|blob:)/i.test(trimmed)) return trimmed;
  const normalizedPath = trimmed.startsWith('/') ? trimmed : `/${trimmed}`;
  return `${API_BASE}${normalizedPath}`;
}

// Shows the uploaded cover photo, or a type-based placeholder until one exists.
export default function PropertyImage({ property }) {
  const [failedSrc, setFailedSrc] = useState(null);
  const src = resolveImageSrc(property?.image ?? property?.imageUrl);
  const { icon: Icon, bg, fg } = placeholders[property?.type] ?? placeholders.house;

  if (src && failedSrc !== src) {
    return (
      <img
        src={src}
        alt={`${property.title} cover photo`}
        loading="lazy"
        onError={() => setFailedSrc(src)}
        className="h-full w-full object-cover"
      />
    );
  }

  return (
    <div
      className={`flex h-full w-full items-center justify-center bg-linear-to-br ${bg} ${fg}`}
      role="img"
      aria-label={`${property?.title ?? 'Property'} placeholder image`}
    >
      <Icon className="h-14 w-14 opacity-50" strokeWidth={1.25} />
    </div>
  );
}