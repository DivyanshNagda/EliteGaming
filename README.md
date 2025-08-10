
<div align="center">

# 🎮 Elite — Android Game Booster

Boost game performance by dynamically applying custom screen resolution and DPI scaling. Elite is Shizuku-only: no root and no permanent ADB permissions needed. Start Shizuku, grant permission when prompted, and play.

</div>

---

## ✨ Features
- **Big FPS gains**: up to +80% in supported scenarios
- **Better battery life** with lower render cost
- **Lightweight**: install size under 5 MB
- **Clean, simple UI** that’s easy to navigate
- **Smart DPI scaling** to avoid tiny or oversized UI elements
- **Quick toggle** to restore stock DPI &sup1;
- **Aggressive LMK option** to prioritize RAM for gaming &sup1; | &sup2;
- **Kill non‑system apps before launch** [not advised] &sup1; | &sup2;

&sup1; Optional feature, disabled by default.  
&sup2; Requires Shizuku permission.


## 🚀 Setup (Shizuku)
1. Install the latest Elite build from the [Releases](releases).
2. Install Shizuku from the Play Store or the official site: `https://shizuku.rikka.app/`.
3. Start Shizuku (via root or via Wireless debugging per Shizuku’s instructions).
4. Launch Elite and tap “Grant via Shizuku” when prompted.
5. Enjoy!


## 🧭 Usage
- Open Elite, configure your preferred resolution and DPI.
- Optionally enable LMK and/or pre‑launch app kill (advanced users).
- Start your game from within Elite for best results.


## 🤝 Contributing
Before contributing, please check the [Issues](issues) and [Pull Requests](pulls) to avoid duplicates.

- For small fixes (docs, typos), open a PR directly.
- For larger changes, open an Issue first to discuss direction.

Development targets Android Studio Koala or newer, AGP 8.x, and Gradle 8.x (Java 17). Clone the repo and you’re ready to go.

**Contribution guidelines:**
- **Consistency first**: follow the existing code style
- **Stability**: changes must not introduce crashes
- **UI clarity**: when editing UI, keep it obvious and user‑proof


## 🗺️ Roadmap
- Improve UI smoothness via caching
- Multi‑thread `getGameApps` and `showAddPopup` for performance
- Per‑game custom resolution overrides
- Explore compatibility with Android 4.4 (subject to modern game support)


## 👤 Developer
**Divyansh Nagda** — Maintainer / Developer


## 🙌 Credits & Inspiration
- Inspired by work and community contributions from **Mathias Boulay**: [GitHub Profile](https://github.com/Mathias-Boulay)


## 📄 License
See the `LICENSE` file at the root of the repository.
