import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import ChatPanel from '../components/inbox/ChatPanel.jsx';
import ContextDrawer from '../components/inbox/ContextDrawer.jsx';
import ConversationList from '../components/inbox/ConversationList.jsx';
import { conversations as initialConversations } from '../data/inbox.js';
import { api } from '../lib/api.js';

const POLL_INTERVAL_MS = 3000;

const nowTime = () =>
  new Date().toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });

const uid = (prefix) => `${prefix}${Date.now()}${Math.floor(Math.random() * 1000)}`;

function isTempId(id) {
  return typeof id === 'string' && id.startsWith('temp-');
}

function messageKey(m) {
  if (m?.id && !isTempId(m.id)) return `id:${m.id}`;
  return `tmp:${m?.from ?? ''}|${(m?.text ?? '').trim()}|${m?.id ?? ''}`;
}

function mergeMessages(prevMessages = [], nextMessages = []) {
  if (!Array.isArray(nextMessages) || nextMessages.length === 0) return prevMessages;

  const realIncoming = nextMessages.filter((m) => m?.id && !isTempId(m.id));
  const map = new Map();

  for (const m of prevMessages) {
    // Replace optimistic message if backend already returned the same from+text message
    if (isTempId(m?.id)) {
      const matchedReal = realIncoming.find(
        (r) =>
          (r.from ?? 'agent') === (m.from ?? 'agent') &&
          (r.text ?? '').trim() === (m.text ?? '').trim(),
      );
      if (matchedReal) {
        map.set(`id:${matchedReal.id}`, matchedReal);
        continue;
      }
    }
    map.set(messageKey(m), m);
  }

  for (const m of nextMessages) {
    const key = messageKey(m);
    const existing = map.get(key);
    map.set(key, existing ? { ...existing, ...m } : m);
  }

  return Array.from(map.values());
}

function conversationSignature(list = []) {
  return list
    .map((c) => {
      const msgs = Array.isArray(c.messages) ? c.messages : [];
      const lastMsg = msgs[msgs.length - 1];
      return [
        c.id,
        c.unread ? 1 : 0,
        c.aiActive ?? c.aiEnabled ? 1 : 0,
        c.preview ?? '',
        c.time ?? '',
        msgs.length,
        lastMsg?.id ?? '',
        lastMsg?.text ?? '',
      ].join('~');
    })
    .join('||');
}

function normalizeConversations(payload) {
  const list = Array.isArray(payload)
    ? payload
    : Array.isArray(payload?.items)
      ? payload.items
      : Array.isArray(payload?.data)
        ? payload.data
        : [];

  return list.map((c) => ({
    ...c,
    messages: Array.isArray(c.messages) ? c.messages : [],
    activity: Array.isArray(c.activity) ? c.activity : [],
    unread: Boolean(c.unread),
    aiActive: c.aiActive ?? c.aiEnabled ?? false,
  }));
}

function extractSavedMessage(saved, fallbackText) {
  const candidate = saved?.message ?? saved?.data ?? saved;
  if (candidate && typeof candidate === 'object' && (candidate.id || candidate.text)) {
    return {
      from: 'agent',
      text: fallbackText,
      time: nowTime(),
      status: 'sent',
      ...candidate,
    };
  }
  return null;
}

export default function InboxPage() {
  const [params, setParams] = useSearchParams();
  const [items, setItems] = useState(initialConversations);
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState('all');
  const [mobileChatOpen, setMobileChatOpen] = useState(Boolean(params.get('chat')));
  const [drawerOpen, setDrawerOpen] = useState(false);

  const markedReadRef = useRef(new Set());
  const isPollingRef = useRef(false);
  const lastSigRef = useRef('');
  const requestSeqRef = useRef(0);

  const requestedId = params.get('chat');
  const activeId = items.some((c) => c.id === requestedId) ? requestedId : items[0]?.id;
  const active = items.find((c) => c.id === activeId);

  const update = useCallback(
    (id, fn) => setItems((prev) => prev.map((c) => (c.id === id ? fn(c) : c))),
    [],
  );

  const fetchLatest = useCallback(
    async ({ silent = false } = {}) => {
      if (isPollingRef.current && silent) return;
      const seq = ++requestSeqRef.current;
      isPollingRef.current = true;

      try {
        const data = await api.conversations.list(filter, query.trim());
        const incoming = normalizeConversations(data);
        if (seq !== requestSeqRef.current || incoming.length === 0) return;

        setItems((prev) => {
          const prevById = new Map(prev.map((c) => [c.id, c]));
          const merged = incoming.map((inc) => {
            const existing = prevById.get(inc.id);
            if (!existing) return inc;

            const mergedMessages = mergeMessages(existing.messages, inc.messages);
            const isCurrentlyOpen = inc.id === requestedId || inc.id === prev[0]?.id;
            const shouldStayRead = markedReadRef.current.has(inc.id) && isCurrentlyOpen;

            return {
              ...existing,
              ...inc,
              unread: shouldStayRead ? false : inc.unread,
              messages: mergedMessages,
              activity: inc.activity.length > 0 ? inc.activity : existing.activity,
            };
          });

          const nextSig = conversationSignature(merged);
          if (nextSig === lastSigRef.current) {
            return prev;
          }
          lastSigRef.current = nextSig;
          return merged;
        });
      } catch {
        // Keep current/seed items on transient Render errors.
      } finally {
        isPollingRef.current = false;
      }
    },
    [filter, query, requestedId],
  );

  useEffect(() => {
    fetchLatest({ silent: false });
  }, [fetchLatest]);

  useEffect(() => {
    const tick = () => {
      if (document.visibilityState === 'visible') {
        fetchLatest({ silent: true });
      }
    };

    const timerId = window.setInterval(tick, POLL_INTERVAL_MS);
    const onVisibility = () => {
      if (document.visibilityState === 'visible') {
        fetchLatest({ silent: true });
      }
    };
    const onFocus = () => fetchLatest({ silent: true });

    document.addEventListener('visibilitychange', onVisibility);
    window.addEventListener('focus', onFocus);

    return () => {
      window.clearInterval(timerId);
      document.removeEventListener('visibilitychange', onVisibility);
      window.removeEventListener('focus', onFocus);
    };
  }, [fetchLatest]);

  useEffect(() => {
    if (!activeId || !active) return;
    if (active.unread) {
      update(activeId, (c) => (c.unread ? { ...c, unread: false } : c));
    }
    if (!markedReadRef.current.has(activeId)) {
      markedReadRef.current.add(activeId);
      api.conversations.markRead(activeId).catch(() => {});
    }
  }, [activeId, active?.unread, update]);

  const visibleItems = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items.filter((c) => {
      if (filter === 'unread' && !c.unread) return false;
      if (filter === 'hot' && c.urgency !== 'hot') return false;
      if (!q) return true;
      return [c.name, c.property, c.preview]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q));
    });
  }, [items, query, filter]);

  const selectChat = (id) => {
    setParams({ chat: id }, { replace: true });
    setMobileChatOpen(true);
  };

  const addActivity = (id, entry) =>
    update(id, (c) => ({ ...c, activity: [{ id: uid('a'), ...entry }, ...c.activity] }));

  const toggleAi = async () => {
    if (!active) return;
    const nextActive = !active.aiActive;
    const turningOff = active.aiActive;

    update(activeId, (c) => ({
      ...c,
      aiActive: nextActive,
      activity: [
        {
          id: uid('a'),
          type: turningOff ? 'handoff' : 'ai',
          title: turningOff ? 'AI paused for human takeover' : 'AI auto-reply resumed',
          detail: 'Just now',
        },
        ...c.activity,
      ],
    }));

    try {
      await api.conversations.setAi(activeId, nextActive);
      await fetchLatest({ silent: true });
    } catch {
      // Keep optimistic state if backend call fails.
    }
  };

  const sendAgentMessage = async (text) => {
    const body = text.trim();
    if (!body || !active) return;

    const tempId = `temp-${Date.now()}-${Math.floor(Math.random() * 1000)}`;
    const wasAiActive = active.aiActive;

    update(activeId, (c) => ({
      ...c,
      aiActive: false,
      preview: body,
      time: 'now',
      buyerTyping: false,
      messages: [
        ...c.messages,
        { id: tempId, from: 'agent', text: body, time: nowTime(), status: 'sent' },
      ],
      activity: wasAiActive
        ? [
            {
              id: uid('a'),
              type: 'handoff',
              title: 'AI paused for human takeover',
              detail: 'Agent replied · just now',
            },
            ...c.activity,
          ]
        : c.activity,
    }));

    try {
      const saved = await api.conversations.send(activeId, body);
      const savedMsg = extractSavedMessage(saved, body);
      if (savedMsg) {
        update(activeId, (c) => ({
          ...c,
          messages: c.messages.map((m) => (m.id === tempId ? { ...m, ...savedMsg } : m)),
        }));
      }
      await fetchLatest({ silent: true });
    } catch {
      // Keep optimistic message if backend call fails.
    }
  };

  const quickSend = (listing) =>
    sendAgentMessage(`Sharing a listing you may like: ${listing.title} · ${listing.price}`);

  const addNote = async (text) => {
    const body = text.trim();
    if (!body || !activeId) return;
    addActivity(activeId, {
      type: 'note',
      title: 'Internal note added',
      detail: `${body} · just now`,
    });
    try {
      await api.conversations.note(activeId, body);
    } catch {
      // Keep optimistic note if backend call fails.
    }
  };

  const addVoiceNote = useCallback(
    (transcript) =>
      update(activeId, (c) => ({
        ...c,
        activity: [
          {
            id: uid('a'),
            type: 'voice',
            title: 'Voice memo transcribed',
            detail: `${transcript} · just now`,
          },
          ...c.activity,
        ],
      })),
    [activeId, update],
  );

  if (!active) {
    return (
      <div className="flex h-full items-center justify-center bg-white text-sm text-slate-500">
        No conversations available.
      </div>
    );
  }

  return (
    <div className="relative flex h-full overflow-hidden bg-white">
      <ConversationList
        items={visibleItems}
        activeId={activeId}
        onSelect={selectChat}
        query={query}
        onQueryChange={setQuery}
        filter={filter}
        onFilterChange={setFilter}
        className={mobileChatOpen ? 'hidden lg:flex' : 'flex'}
      />

      <ChatPanel
        key={activeId}
        conversation={active}
        onToggleAi={toggleAi}
        onSend={sendAgentMessage}
        onVoiceNote={addVoiceNote}
        onBack={() => setMobileChatOpen(false)}
        onOpenDrawer={() => setDrawerOpen(true)}
        className={mobileChatOpen ? 'flex' : 'hidden lg:flex'}
      />

      {drawerOpen && (
        <div
          className="fixed inset-0 z-20 bg-slate-900/40 xl:hidden"
          onClick={() => setDrawerOpen(false)}
          aria-hidden="true"
        />
      )}
      <ContextDrawer
        conversation={active}
        onQuickSend={quickSend}
        onAddNote={addNote}
        onClose={() => setDrawerOpen(false)}
        className={
          drawerOpen
            ? 'fixed inset-y-0 right-0 z-30 flex shadow-2xl xl:static xl:shadow-none'
            : 'hidden xl:flex'
        }
      />
    </div>
  );
}