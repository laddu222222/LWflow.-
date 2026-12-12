package com.example.domain.engine

import com.example.domain.engine.PluginActionCatalog.f
import com.example.domain.engine.PluginActionCatalog.spec
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.RegisteredPluginActionSpec
import java.util.Locale

/**
 * Official HTTPS Read & Write action specs for Google storage/workspace/media and social plugins.
 */
internal object PluginActionCatalogGoogleAndSocial {

  fun actionsFor(def: IntegrationDefinition): List<RegisteredPluginActionSpec>? =
    when (def.id.lowercase(Locale.US)) {
      "google_drive" -> googleDriveActions(def)
      "google_workspace" -> googleWorkspaceActions(def)
      "youtube" -> youtubeActions(def)
      "meta_graph" -> metaGraphActions(def)
      "linkedin" -> linkedInActions(def)
      "x_platform" -> xPlatformActions(def)
      "tiktok" -> tikTokActions(def)
      "bluesky" -> blueskyActions(def)
      "mastodon" -> mastodonActions(def)
      else -> null
    }

  private fun googleDriveActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("drive.readonly")
    val write = listOf("drive.file", "drive.readonly")
    return listOf(
      // Read (6)
      spec(def, "gdrive_list_files", "List files", "List recent files in Google Drive sorted by last modified time.", "GET", "https://www.googleapis.com/drive/v3/files?pageSize=20&orderBy=modifiedTime%20desc&fields=files(id,name,mimeType,modifiedTime,webViewLink)", true, read),
      spec(def, "gdrive_search_files", "Search files", "Search Google Drive files using a Drive query.", "GET", "https://www.googleapis.com/drive/v3/files?q={{${'$'}json.query}}&pageSize=20&fields=files(id,name,mimeType,modifiedTime,webViewLink)", true, read, listOf(f("query", "Drive Query", true, "e.g. name contains 'invoice'"))),
      spec(def, "gdrive_get_file", "Get file metadata", "Fetch metadata and link details for a Google Drive file ID.", "GET", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}?fields=id,name,mimeType,size,modifiedTime,webViewLink,description", true, read, listOf(f("fileId", "File ID", true))),
      spec(def, "gdrive_list_permissions", "List file permissions", "Inspect who has viewer, commenter, or editor access to a file.", "GET", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}/permissions?fields=permissions(id,type,role,emailAddress)", true, read, listOf(f("fileId", "File ID", true))),
      spec(def, "gdrive_list_comments", "List file comments", "Read comments posted on a Google Drive document or file.", "GET", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}/comments?fields=comments(id,content,author,resolved)", true, read, listOf(f("fileId", "File ID", true))),
      spec(def, "gdrive_list_drives", "List shared drives", "List shared Google Drives available to the account.", "GET", "https://www.googleapis.com/drive/v3/drives?pageSize=20", true, read),
      // Write (6)
      spec(def, "gdrive_create_folder", "Create folder", "Create a new folder in Google Drive.", "POST", "https://www.googleapis.com/drive/v3/files", false, write, listOf(f("name", "Folder Name", true), f("mimeType", "MIME Type", false, "application/vnd.google-apps.folder"))),
      spec(def, "gdrive_update_file", "Rename or update file metadata", "Rename a file or update its description in Google Drive.", "PATCH", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}", false, write, listOf(f("fileId", "File ID", true), f("name", "New Name", false), f("description", "Description", false))),
      spec(def, "gdrive_copy_file", "Copy file", "Duplicate an existing Google Drive file with a new title.", "POST", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}/copy", false, write, listOf(f("fileId", "File ID", true), f("name", "Copy Name", true))),
      spec(def, "gdrive_share_file", "Share file", "Grant reader, commenter, or writer access to a Google Drive file.", "POST", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}/permissions", false, write, listOf(f("fileId", "File ID", true), f("type", "Grantee Type", true, "user, group, domain, or anyone"), f("role", "Role", true, "reader, commenter, or writer"), f("emailAddress", "Email Address", false))),
      spec(def, "gdrive_create_comment", "Create file comment", "Add a review comment to a Google Drive file.", "POST", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}/comments?fields=id,content", false, write, listOf(f("fileId", "File ID", true), f("content", "Comment Text", true))),
      spec(def, "gdrive_delete_file", "Delete file", "Permanently delete a Google Drive file by ID.", "DELETE", "https://www.googleapis.com/drive/v3/files/{{${'$'}json.fileId}}", false, write, listOf(f("fileId", "File ID", true))),
    )
  }

  private fun googleWorkspaceActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      // Read (5)
      spec(def, "gsheets_get_info", "Get spreadsheet info", "Fetch spreadsheet title and sheet tab names.", "GET", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}?fields=properties.title,sheets.properties", true, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true))),
      spec(def, "gsheets_read_range", "Read sheet range", "Read cell rows from an A1 range in Google Sheets.", "GET", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/{{${'$'}json.range}}", true, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true), f("range", "Range", true, "e.g. Sheet1!A1:Z50"))),
      spec(def, "gsheets_batch_get", "Batch read sheet ranges", "Read multiple A1 ranges from a spreadsheet in a single call.", "GET", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values:batchGet?ranges={{${'$'}json.ranges}}", true, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true), f("ranges", "A1 Range", true, "e.g. Sheet1!A1:C20"))),
      spec(def, "gworkspace_list_files", "List Drive files", "List recent Google Sheets and Docs files in Drive.", "GET", "https://www.googleapis.com/drive/v3/files?pageSize=20&fields=files(id,name,mimeType,modifiedTime)", true, listOf("drive.file")),
      spec(def, "gworkspace_list_folders", "List Drive folders", "List folders inside Google Drive for workspace organization.", "GET", "https://www.googleapis.com/drive/v3/files?q=mimeType%3D'application%2Fvnd.google-apps.folder'&pageSize=20&fields=files(id,name,modifiedTime)", true, listOf("drive.file")),
      // Write (5)
      spec(def, "gsheets_create_spreadsheet", "Create spreadsheet", "Create a new empty Google Sheets workbook.", "POST", "https://sheets.googleapis.com/v4/spreadsheets", false, scopes, listOf(f("properties", "Properties JSON", true, "{\"title\":\"Monthly Tracker\"}"))),
      spec(def, "gsheets_append_row", "Append sheet row", "Append new rows to the bottom of a Google Sheet range.", "POST", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/{{${'$'}json.range}}:append?valueInputOption=USER_ENTERED", false, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true), f("range", "Range", true, "e.g. Sheet1!A1"), f("values", "Rows 2D JSON Array", true, "[[\"a\",\"b\"]]"))),
      spec(def, "gsheets_update_range", "Update sheet range", "Overwrite cells inside a Google Sheet range.", "PUT", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/{{${'$'}json.range}}?valueInputOption=USER_ENTERED", false, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true), f("range", "Range", true, "e.g. Sheet1!A2:C2"), f("values", "Rows 2D JSON Array", true))),
      spec(def, "gsheets_clear_range", "Clear sheet range", "Clear cell values from a target A1 range while keeping formatting.", "POST", "https://sheets.googleapis.com/v4/spreadsheets/{{${'$'}json.spreadsheetId}}/values/{{${'$'}json.range}}:clear", false, scopes, listOf(f("spreadsheetId", "Spreadsheet ID", true), f("range", "Range", true, "e.g. Sheet1!A2:Z100"))),
      spec(def, "gworkspace_create_folder", "Create Drive folder", "Create a new folder in Google Drive for docs and sheets.", "POST", "https://www.googleapis.com/drive/v3/files", false, listOf("drive.file"), listOf(f("name", "Folder Name", true), f("mimeType", "MIME Type", false, "application/vnd.google-apps.folder"))),
    )
  }

  private fun youtubeActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("youtube.readonly")
    val write = listOf("youtube.readonly", "youtube.force-ssl")
    return listOf(
      // Read (6)
      spec(def, "youtube_get_channel", "Fetch channel stats", "Get the authenticated YouTube channel title, subscriber count, and totals.", "GET", "https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&mine=true", true, read),
      spec(def, "youtube_list_videos", "List channel videos", "List recent uploads from the connected YouTube channel.", "GET", "https://www.googleapis.com/youtube/v3/search?part=snippet&forMine=true&type=video&order=date&maxResults=15", true, read),
      spec(def, "youtube_get_video", "Get video details", "Fetch title, description, tags, views, and likes for a YouTube video.", "GET", "https://www.googleapis.com/youtube/v3/videos?part=snippet,statistics,contentDetails&id={{${'$'}json.videoId}}", true, read, listOf(f("videoId", "Video ID", true))),
      spec(def, "youtube_search_videos", "Search videos", "Search YouTube videos by topic or keyword.", "GET", "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&q={{${'$'}json.query}}&maxResults=10", true, read, listOf(f("query", "Search Query", true))),
      spec(def, "youtube_list_playlists", "List channel playlists", "List playlists owned by the authenticated YouTube channel.", "GET", "https://www.googleapis.com/youtube/v3/playlists?part=snippet,contentDetails&mine=true&maxResults=20", true, read),
      spec(def, "youtube_list_comments", "List video comments", "Read recent top-level comments on a YouTube video.", "GET", "https://www.googleapis.com/youtube/v3/commentThreads?part=snippet&videoId={{${'$'}json.videoId}}&maxResults=20", true, read, listOf(f("videoId", "Video ID", true))),
      // Write (4)
      spec(def, "youtube_reply_comment", "Reply to comment", "Post a reply to a YouTube comment thread.", "POST", "https://www.googleapis.com/youtube/v3/comments?part=snippet", false, write, listOf(f("snippet", "Snippet JSON", true, "{\"parentId\":\"...\",\"textOriginal\":\"Thanks!\"}"))),
      spec(def, "youtube_post_comment", "Post video comment", "Publish a new top-level comment on a YouTube video.", "POST", "https://www.googleapis.com/youtube/v3/commentThreads?part=snippet", false, write, listOf(f("snippet", "Comment Thread JSON", true))),
      spec(def, "youtube_create_playlist", "Create playlist", "Create a new public, unlisted, or private YouTube playlist.", "POST", "https://www.googleapis.com/youtube/v3/playlists?part=snippet,status", false, write, listOf(f("snippet", "Snippet JSON", true, "{\"title\":\"Tutorials\"}"), f("status", "Status JSON", false, "{\"privacyStatus\":\"unlisted\"}"))),
      spec(def, "youtube_add_playlist_item", "Add video to playlist", "Insert a YouTube video into an existing playlist.", "POST", "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet", false, write, listOf(f("snippet", "Playlist Item JSON", true))),
    )
  }

  private fun metaGraphActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      // Read (4)
      spec(def, "meta_list_pages", "List managed pages", "List Facebook Pages and linked Instagram accounts you manage.", "GET", "https://graph.facebook.com/v20.0/me/accounts", true, scopes),
      spec(def, "meta_list_page_posts", "List page posts", "Fetch recent published posts from a Facebook Business Page.", "GET", "https://graph.facebook.com/v20.0/{{${'$'}json.pageId}}/posts?limit=15", true, scopes, listOf(f("pageId", "Page ID", true))),
      spec(def, "meta_post_insights", "Retrieve post analytics", "Fetch impressions and engagement insights for a page or IG post.", "GET", "https://graph.facebook.com/v20.0/{{${'$'}json.postId}}/insights?metric=post_impressions,post_engaged_users", true, scopes, listOf(f("postId", "Post ID", true))),
      spec(def, "meta_list_comments", "List post comments", "Read recent comments left on a Facebook or Instagram post.", "GET", "https://graph.facebook.com/v20.0/{{${'$'}json.postId}}/comments?limit=25", true, scopes, listOf(f("postId", "Post ID", true))),
      // Write (4)
      spec(def, "meta_publish_post", "Publish business post", "Publish a new text or link update to a Facebook Business Page.", "POST", "https://graph.facebook.com/v20.0/{{${'$'}json.pageId}}/feed", false, scopes, listOf(f("pageId", "Page ID", true), f("message", "Post Copy", true), f("link", "Optional URL", false))),
      spec(def, "meta_update_post", "Update page post", "Edit the caption message of an existing Facebook Page post.", "POST", "https://graph.facebook.com/v20.0/{{${'$'}json.postId}}", false, scopes, listOf(f("postId", "Post ID", true), f("message", "Updated Copy", true))),
      spec(def, "meta_reply_comment", "Reply to comment", "Reply to a comment on a Facebook Page or Instagram post.", "POST", "https://graph.facebook.com/v20.0/{{${'$'}json.commentId}}/comments", false, scopes, listOf(f("commentId", "Comment ID", true), f("message", "Reply Text", true))),
      spec(def, "meta_publish_ig_media", "Publish Instagram media", "Publish a previously created Instagram media container.", "POST", "https://graph.facebook.com/v20.0/{{${'$'}json.igUserId}}/media_publish", false, scopes, listOf(f("igUserId", "Instagram Account ID", true), f("creation_id", "Media Container ID", true))),
    )
  }

  private fun linkedInActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("r_organization_social")
    val write = listOf("w_organization_social", "r_organization_social")
    return listOf(
      // Read (4)
      spec(def, "linkedin_get_profile", "Get member profile", "Fetch the authenticated LinkedIn OpenID user profile.", "GET", "https://api.linkedin.com/v2/userinfo", true, read),
      spec(def, "linkedin_list_org_posts", "List organization posts", "Read recent posts authored by a LinkedIn company page URN.", "GET", "https://api.linkedin.com/v2/ugcPosts?q=authors&authors=List({{${'$'}json.authorUrn}})&count=15", true, read, listOf(f("authorUrn", "Organization URN", true, "urn:li:organization:12345"))),
      spec(def, "linkedin_share_stats", "Get share statistics", "Retrieve impressions, clicks, and engagement metrics for an organization.", "GET", "https://api.linkedin.com/v2/organizationalEntityShareStatistics?q=organizationalEntity&organizationalEntity={{${'$'}json.orgUrn}}", true, read, listOf(f("orgUrn", "Organization URN", true, "urn:li:organization:12345"))),
      spec(def, "linkedin_list_comments", "List post comments", "Read comments posted on a LinkedIn share or UGC post URN.", "GET", "https://api.linkedin.com/v2/socialActions/{{${'$'}json.postUrn}}/comments", true, read, listOf(f("postUrn", "Post URN", true, "urn:li:share:12345"))),
      // Write (3)
      spec(def, "linkedin_create_post", "Create company post", "Publish a new update to a LinkedIn profile or organization page.", "POST", "https://api.linkedin.com/v2/ugcPosts", false, write, listOf(f("author", "Author URN", true), f("lifecycleState", "Lifecycle State", true, "PUBLISHED"), f("specificContent", "Post Content JSON", true))),
      spec(def, "linkedin_comment_post", "Comment on post", "Add a comment to a LinkedIn share or post URN.", "POST", "https://api.linkedin.com/v2/socialActions/{{${'$'}json.postUrn}}/comments", false, write, listOf(f("postUrn", "Post URN", true), f("actor", "Actor URN", true), f("message", "Message JSON", true, "{\"text\":\"Great update!\"}"))),
      spec(def, "linkedin_delete_post", "Delete post", "Delete a published LinkedIn UGC post by its URN.", "DELETE", "https://api.linkedin.com/v2/ugcPosts/{{${'$'}json.postUrn}}", false, write, listOf(f("postUrn", "Post URN", true))),
    )
  }

  private fun xPlatformActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("tweet.read", "users.read")
    val write = listOf("tweet.read", "tweet.write", "users.read")
    return listOf(
      // Read (5)
      spec(def, "x_get_me", "Get authenticated user", "Fetch profile info and metrics for the connected X account.", "GET", "https://api.x.com/2/users/me?user.fields=public_metrics,description,username", true, read),
      spec(def, "x_lookup_user", "Lookup user by username", "Retrieve user ID, bio, and follower counts for an @handle.", "GET", "https://api.x.com/2/users/by/username/{{${'$'}json.username}}?user.fields=public_metrics,description", true, read, listOf(f("username", "Username", true, "Without @ prefix"))),
      spec(def, "x_fetch_mentions", "Fetch mentions", "Read recent posts mentioning a given X user ID.", "GET", "https://api.x.com/2/users/{{${'$'}json.userId}}/mentions?max_results=15", true, read, listOf(f("userId", "User ID", true))),
      spec(def, "x_list_user_posts", "List user posts", "Read recent posts published by a specific X user ID.", "GET", "https://api.x.com/2/users/{{${'$'}json.userId}}/tweets?max_results=15", true, read, listOf(f("userId", "User ID", true))),
      spec(def, "x_search_recent", "Search recent posts", "Search X posts from the last 7 days matching a query.", "GET", "https://api.x.com/2/tweets/search/recent?query={{${'$'}json.query}}&max_results=15", true, read, listOf(f("query", "Search Query", true, "e.g. #androiddev -is:retweet"))),
      // Write (4)
      spec(def, "x_create_post", "Create post", "Publish a new post on the authenticated X account.", "POST", "https://api.x.com/2/tweets", false, write, listOf(f("text", "Post Text", true, "Up to 280 characters"))),
      spec(def, "x_reply_post", "Reply to post", "Publish a reply linked to an existing X post ID.", "POST", "https://api.x.com/2/tweets", false, write, listOf(f("text", "Reply Text", true), f("reply", "Reply Target JSON", true, "{\"in_reply_to_tweet_id\":\"...\"}"))),
      spec(def, "x_like_post", "Like post", "Like a specific X post on behalf of the authenticated user.", "POST", "https://api.x.com/2/users/{{${'$'}json.userId}}/likes", false, write, listOf(f("userId", "User ID", true), f("tweet_id", "Post ID", true))),
      spec(def, "x_delete_post", "Delete post", "Delete a post published by the authenticated X user.", "DELETE", "https://api.x.com/2/tweets/{{${'$'}json.tweetId}}", false, write, listOf(f("tweetId", "Post ID", true))),
    )
  }

  private fun tikTokActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val read = listOf("user.info.stats")
    val write = listOf("video.upload", "user.info.stats")
    return listOf(
      // Read (4)
      spec(def, "tiktok_get_profile", "Get creator profile", "Fetch TikTok display name, bio, follower, and like counts.", "GET", "https://open.tiktokapis.com/v2/user/info/?fields=open_id,display_name,bio_description,follower_count,likes_count,video_count", true, read),
      spec(def, "tiktok_list_videos", "List creator videos", "List recent published videos for the connected TikTok creator.", "POST", "https://open.tiktokapis.com/v2/video/list/?fields=id,title,create_time,view_count,like_count,comment_count", true, read, listOf(f("max_count", "Max Count", false, "Default 10", "number"))),
      spec(def, "tiktok_video_metrics", "Fetch video metrics", "Query views, likes, comments, and shares for specific video IDs.", "POST", "https://open.tiktokapis.com/v2/video/query/?fields=id,title,view_count,like_count,comment_count,share_count", true, read, listOf(f("filters", "Filters JSON", true, "{\"video_ids\":[\"...\"]}"))),
      spec(def, "tiktok_publish_status", "Check publish status", "Check processing state of an uploaded TikTok post publish ID.", "POST", "https://open.tiktokapis.com/v2/post/publish/status/fetch/", true, read, listOf(f("publish_id", "Publish ID", true))),
      // Write (2)
      spec(def, "tiktok_init_video_draft", "Upload video draft", "Initialize a draft video upload in the TikTok creator inbox.", "POST", "https://open.tiktokapis.com/v2/post/publish/inbox/video/init/", false, write, listOf(f("source_info", "Source Info JSON", true))),
      spec(def, "tiktok_publish_photo", "Publish photo post", "Initialize a TikTok photo carousel post from verified HTTPS URLs.", "POST", "https://open.tiktokapis.com/v2/post/publish/content/init/", false, write, listOf(f("media_type", "Media Type", true, "PHOTO"), f("post_mode", "Post Mode", true, "MEDIA_UPLOAD"), f("source_info", "Source Info JSON", true))),
    )
  }

  private fun blueskyActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val scopes = def.requiredScopes
    return listOf(
      // Read (4)
      spec(def, "bsky_get_profile", "Get profile", "Fetch a Bluesky actor profile, bio, and follower statistics.", "GET", "https://bsky.social/xrpc/app.bsky.actor.getProfile?actor={{${'$'}json.actor}}", true, scopes, listOf(f("actor", "Handle or DID", true, "e.g. alice.bsky.social"))),
      spec(def, "bsky_get_timeline", "Get home timeline", "Fetch recent posts from the authenticated Bluesky following feed.", "GET", "https://bsky.social/xrpc/app.bsky.feed.getTimeline?limit=20", true, scopes),
      spec(def, "bsky_search_posts", "Search posts", "Search public Bluesky posts matching keywords or hashtags.", "GET", "https://bsky.social/xrpc/app.bsky.feed.searchPosts?q={{${'$'}json.q}}&limit=15", true, scopes, listOf(f("q", "Search Query", true))),
      spec(def, "bsky_list_notifications", "List notifications", "Fetch recent likes, reposts, follows, mentions, and replies.", "GET", "https://bsky.social/xrpc/app.bsky.notification.listNotifications?limit=20", true, scopes),
      // Write (4)
      spec(def, "bsky_create_post", "Create post", "Publish a new Bluesky post via AT Protocol createRecord.", "POST", "https://bsky.social/xrpc/com.atproto.repo.createRecord", false, scopes, listOf(f("repo", "Account DID or Handle", true), f("collection", "Collection", true, "app.bsky.feed.post"), f("record", "Post Record JSON", true))),
      spec(def, "bsky_reply_thread", "Reply to thread", "Publish a Bluesky reply referencing parent and root post URIs.", "POST", "https://bsky.social/xrpc/com.atproto.repo.createRecord", false, scopes, listOf(f("repo", "Account DID or Handle", true), f("collection", "Collection", true, "app.bsky.feed.post"), f("record", "Reply Record JSON", true))),
      spec(def, "bsky_like_post", "Like post", "Create a like record targeting a Bluesky post URI and CID.", "POST", "https://bsky.social/xrpc/com.atproto.repo.createRecord", false, scopes, listOf(f("repo", "Account DID or Handle", true), f("collection", "Collection", true, "app.bsky.feed.like"), f("record", "Like Record JSON", true))),
      spec(def, "bsky_repost", "Repost", "Create a repost record targeting a Bluesky post URI and CID.", "POST", "https://bsky.social/xrpc/com.atproto.repo.createRecord", false, scopes, listOf(f("repo", "Account DID or Handle", true), f("collection", "Collection", true, "app.bsky.feed.repost"), f("record", "Repost Record JSON", true))),
    )
  }

  private fun mastodonActions(def: IntegrationDefinition): List<RegisteredPluginActionSpec> {
    val host = f("instance", "Instance Host", true, "e.g. mastodon.social")
    val read = listOf("read:statuses")
    val write = listOf("write:statuses")
    return listOf(
      // Read (4)
      spec(def, "mastodon_verify_account", "Verify account credentials", "Fetch the authenticated Mastodon profile and follower stats.", "GET", "https://{{${'$'}json.instance}}/api/v1/accounts/verify_credentials", true, read, listOf(host)),
      spec(def, "mastodon_home_timeline", "Read home timeline", "Fetch recent statuses from your Mastodon home timeline.", "GET", "https://{{${'$'}json.instance}}/api/v1/timelines/home?limit=20", true, read, listOf(host)),
      spec(def, "mastodon_list_notifications", "List notifications", "Fetch recent Mastodon mentions, boosts, favourites, and follows.", "GET", "https://{{${'$'}json.instance}}/api/v1/notifications?limit=20", true, read, listOf(host)),
      spec(def, "mastodon_search", "Search statuses and accounts", "Search hashtags, accounts, and statuses on a Mastodon instance.", "GET", "https://{{${'$'}json.instance}}/api/v2/search?q={{${'$'}json.q}}&limit=10", true, read, listOf(host, f("q", "Search Query", true))),
      // Write (4)
      spec(def, "mastodon_post_status", "Post Status", "Publish a new status update to your Mastodon instance.", "POST", "https://{{${'$'}json.instance}}/api/v1/statuses", false, write, listOf(host, f("status", "Status Text", true), f("visibility", "Visibility", false, "public, unlisted, private, or direct"))),
      spec(def, "mastodon_reply_status", "Reply to status", "Reply directly to an existing Mastodon status ID.", "POST", "https://{{${'$'}json.instance}}/api/v1/statuses", false, write, listOf(host, f("in_reply_to_id", "Parent Status ID", true), f("status", "Reply Text", true))),
      spec(def, "mastodon_favourite_status", "Favourite status", "Favourite (like) a Mastodon status by ID.", "POST", "https://{{${'$'}json.instance}}/api/v1/statuses/{{${'$'}json.statusId}}/favourite", false, write, listOf(host, f("statusId", "Status ID", true))),
      spec(def, "mastodon_boost_status", "Boost status", "Reblog (boost) a Mastodon status to your followers.", "POST", "https://{{${'$'}json.instance}}/api/v1/statuses/{{${'$'}json.statusId}}/reblog", false, write, listOf(host, f("statusId", "Status ID", true))),
    )
  }
}
