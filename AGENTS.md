# AI エージェント開発・引き継ぎガイド（AGENTS.md）

本ファイルは、別環境や別セッションの AI エージェントが本プロジェクトの開発・レビュー・ドキュメント更新を安全かつ一貫して引き継ぐための運用指示書です。

---

## 1. セッション開始時に必ず確認するファイル

作業を開始する前に、必ず以下の順序でプロジェクト状態を確認してください。

1. `README.md` — 課題要件および評価ポイント（全30項目）
2. `docs/work-log.md` — **現在の進捗、完了済み Issue、残作業時間、直近の引き継ぎ事項・次のアクション**
3. `docs/project-plan.md` — 全体計画、WBS（Issue #1〜#15）、32時間スケジュール、スコープ調整方針
4. `docs/adr/0001-tech-stack-selection.md` — 確定済み技術スタック・ライブラリ選定理由（ADR）
5. GitHub の最新状態（必要に応じて `gh issue list` / `gh pr list` / `git status`）

---

## 2. プロジェクト制約・方針

- **対象プラットフォーム**: Android / iOS / Web（Chrome 最新安定版・`wasmJs`）の3プラットフォーム
- **上限作業時間**: 最大 **32.0 時間**（実作業 28.0h + バッファ 4.0h）
- **対象優先度**: 優先度「高」「中」「低」すべてを目標とする（時間超過が見込まれる場合のみ `docs/project-plan.md` のトリアージ順に従い優先度「低」から縮小）
- **自動化方針**: コーディング、ボイラープレート生成、単体/UIテスト、Linter/CI設定、ドキュメント整備、GitHub Issue/PR作成など AI で自動化可能な工程は最大限自動化する
- **最新安定版原則**: IDE・SDK・言語・OSSライブラリは原則すべて最新安定版を使用する。やむを得ず非最新安定版を使う場合は、必ず理由を `README.md` と ADR に明記する

---

## 3. 採用技術スタック（概要）

詳細は `docs/adr/0001-tech-stack-selection.md` を参照してください。技術変更を行う場合は必ず新規 ADR を作成し理由を記録してください。

- **UI**: Kotlin Multiplatform + Compose Multiplatform (CMP)
- **Web Target**: Kotlin/Wasm (`wasmJs`)
- **HTTP / Serialization**: Ktor Client + `kotlinx.serialization`
- **Image Loading**: Coil 3 (Compose Multiplatform + Ktor Fetcher)
- **DI**: Koin (`koin-compose-viewmodel` 含む)
- **Navigation / Lifecycle**: `lifecycle-viewmodel-compose` + `BoxWithConstraints` / `AnimatedContent` / `PlatformBackHandler` による Adaptive List-Detail（`840.dp` 境界）
- **Build Variants / Config**: Android Flavors (`dev`/`prod`) + `BuildKonfig`
- **Code Quality**: `ktlint` + `detekt`
- **Testing**: `kotlin.test`, `kotlinx-coroutines-test`, Ktor `MockEngine`, 手動 Fake, `Turbine`, Compose Multiplatform UI Test (`runComposeUiTest`)
- **CI/CD**: GitHub Actions（Build / Lint / Test / AI PR Review / GitHub Pages デプロイ / APK Artifact）

---

## 4. 開発・Git 運用ルール

すべての実装作業は評価ポイント（Git / コード品質 / CI/CD）を満たすため、以下を厳守します。

1. **Issue 駆動開発**: 必ず対応する GitHub Issue を起点に作業する
2. **ブランチ命名規則**: `feature/#<issue番号>-<簡潔な英語スラッグ>`（例: `feature/#1-project-setup`）、修正系は `fix/#<issue番号>-<slug>`、ドキュメント系は `docs/#<issue番号>-<slug>`
3. **コミット粒度**: 論理的な変更単位ごとに小さくコミットし、Conventional Commits 形式（`feat:`, `fix:`, `test:`, `chore:`, `docs:`, `ci:`, `refactor:`）を使用する
4. **ローカル検証**: PR 作成前に可能な範囲で ktlint / detekt / ビルド / テストを実行しパスさせる
5. **PR 運用**: Issue 番号をリンク（`Closes #<番号>`）し、変更概要・確認内容・スクリーンショット（UI変更時）を記載する
6. **ローカル Antigravity PR レビュー**: PR 作成後・マージ前に `.agents/skills/pr-review/SKILL.md` に従い、独立した read-only Reviewer サブエージェントでコードレビューを実行し、`gh pr comment` で PR に記録する（`[Critical]` / `[Major]` 指摘は修正後にマージ）
7. **リモート CI 完了確認ゲート（マージ前必須）**: PR をマージする前に、必ず GitHub Actions 上の全必須 CI チェック（Lint / Android & Web Build & Unit Test / iOS Build & Test）がグリーン（`pass`）で完了するのを待ってからマージする（`gh pr checks <PR番号>` / `gh pr checks <PR番号> --watch` で確認）
8. **仕様・設計判断の記録**: 重要な設計判断（例：GitHub Search API の `watchers_count` 仕様対応など）は KDoc および `docs/adr/` に残す

---

## 5. 環境前提・既知の注意点

- **Git リモート**: `https://github.com/yamatotakeru/kmp-engineer-codecheck.git`
- **GitHub CLI (`gh`)**: 導入・認証済みの環境では `gh issue` / `gh pr` / `gh label` を活用できる（未認証の別環境では `gh auth login` をユーザーに案内すること）
- **iOS ビルド前提**: macOS 上で `xcodebuild` が CommandLineTools を参照している場合は、ユーザーに `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer` の実行を依頼する
- **GitHub Search API の仕様注意点**: `GET /search/repositories` の `watchers_count` は GitHub API 仕様上 `stargazers_count` と同値が返却される。詳細画面で正確な Watcher 数を表示する場合は `GET /repos/{owner}/{repo}` の `subscribers_count` を取得する設計とする（実装方針は Issue #5 / #10 で確定・明記する）

---

## 6. 作業終了時の引き継ぎプロトコル（必須）

各セッション・各タスク終了時は、別環境の AI および第三者レビュアーが現状を即座に把握できるよう、**必ず `docs/work-log.md` を更新**してください。

- [ ] 「現在のステータス」テーブル（現在フェーズ、完了済み、次のアクション、ブロッカー）を更新したか
- [ ] 「進捗・実績工数トラッカー」の該当 Issue のステータス・実績時間・Issue/PR URL を更新したか
- [ ] 「セッション記録」に実施内容・判断事項・残課題を追記したか
- [ ] AI 活用で工夫したプロンプトや自動化手法があれば「AI活用・工夫ログ」に追記したか（`README.md` 加点評価用）
