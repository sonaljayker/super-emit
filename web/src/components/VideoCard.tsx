import { Link } from 'react-router-dom';
import { VideoDto } from '../api/client';

export function VideoCard({ video }: { video: VideoDto }) {
  return (
    <Link
      to={`/watch/${video.id}`}
      style={{
        textDecoration: 'none',
        color: 'inherit',
        background: '#1a1a1a',
        borderRadius: 8,
        overflow: 'hidden',
        display: 'block',
      }}
    >
      <div style={{ height: 160, background: '#272727', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        {video.thumbnailUrl ? (
          <img src={video.thumbnailUrl} alt={video.title} style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
        ) : (
          <span style={{ color: '#888' }}>{video.status}</span>
        )}
      </div>
      <div style={{ padding: 12 }}>
        <div style={{ fontWeight: 600 }}>{video.title}</div>
        <div style={{ fontSize: 12, color: '#aaa', marginTop: 4 }}>
          {video.viewCount} views • {video.likeCount} likes
        </div>
      </div>
    </Link>
  );
}
