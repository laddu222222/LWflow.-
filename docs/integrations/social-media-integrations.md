# Official Social Media Integrations

LWflow integrates with all 9 official social platform APIs using authorized workspace credentials and explicit scope validation (`packages/integration-sdk` & `packages/provider-adapters`):

1. **Instagram** (`graph.facebook.com/v21.0`) — Requires Business/Creator account linked to Meta Page + public HTTPS media URL (`instagram_content_publish`).
2. **Facebook Pages** (`graph.facebook.com/v21.0`) — Page publishing & insights (`pages_manage_posts`).
3. **YouTube** (`youtube.googleapis.com/v3`) — Google OAuth PKCE video upload & channel stats (`youtube.upload`).
4. **TikTok** (`open.tiktokapis.com/v2`) — Content Posting API v2 PKCE (`video.publish`, subject to TikTok audit approval).
5. **X / Twitter** (`api.twitter.com/2`) — OAuth 2.0 PKCE (`tweet.write`, 280-char enforced rule).
6. **LinkedIn** (`api.linkedin.com/rest`) — Posts & Organization APIs (`w_member_social`).
7. **Pinterest** (`api.pinterest.com/v5`) — Pin creation on authorized boards (`pins:write`, requires media URL).
8. **Reddit** (`oauth.reddit.com`) — OAuth2 submissions (`submit`).
9. **Threads** (`graph.threads.net/v1.0`) — Threads media container publishing (`threads_content_publish`).
