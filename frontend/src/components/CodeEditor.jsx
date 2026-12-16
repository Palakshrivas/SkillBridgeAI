import { useMemo } from 'react';
import Editor from 'react-simple-code-editor';
import Prism from 'prismjs';
// Order matters: each Prism component extends the grammars it builds on.
import 'prismjs/components/prism-clike';
import 'prismjs/components/prism-c';
import 'prismjs/components/prism-javascript';
import 'prismjs/components/prism-java';
import 'prismjs/components/prism-python';
import 'prismjs/components/prism-cpp';

const LANGUAGE_MAP = {
  java: 'java',
  python: 'python',
  cpp: 'cpp',
  'c++': 'cpp',
  javascript: 'javascript',
  js: 'javascript',
};

export function normalizeLanguage(lang) {
  const key = String(lang || 'java').toLowerCase();
  return LANGUAGE_MAP[key] || 'javascript';
}

/** Syntax-highlighted editable code editor (Prism + react-simple-code-editor). Runs entirely in the browser. */
export default function CodeEditor({
  value,
  onChange,
  language = 'java',
  readOnly = false,
  minHeight = 260,
  maxHeight = 520,
  ariaLabel = 'Code editor',
}) {
  const lang = normalizeLanguage(language);
  const grammar = Prism.languages[lang] || Prism.languages.javascript;

  const highlight = useMemo(
    () => (code) => Prism.highlight(code || '', grammar, lang),
    [grammar, lang],
  );

  return (
    <div className="code-surface thin-scroll" style={{ maxHeight }}>
      <Editor
        value={value || ''}
        onValueChange={onChange || (() => {})}
        highlight={highlight}
        padding={16}
        readOnly={readOnly}
        textareaId="skillbridge-code-editor"
        aria-label={ariaLabel}
        spellCheck={false}
        style={{
          fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace",
          fontSize: 13,
          lineHeight: 1.6,
          minHeight,
          color: '#e2e8f0',
          caretColor: '#a5b4fc',
          backgroundColor: 'transparent',
        }}
      />
    </div>
  );
}

/** Read-only highlighted code block. */
export function CodeBlock({ code, language = 'java', className = '' }) {
  const lang = normalizeLanguage(language);
  const html = useMemo(() => Prism.highlight(code || '', Prism.languages[lang] || Prism.languages.javascript, lang), [code, lang]);
  return (
    <pre className={`code-surface thin-scroll max-w-full p-4 text-[12.5px] ${className}`}>
      {/* Prism output is generated locally from the user's own text, never from remote HTML. */}
      <code className={`language-${lang}`} dangerouslySetInnerHTML={{ __html: html }} />
    </pre>
  );
}
