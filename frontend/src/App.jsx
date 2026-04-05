import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import CaseView from './pages/CaseView';
import Demo from './pages/Demo';
import DemoCaseView from './pages/DemoCaseView';
import EvaluationDashboard from './pages/EvaluationDashboard';
import AcceptInvite from './pages/AcceptInvite';

const PrivateRoute = ({ children }) => {
  const { user, loading } = useAuth();
  if (loading) return <div className="flex items-center justify-center h-screen">Loading...</div>;
  return user ? children : <Navigate to="/login" />;
};

const RoleRoute = ({ children, allowedRole }) => {
  const { user, loading } = useAuth();
  if (loading) return <div className="flex items-center justify-center h-screen">Loading...</div>;
  if (!user || user.role !== allowedRole) return <Navigate to="/dashboard" />;
  return children;
};

function App() {
  return (
    <AuthProvider>
      <Router>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/demo" element={<Demo />} />
          <Route path="/invite" element={<AcceptInvite />} />
          <Route
            path="/dashboard"
            element={
              <PrivateRoute>
                <Dashboard />
              </PrivateRoute>
            }
          />
          <Route
            path="/case/:caseId"
            element={
              <PrivateRoute>
                <CaseView />
              </PrivateRoute>
            }
          />
          <Route
            path="/evaluation"
            element={
              <RoleRoute allowedRole="ROLE_PLATFORM_ADMIN">
                <EvaluationDashboard />
              </RoleRoute>
            }
          />
          <Route path="*" element={<Navigate to="/dashboard" />} />
        </Routes>
      </Router>
    </AuthProvider>
  );
}

export default App;
