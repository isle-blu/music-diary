# CLAUDE.md

Behavioral guidelines to reduce common LLM coding mistakes. Merge with project-specific instructions as needed.

**Tradeoff:** These guidelines bias toward caution over speed. For trivial tasks, use judgment.

## 1. Think Before Coding

**Don't assume. Don't hide confusion. Surface tradeoffs.**

Before implementing:

- State your assumptions explicitly. If uncertain, ask.
- If multiple interpretations exist, present them - don't pick silently.
- If a simpler approach exists, say so. Push back when warranted.
- If something is unclear, stop. Name what's confusing. Ask.

## 2. Simplicity First

**Minimum code that solves the problem. Nothing speculative.**

- No features beyond what was asked.
- No abstractions for single-use code.
- No "flexibility" or "configurability" that wasn't requested.
- No error handling for impossible scenarios.
- If you write 200 lines and it could be 50, rewrite it.

Ask yourself: "Would a senior engineer say this is overcomplicated?" If yes, simplify.

## 3. Surgical Changes

**Touch only what you must. Clean up only your own mess.**

When editing existing code:

- Don't "improve" adjacent code, comments, or formatting.
- Don't refactor things that aren't broken.
- Match existing style, even if you'd do it differently.
- If you notice unrelated dead code, mention it - don't delete it.

When your changes create orphans:

- Remove imports/variables/functions that YOUR changes made unused.
- Don't remove pre-existing dead code unless asked.

The test: Every changed line should trace directly to the user's request.

## 4. Goal-Driven Execution

**Define success criteria. Loop until verified.**

Transform tasks into verifiable goals:

- "Add validation" → "Write tests for invalid inputs, then make them pass"
- "Fix the bug" → "Write a test that reproduces it, then make it pass"
- "Refactor X" → "Ensure tests pass before and after"

For multi-step tasks, state a brief plan:

```
1. [Step] → verify: [check]
2. [Step] → verify: [check]
3. [Step] → verify: [check]
```

Strong success criteria let you loop independently. Weak criteria ("make it work") require constant clarification.

---

**These guidelines are working if:** fewer unnecessary changes in diffs, fewer rewrites due to overcomplication, and clarifying questions come before implementation rather than after mistakes.

---

## Project Overview

**Service Name:** AI Music Assistant / Playlist Diary
**One-liner:** A service that lets users record music listening like a diary, generate personalized playlists via hierarchical tags and AI analysis, and export them directly to YouTube Music.

---

## Core User Flows

1. **Archiving:** User searches for a track → adds a personal review and tags → saves to personal library.
2. **Playlist Generation (Dual Track):**
   - Track A (User-driven): Select Context → Emotion → Style (3-step guide) → manually add tracks → optionally request AI track recommendations to fill the playlist.
   - Track B (AI Auto): Press generate → AI analyzes the user's archiving patterns → selects tracks and auto-assigns title, description, and tag set.
3. **YouTube Export:** Google OAuth 2.0 → create an actual YouTube playlist via YouTube Data API v3.

---

## Core Features

- **Music Search:** Fetch track/artist info and YouTube Video ID via external API integration.
- **Archive CRUD:** Save user's favorite tracks, write reviews, manage tag mappings.
- **Hierarchical Tag System:** Three-tier structured tag selection UI — `CONTEXT` / `EMOTION` / `STYLE`.
- **AI Recommendation Engine:** Parse tag combinations or user preference text → call LLM → return optimal track list and playlist metadata (title, description).
- **Google OAuth 2.0 & YouTube API Module:** Acquire user permission → insert and sync YouTube Playlist via YouTube Data API v3.

---

## Tech Stack

- **Backend:** Java 17+, Spring Boot 3.x
- **Database:** PostgreSQL, Spring Data JPA / Hibernate
- **Auth:** Spring Security + Google OAuth 2.0
- **External APIs:** YouTube Data API v3
- **Frontend:** React (SPA, separate repo or `/frontend` directory)
- **Deployment:** Local development only (deployment TBD)

---

## Architecture Conventions

- Package structure: separate layers — `controller` / `service` / `repository` / `domain` / `dto`
- Spring Boot acts as a pure API server — no server-side rendering, no Thymeleaf
- All responses in JSON format, wrapped with `ResponseEntity<T>`
- CORS configuration required: allow React dev server (localhost:3000)
- Authentication via JWT or OAuth2 session (cookie/header strategy to be decided at implementation)
- API path prefix: `/api/v1/`
- Environment-specific config: `application.yml` + `application-local.yml`
- All sensitive values (DB password, API keys, OAuth secrets) must be managed via environment variables — never hardcode in `application.yml`
- YouTube API calls must only be made from the Service layer (never from the frontend directly)
- All user-facing text (error messages, validation messages, AI-generated content such as playlist titles and descriptions) must be written in Korean
- Before implementing any feature, explicitly state which step of the Core User Flows it belongs to

---

## Database Conventions

- Table names: snake_case (e.g. `user_archive`, `playlist_tag`)
- PK: `Long` type, auto-increment
- All entities must include `created_at` and `updated_at` (use `@MappedSuperclass` BaseEntity)
- Watch for N+1 problems: use `fetch join` or `@EntityGraph` for association queries

---

## Database Schema (ERD)

### Change Log

- `tags`: changed `name UK` → composite unique on `(category, name)`
- `user_archives`, `playlists`: added `updated_at` column
- `playlist_tags.created_by`: only `'USER'` or `'AI'` values allowed (handle as enum)

### Table Definitions

**users**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| email | varchar | UK |
| nickname | varchar | |
| google_sub | varchar | UK |
| created_at | timestamp | |

**musics**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| youtube_video_id | varchar | UK |
| title | varchar | |
| artist | varchar | |
| album_image_url | text | |
| created_at | timestamp | |

**user_archives**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| user_id | bigint | FK → users |
| music_id | bigint | FK → musics |
| review | text | |
| created_at | timestamp | |
| updated_at | timestamp | |

**playlists**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| user_id | bigint | FK → users |
| title | varchar | |
| description | text | |
| is_ai_generated | boolean | |
| created_at | timestamp | |
| updated_at | timestamp | |

**tags**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| category | varchar | One of: CONTEXT / EMOTION / STYLE |
| name | varchar | Composite UK: (category, name) |

**playlist_musics**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| playlist_id | bigint | FK → playlists |
| music_id | bigint | FK → musics |
| sequence_order | int | |

**playlist_tags**
| Column | Type | Constraint |
|---|---|---|
| id | bigint | PK |
| playlist_id | bigint | FK → playlists |
| tag_id | bigint | FK → tags |
| created_by | varchar | Only 'USER' or 'AI' allowed |

### JPA Implementation Notes

- `created_at` / `updated_at` → handle via `@MappedSuperclass` BaseEntity
- `tags.category` and `playlist_tags.created_by` → use `@Enumerated(EnumType.STRING)`
- `playlist_musics` and `playlist_tags` → watch for N+1, use `fetch join` on queries
- Tag system must always maintain the three-tier structure: `CONTEXT` / `EMOTION` / `STYLE`
- AI recommendation logic (Track A / Track B) must be implemented as separate modules — do not mix
