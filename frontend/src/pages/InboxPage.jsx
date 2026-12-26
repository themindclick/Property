import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import ChatPanel from '../components/inbox/ChatPanel.jsx';
import ContextDrawer from '../components/inbox/ContextDrawer.jsx';
import ConversationList from '../components/inbox/ConversationList.jsx';
import { conversations as initialConversations } from '../data/inbox.js';
import { api } from '../lib/api.js';

const nowTime = () =>
  new Date().toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });

const uid = (prefix) => `${prefix}${Date.now()}${Math.floor(Math.random() * 1000)}`;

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

export default function InboxPage() {
  const [params, setParams] = useSearchParams();
  const [items, setItems] = useState(initialConversations);
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState('all');
  const [mobileChatOpen, setMobileChatOpen] = useState(Boolean(params.get('chat')));
  const [drawerOpen, setDrawerOpen] = useState(false);
  const markedReadRef = useRef(new Set());

  const requestedId = params.get('chat');
  const activeId = items.some((c) => c.id === requestedId) ? requestedId : items[0]?.id;
  const active = items.find((c) => c.id === activeId);

  const update = useCallback(
    (id, fn) => setItems((prev) => prev.map((c) => (c.id === id ? fn(c) : c))),
    [],
  );

  // Load conversations from backend, keeping seed fallback on error.
  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const data = await api.conversations.list(filter, query.trim());
        const normalized = normalizeConversations(data);
        if (!cancelled && normalized.length > 0) {
          setItems(normalized);
        }
      } catch {
        // Keep current/seed items if backend is unavailable or returns empty.
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [filter, query]);

  // Opening a chat marks it as read locally and on the backend once per session.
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
    } catch {
      // Keep optimistic state if backend call fails.
    }
  };

  // Any agent-sent message is a human override, so the AI pauses automatically.
  const sendAgentMessage = async (text) => {
    const body = text.trim();
    if (!body || !active) return;

    const tempId = uid('m');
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
      if (saved?.id) {
        update(activeId, (c) => ({
          ...c,
          messages: c.messages.map((m) => (m.id === tempId ? { ...m, ...saved } : m)),
        }));
      }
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