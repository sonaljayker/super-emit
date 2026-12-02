import { FormEvent, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, ApiResponse, PlaylistDto } from '../api/client';

export function PlaylistsPage() {
  const [playlists, setPlaylists] = useState<PlaylistDto[]>([]);
  const [title, setTitle] = useState('');
  const [visibility, setVisibility] = useState('PUBLIC');
  const [loading, setLoading] = useState(true);
  const isLoggedIn = Boolean(localStorage.getItem('super_emit_token'));

  const loadPlaylists = () => {
    api
      .get<ApiResponse<PlaylistDto[]>>('/playlists/mine')
      .then((res) => setPlaylists(res.data.data))
      .catch(() => setPlaylists([]))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    if (!isLoggedIn) {
      setLoading(false);
      return;
    }
    loadPlaylists();
  }, [isLoggedIn]);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await api.post('/playlists', { title, visibility });
    setTitle('');
    loadPlaylists();
  };

  const handleDelete = async (id: string) => {
    await api.delete(`/playlists/${id}`);
    loadPlaylists();
  };

  if (!isLoggedIn) {
    return (
      <p style={{ color: '#aaa' }}>
        Please <Link to="/login" style={{ color: '#ef4444' }}>sign in</Link> to manage your playlists.
      </p>
    );
  }

  if (loading) return <p>Loading playlists...</p>;

  return (
    <div style={{ maxWidth: 720 }}>
      <h2 style={{ marginBottom: 16 }}>Playlists</h2>
      <form onSubmit={handleCreate} style={{ display: 'flex', gap: 8, marginBottom: 20 }}>
        <input
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="New playlist title..."
          style={{ flex: 1, padding: 10, borderRadius: 6, border: '1px solid #333', background: '#141414', color: '#fff' }}
        />
        <select
          value={visibility}
          onChange={(e) => setVisibility(e.target.value)}
          style={{ padding: 10, borderRadius: 6, border: '1px solid #333', background: '#141414', color: '#fff' }}
        >
          <option value="PUBLIC">Public</option>
          <option value="UNLISTED">Unlisted</option>
          <option value="PRIVATE">Private</option>
        </select>
        <button type="submit" style={{ padding: '10px 16px', borderRadius: 6, border: 'none', background: '#ef4444', color: '#fff', cursor: 'pointer', fontWeight: 600 }}>
          Create
        </button>
      </form>

      {playlists.length === 0 ? (
        <p style={{ color: '#aaa' }}>No playlists yet.</p>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {playlists.map((p) => (
            <div key={p.id} style={{ background: '#1a1a1a', padding: 14, borderRadius: 8, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <Link to={`/playlists/${p.id}`} style={{ color: '#f1f1f1', textDecoration: 'none' }}>
                <div style={{ fontWeight: 600 }}>{p.title}</div>
                <div style={{ fontSize: 12, color: '#aaa', marginTop: 2 }}>
                  {p.visibility} • {p.itemCount} videos
                </div>
              </Link>
              <button
                onClick={() => handleDelete(p.id)}
                style={{ background: 'none', border: '1px solid #333', color: '#f87171', padding: '6px 10px', borderRadius: 6, cursor: 'pointer' }}
              >
                Delete
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
