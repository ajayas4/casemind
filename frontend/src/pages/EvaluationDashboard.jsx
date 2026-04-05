import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { BarChart3, ChevronLeft, Loader, AlertCircle, CheckCircle2, ShieldCheck, Target, Zap } from 'lucide-react';
import api from '../api';

const EvaluationDashboard = () => {
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [stats, setStats] = useState({
    avgFaithfulness: 0,
    avgRelevancy: 0,
    avgPrecision: 0,
    count: 0
  });
  const navigate = useNavigate();

  useEffect(() => {
    fetchResults();
  }, []);

  const fetchResults = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await api.get('/api/eval/results');
      const data = res.data || [];
      setResults(data);
      calculateStats(data);
    } catch (err) {
      console.error('Failed to fetch evaluation results:', err);
      setError('Could not load evaluation data. Ensure the backend and eval-service are running.');
    } finally {
      setLoading(false);
    }
  };

  const calculateStats = (data) => {
    if (data.length === 0) return;
    
    const totals = data.reduce((acc, curr) => ({
      faithfulness: acc.faithfulness + (curr.faithfulness || 0),
      relevancy: acc.relevancy + (curr.answerRelevancy || 0),
      precision: acc.precision + (curr.contextPrecision || 0)
    }), { faithfulness: 0, relevancy: 0, precision: 0 });

    setStats({
      avgFaithfulness: (totals.faithfulness / data.length).toFixed(2),
      avgRelevancy: (totals.relevancy / data.length).toFixed(2),
      avgPrecision: (totals.precision / data.length).toFixed(2),
      count: data.length
    });
  };

  const getScoreColor = (score) => {
    if (score >= 0.8) return 'text-green-600 bg-green-50 border-green-200';
    if (score >= 0.5) return 'text-yellow-600 bg-yellow-50 border-yellow-200';
    return 'text-red-600 bg-red-50 border-red-200';
  };

  const StatCard = ({ title, value, icon: Icon, colorClass }) => (
    <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100 flex items-center gap-4">
      <div className={`p-3 rounded-lg ${colorClass}`}>
        <Icon size={24} />
      </div>
      <div>
        <p className="text-sm text-gray-500 font-medium">{title}</p>
        <h3 className="text-2xl font-bold text-gray-900">{value}</h3>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-gray-50 p-8 w-full">
      <div className="max-w-6xl mx-auto">
        <button
          onClick={() => navigate('/dashboard')}
          className="flex items-center gap-1 text-gray-500 hover:text-blue-600 transition-colors mb-6 text-sm font-medium"
        >
          <ChevronLeft size={16} /> Back to Dashboard
        </button>

        <div className="flex justify-between items-end mb-8">
          <div>
            <h1 className="text-3xl font-bold text-gray-900 flex items-center gap-2">
              <BarChart3 className="text-blue-600" /> RAG Evaluation Report
            </h1>
            <p className="text-gray-500 mt-1">Measuring RAG performance using Ragas metrics</p>
          </div>
          <button 
            onClick={fetchResults}
            className="bg-white border border-gray-200 px-4 py-2 rounded-lg text-sm font-medium text-gray-700 hover:bg-gray-50 shadow-sm transition-all"
          >
            Refresh Data
          </button>
        </div>

        {loading ? (
          <div className="flex flex-col items-center justify-center py-20 text-gray-500">
            <Loader className="animate-spin mb-4" size={32} />
            <p>Analyzing evaluation metrics...</p>
          </div>
        ) : error ? (
          <div className="bg-red-50 border border-red-200 p-6 rounded-xl flex items-center gap-4 text-red-700">
            <AlertCircle size={24} />
            <div>
              <p className="font-semibold">Error Loading Report</p>
              <p className="text-sm opacity-90">{error}</p>
            </div>
          </div>
        ) : stats.count === 0 ? (
          <div className="bg-white border border-gray-200 p-12 rounded-xl text-center shadow-sm">
            <Zap size={48} className="mx-auto text-yellow-400 mb-4 opacity-50" />
            <h2 className="text-xl font-semibold text-gray-800">No Evaluations Yet</h2>
            <p className="text-gray-500 mt-2 max-w-md mx-auto">
              Evaluation results appear here after you trigger evaluations manually or via API.
            </p>
          </div>
        ) : (
          <>
            {/* KPI Section */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-10">
              <StatCard 
                title="Faithfulness" 
                value={`${(stats.avgFaithfulness * 100).toFixed(0)}%`}
                icon={ShieldCheck}
                colorClass="bg-emerald-50 text-emerald-600"
              />
              <StatCard 
                title="Answer Relevancy" 
                value={`${(stats.avgRelevancy * 100).toFixed(0)}%`}
                icon={Target}
                colorClass="bg-blue-50 text-blue-600"
              />
              <StatCard 
                title="Context Precision" 
                value={`${(stats.avgPrecision * 100).toFixed(0)}%`}
                icon={CheckCircle2}
                colorClass="bg-purple-50 text-purple-600"
              />
            </div>

            {/* Detailed Results Table */}
            <div className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden">
              <div className="px-6 py-4 border-b border-gray-100 flex justify-between items-center bg-gray-50/50">
                <h3 className="font-semibold text-gray-800 uppercase tracking-wider text-xs">Recent Evaluations</h3>
                <span className="text-xs bg-gray-200 text-gray-600 px-2 py-1 rounded-full font-bold">
                  {stats.count} SAMPLES
                </span>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-left">
                  <thead className="bg-gray-50 text-gray-500 text-xs font-semibold uppercase tracking-wider">
                    <tr>
                      <th className="px-6 py-4">Case / Question</th>
                      <th className="px-6 py-4 text-center">Faithfulness</th>
                      <th className="px-6 py-4 text-center">Relevancy</th>
                      <th className="px-6 py-4 text-center">Precision</th>
                      <th className="px-6 py-4 text-right">Date</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100 italic text-sm">
                    {results.map((r) => (
                      <tr key={r.id} className="hover:bg-gray-50/80 transition-colors group">
                        <td className="px-6 py-4">
                          <div className="font-medium text-gray-900 not-italic group-hover:text-blue-600 transition-colors">
                            {r.caseId}
                          </div>
                          <div className="text-gray-500 mt-0.5 line-clamp-1 max-w-md">
                            {r.question}
                          </div>
                        </td>
                        <td className="px-6 py-4 text-center">
                          <span className={`px-2.5 py-1 rounded-full text-xs font-bold border ${getScoreColor(r.faithfulness)}`}>
                            {r.faithfulness?.toFixed(2) || '0.00'}
                          </span>
                        </td>
                        <td className="px-6 py-4 text-center">
                          <span className={`px-2.5 py-1 rounded-full text-xs font-bold border ${getScoreColor(r.answerRelevancy)}`}>
                            {r.answerRelevancy?.toFixed(2) || '0.00'}
                          </span>
                        </td>
                        <td className="px-6 py-4 text-center">
                          <span className={`px-2.5 py-1 rounded-full text-xs font-bold border ${getScoreColor(r.contextPrecision)}`}>
                            {r.contextPrecision?.toFixed(2) || '0.00'}
                          </span>
                        </td>
                        <td className="px-6 py-4 text-right text-gray-400 font-normal">
                          {new Date(r.createdAt).toLocaleDateString()}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

export default EvaluationDashboard;
