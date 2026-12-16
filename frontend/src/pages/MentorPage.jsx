import { useCallback, useEffect, useRef, useState } from 'react';
import {
  Bot,
  Bug,
  Code2,
  Lightbulb,
  MessageSquarePlus,
  MessagesSquare,
  Plus,
  Send,
  Sparkles,
  Trash2,
  User,
  Wrench,
  X,
} from 'lucide-react';
import api, { errorMessage } from '../lib/api.js';
import { usePlatform } from '../context/PlatformContext.jsx';
import CodeEditor from '../components/CodeEditor.jsx';
import { Alert, Badge, DemoBadge, EmptyState, PageHeader, PageLoader, RichText, Spinner } from '../components/ui.jsx';
import { formatDateTime, MENTOR_MODES, relativeTime, titleCase } from '../lib/format.js';

const MODE_META = {
  EXPLAIN: { icon: Lightbulb, color: 'text-amber-500', bg: 'bg-amber-50 dark:bg-amber-500/10' },
  DEBUG: { icon: Bug, color: 'text-rose-500', bg: 'bg-rose-50 dark:bg-rose-500/10' },
  HINTS: { icon: Sparkles, color: 'text-violet-500', bg: 'bg-violet-50 dark:bg-violet-500/10' },
  IMPROVE: { icon: Wrench, color: 'text-sky-500', bg: 'bg-sky-50 dark:bg-sky-500/10' },
  CHAT: { icon: MessagesSquare, color: 'text-brand-500', bg: 'bg-brand-50 dark:bg-brand-500/10' },
};

const CODE_MODES = ['DEBUG', 'IMPROVE', 'HINTS'];

const STARTER_CODE = {
  java: `public class Main {\n    public static void main(String[] args) {\n        // Paste the code you want help with\n    }\n}\n`,
  python: `# Paste the code you want help with\n`,
  javascript: `// Paste the code you want help with\n`,
  cpp: `#include <iostream>\nusing namespace std;\n\nint main() {\n    // Paste the code you want help with\n    return 0;\n}\n`,
};

export default function MentorPage() {
  const { aiLive } = usePlatform();
  const [conversations, setConversations] = useState([]);
  const [listLoading, setListLoading] = useState(true);
  const [activeId, setActiveId] = useState(null);
  const [detail, setDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  // new session composer
  const [creating, setCreating] = useState(false);
  const [newMode, setNewMode] = useState('EXPLAIN');
  const [newTopic, setNewTopic] = useState('');
  const [newCode, setNewCode] = useState('');
  const [newLanguage, setNewLanguage] = useState('java');
  const [showNewCode, setShowNewCode] = useState(false);
  const [createBusy, setCreateBusy] = useState(false);

  // chat composer
  const [message, setMessage] = useState('');
  const [attachCode, setAttachCode] = useState(false);
  const [chatCode, setChatCode] = useState('');
  const [sending, setSending] = useState(false);
  const [suggestions, setSuggestions] = useState([]);
  const [deletingId, setDeletingId] = useState(null);

  const bottomRef = useRef(null);

  const loadConversations = useCallback(async (selectId = null) => {
    setListLoading(true);
    try {
      const { data } = await api.get('/mentor/conversations');
      setConversations(data || []);
      if (selectId) setActiveId(selectId);
      else if (!activeId && data?.length) setActiveId(data[0].id);
    } catch (err) {
      setError(errorMessage(err, 'Unable to load mentor conversations.'));
    } finally {
      setListLoading(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    loadConversations();
  }, [loadConversations]);

  const openConversation = useCallback(async (id) => {
    setActiveId(id);
    setDetail(null);
    setDetailLoading(true);
    setError('');
    setNotice('');
    setSuggestions([]);
    setMessage('');
    setAttachCode(false);
    setChatCode('');
    try {
      const { data } = await api.get(`/mentor/conversations/${id}`);
      setDetail(data);
    } catch (err) {
      setError(errorMessage(err, 'Unable to open the conversation.'));
    } finally {
      setDetailLoading(false);
    }
  }, []);

  useEffect(() => {
    if (activeId && (!detail || detail.id !== activeId)) {
      openConversation(activeId);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activeId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [detail?.messages?.length, sending]);

  const startConversation = async (e) => {
    e.preventDefault();
    setError('');
    setNotice('');
    const meta = MENTOR_MODES.find((m) => m.value === newMode);
    const topic = newTopic.trim();
    const code = showNewCode ? newCode.trim() : '';
    if (!topic && !code) {
      setError('Describe what you want help with, or attach the code you want to discuss.');
      return;
    }
    setCreateBusy(true);
    try {
      const payload = {
        mode: newMode,
        topic: topic || titleCase(newMode),
        code: code || null,
        language: code ? newLanguage : null,
      };
      const { data } = await api.post('/mentor/conversations', payload);
      setCreating(false);
      setNewTopic('');
      setNewCode('');
      setShowNewCode(false);
      await loadConversations(data.id);
      setActiveId(data.id);
      setDetail(data);
      setSuggestions(
        newMode === 'DEBUG'
          ? ['Ask me to explain the first fix step by step', 'Share the corrected version and ask for review', 'Give me a smaller test case that reproduces the bug']
          : newMode === 'HINTS'
            ? ['Give me one more hint', 'I am still stuck — narrow the hint down', 'Let me explain my current approach']
            : newMode === 'EXPLAIN'
              ? ['Show me a small code example', 'What mistake do beginners make here?', 'Give me a practice question on this topic']
              : newMode === 'IMPROVE'
                ? ['Show the improved version', 'What edge cases am I missing?', 'How would this be tested?']
                : ['What should I learn next?', 'How do I practise this?', 'Suggest a small project idea'],
      );
    } catch (err) {
      setError(errorMessage(err, 'Unable to start the conversation.'));
    } finally {
      setCreateBusy(false);
    }
  };

  const sendMessage = async (textOverride) => {
    const content = (textOverride ?? message).trim();
    if (!content) return;
    if (!detail) return;
    if (sending) return;
    setSending(true);
    setError('');
    try {
      const payload = { content, code: attachCode && chatCode.trim() ? chatCode : null, language: attachCode && chatCode.trim() ? 'java' : null };
      const { data } = await api.post(`/mentor/conversations/${detail.id}/messages`, payload);
      setDetail((d) => (d ? { ...d, messages: [...(d.messages || []), data.userMessage, data.assistantMessage], updatedAt: data.assistantMessage.createdAt } : d));
      setMessage('');
      setChatCode('');
      setAttachCode(false);
      setSuggestions(data.suggestedFollowUps || []);
      if (data.notice) setNotice(data.notice);
      loadConversations(detail.id);
    } catch (err) {
      setError(errorMessage(err, 'The mentor could not reply. Please try again.'));
    } finally {
      setSending(false);
    }
  };

  const deleteConversation = async (id) => {
    setDeletingId(id);
    setError('');
    try {
      await api.delete(`/mentor/conversations/${id}`);
      const remaining = conversations.filter((c) => c.id !== id);
      setConversations(remaining);
      if (activeId === id) {
        setDetail(null);
        setSuggestions([]);
        setActiveId(remaining[0]?.id || null);
      }
    } catch (err) {
      setError(errorMessage(err, 'Unable to delete the conversation.'));
    } finally {
      setDeletingId(null);
    }
  };

  const activeMode = detail?.mode || 'CHAT';
  const modeMeta = MODE_META[activeMode] || MODE_META.CHAT;
  const ActiveModeIcon = modeMeta.icon;

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        icon={Bot}
        title="AI Coding Mentor"
        subtitle="Core innovation 2 — a mentor that explains, hints and reviews instead of dumping final answers. Ask about concepts, paste buggy code, or discuss your career plan."
        badge={
          detail?.liveAi ? (
            <Badge tone="STRONG">Live AI</Badge>
          ) : (
            <DemoBadge>Demo engine · no live LLM</DemoBadge>
          )
        }
        actions={
          <button type="button" className="btn-primary" onClick={() => { setCreating(true); setError(''); }}>
            <Plus className="h-4 w-4" /> New session
          </button>
        }
      />

      {!aiLive && (
        <Alert tone="warning" title="Demo mode — responses are generated by a deterministic rule-based engine">
          No AI provider is configured on the backend. Mentor replies here are produced locally by SkillBridge's demo engine (guided questions, checklists and
          concept notes) and are labelled <strong>demo</strong>. They are <strong>not</strong> live LLM output. Set <code className="font-mono">AI_API_KEY</code>,{' '}
          <code className="font-mono">AI_BASE_URL</code> and <code className="font-mono">AI_MODEL</code> on the backend for live AI mentoring.
        </Alert>
      )}
      {error && <Alert tone="error">{error}</Alert>}
      {notice && <Alert tone="info">{notice}</Alert>}

      <div className="grid gap-5 lg:grid-cols-12">
        {/* Conversations list */}
        <aside className="card flex max-h-[78vh] flex-col overflow-hidden lg:col-span-4 xl:col-span-3">
          <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3.5 dark:border-slate-800">
            <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-900 dark:text-white"><MessagesSquare className="h-4 w-4 text-brand-500" /> Sessions</h2>
            <Badge>{conversations.length}</Badge>
          </div>
          <div className="thin-scroll flex-1 overflow-y-auto p-2">
            {listLoading ? (
              <div className="p-4"><PageLoader label="Loading sessions…" /></div>
            ) : conversations.length === 0 ? (
              <div className="p-4">
                <EmptyState
                  className="!px-3 !py-8"
                  icon={MessageSquarePlus}
                  title="No sessions yet"
                  description="Start your first mentoring session — choose a mode and tell the mentor what you are working on."
                  action={<button type="button" className="btn-primary !py-2 text-xs" onClick={() => setCreating(true)}><Plus className="h-3.5 w-3.5" /> New session</button>}
                />
              </div>
            ) : (
              <ul className="space-y-1">
                {conversations.map((c) => {
                  const meta = MODE_META[c.mode] || MODE_META.CHAT;
                  const Icon = meta.icon;
                  const active = c.id === activeId;
                  return (
                    <li key={c.id}>
                      <div className={`group flex items-start gap-2.5 rounded-xl px-3 py-2.5 transition ${active ? 'bg-brand-50 ring-1 ring-inset ring-brand-600/15 dark:bg-brand-500/15 dark:ring-brand-400/20' : 'hover:bg-slate-50 dark:hover:bg-slate-800/60'}`}>
                        <button type="button" className="flex min-w-0 flex-1 items-start gap-2.5 text-left" onClick={() => { setCreating(false); openConversation(c.id); }}>
                          <span className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${meta.bg}`}>
                            <Icon className={`h-4 w-4 ${meta.color}`} />
                          </span>
                          <span className="min-w-0 flex-1">
                            <span className={`block truncate text-sm font-semibold ${active ? 'text-brand-800 dark:text-brand-200' : 'text-slate-800 dark:text-slate-100'}`}>{c.title}</span>
                            <span className="mt-0.5 block truncate text-xs text-slate-500 dark:text-slate-400">{c.preview || titleCase(c.mode)}</span>
                            <span className="mt-1 flex items-center gap-1.5 text-[11px] text-slate-400">
                              <span>{titleCase(c.mode)}</span> · <span>{relativeTime(c.lastMessageAt || c.createdAt)}</span>
                              {c.demo && <DemoBadge>Demo</DemoBadge>}
                            </span>
                          </span>
                        </button>
                        <button
                          type="button"
                          onClick={() => deleteConversation(c.id)}
                          disabled={deletingId === c.id}
                          className="rounded-lg p-1.5 text-slate-300 opacity-0 transition hover:bg-rose-50 hover:text-rose-600 focus:opacity-100 group-hover:opacity-100 dark:text-slate-600 dark:hover:bg-rose-500/10 dark:hover:text-rose-400"
                          aria-label={`Delete conversation ${c.title}`}
                          title="Delete conversation"
                        >
                          {deletingId === c.id ? <Spinner className="h-3.5 w-3.5" /> : <Trash2 className="h-3.5 w-3.5" />}
                        </button>
                      </div>
                    </li>
                  );
                })}
              </ul>
            )}
          </div>
        </aside>

        {/* Main panel */}
        <section className="card flex max-h-[78vh] min-h-[560px] flex-col overflow-hidden lg:col-span-8 xl:col-span-9">
          {creating ? (
            <form onSubmit={startConversation} className="thin-scroll flex-1 space-y-5 overflow-y-auto p-6">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">Start a mentoring session</h2>
                  <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Pick a mode — it changes how the mentor responds.</p>
                </div>
                <button type="button" className="btn-ghost !px-2 !py-1.5" onClick={() => setCreating(false)} aria-label="Cancel new session"><X className="h-4 w-4" /></button>
              </div>

              <div className="grid gap-2.5 sm:grid-cols-2 xl:grid-cols-3">
                {MENTOR_MODES.map((m) => {
                  const meta = MODE_META[m.value];
                  const Icon = meta.icon;
                  const selected = newMode === m.value;
                  return (
                    <button
                      key={m.value}
                      type="button"
                      onClick={() => { setNewMode(m.value); if (CODE_MODES.includes(m.value)) setShowNewCode(true); }}
                      className={`rounded-xl border p-3.5 text-left transition ${
                        selected
                          ? 'border-brand-500 bg-brand-50/70 ring-2 ring-brand-500/20 dark:border-brand-400 dark:bg-brand-500/10'
                          : 'border-slate-200 bg-white hover:border-brand-300 dark:border-slate-700 dark:bg-slate-900 dark:hover:border-brand-500/40'
                      }`}
                    >
                      <div className="flex items-center gap-2">
                        <span className={`flex h-8 w-8 items-center justify-center rounded-lg ${meta.bg}`}><Icon className={`h-4 w-4 ${meta.color}`} /></span>
                        <span className="text-sm font-semibold text-slate-800 dark:text-slate-100">{m.label}</span>
                      </div>
                      <p className="mt-2 text-xs leading-relaxed text-slate-500 dark:text-slate-400">{m.hint}</p>
                    </button>
                  );
                })}
              </div>

              <div>
                <label className="label" htmlFor="mentor-topic">{newMode === 'DEBUG' ? 'Describe the bug you are facing' : newMode === 'HINTS' ? 'Which problem are you stuck on?' : newMode === 'IMPROVE' ? 'What should the code do?' : newMode === 'EXPLAIN' ? 'What concept should I explain?' : 'What is on your mind?'}</label>
                <textarea
                  id="mentor-topic"
                  rows={3}
                  className="input resize-y"
                  maxLength={2000}
                  placeholder={
                    newMode === 'DEBUG'
                      ? 'e.g. My binary search returns -1 for the last element. I think my while condition is wrong.'
                      : newMode === 'HINTS'
                        ? 'e.g. Longest substring without repeating characters — I can only think of brute force.'
                        : newMode === 'EXPLAIN'
                          ? 'e.g. Explain how HashMap works internally in Java and when collisions happen.'
                          : newMode === 'IMPROVE'
                            ? 'e.g. Review my service class for readability and edge cases.'
                            : 'e.g. How should I plan the next 3 months to become a Java backend developer?'
                  }
                  value={newTopic}
                  onChange={(e) => setNewTopic(e.target.value)}
                />
              </div>

              <div>
                <button type="button" className="btn-secondary !py-2 text-xs" onClick={() => setShowNewCode((v) => !v)}>
                  <Code2 className="h-3.5 w-3.5" /> {showNewCode ? 'Remove code attachment' : 'Attach code (optional)'}
                </button>
              </div>

              {showNewCode && (
                <div className="space-y-2.5">
                  <div className="flex items-center justify-between gap-3">
                    <label className="label !mb-0" htmlFor="mentor-new-lang">Language</label>
                    <select id="mentor-new-lang" className="input !w-40 !py-1.5 text-xs" value={newLanguage} onChange={(e) => { setNewLanguage(e.target.value); if (!newCode.trim()) setNewCode(STARTER_CODE[e.target.value] || ''); }}>
                      <option value="java">Java</option>
                      <option value="python">Python</option>
                      <option value="javascript">JavaScript</option>
                      <option value="cpp">C++</option>
                    </select>
                  </div>
                  <CodeEditor value={newCode} onChange={setNewCode} language={newLanguage} minHeight={180} maxHeight={300} ariaLabel="Attach code to new session" />
                </div>
              )}

              <div className="flex flex-col-reverse gap-2 border-t border-slate-100 pt-4 dark:border-slate-800 sm:flex-row sm:justify-end">
                <button type="button" className="btn-secondary" onClick={() => setCreating(false)}>Cancel</button>
                <button type="submit" className="btn-primary" disabled={createBusy}>
                  {createBusy ? <Spinner className="h-4 w-4" /> : <Send className="h-4 w-4" />} {createBusy ? 'Starting…' : 'Start session'}
                </button>
              </div>
            </form>
          ) : detailLoading ? (
            <PageLoader label="Opening conversation…" />
          ) : !detail ? (
            <div className="flex flex-1 items-center justify-center p-6">
              <EmptyState
                icon={Bot}
                title="Your mentor is ready when you are"
                description="Start a session to get explanations, debugging guidance, progressive hints, improvement suggestions or career advice. Every reply states whether it came from the demo engine or a live AI provider."
                action={<button type="button" className="btn-primary" onClick={() => setCreating(true)}><Plus className="h-4 w-4" /> New mentoring session</button>}
              />
            </div>
          ) : (
            <>
              {/* Chat header */}
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-5 py-3.5 dark:border-slate-800">
                <div className="flex min-w-0 items-center gap-3">
                  <span className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${modeMeta.bg}`}>
                    <ActiveModeIcon className={`h-[18px] w-[18px] ${modeMeta.color}`} />
                  </span>
                  <div className="min-w-0">
                    <h2 className="truncate text-sm font-semibold text-slate-900 dark:text-white">{detail.title}</h2>
                    <p className="text-[11px] text-slate-400">{titleCase(detail.mode)} mode · created {formatDateTime(detail.createdAt)}</p>
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  {detail.liveAi ? <Badge tone="STRONG">Live AI</Badge> : <DemoBadge>Demo mentor</DemoBadge>}
                  <Badge>{detail.messages?.length || 0} messages</Badge>
                </div>
              </div>

              {/* Messages */}
              <div className="thin-scroll flex-1 space-y-4 overflow-y-auto bg-slate-50/60 px-5 py-5 dark:bg-slate-950/40">
                {(detail.messages || []).map((m) => {
                  const isUser = m.role === 'USER';
                  return (
                    <div key={m.id} className={`flex gap-3 ${isUser ? 'flex-row-reverse' : ''}`}>
                      <span className={`mt-1 flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-white ${isUser ? 'bg-slate-700 dark:bg-slate-600' : 'bg-gradient-to-br from-brand-500 to-violet-500'}`}>
                        {isUser ? <User className="h-4 w-4" /> : <Bot className="h-4 w-4" />}
                      </span>
                      <div className={`max-w-[85%] rounded-2xl px-4 py-3 shadow-sm sm:max-w-[78%] ${isUser ? 'rounded-tr-sm bg-slate-800 text-white dark:bg-slate-700' : 'rounded-tl-sm border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900'}`}>
                        {!isUser && (
                          <div className="mb-1.5 flex items-center gap-2">
                            <span className="text-xs font-semibold text-brand-600 dark:text-brand-300">SkillBridge Mentor</span>
                            {m.demo && <DemoBadge>Demo engine</DemoBadge>}
                            <span className="text-[11px] text-slate-400">{formatDateTime(m.createdAt)}</span>
                          </div>
                        )}
                        {isUser ? (
                          <p className="whitespace-pre-wrap break-words text-sm leading-relaxed">{m.content}</p>
                        ) : (
                          <RichText text={m.content} className="text-slate-700 dark:text-slate-300" />
                        )}
                        {isUser && <p className="mt-1 text-right text-[10px] text-slate-400">{formatDateTime(m.createdAt)}</p>}
                      </div>
                    </div>
                  );
                })}
                {sending && (
                  <div className="flex gap-3">
                    <span className="mt-1 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-brand-500 to-violet-500 text-white"><Bot className="h-4 w-4" /></span>
                    <div className="flex items-center gap-2 rounded-2xl rounded-tl-sm border border-slate-200 bg-white px-4 py-3 text-sm text-slate-500 dark:border-slate-800 dark:bg-slate-900 dark:text-slate-400">
                      <Spinner className="h-4 w-4 text-brand-500" /> Thinking through your question…
                    </div>
                  </div>
                )}
                <div ref={bottomRef} />
              </div>

              {/* Composer */}
              <div className="border-t border-slate-100 bg-white px-4 py-3.5 dark:border-slate-800 dark:bg-slate-900">
                {suggestions.length > 0 && !sending && (
                  <div className="mb-2.5 flex flex-wrap gap-1.5">
                    {suggestions.map((s) => (
                      <button
                        key={s}
                        type="button"
                        onClick={() => sendMessage(s)}
                        className="rounded-full border border-brand-200 bg-brand-50/60 px-3 py-1 text-xs font-medium text-brand-700 transition hover:bg-brand-100 dark:border-brand-500/30 dark:bg-brand-500/10 dark:text-brand-200 dark:hover:bg-brand-500/20"
                      >
                        {s}
                      </button>
                    ))}
                  </div>
                )}

                {attachCode && (
                  <div className="mb-2.5 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-semibold text-slate-600 dark:text-slate-300">Attached code snippet</span>
                      <button type="button" className="text-xs text-slate-400 hover:text-rose-500" onClick={() => { setAttachCode(false); setChatCode(''); }}>Remove</button>
                    </div>
                    <CodeEditor value={chatCode} onChange={setChatCode} language="java" minHeight={120} maxHeight={220} ariaLabel="Attached code snippet" />
                  </div>
                )}

                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    sendMessage();
                  }}
                  className="flex items-end gap-2"
                >
                  <button
                    type="button"
                    onClick={() => { setAttachCode((v) => !v); if (!attachCode && !chatCode.trim()) setChatCode(STARTER_CODE.java); }}
                    className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border transition ${attachCode ? 'border-brand-300 bg-brand-50 text-brand-600 dark:border-brand-500/40 dark:bg-brand-500/10 dark:text-brand-300' : 'border-slate-300 text-slate-500 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-400 dark:hover:bg-slate-800'}`}
                    title={attachCode ? 'Remove code attachment' : 'Attach code'}
                    aria-label="Toggle code attachment"
                  >
                    <Code2 className="h-[18px] w-[18px]" />
                  </button>
                  <textarea
                    rows={1}
                    className="input max-h-32 min-h-[44px] flex-1 resize-y py-3"
                    placeholder="Ask a follow-up question…"
                    value={message}
                    onChange={(e) => setMessage(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' && !e.shiftKey) {
                        e.preventDefault();
                        sendMessage();
                      }
                    }}
                    aria-label="Message"
                    disabled={sending}
                  />
                  <button type="submit" className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-brand-600 text-white transition hover:bg-brand-700 disabled:opacity-50" disabled={sending || !message.trim()} aria-label="Send message">
                    {sending ? <Spinner className="h-4 w-4" /> : <Send className="h-4 w-4" />}
                  </button>
                </form>
                <p className="mt-1.5 text-[11px] text-slate-400">Enter to send · Shift+Enter for a new line · {detail.liveAi ? 'Replies come from the configured AI provider.' : 'Replies come from the deterministic demo engine.'}</p>
              </div>
            </>
          )}
        </section>
      </div>
    </div>
  );
}
