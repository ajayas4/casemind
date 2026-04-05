import React, { useState, useEffect, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api';
import { 
  MessageSquare, FileText, ArrowLeft, Send, 
  Loader2, Brain, CheckCircle2, ChevronRight, Sparkles,
  Globe, Layout
} from 'lucide-react';

const DemoCaseView = () => {
  const { caseId } = useParams();
  const navigate = useNavigate();
  const [documents, setDocuments] = useState([]);
  const [query, setQuery] = useState('');
  const [messages, setMessages] = useState([]);
  const [querying, setQuerying] = useState(false);
  const [searchScope, setSearchScope] = useState('case'); // 'case' or 'global'
  const messagesEndRef = useRef(null);

  useEffect(() => {
    // Ensure demo session has a valid UUID for the production-grade backend
    localStorage.setItem('tenantId', '00000000-0000-0000-0000-000000000000');
    localStorage.setItem('token', 'demo-token-bypass');
    fetchDocuments();
  }, [caseId]);

  useEffect(() => {
    scrollToBottom();
  }, [messages, querying]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  const fetchDocuments = async () => {
    try {
      const res = await api.get(`/documents?caseId=${caseId}`);
      setDocuments(res.data);
    } catch (err) {
      console.error("Failed to fetch documents", err);
    }
  };

  const handleQuery = async (e, q = null) => {
    if (e) e.preventDefault();
    const finalQuery = q || query;
    if (!finalQuery.trim()) return;

    // Clear input immediately for non-blocking feel
    setQuery('');
    
    // Add user message to UI state
    const userMessage = { text: finalQuery, type: 'user' };
    setMessages(prev => [...prev, userMessage]);
    
    setQuerying(true);

    // Format last 5 messages for conversation memory (Backend expected Message)
    const conversation = messages.slice(-5).map(m => ({
      role: m.type === 'user' ? 'user' : 'assistant',
      content: m.text
    }));

    try {
      const res = await api.post('/query', { 
        question: finalQuery, 
        caseId: searchScope === 'case' ? caseId : null,
        conversation: conversation 
      });

      setMessages(prev => [...prev, { 
        text: res.data.answer, 
        type: 'bot', 
        sources: res.data.sources 
      }]);
    } catch (err) {
      setMessages(prev => [...prev, { text: "Error generating answer. Please try again.", type: 'bot' }]);
    } finally {
      setQuerying(false);
    }
  };

  return (
    <div className="flex h-screen bg-white w-full overflow-hidden font-inter text-gray-900 border-t border-gray-100">
      {/* Sidebar - Legal Documents */}
      <div className="w-80 bg-gray-50 border-r border-gray-100 flex flex-col pt-6">
        <div className="px-6 mb-8 flex items-center justify-between">
          <button 
            onClick={() => navigate('/login')} 
            className="group flex items-center gap-2 text-gray-400 hover:text-gray-900 transition-all font-bold"
          >
            <div className="p-1.5 rounded-lg group-hover:bg-gray-200 transition-colors">
              <ArrowLeft size={16} />
            </div>
            <span className="text-[10px] uppercase tracking-widest leading-none mt-0.5">Exit Live Demo</span>
          </button>
        </div>

        <div className="px-6 mb-4">
          <h1 className="text-xl font-black tracking-tight text-gray-900 mb-1">Contract Review</h1>
          <div className="flex items-center gap-2">
            <span className="text-[10px] font-black text-blue-600 uppercase tracking-widest bg-blue-50/80 px-2 py-0.5 rounded border border-blue-100/50">Active Case</span>
            <span className="text-[10px] font-black text-green-600 uppercase tracking-widest bg-green-50/80 px-2 py-0.5 rounded border border-green-100/50 flex items-center gap-1">
               <div className="w-1.5 h-1.5 bg-green-500 rounded-full animate-pulse" /> Live Now
            </span>
          </div>
        </div>
        
        <div className="flex-1 overflow-y-auto px-4 space-y-2 pb-4 mt-6">
          <div className="px-2 mb-2 flex items-center justify-between">
            <h3 className="text-[10px] font-black text-gray-400 uppercase tracking-widest">Pre-Loaded Sources</h3>
            <span className="text-[10px] font-bold text-gray-400">{documents.length} Files</span>
          </div>
          
          {documents.map(doc => (
            <div key={doc.id} className="group p-4 bg-white rounded-2xl border border-gray-100 hover:border-blue-200 transition-all cursor-default shadow-sm hover:shadow-md">
              <div className="flex items-start gap-4">
                <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600 ring-4 ring-transparent group-hover:ring-blue-100/50 transition-all">
                  <FileText size={18} />
                </div>
                <div className="flex-1 min-w-0">
                  <p className="text-[12px] font-black text-gray-800 truncate mb-1">{doc.originalFilename}</p>
                  <div className="flex items-center gap-1.5">
                    <CheckCircle2 size={12} className="text-green-500" />
                    <span className="text-[9px] font-bold text-green-600 uppercase tracking-wider">Ready for Analysis</span>
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>

        <div className="p-6 border-t border-gray-100 bg-white/50 backdrop-blur-sm">
           <div className="p-4 bg-gray-900 rounded-2xl text-white text-[10px] shadow-2xl shadow-gray-200">
              <div className="flex items-center gap-2 mb-2">
                 <Sparkles size={12} className="text-blue-400" />
                 <p className="font-black uppercase tracking-widest">Business Context</p>
              </div>
              <p className="opacity-80 leading-relaxed font-bold">This assistant is trained specifically on the contracts shown above to maintain high compliance.</p>
           </div>
        </div>
      </div>

      {/* Main Area - Chat Interface */}
      <div className="flex-1 flex flex-col relative bg-white">
        {/* Scrollable Conversation Container */}
        <div className="flex-1 overflow-y-auto px-8 pt-12 pb-4 no-scrollbar">
          <div className="max-w-3xl mx-auto">
            {messages.length === 0 && (
              <div className="min-h-[60vh] flex flex-col items-center justify-center text-center scale-in-center">
                <div className="w-20 h-20 bg-blue-600 rounded-3xl flex items-center justify-center text-white mb-6 shadow-2xl shadow-blue-200 animate-bounce-slow">
                  <Brain size={40} />
                </div>
                <h2 className="text-4xl font-black text-gray-900 mb-3 tracking-tighter">AI Assistant: CaseMind</h2>
                <p className="text-gray-500 text-sm max-w-sm leading-relaxed font-bold opacity-70">
                  Search across this case or your entire firmware instantly with full conversation memory.
                </p>
              </div>
            )}
            
            <div className="space-y-10 pb-12 transition-all duration-500">
              {messages.map((m, i) => (
                <div key={i} className={`flex ${m.type === 'user' ? 'justify-end' : 'justify-start'} animate-in slide-in-from-bottom-2 duration-300`}>
                  <div className={`max-w-[85%] relative group ${
                    m.type === 'user' ? 'w-fit' : 'w-full'
                  }`}>
                    <div className={`p-6 rounded-3xl transition-all shadow-sm ${
                      m.type === 'user' 
                        ? 'bg-blue-600 text-white rounded-tr-none' 
                        : 'bg-white border border-gray-100 text-gray-800 shadow-sm rounded-tl-none ring-1 ring-gray-50'
                    }`}>
                      <p className="text-sm font-bold leading-relaxed whitespace-pre-wrap">{m.text}</p>
                      
                      {m.sources && m.sources.length > 0 && (
                        <div className="mt-6 pt-6 border-t border-gray-100/50 space-y-3">
                          <div className="flex items-center gap-2 mb-2">
                             <div className="w-1.5 h-1.5 bg-blue-500 rounded-full animate-pulse" />
                             <p className="text-[10px] font-black text-gray-400 uppercase tracking-[0.2em] leading-none">Verified Citations</p>
                          </div>
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            {m.sources.map((s, si) => (
                              <button key={si} className="bg-gray-50 p-3 rounded-2xl border border-gray-100 flex items-start gap-3 text-left group/source hover:bg-blue-50 hover:border-blue-100 transition-all active:scale-95">
                                 <div className="p-2 bg-white rounded-xl text-blue-600 border border-gray-100 shadow-sm group-hover/source:scale-110 transition-transform">
                                    <FileText size={12} />
                                 </div>
                                 <div className="min-w-0">
                                    <p className="text-[10px] font-black text-gray-800 truncate leading-tight mb-0.5">{s.documentName}</p>
                                    <p className="text-[9px] font-bold text-gray-400 uppercase tracking-widest">{s.caseName} • Page {s.page}</p>
                                 </div>
                              </button>
                            ))}
                          </div>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              ))}
              
              {querying && (
                <div className="flex justify-start animate-in fade-in duration-500">
                  <div className="bg-white border border-blue-50 p-6 rounded-3xl rounded-tl-none shadow-sm flex items-center gap-4 ring-1 ring-blue-50/50">
                    <div className="w-10 h-10 bg-blue-600 rounded-2xl flex items-center justify-center text-white shadow-lg shadow-blue-100">
                      <Loader2 className="animate-spin" size={20} />
                    </div>
                    <div className="space-y-1">
                       <span className="block text-xs font-black text-gray-900 tracking-tight">CaseMind is Thinking...</span>
                       <span className="block text-[10px] font-bold text-gray-400 uppercase tracking-widest animate-pulse">Running {searchScope} inference</span>
                    </div>
                  </div>
                </div>
              )}
              <div ref={messagesEndRef} />
            </div>
          </div>
        </div>

        {/* Input & Suggested Tray - Always Docked Area */}
        <div className="p-8 pb-10 bg-gradient-to-t from-white via-white to-white/95 border-t border-gray-50/10 backdrop-blur-sm z-20">
          <div className="max-w-3xl mx-auto space-y-6">
            
            {/* Scoped Search Toggle */}
            <div className="flex justify-center">
              <div className="bg-gray-100 p-1 rounded-2xl flex gap-1 shadow-inner border border-gray-200">
                <button 
                  onClick={() => setSearchScope('case')}
                  className={`flex items-center gap-2 px-4 py-2 rounded-xl text-[10px] font-black uppercase tracking-widest transition-all ${
                    searchScope === 'case' ? 'bg-white text-blue-600 shadow-sm' : 'text-gray-400 hover:text-gray-600'
                  }`}
                >
                  <Layout size={14} /> This Case
                </button>
                <button 
                  onClick={() => setSearchScope('global')}
                  className={`flex items-center gap-2 px-4 py-2 rounded-xl text-[10px] font-black uppercase tracking-widest transition-all ${
                    searchScope === 'global' ? 'bg-white text-blue-600 shadow-sm' : 'text-gray-400 hover:text-gray-600'
                  }`}
                >
                  <Globe size={14} /> Global Search
                </button>
              </div>
            </div>

            <div className="space-y-3">
              <div className="flex flex-wrap gap-2 justify-center">
                {[
                  "🔍 Show penalty clause",
                  "⚖️ Explain termination",
                  "📄 Liability summary"
                ].map((suggestion, idx) => (
                  <button
                    key={idx}
                    onClick={() => {
                      const q = suggestion.replace(/^[^\s]+\s/, '');
                      handleQuery(null, q);
                    }}
                    className="flex items-center gap-2.5 text-[11px] bg-white border border-gray-200 text-gray-700 font-black px-5 py-3 rounded-2xl hover:border-blue-600 hover:text-blue-700 hover:bg-blue-50/30 transition-all shadow-sm hover:shadow-blue-100/50 active:scale-95"
                  >
                    {suggestion}
                  </button>
                ))}
              </div>
            </div>

            <form onSubmit={handleQuery} className="group relative flex items-center shadow-2xl shadow-blue-100/30 rounded-[30px] border border-gray-100">
              <input
                type="text"
                placeholder={`Ask about ${searchScope === 'case' ? 'this case' : 'all cases'}...`}
                className="w-full px-8 py-6 border-none rounded-[30px] bg-white text-[15px] font-bold placeholder-gray-300 outline-none focus:ring-0"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
              <div className="absolute right-4">
                <button 
                  type="submit"
                  disabled={!query.trim()}
                  className="bg-gray-900 group-hover:bg-blue-700 text-white p-4 rounded-2xl hover:bg-black disabled:bg-gray-100 disabled:text-gray-300 transition-all flex items-center justify-center active:scale-90"
                >
                  <Send size={24} />
                </button>
              </div>
            </form>
            
            <div className="flex justify-between items-center px-2">
               <p className="text-[9px] font-black text-gray-300 uppercase tracking-widest">
                  Secure Legal-grade LLM Hub
               </p>
               <p className="text-[9px] font-black text-blue-400 uppercase tracking-[0.1em] flex items-center gap-1.5">
                  <div className="w-1.5 h-1.5 bg-blue-400 rounded-full animate-pulse" /> Memory Buffer Active
               </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default DemoCaseView;
