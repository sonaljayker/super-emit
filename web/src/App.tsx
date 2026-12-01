import { BrowserRouter, Link, Route, Routes } from 'react-router-dom';
import { HomePage } from './pages/HomePage';
import { WatchPage } from './pages/WatchPage';
import { UploadPage } from './pages/UploadPage';
import { AuthPage } from './pages/AuthPage';

export function App() {
  return (
    <BrowserRouter>
      <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '12px 24px', borderBottom: '1px solid #272727' }}>
        <Link to="/" style={{ color: '#ef4444', fontWeight: 700, fontSize: 20, textDecoration: 'none' }}>
          Super-Emit
        </Link>
        <nav style={{ display: 'flex', gap: 16 }}>
          <Link to="/" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Home</Link>
          <Link to="/studio/upload" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Upload</Link>
          <Link to="/login" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Account</Link>
        </nav>
      </header>
      <main style={{ padding: 24 }}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/watch/:videoId" element={<WatchPage />} />
          <Route path="/studio/upload" element={<UploadPage />} />
          <Route path="/login" element={<AuthPage />} />
        </Routes>
      </main>
    </BrowserRouter>
  );
}
