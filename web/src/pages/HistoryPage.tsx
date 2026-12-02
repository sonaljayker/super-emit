import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiResponse, WatchHistoryItemDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function HistoryPage() {
  const [items, setItems] = useState<WatchHistoryItemDto[]>([]);
  const [loading, setLoading] = useState(true);
  const isLoggedIn = Boolean(localStorage.getItem('super_emit_token'));

  const load = () => {
    api
      .get<ApiResponse<WatchHistoryItemDto[]>>('/history')
      .then((res) => setItems(res.data.data))
      .catch(() => setItems([]))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    if (!isLoggedIn) {
      setLoading(false);
      return;
    }
    load();
  }, [isLoggedIn]);

  const handleClear = async () => {
    await api.delete('/history');
    setItems([]);
  };

  if (!isLoggedIn) {
    return (
      <p style={{ color: '#aaa' }}>
        Please <Link to="/login" style={{ color: '#ef4444' }}>sign in</Link> to view your watch history.
      </p>
    );
  }

  if (loading) return <p>Loading watch history...</p>;

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
        <h2 style={{ margin: 0 }}>Watch History</h2>
        {items.length > 0 && (
          <button
            onClick={handleClear}
            style={{ padding: '6px 14px', borderRadius: 6, border: '1px solid #333', background: '#1a1a1a', color: '#f87171', cursor: 'pointer' }}
          >
            Clear History
          </button>
        )}
      </div>
      {items.length === 0 ? (
        <p style={{ color: '#aaa' }}>Your watch history is empty.</p>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 16 }}>
          {items.map((item) => (
            <VideoCard key={item.video.id} video={item.video} />
          ))}
        </div>
      )}
    </div>
  );
}
