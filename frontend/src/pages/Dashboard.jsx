import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { FolderPlus, BookOpen, LogOut, FolderOpen, AlertCircle, Loader, BarChart3 } from 'lucide-react';
import api from '../api';

const Dashboard = () => {
  const [cases, setCases] = useState([]);
  const [newCaseId, setNewCaseId] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    fetchCases();
  }, []);

  const fetchCases = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await api.get('/documents/cases');
      setCases(res.data || []);
    } catch (err) {
      console.error('Failed to fetch cases:', err);
      setError('Could not load cases. Please try refreshing.');
    } finally {
      setLoading(false);
    }
  };

  const handleCreateCase = (e) => {
    e.preventDefault();
    if (newCaseId.trim()) {
      // Navigate directly to the new case view — it will be persisted once a document is uploaded
      navigate(`/case/${newCaseId.trim()}`);
      setNewCaseId('');
    }
  };

  return (
    <div className="min-h-screen bg-gray-50 p-8 w-full">
      <div className="max-w-6xl mx-auto">
        <div className="flex justify-between items-center mb-8">
          <h1 className="text-2xl font-bold text-gray-900 flex items-center gap-2">
            <BookOpen className="text-blue-600" /> Case Dashboard
          </h1>
          <div className="flex items-center gap-4">
            {user && <span className="text-sm text-gray-500">Logged in as <strong>{user.email}</strong></span>}
            <button
              onClick={logout}
              className="flex items-center gap-1 text-gray-600 hover:text-red-600 text-sm"
            >
              <LogOut size={16} /> Logout
            </button>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {/* Create Case Panel */}
          <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-200">
            <h2 className="text-lg font-semibold mb-4 flex items-center gap-2">
              <FolderPlus size={20} className="text-blue-600" /> New Case
            </h2>
            <form onSubmit={handleCreateCase}>
              <input
                type="text"
                className="w-full px-3 py-2 border rounded-md mb-4 outline-none focus:ring-2 focus:ring-blue-500"
                placeholder="Case ID (e.g. SMITH-2024)"
                value={newCaseId}
                onChange={(e) => setNewCaseId(e.target.value)}
              />
              <button
                type="submit"
                className="w-full bg-blue-600 text-white py-2 rounded-md hover:bg-blue-700 transition-colors"
              >
                Open Case
              </button>
            </form>
            <p className="text-xs text-gray-400 mt-3">Cases appear in the list once a document has been uploaded.</p>
          </div>

          {/* RAG Evaluation Panel - Only for Super Admin */}
          {user?.role === 'ROLE_PLATFORM_ADMIN' && (
            <div 
              onClick={() => navigate('/evaluation')}
              className="bg-white p-6 rounded-xl shadow-sm border border-gray-200 cursor-pointer hover:border-blue-500 hover:shadow-md transition-all flex flex-col justify-between"
            >
              <div>
                <h2 className="text-lg font-semibold mb-2 flex items-center gap-2 text-gray-800">
                  <BarChart3 size={20} className="text-blue-600" /> RAG Evaluation
                </h2>
                <p className="text-sm text-gray-500">
                  Monitor pipeline quality metrics: Faithfulness, Relevancy, and Context Precision.
                </p>
              </div>
              <div className="mt-4 text-xs font-bold text-blue-600 flex items-center gap-1 uppercase tracking-wider">
                View Report →
              </div>
            </div>
          )}

          {/* Cases List Panel */}
          <div className="md:col-span-2 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-semibold text-gray-700">Active Cases</h2>
              <button
                onClick={fetchCases}
                className="text-xs text-blue-500 hover:text-blue-700 flex items-center gap-1"
              >
                Refresh
              </button>
            </div>

            {loading && (
              <div className="flex items-center gap-2 text-gray-500 py-8 justify-center">
                <Loader size={18} className="animate-spin" /> Loading cases...
              </div>
            )}

            {error && (
              <div className="flex items-center gap-2 text-red-500 bg-red-50 p-4 rounded-lg border border-red-200">
                <AlertCircle size={16} /> {error}
              </div>
            )}

            {!loading && !error && cases.length === 0 && (
              <div className="text-center py-12 text-gray-400">
                <FolderOpen size={40} className="mx-auto mb-3 opacity-40" />
                <p className="font-medium">No cases yet</p>
                <p className="text-sm mt-1">Create a case and upload documents to get started.</p>
              </div>
            )}

            {!loading && cases.map((c) => (
              <div
                key={c}
                onClick={() => navigate(`/case/${c}`)}
                className="bg-white p-4 rounded-lg shadow-sm border border-gray-200 cursor-pointer hover:border-blue-500 hover:shadow-md transition-all flex justify-between items-center"
              >
                <div className="flex items-center gap-3">
                  <FolderOpen size={20} className="text-blue-500" />
                  <div className="font-medium text-gray-900">{c}</div>
                </div>
                <div className="text-xs text-gray-400">Click to view →</div>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
