import type { SocialPlatform } from '@lwflow/shared-types';

export type ProviderAuthMethod = 'none' | 'oauth2' | 'bearer' | 'api_key' | 'basic' | 'bot_token' | 'hmac';
export type ProviderCapabilityStatus = 'implemented' | 'sandbox_verified' | 'production_verified' | 'policy_gated' | 'unavailable';

export interface ProviderOperationSpec {
  key: string;
  kind: 'trigger' | 'action';
  displayName: string;
  description: string;
  requiredScopes: string[];
  accountTypes?: string[];
  apiVersion?: string;
  limitations?: string;
  capabilityStatus: ProviderCapabilityStatus;
}

export interface IntegrationProviderSpec {
  providerKey: string;
  displayName: string;
  category: string;
  description: string;
  authMethod: ProviderAuthMethod;
  version: string;
  rateLimitRpm: number;
  retryPolicy: { maxRetries: number; backoffMs: number };
  oauthConfig?: {
    authorizeUrl: string;
    tokenUrl: string;
    revokeUrl?: string;
    pkceRequired: boolean;
    defaultScopes: string[];
  };
  docsHint: string;
  operations: ProviderOperationSpec[];
}

export const SOCIAL_PROVIDER_KEYS: SocialPlatform[] = [
  'instagram',
  'facebook',
  'youtube',
  'tiktok',
  'x',
  'linkedin',
  'pinterest',
  'reddit',
  'threads',
];

export const INTEGRATION_PROVIDER_CATALOG: IntegrationProviderSpec[] = [
  // Communication & Collaboration
  {
    providerKey: 'slack',
    displayName: 'Slack',
    category: 'communication',
    description: 'Post channel notifications, update messages, and manage Slack workspace channels.',
    authMethod: 'oauth2',
    version: '2025-01',
    rateLimitRpm: 60,
    retryPolicy: { maxRetries: 3, backoffMs: 1000 },
    oauthConfig: {
      authorizeUrl: 'https://slack.com/oauth/v2/authorize',
      tokenUrl: 'https://slack.com/api/oauth.v2.access',
      revokeUrl: 'https://slack.com/api/auth.revoke',
      pkceRequired: false,
      defaultScopes: ['chat:write', 'channels:read'],
    },
    docsHint: 'Slack Web API v2 with Bot Token or Workspace OAuth.',
    operations: [
      { key: 'send_message', kind: 'action', displayName: 'Send Channel Message', description: 'Posts message via chat.postMessage.', requiredScopes: ['chat:write'], capabilityStatus: 'implemented' },
      { key: 'new_message', kind: 'trigger', displayName: 'New Channel Message', description: 'Events API message event.', requiredScopes: ['channels:history'], capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'telegram',
    displayName: 'Telegram Bot',
    category: 'communication',
    description: 'Send Telegram bot messages and approval callbacks.',
    authMethod: 'bot_token',
    version: '7.10',
    rateLimitRpm: 30,
    retryPolicy: { maxRetries: 2, backoffMs: 1000 },
    docsHint: 'Official Telegram Bot API via @BotFather token.',
    operations: [
      { key: 'send_message', kind: 'action', displayName: 'Send Message', description: 'Sends text/markdown message.', requiredScopes: ['bot'], capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'github',
    displayName: 'GitHub',
    category: 'developer_tools',
    description: 'Manage issues, pull requests, and repository webhook events.',
    authMethod: 'oauth2',
    version: '2022-11-28',
    rateLimitRpm: 80,
    retryPolicy: { maxRetries: 2, backoffMs: 1500 },
    oauthConfig: {
      authorizeUrl: 'https://github.com/login/oauth/authorize',
      tokenUrl: 'https://github.com/login/oauth/access_token',
      pkceRequired: true,
      defaultScopes: ['repo', 'read:user'],
    },
    docsHint: 'GitHub REST & GraphQL APIs.',
    operations: [
      { key: 'create_issue', kind: 'action', displayName: 'Create Issue', description: 'Creates an issue in target repo.', requiredScopes: ['repo'], capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'stripe',
    displayName: 'Stripe',
    category: 'payments',
    description: 'Inspect invoices, payment intents, and verified webhook events.',
    authMethod: 'api_key',
    version: '2024-12-18',
    rateLimitRpm: 100,
    retryPolicy: { maxRetries: 2, backoffMs: 1000 },
    docsHint: 'Critical financial actions require explicit Approval Policy gate.',
    operations: [
      { key: 'get_payment_intent', kind: 'action', displayName: 'Fetch Payment Intent', description: 'Reads payment intent status.', requiredScopes: ['read_only'], capabilityStatus: 'implemented' },
    ],
  },

  // Required Social Media Providers (Instagram, Facebook, YouTube, TikTok, X, LinkedIn, Pinterest, Reddit, Threads)
  {
    providerKey: 'instagram',
    displayName: 'Instagram',
    category: 'social_media',
    description: 'Official Instagram Graph API publishing, media listing, comments & insights.',
    authMethod: 'oauth2',
    version: 'v21.0',
    rateLimitRpm: 30,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://www.facebook.com/v21.0/dialog/oauth',
      tokenUrl: 'https://graph.facebook.com/v21.0/oauth/access_token',
      pkceRequired: false,
      defaultScopes: ['instagram_basic', 'instagram_content_publish', 'instagram_manage_comments', 'instagram_manage_insights'],
    },
    docsHint: 'Requires Professional (Business/Creator) Instagram account linked to a Meta Page & App Review.',
    operations: [
      { key: 'publish_media', kind: 'action', displayName: 'Publish Media Container', description: 'Creates & publishes IG media container.', requiredScopes: ['instagram_content_publish'], accountTypes: ['business', 'creator'], apiVersion: 'v21.0', limitations: 'Personal accounts unsupported; public HTTPS media URL required.', capabilityStatus: 'policy_gated' },
      { key: 'get_media', kind: 'action', displayName: 'List Media', description: 'Fetches published media objects.', requiredScopes: ['instagram_basic'], accountTypes: ['business', 'creator'], apiVersion: 'v21.0', capabilityStatus: 'implemented' },
      { key: 'reply_comment', kind: 'action', displayName: 'Reply to Comment', description: 'Posts a reply on a media comment.', requiredScopes: ['instagram_manage_comments'], accountTypes: ['business', 'creator'], apiVersion: 'v21.0', capabilityStatus: 'policy_gated' },
      { key: 'get_insights', kind: 'action', displayName: 'Fetch Insights', description: 'Reads media and account metrics.', requiredScopes: ['instagram_manage_insights'], accountTypes: ['business', 'creator'], apiVersion: 'v21.0', capabilityStatus: 'policy_gated' },
    ],
  },
  {
    providerKey: 'facebook',
    displayName: 'Facebook Pages',
    category: 'social_media',
    description: 'Official Meta Graph API Page publishing, photo/video upload, comments & Page insights.',
    authMethod: 'oauth2',
    version: 'v21.0',
    rateLimitRpm: 40,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://www.facebook.com/v21.0/dialog/oauth',
      tokenUrl: 'https://graph.facebook.com/v21.0/oauth/access_token',
      pkceRequired: false,
      defaultScopes: ['pages_show_list', 'pages_manage_posts', 'pages_read_engagement'],
    },
    docsHint: 'Page Access Token required; personal profile posting is prohibited by Meta policy.',
    operations: [
      { key: 'publish_page_post', kind: 'action', displayName: 'Publish Page Post', description: 'Publishes text/link/media post to Facebook Page.', requiredScopes: ['pages_manage_posts'], accountTypes: ['page'], apiVersion: 'v21.0', capabilityStatus: 'policy_gated' },
      { key: 'get_page_insights', kind: 'action', displayName: 'Page Insights', description: 'Retrieves Page reach and engagement insights.', requiredScopes: ['pages_read_engagement'], accountTypes: ['page'], apiVersion: 'v21.0', capabilityStatus: 'policy_gated' },
    ],
  },
  {
    providerKey: 'youtube',
    displayName: 'YouTube',
    category: 'social_media',
    description: 'YouTube Data API v3 video metadata, uploads, comment moderation & Analytics.',
    authMethod: 'oauth2',
    version: 'v3',
    rateLimitRpm: 60,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://accounts.google.com/o/oauth2/v2/auth',
      tokenUrl: 'https://oauth2.googleapis.com/token',
      revokeUrl: 'https://oauth2.googleapis.com/revoke',
      pkceRequired: true,
      defaultScopes: ['https://www.googleapis.com/auth/youtube.readonly', 'https://www.googleapis.com/auth/youtube.upload'],
    },
    docsHint: 'Google OAuth + YouTube Data API v3 daily quota units (upload costs 1600 units).',
    operations: [
      { key: 'upload_video', kind: 'action', displayName: 'Upload Video', description: 'Resumable upload of video & metadata.', requiredScopes: ['https://www.googleapis.com/auth/youtube.upload'], accountTypes: ['channel'], apiVersion: 'v3', limitations: 'Subject to Google quota and unverified-app private lock.', capabilityStatus: 'implemented' },
      { key: 'get_channel_stats', kind: 'action', displayName: 'Channel Statistics', description: 'Reads subscriber and view metrics.', requiredScopes: ['https://www.googleapis.com/auth/youtube.readonly'], accountTypes: ['channel'], apiVersion: 'v3', capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'tiktok',
    displayName: 'TikTok',
    category: 'social_media',
    description: 'TikTok Content Posting API v2 creator drafts, direct publishing & video query.',
    authMethod: 'oauth2',
    version: 'v2',
    rateLimitRpm: 20,
    retryPolicy: { maxRetries: 2, backoffMs: 2500 },
    oauthConfig: {
      authorizeUrl: 'https://www.tiktok.com/v2/auth/authorize/',
      tokenUrl: 'https://open.tiktokapis.com/v2/oauth/token/',
      revokeUrl: 'https://open.tiktokapis.com/v2/oauth/revoke/',
      pkceRequired: true,
      defaultScopes: ['user.info.basic', 'video.publish', 'video.list'],
    },
    docsHint: 'Direct posting requires TikTok Content Posting API audit approval.',
    operations: [
      { key: 'publish_video', kind: 'action', displayName: 'Publish Video', description: 'Initializes video upload to creator account.', requiredScopes: ['video.publish'], accountTypes: ['creator', 'business'], apiVersion: 'v2', limitations: 'Unaudited apps restricted to self-only drafts.', capabilityStatus: 'policy_gated' },
    ],
  },
  {
    providerKey: 'x',
    displayName: 'X (Twitter)',
    category: 'social_media',
    description: 'Official X API v2 OAuth 2.0 PKCE publishing, replies, retrieval & deletion.',
    authMethod: 'oauth2',
    version: 'v2',
    rateLimitRpm: 15,
    retryPolicy: { maxRetries: 2, backoffMs: 3000 },
    oauthConfig: {
      authorizeUrl: 'https://twitter.com/i/oauth2/authorize',
      tokenUrl: 'https://api.twitter.com/2/oauth2/token',
      revokeUrl: 'https://api.twitter.com/2/oauth2/revoke',
      pkceRequired: true,
      defaultScopes: ['tweet.read', 'tweet.write', 'users.read', 'offline.access'],
    },
    docsHint: 'Strict X API v2 tier quotas (Free/Basic/Pro).',
    operations: [
      { key: 'create_post', kind: 'action', displayName: 'Create Post', description: 'Publishes a Tweet/Post via POST /2/tweets.', requiredScopes: ['tweet.write'], accountTypes: ['personal', 'business'], apiVersion: 'v2', capabilityStatus: 'implemented' },
      { key: 'delete_post', kind: 'action', displayName: 'Delete Post', description: 'Deletes an authorized post.', requiredScopes: ['tweet.write'], accountTypes: ['personal', 'business'], apiVersion: 'v2', capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'linkedin',
    displayName: 'LinkedIn',
    category: 'social_media',
    description: 'Official LinkedIn Posts & Organization APIs.',
    authMethod: 'oauth2',
    version: '202411',
    rateLimitRpm: 30,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://www.linkedin.com/oauth/v2/authorization',
      tokenUrl: 'https://www.linkedin.com/oauth/v2/accessToken',
      pkceRequired: false,
      defaultScopes: ['w_member_social', 'r_liteprofile'],
    },
    docsHint: 'Organization analytics require Community Management API partner tier.',
    operations: [
      { key: 'create_post', kind: 'action', displayName: 'Share Post', description: 'Creates member or organization post.', requiredScopes: ['w_member_social'], accountTypes: ['member', 'organization'], apiVersion: '202411', capabilityStatus: 'policy_gated' },
    ],
  },
  {
    providerKey: 'pinterest',
    displayName: 'Pinterest',
    category: 'social_media',
    description: 'Pinterest API v5 Pins, Boards, and Pin analytics.',
    authMethod: 'oauth2',
    version: 'v5',
    rateLimitRpm: 30,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://www.pinterest.com/oauth/',
      tokenUrl: 'https://api.pinterest.com/v5/oauth/token',
      pkceRequired: false,
      defaultScopes: ['boards:read', 'pins:read', 'pins:write'],
    },
    docsHint: 'Requires Pinterest App approval for production Pin creation.',
    operations: [
      { key: 'create_pin', kind: 'action', displayName: 'Create Pin', description: 'Creates a Pin on an authorized board.', requiredScopes: ['pins:write'], accountTypes: ['business', 'personal'], apiVersion: 'v5', capabilityStatus: 'policy_gated' },
    ],
  },
  {
    providerKey: 'reddit',
    displayName: 'Reddit',
    category: 'social_media',
    description: 'Reddit Data API OAuth2 submissions, replies, and subreddit reads.',
    authMethod: 'oauth2',
    version: 'v1',
    rateLimitRpm: 60,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://www.reddit.com/api/v1/authorize',
      tokenUrl: 'https://www.reddit.com/api/v1/access_token',
      pkceRequired: false,
      defaultScopes: ['identity', 'submit', 'read'],
    },
    docsHint: 'Subject to Reddit Responsible Builder Policy and subreddit karma/posting rules.',
    operations: [
      { key: 'submit_post', kind: 'action', displayName: 'Submit Post', description: 'Submits text or link post to a subreddit.', requiredScopes: ['submit'], accountTypes: ['personal'], apiVersion: 'v1', capabilityStatus: 'implemented' },
    ],
  },
  {
    providerKey: 'threads',
    displayName: 'Threads',
    category: 'social_media',
    description: 'Meta Threads API publishing, reply management, and Threads insights.',
    authMethod: 'oauth2',
    version: 'v1.0',
    rateLimitRpm: 30,
    retryPolicy: { maxRetries: 2, backoffMs: 2000 },
    oauthConfig: {
      authorizeUrl: 'https://threads.net/oauth/authorize',
      tokenUrl: 'https://graph.threads.net/oauth/access_token',
      pkceRequired: false,
      defaultScopes: ['threads_basic', 'threads_content_publish', 'threads_manage_insights'],
    },
    docsHint: 'Official Threads Graph API via graph.threads.net.',
    operations: [
      { key: 'publish_thread', kind: 'action', displayName: 'Publish Thread', description: 'Creates and publishes a Threads media container.', requiredScopes: ['threads_content_publish'], accountTypes: ['creator', 'business', 'personal'], apiVersion: 'v1.0', capabilityStatus: 'policy_gated' },
    ],
  },,
  {
    providerKey: 'gmail',
    displayName: 'Gmail',
    category: 'communication',
    description: 'Read Gmail messages and message metadata through the official Gmail API.',
    authMethod: 'oauth2',
    version: 'v1',
    rateLimitRpm: 60,
    retryPolicy: { maxRetries: 2, backoffMs: 1000 },
    oauthConfig: {
      authorizeUrl: 'https://accounts.google.com/o/oauth2/v2/auth',
      tokenUrl: 'https://oauth2.googleapis.com/token',
      revokeUrl: 'https://oauth2.googleapis.com/revoke',
      pkceRequired: true,
      defaultScopes: ['https://www.googleapis.com/auth/gmail.readonly'],
    },
    docsHint: 'Read-only Gmail access. Sending, deleting, modifying labels, and drafting are not available in AI Chat.',
    operations: [
      { key: 'list_messages', kind: 'action', displayName: 'List Messages', description: 'Searches and lists Gmail message IDs and thread IDs.', requiredScopes: ['https://www.googleapis.com/auth/gmail.readonly'], capabilityStatus: 'implemented' },
      { key: 'get_message', kind: 'action', displayName: 'Get Message', description: 'Reads a Gmail message including headers and body payload.', requiredScopes: ['https://www.googleapis.com/auth/gmail.readonly'], capabilityStatus: 'implemented' },
    ],
  },
];

export class IntegrationCatalogRegistry {
  private readonly map = new Map<string, IntegrationProviderSpec>();

  constructor(specs: IntegrationProviderSpec[] = INTEGRATION_PROVIDER_CATALOG) {
    for (const s of specs) {
      this.map.set(s.providerKey, s);
    }
  }

  list(category?: string): IntegrationProviderSpec[] {
    const all = Array.from(this.map.values());
    return category ? all.filter((p) => p.category === category) : all;
  }

  get(providerKey: string): IntegrationProviderSpec | undefined {
    return this.map.get(providerKey);
  }
}

export const defaultIntegrationCatalog = new IntegrationCatalogRegistry();
