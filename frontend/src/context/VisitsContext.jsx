import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { createSeedVisits } from '../data/visits.js';
import { api } from '../lib/api.js';

const VisitsContext = createContext(null);

function normalizeList(payload) {
  if (Array.isArray(payload)) return payload;
  if (Array.isArray(payload?.items)) return payload.items;
  if (Array.isArray(payload?.data)) return payload.data;
  return [];
}

export function VisitsProvider({ children }) {
  const [visits, setVisits] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const refreshVisits = useCallback(async (from, to) => {
    setLoading(true);
    setError(null);
    try {
      const data = await api.visits.list(from, to);
      setVisits(normalizeList(data));
    } catch (err) {
      setError(err);
      setVisits((prev) => (prev.length > 0 ? prev : createSeedVisits()));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await api.visits.list();
        if (active) {
          setVisits(normalizeList(data));
          setError(null);
        }
      } catch (err) {
        if (active) {
          setError(err);
          setVisits(createSeedVisits());
        }
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, []);

  const addVisit = useCallback(async (data) => {
    const tempId = `v${Date.now()}`;
    const optimisticVisit = { ...data, id: tempId };
    setVisits((prev) => [...prev, optimisticVisit]);

    try {
      const created = await api.visits.create(data);
      const saved = created && typeof created === 'object' ? { ...optimisticVisit, ...created } : optimisticVisit;
      setVisits((prev) => prev.map((v) => (v.id === tempId ? saved : v)));
      return saved;
    } catch (err) {
      setError(err);
      throw err;
    }
  }, []);

  const updateVisit = useCallback(async (id, patch) => {
    let previousVisit = null;
    setVisits((prev) =>
      prev.map((v) => {
        if (v.id === id) {
          previousVisit = v;
          return { ...v, ...patch };
        }
        return v;
      }),
    );

    try {
      const updated = await api.visits.update(id, patch);
      if (updated && typeof updated === 'object') {
        setVisits((prev) => prev.map((v) => (v.id === id ? { ...v, ...updated } : v)));
        return updated;
      }
      return { ...previousVisit, ...patch };
    } catch (err) {
      if (previousVisit) {
        setVisits((prev) => prev.map((v) => (v.id === id ? previousVisit : v)));
      }
      setError(err);
      throw err;
    }
  }, []);

  const removeVisit = useCallback(async (id) => {
    let previousVisits = null;
    setVisits((prev) => {
      previousVisits = prev;
      return prev.filter((v) => v.id !== id);
    });

    try {
      await api.visits.remove(id);
    } catch (err) {
      if (previousVisits) setVisits(previousVisits);
      setError(err);
      throw err;
    }
  }, []);

  const value = useMemo(
    () => ({
      visits,
      loading,
      error,
      refreshVisits,
      addVisit,
      updateVisit,
      removeVisit,
    }),
    [visits, loading, error, refreshVisits, addVisit, updateVisit, removeVisit],
  );

  return <VisitsContext.Provider value={value}>{children}</VisitsContext.Provider>;
}

export function useVisits() {
  const ctx = useContext(VisitsContext);
  if (!ctx) throw new Error('useVisits must be used inside <VisitsProvider>');
  return ctx;
}