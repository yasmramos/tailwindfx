# TailwindFX - Issues for Contributors

This document contains curated issues for contributors at all levels.

## ✅ Resolved Issues (v0.1.0)

The following issues have been completed and merged into the main branch:

- ~~**1. Add Missing Cursor Utilities** - Implemented in v0.1.0~~
- ~~**2. Add User-Select Utilities** - Implemented in [Styles.java](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/style/Styles.java)~~
- ~~**3. Add Resize Utilities** - Implemented in v0.1.0~~
- ~~**4. Document TwAnimation Class** - [docs/TwAnimation.md](../docs/TwAnimation.md) created~~
- ~~**5. Add Unit Tests for ColorPalette** - [ColorPaletteTest.java](../tailwindfx-base/src/test/java/io/github/yasmramos/tailwindfx/color/ColorPaletteTest.java) added with 80%+ coverage~~
- ~~**6. Create Example Project** - [basic-app](../examples/basic-app) and [demo-app](../examples/demo-app) examples created~~
- ~~**7. Add Touch-Action Utilities** - Implemented in [Styles.java](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/style/Styles.java)~~
- ~~**8. Fix Typos in Documentation** - [README.md](../README.md) and [CONTRIBUTING.md](../CONTRIBUTING.md) reviewed~~
- ~~**9. Optimize JitCompiler Cache Performance** - LRU cache with ReadWriteLock implemented~~
- ~~**10. Add Container Queries Support** - ContainerQuery class implemented~~
- ~~**12. Implement Scroll-Snap Utilities** - Implemented in [Styles.java](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/style/Styles.java)~~
- ~~**14. Implement Columns Utilities** - Implemented in [Styles.java](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/style/Styles.java)~~

---

## 🟢 Good First Issues (Perfect for Newcomers)

Browse the [open, unclaimed good first issues](https://github.com/yasmramos/tailwindfx/issues?q=is%3Aissue%20is%3Aopen%20label%3A%22good%20first%20issue%22%20-label%3A%22in%20progress%22).

---

## 🟡 Medium Issues (Some Experience Required)

### [#13 Create CLI tool to scan and report unused CSS utilities](https://github.com/yasmramos/tailwindfx/issues/13)

**Labels:** `enhancement`, `help wanted`, `tooling`

Scan Java and FXML files and report which CSS utilities are unused.

### Completed work

- [#30 E-commerce demo](https://github.com/yasmramos/tailwindfx/issues/30) — Browse the [example application](../examples/ecommerce-demo/).
- [#32 Theme customization UI](https://github.com/yasmramos/tailwindfx/issues/32) — See the [theme customization panel](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/theme/ThemeCustomizationPanel.java).

---

## 🔴 Advanced Issues (Experienced Contributors)

### [#33 Develop IntelliJ IDEA Plugin](https://github.com/yasmramos/tailwindfx/issues/33)

**Labels:** `enhancement`, `advanced`, `plugin`, `ide`\
**Description:** Develop an IntelliJ plugin providing autocomplete, linting, and preview for TailwindFX utilities.\
**Skills:** IntelliJ Platform SDK, Java, CSS\
**Expected:** Autocomplete suggestions, real-time validation, color preview.

### [#34 Implement Hot-Reload Development Server](https://github.com/yasmramos/tailwindfx/issues/34)

**Labels:** `enhancement`, `advanced`, `devtools`, `hot-reload`\
**Description:** Implement a file watcher that automatically recompiles and applies CSS changes during development.\
**Files:** [TwInstall.java](../tailwindfx-base/src/main/java/io/github/yasmramos/tailwindfx/TwInstall.java) (stylesheet watch support)\
**Expected:** Sub-second reload on CSS file changes.

### [#35 Create Visual Builder Tool](https://github.com/yasmramos/tailwindfx/issues/35)

**Labels:** `enhancement`, `advanced`, `tooling`, `gui`\
**Description:** Create a drag-and-drop visual builder for designing JavaFX layouts with TailwindFX utilities.\
**Skills:** JavaFX, CSS, UI/UX\
**Expected:** Standalone application that exports Java/FXML code.

### [#36 Accessibility Improvements (WCAG 2.1 AA)](https://github.com/yasmramos/tailwindfx/issues/36)

**Labels:** `enhancement`, `advanced`, `accessibility`, `a11y`\
**Description:** Audit and improve accessibility support (ARIA labels, focus states, reduced motion).\
**Files:** Multiple - framework-wide\
**Expected:** WCAG 2.1 AA compliance checklist completed.

### [#37 Performance Benchmarking Suite](https://github.com/yasmramos/tailwindfx/issues/37)

**Labels:** `performance`, `advanced`, `tests`, `benchmark`\
**Description:** Create automated performance benchmarks comparing TailwindFX vs manual CSS styling.\
**Files:** [JMH benchmark module](../tailwindfx-benchmarks/) (build with Maven profile `-P benchmarks`)\
**Expected:** CI integration with performance regression detection.

---

## 📋 How to Claim an Issue

1. **Comment** on the issue expressing interest
2. **Wait** for maintainer to assign it to you
3. **Fork** the repository
4. **Create a branch** named `issue-<number>-<short-description>`
5. **Work** on the issue following our Contributing Guide
6. **Submit a Pull Request** referencing the issue number

## 🆘 Need Help?

- Check our [Contributing Guide](../CONTRIBUTING.md)
- Read the [Code of Conduct](../CODE_OF_CONDUCT.md)
- Ask questions in the issue comments
- Join our community discussions

## 🏷️ Label Legend

- `good first issue` - Perfect for newcomers
- `help wanted` - We need assistance with this
- `enhancement` - New feature or improvement
- `bug` - Something isn't working correctly
- `documentation` - Improvements to docs
- `performance` - Performance improvements
- `tests` - Test-related tasks
- `css` - CSS-related work
- `java` - Java code changes
- `example` - Example applications
