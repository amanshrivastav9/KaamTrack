# KaamTrack — Smart Persistent To-Do, Follow-Up Reminders & Home Screen Widget (Android)

**KaamTrack** ek modern Android To-Do app hai (**Kotlin + Jetpack Compose + Material 3**) jiska UI **Hinglish** me hai.

## All Features (v2.0)

1. **Multi-Day Persistent Tasks (`Purane` Tasks)** — Deadline nikalne ke baad incomplete tasks reset nahi hote; `"2 din purana"` badge ke saath save rehte hain jab tak aap khud Done na karo.
2. **Task Categories** — Color-coded categories (`Kaam`, `Personal`, `Paisa / Bills`, `Health`, `Padhai`, `Ghar`, `Shopping`) with category filter chips aur widget emojis.
3. **Time Reminders + Progress Follow-Ups (`"Kitna kaam hua?"`)** — Deadline reminders + repeat follow-ups (`1h`, `2h`, `4h`, `Roz`) with notification actions (**`+25%`**, **`Ho Gaya`**, **`1h Baad`**).
4. **Daily Morning Summary Time** — Customizable time (default `8:30 AM`) par daily digest notification (`X purane • Y aaj due • Z zaroori`).
5. **Quiet Hours (Raat ko silent)** — Default `10:30 PM – 7:30 AM` ke beech follow-ups automatically subah shift ho jate hain.
6. **Recurring / Repeat Tasks** — `Ek baar`, `Roz`, `Mon–Fri`, `Har Hafte`, `Har Mahine`. Complete karte hi agla cycle auto-create hota hai!
7. **Focus Mode (Top 3 Urgent Kaam) + Pomodoro Focus Timer** — Smart urgency score se Top 3 kaam highlight hote hain; Follow-Up sheet me built-in `10m / 25m / 45m` focus timer hai jo minutes auto-log karta hai.
8. **Streak, Insights & Category Breakdown** — Current daily streak, completed total, on-time %, focus minutes, aur category progress bars.
9. **Offline JSON Backup & Restore** — Saare tasks, subtasks, aur follow-up logs share/export ya paste karke restore karo (zero cloud required).
10. **Asli Phone Home Screen Quick-Access Widget** — Resizable 4×3 dark/light adaptive widget with live scrollable list, category emojis, repeat badge, `+ Add`, `+25%`, `✓ Done`, aur `Refresh`.

## Phone me Download / Install Kaise Karein

### Option 1: GitHub Actions se Direct APK Banao (No Android Studio needed!)
1. `KaamTrack` folder ko ek GitHub repository me upload/push karo.
2. Repo me **`.github/workflows/build-apk.yml`** already included hai — push hote hi GitHub automatically **`app-debug.apk`** build karega!
3. Phone me GitHub open karo → **Actions** tab → latest run → **Artifacts** → **`KaamTrack-debug-apk`** download karke install karo.

### Option 2: Android Studio / Local Build
```bash
gradle testDebugUnitTest assembleDebug
```
APK location: `app/build/outputs/apk/debug/app-debug.apk`
