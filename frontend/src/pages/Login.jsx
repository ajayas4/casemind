import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../api';
import { Shield } from 'lucide-react';

const Login = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const { login } = useAuth();
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const response = await api.post('/auth/login', { email, password });
      login(response.data);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid email or password');
    }
  };

  const handleDemoLogin = async () => {
    setError('');
    try {
      const response = await api.post('/auth/login', { 
        email: 'demo@casemind.ai', 
        password: 'password123' 
      });
      login(response.data);
      // Navigate to the specific demo case
      navigate('/case/demo-case-001');
    } catch (err) {
      setError('Demo environment is initializing. Please try again in a few seconds.');
    }
  };

  return (
    <div className="min-h-screen w-full flex items-center justify-center bg-gray-50 font-inter">
      <div className="max-w-md w-full space-y-8 p-10 bg-white rounded-2xl shadow-xl border border-gray-100">
        <div className="text-center">
          <div className="bg-blue-50 w-20 h-20 rounded-2xl flex items-center justify-center mx-auto mb-4 shadow-inner">
            <Shield className="h-10 w-10 text-blue-600" />
          </div>
          <h2 className="text-4xl font-black text-gray-900 tracking-tight">CaseMind</h2>
          <p className="mt-2 text-sm text-gray-500 font-semibold tracking-[0.2em] uppercase">Intelligence for Law</p>
        </div>

        <form className="mt-8 space-y-6" onSubmit={handleSubmit}>
          {error && (
            <div className="text-red-600 text-xs text-center font-bold bg-red-50 py-3 rounded-lg border border-red-100 animate-pulse">
              {error}
            </div>
          )}
          <div className="space-y-4">
            <div className="relative">
              <input
                type="email"
                required
                className="block w-full px-5 py-4 border border-gray-200 placeholder-gray-400 text-gray-900 rounded-xl focus:ring-4 focus:ring-blue-100 focus:border-blue-500 outline-none transition-all text-sm bg-gray-50/50"
                placeholder="Email address"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>
            <div className="relative">
              <input
                type="password"
                required
                className="block w-full px-5 py-4 border border-gray-200 placeholder-gray-400 text-gray-900 rounded-xl focus:ring-4 focus:ring-blue-100 focus:border-blue-500 outline-none transition-all text-sm bg-gray-50/50"
                placeholder="Password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
          </div>
          <button
            type="submit"
            className="w-full py-4 px-4 bg-gray-900 hover:bg-black text-white text-sm font-bold rounded-xl transition-all shadow-lg hover:shadow-black/20 transform hover:-translate-y-0.5 active:translate-y-0"
          >
            Sign in
          </button>

          <div className="relative flex items-center py-2">
            <div className="flex-grow border-t border-gray-200"></div>
            <span className="flex-shrink mx-4 text-gray-400 text-[10px] font-bold uppercase tracking-widest">Instant Experience</span>
            <div className="flex-grow border-t border-gray-200"></div>
          </div>

          <button
            type="button"
            onClick={handleDemoLogin}
            className="w-full py-4 px-4 bg-blue-600 hover:bg-blue-700 text-white text-sm font-bold rounded-xl transition-all shadow-lg shadow-blue-200 transform hover:-translate-y-0.5 active:translate-y-0 flex items-center justify-center gap-2"
          >
            🚀 Try Live Demo
          </button>

          <p className="text-center text-xs text-gray-400 mt-2">
            Credentials: <span className="font-mono">admin@casemind.ai</span> / <span className="font-mono">admin123</span>
          </p>
        </form>
      </div>
    </div>
  );
};

export default Login;
