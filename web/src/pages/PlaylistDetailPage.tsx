import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api, ApiResponse, PlaylistDetailDto } from '../api/client';
import { VideoCard } from '../components/VideoCard';

export function PlaylistDetailPage() {
  const { playlistId } = useParams();
  const [detail, setDetail] = useState<PlaylistDetailDto | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    if (!playlistId) return;
    api
      .get<ApiResponse<PlaylistDetailDto>>(`/playlists/${playlistId}`)
      .then((res) => setDetail(res.data.data))
      .catch(() => setError('Playlist not found or private.'));
  };

  useEffect(() => {
    load();
  }, [playlistId]);

  const handleRemove = async (videoId: string) => {
    if (!playlistId) return;
    await api.delete(`/playlists/${playlistId}/items/${videoId}`);
    load();
  };

  if (error) return <p style={{ color: '#f87171' }}>{error}</p>;
  if (!detail) return <p>Loading playlist...</p>;

  return (
    <div>
      <h2 style={{ marginBottom: 4 }}>{detail.playlist.title}</h2>
      <p style={{ color: '#aaa', marginBottom: 20 }}>
        {detail.playlist.visibility} • {detail.videos.length} videos
      </p>
      {detail.videos.length === 0 ? (
        <p style={{ color: '#aaa' }}>No videos in this playlist yet.</p>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: 16 }}>
          {detail.videos.map((v) => (
            <div key={v.id}>
              <VideoCard video={v} />
              <button
                onClick={() => handleRemove(v.id)}
                style={{ marginTop: 6, background: 'none', border: '1px solid #333', color: '#f87171', padding: '4px 10px', borderRadius: 6, cursor: 'pointer', fontSize: 12 }}
              >
                Remove from playlist
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
