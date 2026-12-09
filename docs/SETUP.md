# Setup

You need keys for each service you want to back up. Everything is typed into the app once and stays on your phone.

## AniList
- Just your **username** (public lists need no key).
- Private entries: paste an access token (optional).

## MyAnimeList
1. https://myanimelist.net/apiconfig → **Create ID**, App Type: **other**.
2. Copy the **Client ID**, plus your MAL username.
3. The list must be public (MAL's API can't read private lists with just a Client ID).

## Trakt
1. https://trakt.tv/oauth/applications/new
2. Redirect URI: `urn:ietf:wg:oauth:2.0:oob`
3. Copy **Client ID** and **Client Secret** into the app, tap **Log in to Trakt**, enter the code shown.

## Google Drive
1. https://console.cloud.google.com → new project.
2. **APIs & Services → Library** → enable **Google Drive API**.
3. **OAuth consent screen** → External → fill the basics → add yourself as a test user.
4. **Important:** set Publishing status to **In production** (otherwise the login expires every 7 days). Only the non-sensitive `drive.file` scope is used, so no verification is required.
5. **Credentials → Create credentials → OAuth client ID → type: "TVs and Limited Input devices"**.
6. Copy **Client ID** and **Client secret** into the app, tap **Connect Google Drive**, enter the code shown.

The app can only see files/folders it created itself (`drive.file` scope).
