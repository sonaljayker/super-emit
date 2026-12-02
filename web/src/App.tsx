import { FormEvent, useState } from 'react';
import { BrowserRouter, Link, Route, Routes, useNavigate } from 'react-router-dom';
import { HomePage } from './pages/HomePage';
import { WatchPage } from './pages/WatchPage';
import { UploadPage } from './pages/UploadPage';
import { AuthPage } from './pages/AuthPage';
import { LiveStreamPage } from './pages/LiveStreamPage';
import { StudioLivePage } from './pages/StudioLivePage';
import { TrendingPage } from './pages/TrendingPage';
import { SubscriptionsPage } from './pages/SubscriptionsPage';
import { SearchPage } from './pages/SearchPage';
import { ChannelPage } from './pages/ChannelPage';
import { PlaylistsPage } from './pages/PlaylistsPage';
import { PlaylistDetailPage } from './pages/PlaylistDetailPage';
import { HistoryPage } from './pages/HistoryPage';

function HeaderNav() {
  const [searchQuery, setSearchQuery] = useState('');
  const navigate = useNavigate();

  const handleSearch = (e: FormEvent) => {
    e.preventDefault();
    const trimmed = searchQuery.trim();
    if (!trimmed) return;
    navigate(`/search?q=${encodeURIComponent(trimmed)}`);
  };

  return (
    <header style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 16, padding: '12px 24px', borderBottom: '1px solid #272727' }}>
      <Link to="/" style={{ color: '#ef4444', fontWeight: 700, fontSize: 20, textDecoration: 'none' }}>
        Super-Emit
      </Link>
      <form onSubmit={handleSearch} style={{ display: 'flex', gap: 6, flex: '1 1 260px', maxWidth: 420 }}>
        <input
          value={searchQuery}
          onChange={(e) => setSearchQuery(e.target.value)}
          placeholder="Search videos and channels..."
          style={{ flex: 1, padding: '7px 12px', borderRadius: 18, border: '1px solid #333', background: '#141414', color: '#fff' }}
        />
        <button
          type="submit"
          style={{ padding: '7px 14px', borderRadius: 18, border: '1px solid #333', background: '#272727', color: '#fff', cursor: 'pointer' }}
        >
          Search
        </button>
      </form>
      <nav style={{ display: 'flex', gap: 14, flexWrap: 'wrap', fontSize: 14 }}>
        <Link to="/" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Home</Link>
        <Link to="/trending" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Trending</Link>
        <Link to="/subscriptions" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Subscriptions</Link>
        <Link to="/playlists" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Playlists</Link>
        <Link to="/history" style={{ color: '#f1f1f1', textDecoration: 'none' }}>History</Link>
        <Link to="/studio/upload" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Upload</Link>
        <Link to="/studio/live" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Go Live</Link>
        <Link to="/login" style={{ color: '#f1f1f1', textDecoration: 'none' }}>Account</Link>
      </nav>
    </header>
  );
}

export function App() {
  return (
    <BrowserRouter>
      <HeaderNav />
      <main style={{ padding: 24 }}>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/trending" element={<TrendingPage />} />
          <Route path="/subscriptions" element={<SubscriptionsPage />} />
          <Route path="/search" element={<SearchPage />} />
          <Route path="/c/:handleOrId" element={<ChannelPage />} />
          <Route path="/playlists" element={<PlaylistsPage />} />
          <Route path="/playlists/:playlistId" element={<PlaylistDetailPage />} />
          <Route path="/history" element={<HistoryPage />} />
          <Route path="/watch/:videoId" element={<WatchPage />} />
          <Route path="/live/:channelHandle" element={<LiveStreamPage />} />
          <Route path="/studio/upload" element={<UploadPage />} />
          <Route path="/studio/live" element={<StudioLivePage />} />
          <Route path="/login" element={<AuthPage />} />
        </Routes>
      </main>
    </BrowserRouter>
  );
}
