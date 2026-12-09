# Anime Backup

Android app that backs up your **AniList**, **MyAnimeList** and **Trakt** data to **Google Drive** as JSON.

- Setup (API keys, Google Cloud): see [`docs/SETUP.md`](docs/SETUP.md)
- Build: push to GitHub → Actions → **Build APK** → download the `AnimeBackup-debug-apk` artifact.

## Drive layout

```
Anime Backups/
└─ 2026-12-09_153012/
   ├─ AniList/       anilist_anime.json, anilist_manga.json
   ├─ MyAnimeList/   mal_anime.json, mal_manga.json
   └─ Trakt/         trakt_history.json, trakt_ratings.json, trakt_watchlist.json, ...
```

## Project layout

```
app/src/main/java/com/tokyo/animebackup/
├─ core/     network · model · storage · backup (orchestrator)
├─ data/     auth (Trakt, Google) · source (anilist, mal, trakt) · cloud (Drive)
└─ ui/       main (screen + view model)
```
