import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, ApiResponse, SearchResponse } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function SearchPage() {
  const [params] = useSearchParams();
  const query = params.get('q') || '';
  const [results, setResults] = useState<SearchResponse>({ videos: [], channels: [] });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!query.trim()) {
      setResults({ videos: [], channels: [] });
      return;
    }
    setLoading(true);
    api
      .get<ApiResponse<SearchResponse>>('/search', { params: { q: query } })
      .then((res) => setResults(res.data.data))
      .catch(() => setResults({ videos: [], channels: [] }))
      .finally(() => setLoading(false));
  }, [query]);

  if (loading) return <p>Searching for "{query}"...</p>;

  return (
    <div>
      <h2 style={{ marginBottom: 16 }}>Search results for "{query}"</h2>

      {results.channels.length > 0 && (
        <div style={{ marginBottom: 24 }}>
          <h3 style={{ marginBottom: 10 }}>Channels</h3>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {results.channels.map((c) => (
              <Link
                key={c.id}
                to={`/c/${c.handle}`}
                style={{ background: '#1a1a1a', padding: 14, borderRadius: 8, textDecoration: 'none', color: '#f1f1f1', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}
              >
                <div>
                  <div style={{ fontWeight: 600 }}>{c.name}</div>
                  <div style={{ fontSize: 13, color: '#aaa' }}>@{c.handle}</div>
                </div>
                <span style={{ fontSize: 13, color: '#aaa' }}>{c.subscriberCount} subscribers</span>
              </Link>
            ))}
          </div>
        </div>
      )}

      <h3 style={{ marginBottom: 10 }}>Videos</h3>
      {results.videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No matching videos found.</p>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 16 }}>
          {results.videos.map((v) => (
            <VideoCard key={v.id} video={v} />
          ))}
        </div>
      )}
    </div>
  );
}
