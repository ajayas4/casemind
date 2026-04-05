import React, { useState, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api';
import { 
  Upload, MessageSquare, FileText, ArrowLeft, Send, 
  Loader2, Globe, Layout, Sparkles, Brain, X, ChevronRight
} from 'lucide-react';

const CaseView = () => {
  const { caseId } = useParams();
  const navigate = useNavigate();
  const [documents, setDocuments] = useState([]);
  const [query, setQuery] = useState('');
  const [messages, setMessages] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [querying, setQuerying] = useState(false);
  const [searchScope, setSearchScope] = useState('case');
  const [activeSnippet, setActiveSnippet] = useState(null);
  const fileInputRef = useRef();
  const messagesEndRef = useRef(null);

  // Load conversation history for this case from localStorage
  useEffect(() => {
    try {
      const stored = localStorage.getItem(`chat_${caseId}`);
      setMessages(stored ? JSON.parse(stored) : []);
    } catch {
      setMessages([]);
    }
  }, [caseId]);

  useEffect(() => {
    fetchDocuments();
    const interval = setInterval(fetchDocuments, 5000);
    return () => clearInterval(interval);
  }, [caseId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, querying]);

  // Persist messages to localStorage whenever they change
  useEffect(() => {
    if (messages.length > 0) {
      localStorage.setItem(`chat_${caseId}`, JSON.stringify(messages));
    }
  }, [messages, caseId]);

  const fetchDocuments = async () => {
    try {
      const res = await api.get(`/documents?caseId=${caseId}`);
      setDocuments(res.data);
    } catch (err) {
      console.error("Failed to fetch documents", err);
    }
  };

  const handleFileUpload = async (e) => {
    const files = e.target.files;
    if (!files.length) return;

    setUploading(true);
    const formData = new FormData();
    for (let file of files) {
      formData.append('files', file);
    }
    formData.append('caseId', caseId);

    try {
      await api.post('/documents/upload', formData);
      fetchDocuments();
    } catch (err) {
      alert("Upload failed");
    } finally {
      setUploading(false);
    }
  };

  // Deduplicate sources: same doc + same page → merge all snippets into one
  const deduplicateSources = (sources) => {
    if (!sources) return [];
    const map = new Map();
    sources.forEach(s => {
      const key = `${s.documentName}::${s.page}`;
      if (map.has(key)) {
        const existing = map.get(key);
        // Append snippet if it's new content
        if (s.snippet && !existing.snippet.includes(s.snippet.substring(0, 40))) {
          existing.snippet = existing.snippet + '\n\n' + s.snippet;
        }
      } else {
        map.set(key, { ...s });
      }
    });
    return Array.from(map.values());
  };

  const handleQuery = async (e) => {
    if (e) e.preventDefault();
    if (!query.trim() || querying) return;

    const finalQuery = query;
    setQuery('');

    const userMessage = { text: finalQuery, type: 'user' };
    const updatedMessages = [...messages, userMessage];
    setMessages(updatedMessages);
    setQuerying(true);

    // Pass previous messages as conversation history (NOT the current question —
    // that is already sent separately as 'question')
    const conversation = messages.slice(-6).map(m => ({
      role: m.type === 'user' ? 'user' : 'assistant',
      content: m.text
    }));

    try {
      const res = await api.post('/query', {
        question: finalQuery,
        caseId: searchScope === 'case' ? caseId : null,
        conversation
      });

      setMessages(prev => [...prev, {
        text: res.data.answer,
        type: 'bot',
        sources: deduplicateSources(res.data.sources)
      }]);
    } catch (err) {
      setMessages(prev => [...prev, { text: "Error generating answer. Please try again.", type: 'bot' }]);
    } finally {
      setQuerying(false);
    }
  };

  const clearHistory = () => {
    setMessages([]);
    localStorage.removeItem(`chat_${caseId}`);
  };

  return (
    <div className="flex h-screen bg-white w-full overflow-hidden font-inter">
      {/* Sidebar */}
      <div className="w-80 bg-gray-50 border-r border-gray-100 flex flex-col">
        <div className="p-6 border-b border-gray-100 flex items-center gap-3">
          <button
            onClick={() => navigate('/dashboard')}
            className="p-2 hover:bg-gray-200 rounded-xl transition-colors text-gray-500"
          >
            <ArrowLeft size={18} />
          </button>
          <div className="min-w-0">
            <p className="text-[10px] font-black text-gray-400 uppercase tracking-widest">Active Case</p>
            <h2 className="font-black text-gray-900 truncate text-sm">{caseId}</h2>
          </div>
        </div>

        <div className="p-4 overflow-y-auto flex-1 space-y-4">
          <div className="flex justify-between items-center px-2">
            <h3 className="text-[10px] font-black text-gray-400 uppercase tracking-widest">Documents</h3>
            <button
              onClick={() => fileInputRef.current.click()}
              disabled={uploading}
              className="p-1.5 bg-blue-50 text-blue-600 rounded-lg hover:bg-blue-100 transition-all"
              title="Upload PDF"
            >
              {uploading ? <Loader2 className="animate-spin" size={16} /> : <Upload size={16} />}
            </button>
            <input
              type="file"
              multiple
              className="hidden"
              ref={fileInputRef}
              onChange={handleFileUpload}
              accept=".pdf"
            />
          </div>

          <div className="space-y-2">
            {documents.length === 0 && (
              <div className="text-center py-8 px-4">
                <FileText className="mx-auto text-gray-200 mb-2" size={32} />
                <p className="text-[11px] font-bold text-gray-400 uppercase">No documents uploaded yet</p>
              </div>
            )}
            {documents.map(doc => (
              <div key={doc.id} className="group p-3 bg-white rounded-xl border border-gray-100 hover:border-blue-200 transition-all shadow-sm">
                <div className="flex items-start gap-3">
                  <div className="p-2 bg-blue-50 rounded-lg text-blue-600">
                    <FileText size={14} />
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-[11px] font-bold text-gray-800 truncate mb-1">{doc.originalFilename}</p>
                    <div className="flex items-center gap-1.5">
                      <span className={`text-[9px] font-black uppercase tracking-wider ${
                        doc.status === 'PROCESSED' ? 'text-green-600' :
                        doc.status === 'FAILED' ? 'text-red-600' : 'text-blue-600'
                      }`}>
                        {doc.status}
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="p-6 border-t border-gray-100 bg-white">
          <div className="p-4 bg-gray-900 rounded-2xl text-white text-[10px]">
            <div className="flex items-center gap-2 mb-2">
              <Sparkles size={12} className="text-blue-400" />
              <p className="font-black uppercase tracking-widest text-blue-400">Pro Tip</p>
            </div>
            <p className="opacity-80 leading-relaxed font-bold">Use Global Search to find clauses across your entire firm directory.</p>
          </div>
        </div>
      </div>

      {/* Main Chat */}
      <div className="flex-1 flex flex-col relative bg-white">
        {/* Scope Toggle + Clear */}
        <div className="absolute top-6 left-1/2 -translate-x-1/2 z-10 flex items-center gap-3">
          <div className="flex p-1.5 bg-gray-100/80 backdrop-blur-md rounded-2xl border border-gray-200 shadow-sm">
            <button
              onClick={() => setSearchScope('case')}
              className={`flex items-center gap-2 px-4 py-2 rounded-xl text-[10px] font-black uppercase tracking-widest transition-all ${
                searchScope === 'case'
                ? 'bg-white text-blue-600 shadow-sm ring-1 ring-gray-200'
                : 'text-gray-500 hover:text-gray-800'
              }`}
            >
              <Layout size={12} /> This Case
            </button>
            <button
              onClick={() => setSearchScope('global')}
              className={`flex items-center gap-2 px-4 py-2 rounded-xl text-[10px] font-black uppercase tracking-widest transition-all ${
                searchScope === 'global'
                ? 'bg-blue-600 text-white shadow-md'
                : 'text-gray-500 hover:text-gray-800'
              }`}
            >
              <Globe size={12} /> All Cases
            </button>
          </div>
          {messages.length > 0 && (
            <button
              onClick={clearHistory}
              title="Clear conversation"
              className="p-2 text-gray-400 hover:text-red-500 bg-white rounded-xl border border-gray-200 shadow-sm transition-colors"
            >
              <X size={14} />
            </button>
          )}
        </div>

        {/* Messages */}
        <div className="flex-1 overflow-y-auto px-8 pt-24 pb-4 no-scrollbar">
          <div className="max-w-3xl mx-auto space-y-6">
            {messages.length === 0 && (
              <div className="min-h-[50vh] flex flex-col items-center justify-center text-center">
                <div className="w-16 h-16 bg-blue-600 rounded-2xl flex items-center justify-center text-white mb-6 shadow-xl shadow-blue-100">
                  <Brain size={32} />
                </div>
                <h3 className="text-xl font-black text-gray-900 mb-2">Legal Intelligence Active</h3>
                <p className="text-xs font-bold text-gray-400 uppercase tracking-widest max-w-[280px] leading-relaxed">
                  Analyze this case or switch to Global Search to query all firm documents.
                </p>
              </div>
            )}

            {messages.map((m, i) => (
              <div key={i} className={`flex ${m.type === 'user' ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-2xl p-6 rounded-3xl ${
                  m.type === 'user'
                  ? 'bg-blue-600 text-white shadow-xl shadow-blue-100'
                  : 'bg-white border border-gray-100 text-gray-800 shadow-sm'
                }`}>
                  <p className="text-sm font-medium leading-relaxed whitespace-pre-wrap">{m.text}</p>

                  {/* Deduplicated Sources */}
                  {m.sources && m.sources.length > 0 && (
                    <div className="mt-5 pt-5 border-t border-gray-100 space-y-2">
                      <p className="text-[10px] font-black text-gray-400 uppercase tracking-widest">Supporting Evidence</p>
                      <div className="flex flex-wrap gap-2">
                        {m.sources.map((s, si) => (
                          <button
                            key={si}
                            onClick={() => setActiveSnippet(activeSnippet?.key === `${i}-${si}` ? null : { ...s, key: `${i}-${si}` })}
                            className="text-[10px] font-bold bg-gray-50 px-3 py-2 rounded-xl flex items-center gap-2 border border-gray-100 hover:bg-blue-50 hover:border-blue-200 hover:text-blue-700 transition-colors"
                          >
                            <FileText size={12} className="text-blue-500" />
                            <span className="text-gray-700 truncate max-w-[120px]">{s.documentName}</span>
                            <span className="text-gray-400">pg. {s.page}</span>
                            <ChevronRight size={10} className="text-gray-300" />
                          </button>
                        ))}
                      </div>
                      {/* Snippet Preview */}
                      {activeSnippet && activeSnippet.key?.startsWith(`${i}-`) && (
                        <div className="mt-3 p-4 bg-blue-50 rounded-2xl border border-blue-100">
                          <div className="flex justify-between items-center mb-2">
                            <p className="text-[10px] font-black text-blue-600 uppercase tracking-widest">
                              {activeSnippet.documentName} · Page {activeSnippet.page}
                            </p>
                            <button onClick={() => setActiveSnippet(null)} className="text-blue-400 hover:text-blue-700">
                              <X size={12} />
                            </button>
                          </div>
                          <p className="text-xs text-gray-700 leading-relaxed whitespace-pre-wrap">{activeSnippet.snippet}</p>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              </div>
            ))}

            {querying && (
              <div className="flex justify-start">
                <div className="bg-gray-50 p-4 rounded-2xl flex items-center gap-3">
                  <Loader2 className="animate-spin text-blue-600" size={18} />
                  <span className="text-xs font-black text-gray-400 uppercase tracking-widest">Analyzing Documents...</span>
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>
        </div>

        {/* Input */}
        <div className="p-8 bg-white">
          <div className="max-w-3xl mx-auto border-t border-gray-100 pt-8">
            <form onSubmit={handleQuery} className="group relative flex items-center bg-white border-2 border-gray-100 rounded-3xl p-2 focus-within:border-blue-600 focus-within:shadow-2xl focus-within:shadow-blue-50 transition-all">
              <div className="p-3 text-gray-400 group-focus-within:text-blue-600 transition-colors">
                <MessageSquare size={20} />
              </div>
              <input
                type="text"
                placeholder={searchScope === 'case' ? "Ask about this case..." : "Search across all cases..."}
                className="flex-1 bg-transparent px-2 py-3 text-sm font-medium outline-none text-gray-900 placeholder:text-gray-400"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
              <button
                disabled={querying || !query.trim()}
                className="bg-blue-600 text-white p-4 rounded-2xl hover:bg-black disabled:bg-gray-100 disabled:text-gray-300 transition-all shadow-lg shadow-blue-100 ml-2"
              >
                <Send size={20} />
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
};

export default CaseView;
