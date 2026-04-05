import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  CheckCircle, Loader2, Shield, Building2, UserPlus,
  Upload, Brain, MessageSquare, ChevronRight, FileText
} from 'lucide-react';
import api from '../api';

const STEPS = [
  { id: 1, icon: Building2,     title: 'Creating Tenant',         subtitle: 'Apex Law Firm is being registered on CaseMind',             color: 'blue'   },
  { id: 2, icon: UserPlus,      title: 'Inviting Tenant Admin',   subtitle: 'Invite link generated for the new admin',                   color: 'purple' },
  { id: 3, icon: Shield,        title: 'Admin Accepts Invite',    subtitle: 'Admin sets password, tenant becomes ACTIVE',                color: 'indigo' },
  { id: 4, icon: UserPlus,      title: 'Admin Invites a User',    subtitle: 'Inviting an advocate user to the firm',                     color: 'violet' },
  { id: 5, icon: Shield,        title: 'User Accepts Invite',     subtitle: 'User joins Apex Law Firm',                                  color: 'blue'   },
  { id: 6, icon: Upload,        title: 'Uploading Document',      subtitle: 'Standard_Vendor_Agreement.pdf → real upload to backend',   color: 'green'  },
  { id: 7, icon: Brain,         title: 'AI Processing Document',  subtitle: 'Chunking → Embedding (OpenAI) → Indexing into Milvus',     color: 'orange' },
  { id: 8, icon: MessageSquare, title: 'Asking AI a Question',    subtitle: 'What are the termination clauses in this agreement?',      color: 'teal'   },
];

const colorClass = {
  blue:   { active: 'bg-blue-500/20 text-blue-300',   ring: 'ring-blue-500/30'   },
  purple: { active: 'bg-purple-500/20 text-purple-300', ring: 'ring-purple-500/30' },
  indigo: { active: 'bg-indigo-500/20 text-indigo-300', ring: 'ring-indigo-500/30' },
  violet: { active: 'bg-violet-500/20 text-violet-300', ring: 'ring-violet-500/30' },
  green:  { active: 'bg-green-500/20 text-green-300', ring: 'ring-green-500/30'  },
  orange: { active: 'bg-orange-500/20 text-orange-300', ring: 'ring-orange-500/30' },
  teal:   { active: 'bg-teal-500/20 text-teal-300',   ring: 'ring-teal-500/30'   },
};

const sleep = (ms) => new Promise(r => setTimeout(r, ms));
const ts = () => Date.now().toString().slice(-6);

export default function Demo() {
  const navigate = useNavigate();
  const [currentStep, setCurrentStep] = useState(0);
  const [completedSteps, setCompletedSteps] = useState(new Set());
  const [demoLog, setDemoLog] = useState([]);
  const [aiAnswer, setAiAnswer] = useState(null);
  const [error, setError] = useState(null);
  const [started, setStarted] = useState(false);

  const log = (msg) => setDemoLog(prev => [...prev, { ts: new Date().toLocaleTimeString(), msg }]);
  const done = (id) => setCompletedSteps(prev => new Set([...prev, id]));

  const runDemo = async () => {
    setStarted(true);
    setError(null);
    setDemoLog([]);
    setAiAnswer(null);
    setCompletedSteps(new Set());

    // Clean up any previous demo runs before creating fresh data
    try {
      await api.delete('/demo/cleanup');
    } catch (_) {
      // Non-fatal: if cleanup fails (e.g. nothing to clean), continue anyway
    }

    const id = ts();
    const adminEmail = `admin-${id}@apexlaw.com`;
    const userEmail  = `user-${id}@apexlaw.com`;
    const caseId     = `case-${id}`;

    try {
      // ── Step 1: Create tenant ──────────────────────────────────────
      setCurrentStep(1);
      log('POST /auth/login → platform admin...');
      const { data: platform } = await api.post('/auth/login', { email: 'admin@casemind.ai', password: 'admin123' });
      api.defaults.headers.common['Authorization'] = `Bearer ${platform.token}`;

      log('POST /admin/tenants → Creating "Apex Law Firm"...');
      const { data: tenant } = await api.post('/admin/tenants', {
        name: `Apex Law Firm ${id}`,
        adminEmail,
      });
      log(`✅ Tenant: ${tenant.name} (id: ${tenant.tenantId.slice(0, 8)}...)`);
      done(1);
      await sleep(600);

      // ── Step 2: Show invite link ───────────────────────────────────
      setCurrentStep(2);
      log(`📧 Admin invite URL: /invite?token=${tenant.inviteToken.slice(0, 14)}...`);
      await sleep(900);
      done(2);

      // ── Step 3: Accept admin invite ────────────────────────────────
      setCurrentStep(3);
      delete api.defaults.headers.common['Authorization'];
      log(`POST /auth/accept-invite → ${adminEmail} activating...`);
      await api.post('/auth/accept-invite', { token: tenant.inviteToken, password: 'Admin@1234' });
      const { data: adminAuth } = await api.post('/auth/login', { email: adminEmail, password: 'Admin@1234' });
      api.defaults.headers.common['Authorization'] = `Bearer ${adminAuth.token}`;
      log(`✅ Admin logged in. Tenant ACTIVE.`);
      done(3);
      await sleep(600);

      // ── Step 4: Invite a regular user ─────────────────────────────
      setCurrentStep(4);
      log(`POST /admin/users/invite → inviting ${userEmail}...`);
      const { data: userInvite } = await api.post('/admin/users/invite', {
        email: userEmail,
        fullName: 'Advocate User',
      });
      log(`✅ User invite created: ${userInvite.inviteToken.slice(0, 14)}...`);
      done(4);
      await sleep(600);

      // ── Step 5: Accept user invite ─────────────────────────────────
      setCurrentStep(5);
      delete api.defaults.headers.common['Authorization'];
      log(`POST /auth/accept-invite → ${userEmail} activating...`);
      await api.post('/auth/accept-invite', { token: userInvite.inviteToken, password: 'User@1234' });
      const { data: userAuth } = await api.post('/auth/login', { email: userEmail, password: 'User@1234' });
      api.defaults.headers.common['Authorization'] = `Bearer ${userAuth.token}`;
      api.defaults.headers.common['X-Tenant-ID'] = userAuth.tenantId;
      log(`✅ User logged in: ${userEmail}`);
      done(5);
      await sleep(600);

      // ── Step 6: Real document upload ───────────────────────────────
      setCurrentStep(6);
      log('Fetching bundled PDF: sample_vendor_agreement.pdf...');
      const pdfResp = await fetch('/sample_vendor_agreement.pdf');
      const pdfBlob = await pdfResp.blob();
      const file    = new File([pdfBlob], 'Standard_Vendor_Agreement.pdf', { type: 'application/pdf' });

      const form = new FormData();
      form.append('files', file);
      form.append('caseId', caseId);

      log(`POST /documents/upload → uploading ${(pdfBlob.size / 1024).toFixed(1)} KB PDF...`);
      const { data: uploadResult } = await api.post('/documents/upload', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      const docId = Array.isArray(uploadResult) ? uploadResult[0] : uploadResult;
      log(`✅ Document stored in DB. ID: ${String(docId).slice(0, 8)}...`);
      done(6);
      await sleep(500);

      // ── Step 7: Poll until PROCESSED ──────────────────────────────
      setCurrentStep(7);
      log('⚙️  Chunking PDF → generating OpenAI embeddings → indexing into Milvus...');
      let status = 'PROCESSING';
      let lastDocStatus = null;
      let attempts = 0;
      while (status !== 'PROCESSED' && status !== 'FAILED' && attempts < 30) {
        await sleep(3000);
        attempts++;
        const { data: docStatus } = await api.get(`/documents/${docId}`);
        status = docStatus.status;
        lastDocStatus = docStatus;
        log(`   [${attempts * 3}s] Status: ${status}`);
      }
      if (status === 'FAILED') {
        const reason = lastDocStatus?.errorMessage || 'Unknown backend error';
        log(`❌ Backend error: ${reason}`);
        throw new Error(`Document processing failed — ${reason}`);
      }
      if (status !== 'PROCESSED') throw new Error('Document processing timed out (90s)');
      log('✅ Document fully indexed in Milvus vector store!');
      done(7);
      await sleep(500);

      // ── Step 8: Real RAG query against the new doc ─────────────────
      setCurrentStep(8);
      log('POST /query → "What are the termination clauses in this agreement?"');
      const { data: queryResult } = await api.post('/query', {
        question: 'What are the termination clauses in this agreement?',
        caseId,
      });
      log('✅ AI answer received with citations from the uploaded document!');
      setAiAnswer({ answer: queryResult.answer, sources: queryResult.sources });
      done(8);
      setCurrentStep(9);

    } catch (err) {
      console.error(err);
      const msg = err?.response?.data?.message || err?.message || 'Unknown error';
      setError(msg);
      log(`❌ ${msg}`);
    } finally {
      delete api.defaults.headers.common['Authorization'];
      delete api.defaults.headers.common['X-Tenant-ID'];
    }
  };

  const isDone     = currentStep === 9;
  const progress   = Math.round((completedSteps.size / STEPS.length) * 100);

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-900 via-blue-950 to-slate-900 text-white">
      {/* Header */}
      <div className="px-8 pt-8 pb-4 flex items-center justify-between max-w-6xl mx-auto">
        <div className="flex items-center gap-3">
          <Shield className="text-blue-400 h-8 w-8" />
          <span className="text-2xl font-bold tracking-tight">CaseMind</span>
          <span className="ml-2 text-xs bg-blue-600/30 text-blue-300 px-2 py-0.5 rounded-full border border-blue-500/30">
            🔴 Live Demo
          </span>
        </div>
        <button onClick={() => navigate('/login')} className="text-slate-400 hover:text-white text-sm transition-colors">
          ← Back to Login
        </button>
      </div>

      {/* Hero */}
      <div className="max-w-6xl mx-auto px-8 py-8">
        <div className="text-center mb-10">
          <h1 className="text-4xl font-extrabold mb-3 bg-gradient-to-r from-blue-300 via-white to-purple-300 bg-clip-text text-transparent">
            Full Multi-Tenant Flow — Live
          </h1>
          <p className="text-slate-400 text-lg max-w-xl mx-auto">
            Real API calls. Real embeddings. Real vector DB. Zero mocks.
          </p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
          {/* Steps */}
          <div className="space-y-2.5">
            {STEPS.map((step) => {
              const c       = colorClass[step.color] || colorClass.blue;
              const Icon    = step.icon;
              const isDoneS = completedSteps.has(step.id);
              const isActive = currentStep === step.id;

              return (
                <div
                  key={step.id}
                  className={`flex items-center gap-4 p-3.5 rounded-xl border transition-all duration-500 ${
                    isDoneS  ? 'bg-white/5 border-white/10'
                    : isActive ? `bg-white/10 border-white/20 ring-1 ${c.ring}`
                    : 'bg-white/3 border-white/5 opacity-40'
                  }`}
                >
                  <div className={`w-9 h-9 rounded-full flex items-center justify-center shrink-0 ${
                    isDoneS ? 'bg-green-500/20' : isActive ? c.active : 'bg-white/5'
                  }`}>
                    {isDoneS   ? <CheckCircle className="text-green-400 w-5 h-5" />
                     : isActive ? <Loader2 className="w-5 h-5 animate-spin" />
                     : <Icon className="w-4 h-4 text-slate-500" />}
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className={`font-semibold text-sm ${isDoneS ? 'text-green-300' : isActive ? 'text-white' : 'text-slate-500'}`}>
                      {step.title}
                    </p>
                    <p className="text-xs text-slate-500 truncate">{step.subtitle}</p>
                  </div>
                  {isDoneS && <CheckCircle className="text-green-500 w-4 h-4 shrink-0" />}
                </div>
              );
            })}
          </div>

          {/* Right Panel */}
          <div className="flex flex-col gap-4">
            {!started && (
              <div className="flex-1 flex flex-col items-center justify-center gap-5 bg-white/5 rounded-2xl border border-white/10 p-10">
                <FileText className="w-16 h-16 text-blue-400 opacity-70" />
                <h2 className="text-xl font-bold text-white text-center">Real end-to-end demo</h2>
                <ul className="text-slate-400 text-sm space-y-1 text-left">
                  <li>✅ Creates a real tenant + users via API</li>
                  <li>✅ Uploads a PDF to the backend</li>
                  <li>✅ Embeds chunks with OpenAI & stores in Milvus</li>
                  <li>✅ Runs a live RAG query on your uploaded doc</li>
                </ul>
                <button
                  onClick={runDemo}
                  className="mt-2 px-8 py-3 bg-blue-600 hover:bg-blue-500 text-white font-bold rounded-xl transition-all shadow-lg shadow-blue-500/30 flex items-center gap-2 text-lg"
                >
                  ▶ Run Full Demo <ChevronRight className="w-5 h-5" />
                </button>
              </div>
            )}

            {started && (
              <div className="bg-white/5 rounded-xl border border-white/10 p-4">
                <div className="flex justify-between text-xs text-slate-400 mb-2">
                  <span>Progress</span>
                  <span>{completedSteps.size} / {STEPS.length} steps complete</span>
                </div>
                <div className="h-2 bg-white/10 rounded-full overflow-hidden">
                  <div className="h-full bg-gradient-to-r from-blue-500 to-purple-500 transition-all duration-700"
                       style={{ width: `${progress}%` }} />
                </div>
              </div>
            )}

            {started && (
              <div className="bg-slate-900/80 rounded-xl border border-white/10 p-4 font-mono text-xs text-green-300 space-y-1 h-64 overflow-y-auto">
                <p className="text-slate-500 mb-2">// live API log</p>
                {demoLog.map((l, i) => (
                  <p key={i}><span className="text-slate-600">[{l.ts}]</span> {l.msg}</p>
                ))}
                {started && !isDone && !error && <p className="animate-pulse text-slate-500">_</p>}
              </div>
            )}

            {error && (
              <div className="bg-red-900/30 border border-red-500/30 rounded-xl p-4 text-red-300 text-sm">
                ❌ {error}
                <button onClick={runDemo} className="mt-2 block text-xs underline">Retry</button>
              </div>
            )}

            {aiAnswer && (
              <div className="bg-white/5 rounded-xl border border-blue-500/30 p-5 space-y-3">
                <div className="flex items-center gap-2">
                  <Brain className="text-blue-400 w-5 h-5" />
                  <span className="text-sm font-bold text-blue-300">AI Answer — from your uploaded document</span>
                </div>
                <p className="text-sm text-slate-200 whitespace-pre-line leading-relaxed">{aiAnswer.answer}</p>
                {aiAnswer.sources?.length > 0 && (
                  <div>
                    <p className="text-[10px] font-bold text-slate-500 uppercase mb-2">Source Citations</p>
                    <div className="flex flex-wrap gap-2">
                      {aiAnswer.sources.map((s, i) => (
                        <span key={i} className="text-[10px] bg-blue-900/40 text-blue-300 px-2 py-1 rounded border border-blue-500/20">
                          📄 {s.documentName} (p. {s.page})
                        </span>
                      ))}
                    </div>
                  </div>
                )}
                <div className="flex gap-3 pt-2">
                  <button
                    onClick={() => navigate('/login')}
                    className="flex-1 text-center py-2 bg-blue-600 hover:bg-blue-500 text-white text-sm font-semibold rounded-lg transition-all"
                  >
                    Sign In to Try with Your Documents
                  </button>
                  <button
                    onClick={runDemo}
                    className="px-4 py-2 border border-white/20 text-white text-xs rounded-lg hover:bg-white/10 transition-all"
                  >
                    Run Again
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
