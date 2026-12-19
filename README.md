# Veil Browser

An Android browser starter project for Android 8.0 (API 26) and newer.

## Current features
- DuckDuckGo as the default search engine
- Address/search bar and basic navigation controls
- Dark interface with a theme toggle
- Third-party cookies disabled
- File and content access disabled in WebView
- Mixed HTTP content blocked and Safe Browsing enabled
- Clear browsing data button
- GitHub Actions workflow to build a debug APK

## Build
The GitHub Actions workflow runs on pushes to `main` or can be started manually from the Actions tab. When it completes, download the `Veil-Browser-debug` artifact.

## Privacy status
This is an early WebView-based starter, not yet a hardened maximum-privacy browser. It currently uses a shared WebView profile and does not yet include session-only storage, tracker blocking, encrypted DNS, anti-fingerprinting protections, or independent security testing. The theme control currently changes the browser interface, not every website's appearance.

Do not treat this starter as a substitute for a security-audited browser.
