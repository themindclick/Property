// Replace: Property/src/context/PropertiesContext.jsx
// Same hook (useProperties) as before, but the data now lives in the backend database.
// addProperty and updateProperty are now async (they return a Promise): use `await` when you call them.
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api } from '../lib/api.js';

const PropertiesContext = createContext(null);

// The form creates a temporary browser URL (blob:) for the chosen photo. Upload it and use the server URL.
async function uploadIfLocal(image) {
  if (image && image.startsWith('blob:')) {
    const blob = await (await fetch(image)).blob();
    const file = new File([blob], 'photo', { type: blob.type });
    return api.properties.uploadImage(file);
  }
  return image;
}

export function PropertiesProvider({ children }) {
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    api.properties
      .list()
      .then(setProperties)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  const addProperty = useCallback(async (data) => {
    const image = await uploadIfLocal(data.image);
    const created = await api.properties.create({ ...data, image });
    setProperties((prev) => [created, ...prev]);
    return created;
  }, []);

  const updateProperty = useCallback(async (id, data) => {
    const image = await uploadIfLocal(data.image);
    const updated = await api.properties.update(id, { ...data, image });
    setProperties((prev) => prev.map((p) => (p.id === id ? updated : p)));
    return updated;
  }, []);

  const deleteProperty = useCallback(async (id) => {
    await api.properties.remove(id);
    setProperties((prev) => prev.filter((p) => p.id !== id));
  }, []);

  const value = useMemo(
    () => ({ properties, loading, error, addProperty, updateProperty, deleteProperty }),
    [properties, loading, error, addProperty, updateProperty, deleteProperty],
  );

  return <PropertiesContext.Provider value={value}>{children}</PropertiesContext.Provider>;
}

export function useProperties() {
  const ctx = useContext(PropertiesContext);
  if (!ctx) throw new Error('useProperties must be used inside <PropertiesProvider>');
  return ctx;
}
