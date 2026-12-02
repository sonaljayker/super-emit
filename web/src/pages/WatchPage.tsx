import { FormEvent, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  api,
  ApiResponse,
  ChannelDto,
  CommentDto,
  PlaylistDto,
  ReactionSummaryDto,
  RenditionDto,
  SubscriptionStatusDto,
  VideoDto,
} from '../api/client';
import { HlsPlayer } from '../player/HlsPlayer';

interface VideoDetail {
  video: VideoDto;
  renditions: RenditionDto[];
}

export function WatchPage() {
  const { videoId } = useParams();
  const [detail, setDetail] = useState<VideoDetail | null>(null);
  const [channel, setChannel] = useState<ChannelDto | null>(null);
  const [reaction, setReaction] = useState<ReactionSummaryDto>({ likeCount: 0, dislikeCount: 0, userReaction: 'NONE' });
  const [subStatus, setSubStatus] = useState<SubscriptionStatusDto>({ subscribed: false, subscriberCount: 0 });
  const [comments, setComments] = useState<CommentDto[]>([]);
  const [commentBody, setCommentBody] = useState('');
  const [replyToId, setReplyToId] = useState<string | null>(null);
  const [replyBody, setReplyBody] = useState('');
  const [playlists, setPlaylists] = useState<PlaylistDto[]>([]);
  const [selectedPlaylistId, setSelectedPlaylistId] = useState('');
  const [statusMsg, setStatusMsg] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const isLoggedIn = Boolean(localStorage.getItem('super_emit_token'));

  const loadComments = () => {
    if (!videoId) return;
    api
      .get<ApiResponse<CommentDto[]>>(`/videos/${videoId}/comments`)
      .then((res) => setComments(res.data.data))
      .catch(() => setComments([]));
  };

  useEffect(() => {
    if (!videoId) return;
    setError(null);
    api
      .get<ApiResponse<VideoDetail>>(`/videos/${videoId}`)
      .then((res) => {
        const d = res.data.data;
        setDetail(d);
        api.post(`/videos/${videoId}/view`).catch(() => undefined);
        api
          .get<ApiResponse<ChannelDto>>(`/channels/${d.video.channelId}`)
          .then((cRes) => setChannel(cRes.data.data))
          .catch(() => undefined);
        api
          .get<ApiResponse<SubscriptionStatusDto>>(`/channels/${d.video.channelId}/subscription`)
          .then((sRes) => setSubStatus(sRes.data.data))
          .catch(() => undefined);
      })
      .catch(() => setError('Video not found or failed to load.'));

    api
      .get<ApiResponse<ReactionSummaryDto>>(`/videos/${videoId}/reaction`)
      .then((res) => setReaction(res.data.data))
      .catch(() => undefined);

    loadComments();

    if (isLoggedIn) {
      api
        .get<ApiResponse<PlaylistDto[]>>('/playlists/mine')
        .then((res) => {
          setPlaylists(res.data.data);
          if (res.data.data.length > 0) {
            setSelectedPlaylistId(res.data.data[0].id);
          }
        })
        .catch(() => undefined);
    }
  }, [videoId]);

  const handleReaction = async (target: 'LIKE' | 'DISLIKE') => {
    if (!videoId || !isLoggedIn) {
      setStatusMsg('Please sign in to react to videos.');
      return;
    }
    try {
      const res = await api.post<ApiResponse<ReactionSummaryDto>>(`/videos/${videoId}/reaction`, { reaction: target });
      setReaction(res.data.data);
    } catch {
      setStatusMsg('Failed to update reaction.');
    }
  };

  const handleToggleSubscribe = async () => {
    if (!channel) return;
    if (!isLoggedIn) {
      setStatusMsg('Please sign in to subscribe.');
      return;
    }
    try {
      const res = subStatus.subscribed
        ? await api.delete<ApiResponse<SubscriptionStatusDto>>(`/channels/${channel.id}/subscribe`)
        : await api.post<ApiResponse<SubscriptionStatusDto>>(`/channels/${channel.id}/subscribe`);
      setSubStatus(res.data.data);
    } catch {
      setStatusMsg('Failed to update subscription.');
    }
  };

  const handleAddComment = async (e: FormEvent) => {
    e.preventDefault();
    if (!videoId || !commentBody.trim()) return;
    if (!isLoggedIn) {
      setStatusMsg('Please sign in to comment.');
      return;
    }
    try {
      await api.post(`/videos/${videoId}/comments`, { body: commentBody });
      setCommentBody('');
      loadComments();
    } catch {
      setStatusMsg('Failed to post comment.');
    }
  };

  const handleAddReply = async (e: FormEvent, parentId: string) => {
    e.preventDefault();
    if (!videoId || !replyBody.trim()) return;
    try {
      await api.post(`/videos/${videoId}/comments`, { parentCommentId: parentId, body: replyBody });
      setReplyToId(null);
      setReplyBody('');
      loadComments();
    } catch {
      setStatusMsg('Failed to post reply.');
    }
  };

  const handleDeleteComment = async (commentId: string) => {
    try {
      await api.delete(`/comments/${commentId}`);
      loadComments();
    } catch {
      setStatusMsg('Unable to delete comment.');
    }
  };

  const handleSaveToPlaylist = async () => {
    if (!videoId || !selectedPlaylistId) return;
    try {
      await api.post(`/playlists/${selectedPlaylistId}/items`, { videoId });
      setStatusMsg('Saved to playlist.');
    } catch {
      setStatusMsg('Failed to save to playlist.');
    }
  };

  if (error) return <p style={{ color: '#f87171' }}>{error}</p>;
  if (!detail) return <p>Loading video...</p>;

  const { video } = detail;

  return (
    <div style={{ maxWidth: 960, margin: '0 auto' }}>
      {video.hlsMasterUrl ? (
        <HlsPlayer src={video.hlsMasterUrl} poster={video.thumbnailUrl} />
      ) : (
        <div style={{ padding: 48, background: '#1a1a1a', borderRadius: 8, textAlign: 'center' }}>
          Video status: <strong>{video.status}</strong>
        </div>
      )}

      <h1 style={{ fontSize: 22, marginTop: 16 }}>{video.title}</h1>

      <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12, marginTop: 12, paddingBottom: 12, borderBottom: '1px solid #272727' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          {channel && (
            <>
              <Link to={`/c/${channel.handle}`} style={{ color: '#f1f1f1', fontWeight: 600, textDecoration: 'none' }}>
                {channel.name} <span style={{ color: '#888', fontWeight: 400 }}>@{channel.handle}</span>
              </Link>
              <span style={{ fontSize: 13, color: '#aaa' }}>{subStatus.subscriberCount} subscribers</span>
              <button
                onClick={handleToggleSubscribe}
                style={{
                  padding: '6px 14px',
                  borderRadius: 18,
                  border: 'none',
                  cursor: 'pointer',
                  fontWeight: 600,
                  background: subStatus.subscribed ? '#333' : '#ef4444',
                  color: '#fff',
                }}
              >
                {subStatus.subscribed ? 'Subscribed' : 'Subscribe'}
              </button>
            </>
          )}
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <span style={{ color: '#aaa', fontSize: 13, marginRight: 6 }}>{video.viewCount} views</span>
          <button
            onClick={() => handleReaction('LIKE')}
            style={{
              padding: '6px 12px',
              borderRadius: 16,
              border: '1px solid #333',
              background: reaction.userReaction === 'LIKE' ? '#2563eb' : '#1a1a1a',
              color: '#fff',
              cursor: 'pointer',
            }}
          >
            Like ({reaction.likeCount})
          </button>
          <button
            onClick={() => handleReaction('DISLIKE')}
            style={{
              padding: '6px 12px',
              borderRadius: 16,
              border: '1px solid #333',
              background: reaction.userReaction === 'DISLIKE' ? '#dc2626' : '#1a1a1a',
              color: '#fff',
              cursor: 'pointer',
            }}
          >
            Dislike ({reaction.dislikeCount})
          </button>
          {isLoggedIn && playlists.length > 0 && (
            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <select
                value={selectedPlaylistId}
                onChange={(e) => setSelectedPlaylistId(e.target.value)}
                style={{ background: '#1a1a1a', color: '#fff', border: '1px solid #333', borderRadius: 6, padding: '6px 8px' }}
              >
                {playlists.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.title}
                  </option>
                ))}
              </select>
              <button
                onClick={handleSaveToPlaylist}
                style={{ padding: '6px 12px', borderRadius: 6, border: '1px solid #333', background: '#272727', color: '#fff', cursor: 'pointer' }}
              >
                Save
              </button>
            </div>
          )}
        </div>
      </div>

      {statusMsg && <p style={{ color: '#fbbf24', marginTop: 8, fontSize: 13 }}>{statusMsg}</p>}

      {video.description && (
        <p style={{ color: '#ccc', whiteSpace: 'pre-wrap', background: '#1a1a1a', padding: 12, borderRadius: 8, marginTop: 12 }}>
          {video.description}
        </p>
      )}

      <section style={{ marginTop: 24 }}>
        <h3 style={{ marginBottom: 12 }}>Comments ({comments.length})</h3>
        <form onSubmit={handleAddComment} style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
          <input
            value={commentBody}
            onChange={(e) => setCommentBody(e.target.value)}
            placeholder={isLoggedIn ? 'Add a comment...' : 'Sign in to add a comment'}
            style={{ flex: 1, padding: 10, borderRadius: 6, border: '1px solid #333', background: '#141414', color: '#fff' }}
          />
          <button
            type="submit"
            style={{ padding: '10px 16px', borderRadius: 6, border: 'none', background: '#ef4444', color: '#fff', cursor: 'pointer', fontWeight: 600 }}
          >
            Comment
          </button>
        </form>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {comments.map((c) => (
            <div key={c.id} style={{ background: '#1a1a1a', padding: 12, borderRadius: 8 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, color: '#aaa' }}>
                <strong style={{ color: '#f1f1f1' }}>{c.authorName}</strong>
                <div style={{ display: 'flex', gap: 10 }}>
                  <button
                    onClick={() => setReplyToId(replyToId === c.id ? null : c.id)}
                    style={{ background: 'none', border: 'none', color: '#60a5fa', cursor: 'pointer', fontSize: 12 }}
                  >
                    Reply
                  </button>
                  <button
                    onClick={() => handleDeleteComment(c.id)}
                    style={{ background: 'none', border: 'none', color: '#f87171', cursor: 'pointer', fontSize: 12 }}
                  >
                    Delete
                  </button>
                </div>
              </div>
              <p style={{ margin: '6px 0 0', whiteSpace: 'pre-wrap' }}>{c.body}</p>

              {replyToId === c.id && (
                <form onSubmit={(e) => handleAddReply(e, c.id)} style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                  <input
                    value={replyBody}
                    onChange={(e) => setReplyBody(e.target.value)}
                    placeholder="Write a reply..."
                    style={{ flex: 1, padding: 8, borderRadius: 6, border: '1px solid #333', background: '#141414', color: '#fff' }}
                  />
                  <button type="submit" style={{ padding: '8px 12px', borderRadius: 6, border: 'none', background: '#2563eb', color: '#fff', cursor: 'pointer' }}>
                    Reply
                  </button>
                </form>
              )}

              {c.replies.length > 0 && (
                <div style={{ marginTop: 10, paddingLeft: 16, borderLeft: '2px solid #333', display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {c.replies.map((r) => (
                    <div key={r.id}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: '#aaa' }}>
                        <strong style={{ color: '#e5e7eb' }}>{r.authorName}</strong>
                        <button
                          onClick={() => handleDeleteComment(r.id)}
                          style={{ background: 'none', border: 'none', color: '#f87171', cursor: 'pointer', fontSize: 11 }}
                        >
                          Delete
                        </button>
                      </div>
                      <p style={{ margin: '4px 0 0', fontSize: 14 }}>{r.body}</p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
