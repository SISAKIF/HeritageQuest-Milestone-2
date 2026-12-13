# Android acceptance matrix — record actual observed results

All rows below are **pending device verification** unless documented separately. Use a dedicated test account, not real passwords in videos.

| Feature / case | Expected behavior | Observed result |
|---|---|---|
| Cold start with Firebase | Login screen and guest access | Pending |
| Registration valid email/password | New account appears in Firebase; home shown | Pending |
| Duplicate email, invalid email, password mismatch | Safe error, no duplicate account | Pending |
| Login valid / invalid credentials | Correct account opens; invalid rejected | Pending |
| Sign out and relaunch | Sign-in required; guest catalog separated | Pending |
| Password reset | Request handled without exposing other users | Pending |
| Category browsing | Correct filtered artifacts; empty state | Pending |
| Artifact detail | Correct image/history/source/license | Pending |
| Pinch and buttons | Zoom in/out/reset bounded 1–4× | Pending |
| Search | Name/category, case insensitive, no matches | Pending |
| Bookmark add/remove | Persists after restart; account isolated | Pending |
| Audio guide | English TTS speaks; Stop/navigation stops; unavailable voice handled | Pending |
| Quiz | Require selected answer; correct feedback; score computed | Pending |
| Learning progress | History, accuracy; restart retains account history | Pending |
| Normal user admin attempt | No admin UI; backend write denied | Pending |
| Admin add/update | Server confirms valid metadata; another user sees it after sync | Pending |
| Invalid admin fields / self-promotion | Denied by rules | Pending |
| Street View no key | Clear configuration message, no crash | Pending |
| Street View valid indoor panorama ID | Verified indoor image, drag/zoom/navigation | Pending |
| Invalid panorama / offline network | Meaningful unavailable/timeout message; return safely | Pending |
| Offline catalog | Bundled artifacts work; no false online claims | Pending |
| Optional offline panoramic tour | Assets load; rotate/zoom/viewpoint buttons; accurate attribution | Pending |
| Back/rotate/background/resume | No crash; route state may reset to home on rotation; Street View lifecycle handled | Pending |
| Large image / repeated search | No crash; monitor memory and responsiveness in Android Studio profiler | Pending |
| Accessibility | TalkBack, font size, controls, list alternative | Pending |

Record device model, Android version, build commit, actual result, and screenshots or logs for failures. Re-test after fixes. Milestone 2 minimum: real registration, login, and 2–3 additional features (recommend category browsing, artifact detail with image, search/bookmarks). Final: all original ten feature groups plus proposed 360° viewing, subject to approval and coverage.

## Additional device-only mode checks (all pending on Android)
| Action | Expected result | Status |
|---|---|---|
| Fresh installation without Firebase | Local demo login/register shown | Pending |
| Register first account | Local admin available; no cloud identity | Pending |
| Sign out and register second account | No admin menu; separate bookmarks/progress | Pending |
| Wrong password, then correct password | Wrong password rejected; correct one restores account | Pending |
| Restart app | Local session persists | Pending |
| First account adds/updates artifact | Edit survives app restart; no network needed | Pending |
| Maps screen without key | External Maps option available; do not assume indoor coverage | Pending |
