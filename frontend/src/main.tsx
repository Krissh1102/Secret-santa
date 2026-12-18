import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import AppLayout from './layouts/AppLayout';
import Landing from './pages/Landing';
import { Login, Signup, Verify, Forgot } from './pages/AuthPages';
import Dashboard from './pages/Dashboard';
import { CreateGroup, JoinGroup } from './pages/GroupForms';
import GroupDetails from './pages/GroupDetails';
import Reveal from './pages/Reveal';
import Notifications from './pages/Notifications';
import './styles/index.css';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route element={<AppLayout guarded={false} />}>
            <Route path="/" element={<Landing />} />
            <Route path="/login" element={<Login />} />
            <Route path="/signup" element={<Signup />} />
            <Route path="/verify" element={<Verify />} />
            <Route path="/forgot" element={<Forgot />} />
          </Route>
          <Route element={<AppLayout guarded />}>
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/groups/new" element={<CreateGroup />} />
            <Route path="/join" element={<JoinGroup />} />
            <Route path="/groups/:id" element={<GroupDetails />} />
            <Route path="/groups/:id/reveal" element={<Reveal />} />
            <Route path="/notifications" element={<Notifications />} />
          </Route>
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
);
