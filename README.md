# GitHub Repository Search — KMP + Compose Multiplatform

[![CI](https://github.com/yamatotakeru/kmp-engineer-codecheck/actions/workflows/ci.yml/badge.svg)](https://github.com/yamatotakeru/kmp-engineer-codecheck/actions/workflows/ci.yml)
[![Deploy Staging](https://github.com/yamatotakeru/kmp-engineer-codecheck/actions/workflows/deploy.yml/badge.svg)](https://github.com/yamatotakeru/kmp-engineer-codecheck/actions/workflows/deploy.yml)

ゆめみ KMP エンジニアコードチェック課題として、**Android / iOS / Web（Chrome・Kotlin/Wasm）の 3 プラットフォーム**で動作する GitHub リポジトリ検索アプリを **Kotlin Multiplatform + Compose Multiplatform** で実装しました。

> **ライブデモ & 成果物**
> - **Web アプリ（GitHub Pages / Kotlin/Wasm）**: https://yamatotakeru.github.io/kmp-engineer-codecheck/
> - **Android Debug APK（`prodDebug` / `devDebug`）**: [GitHub Actions Deploy Staging Artifacts](https://github.com/yamatotakeru/kmp-engineer-codecheck/actions/workflows/deploy.yml)
> - **設計・計画・実績記録**: [全体計画・WBS](docs/project-plan.md) / [技術選定 ADR](docs/adr/0001-tech-stack-selection.md) / [作業ログ・AI引き継ぎ記録](docs/work-log.md) / [AI 運用ガイド](AGENTS.md)

---

## 1. 主な機能と UX

| 機能 | 内容 |
|---|---|
| **リポジトリ検索** | GitHub REST API (`GET /search/repositories`) によるキーワード検索。入力クリア・検索確定（IME Search / Done / Web `Enter` キー）、空白クエリ抑止、高速連続検索時の自動キャンセル＆世代カウンタによる競合（Stale レスポンス）防止を実装。 |
| **リポジトリ詳細（必須7項目）** | **リポジトリ名・オーナーアイコン（Coil 3）・プロジェクト言語・Star 数・Watcher 数・Fork 数・Open Issues 数**を表示。数値は KMP 共通の3桁カンマ区切りで視認性を確保。 |
| **正確な Watcher 数補完** | GitHub Search API の `watchers_count` は仕様上 `stargazers_count` と同値になるため、一覧データを即時表示しつつバックグラウンドで `GET /repos/{owner}/{repo}` の `subscribers_count` を取得して正確な Watcher 数へ更新。失敗時も画面を壊さず原因別メッセージ＋再試行バナーでフォールバック。 |
| **Adaptive List-Detail** | Material 3 Expanded ブレークポイント（`840.dp`）を境界に、スマホ縦では 1 ペイン遷移（Android システムバック・Web `Escape` キー対応）、タブレット／デスクトップ Web では 2 ペイン同時表示へ自動切替。画面回転・ウィンドウリサイズ・戻る遷移でも検索結果・スクロール位置・選択状態を維持。 |
| **Material 3 Theme & ダークモード** | システム追従 / ライト / ダークの 3 モード切替（`rememberSaveable` で回転時も保持）。Android（`SystemBarStyle`）および iOS（SwiftUI `.preferredColorScheme` + `.ignoresSafeArea()`）のステータスバー色まで動的同期。 |
| **多言語対応（日本語 / 英語）** | Compose Multiplatform Resources (`values/`・`values-ja/`) により OS / ブラウザロケールに応じて自動切替。 |
| **エラーハンドリング** | ネットワーク不通、タイムアウト、GitHub Rate Limit（`Retry-After` 秒数案内付き）、HTTP エラー、シリアライズ異常を型安全な `AppError` へ正規化し、日本語/英語の分かりやすい文言と再試行導線を提供。`wasmJs` の Ktor `Js` エンジン固有の `kotlin.Error("Fail to fetch")` も安全に捕捉。 |
| **マイクロインタラクション & アクセシビリティ** | Draw フェーズ描画のゼロ再コンポジション・シマーローディング、カード押下スケールアニメーション、RTL 対応スライド遷移、TalkBack / VoiceOver 向けセマンティクス＆`LiveRegionMode.Polite`、Web の `prefers-reduced-motion` 対応ローディングスプラッシュ。 |

---

## 2. アーキテクチャ & マルチモジュール構成

Clean Architecture と **Unidirectional Data Flow (UDF)** に基づき、責務・依存方向を明確に分離した **8 Gradle モジュール + iOS アプリプロジェクト**構成を採用しています。

```mermaid
flowchart TD
    androidApp[":androidApp<br/>(Android Application / dev & prod Flavors)"]
    iosApp["iosApp<br/>(SwiftUI Host / Xcode Project)"]
    composeApp[":composeApp<br/>(CMP Root / Adaptive List-Detail / DI Init / Web WasmJs)"]

    search[":feature:search<br/>(SearchViewModel / SearchScreen)"]
    detail[":feature:detail<br/>(DetailViewModel / DetailScreen / Coil 3)"]

    data[":core:data<br/>(GitHubRepoRepository / Mapper)"]
    design[":core:designsystem<br/>(Material 3 Theme / Strings EN+JA / Components)"]
    network[":core:network<br/>(Ktor Client / BuildKonfig / ErrorMapper)"]
    model[":core:model<br/>(GitHubRepository / SearchResult / AppError)"]

    androidApp --> composeApp
    iosApp --> composeApp
    composeApp --> search
    composeApp --> detail
    composeApp --> data
    composeApp --> design
    composeApp --> network
    composeApp --> model

    search --> data
    search --> design
    search --> model

    detail --> data
    detail --> design
    detail --> model

    data --> network
    data --> model
    design --> model
    network --> model
```

### データフロー（検索〜詳細補完）

```mermaid
sequenceDiagram
    actor User
    participant UI as Adaptive UI (Search / Detail)
    participant SVM as SearchViewModel
    participant DVM as DetailViewModel
    participant Repo as DefaultGitHubRepoRepository
    participant API as KtorGitHubApiClient

    User->>UI: キーワード入力・検索実行
    UI->>SVM: onSearch()
    SVM->>Repo: searchRepositories(query)
    Repo->>API: GET /search/repositories
    API-->>Repo: GitHubSearchResponseDto
    Repo-->>SVM: AppResult.Success(SearchResult)
    SVM-->>UI: SearchContent.Success(items)

    User->>UI: リポジトリをタップ
    UI->>DVM: selectRepository(item)
    DVM-->>UI: 検索時データで即時表示 (isRefreshingDetail = true)
    DVM->>Repo: getRepositoryDetail(owner, name)
    Repo->>API: GET /repos/{owner}/{repo}
    alt 補完成功
        API-->>Repo: GitHubRepositoryDto (subscribers_count)
        Repo-->>DVM: AppResult.Success(enrichedRepo)
        DVM-->>UI: 正確な Watcher 数へシームレス更新
    else 補完失敗（オフライン・レート制限等）
        API-->>Repo: Exception / Error
        Repo-->>DVM: AppResult.Failure(AppError)
        DVM-->>UI: 検索時データを維持しつつ原因別バナー＋再試行表示
    end
```

---

## 3. 開発環境・技術スタック（最新安定版）

本プロジェクトの IDE・SDK・言語・OSS ライブラリは**すべて最新安定版**を採用しています（非最新安定版の例外はありません）。競合ライブラリとの詳細な比較・選定理由は [docs/adr/0001-tech-stack-selection.md](docs/adr/0001-tech-stack-selection.md) を参照してください。

| カテゴリ | 採用技術 / ライブラリ | バージョン |
|---|---|---|
| ビルドツール | Gradle / Android Gradle Plugin (AGP) | `9.9.4` / `9.5.3` |
| 言語 / UI | Kotlin / Compose Multiplatform (CMP) | `2.5.0` / `1.13.0` |
| プラットフォーム SDK | Android `compileSdk` / `targetSdk` / `minSdk`・JDK・Xcode | `37.2` / `37` / `24`・JDK `21`・Xcode `27.3` |
| Web ターゲット | Kotlin/Wasm (`wasmJs`) | Chrome 最新安定版対応 |
| HTTP / シリアライズ | Ktor Client (`okhttp` / `darwin` / `js`) + `kotlinx.serialization` | `3.6.3` / `1.13.0` |
| 画像読み込み | Coil 3 (`coil-compose` + `coil-network-ktor3`) | `3.7.0` |
| DI | Koin (`koin-core`, `koin-android`, `koin-compose`, `koin-compose-viewmodel`) | `4.2.2` |
| Lifecycle / Coroutines | `lifecycle-viewmodel-compose` / `kotlinx.coroutines` | `2.11.0` / `1.11.0` |
| Build Variant / Config | Android Product Flavors (`dev` / `prod`) + BuildKonfig | `0.25.0` |
| Linter / Formatter | `ktlint-gradle` (`ktlint` CLI) + `detekt` | `15.0.1` (`1.8.0`) / `1.23.8` |
| テスト | `kotlin.test`, `kotlinx-coroutines-test`, Ktor `MockEngine`, `Turbine`, Compose Multiplatform UI Test (`v2.runComposeUiTest`) | `2.5.0` / `1.11.0` / `3.6.3` / `1.2.1` / `1.13.0` |

---

## 4. ビルド・実行・テスト手順

### 前提環境
- JDK 21
- Android SDK Platform 37（`minorApiLevel = 2`）
- macOS + Xcode 27.3（iOS ビルドおよび iOS Simulator テスト実行時）

### 任意の GitHub API トークン設定（レート制限緩和・任意）
GitHub REST API は未認証でも動作します（60 req/h）が、検証時にレート制限を緩和したい場合は環境変数 `GITHUB_TOKEN` または `.gitignore` 対象の `local.properties` に以下を設定できます：

```properties
github.token=ghp_xxxxxxxxxxxxxxxxxxxx
```

> **セキュリティ配慮**: `supportsEmbeddedApiToken`（`wasmJs` では `false`）によりブラウザ通信からの `Authorization` ヘッダ送信を無効化しており、GitHub Actions の `deploy.yml` では `GITHUB_TOKEN` を渡さずにビルドすることで公開 Web バンドルへトークンを含めない運用としています（ローカル環境で公開用 `wasmJsBrowserDistribution` をビルドする際は、`GITHUB_TOKEN` および `local.properties` の `github.token` を未設定にしてください）。また、Coil 3 画像取得用 `HttpClient` は GitHub API 用 `HttpClient` と分離しており、外部画像ホストへのトークン漏洩と Web CORS プリフライトを防止しています。

### 各プラットフォームの実行コマンド

```bash
# Android（prod フレーバー / 実機・エミュレータへインストール）
./gradlew :androidApp:installProdDebug

# Android（dev フレーバー：HTTP ログ有効・トップバーに DEV バッジ表示）
./gradlew :androidApp:installDevDebug -Pbuildkonfig.flavor=dev

# Web（Kotlin/Wasm・Chrome 開発サーバー起動 → http://localhost:8080）
./gradlew :composeApp:wasmJsBrowserDevelopmentRun

# Web（本番静的バンドル生成 → composeApp/build/dist/wasmJs/productionExecutable/）
./gradlew :composeApp:wasmJsBrowserDistribution

# iOS（Xcode で iosApp/iosApp.xcodeproj を開いて Run、または CLI で Simulator ビルド）
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build
```

### Lint・静的解析・テスト実行

```bash
# フォーマット自動整形
./gradlew ktlintFormat

# Lint & 静的解析（ktlint + detekt）
./gradlew ktlintCheck detekt

# KMP 単体テスト（Android Host JVM）
./gradlew testAndroidHostTest

# iOS Simulator Arm64 単体テスト ＋ Compose Multiplatform UI テスト（v2.runComposeUiTest）
./gradlew :core:model:iosSimulatorArm64Test :core:network:iosSimulatorArm64Test :core:data:iosSimulatorArm64Test :feature:search:iosSimulatorArm64Test :feature:detail:iosSimulatorArm64Test :composeApp:iosSimulatorArm64Test

# Web（Headless Chrome）WasmJs テスト
./gradlew :core:model:wasmJsBrowserTest
```

---

## 5. 評価ポイント（全 30 項目）対応チェックリスト

優先度「高」「中」「低」の全 30 項目すべてに対応しています。

| # | 評価ポイント | カテゴリ | 優先度 | 対応内容・証跡 |
|---:|---|---|---|---|
| 1 | README の充実 | ドキュメンテーション | 高 | 本 README（概要・デモ URL・Mermaid 図・手順・ADR・全30項目対応表・AI 活用記録） |
| 2 | 適切なコメント | ドキュメンテーション | 高 | 全モジュールの公開クラス・インターフェース・設計意図（`watchers_count` 仕様等）に KDoc 記載 |
| 3 | GitHub の PR 機能等の利用 | Git | 中 | 全 16 Issue（#1〜#15, #33）・ラベル・マイルストーン・全 PR（#16〜#32, #34）による Issue 駆動開発 |
| 4 | 適切な gitignore の設定 | Git | 高 | [`.gitignore`](.gitignore) に Gradle / Android / Xcode / Kotlin-JS-Wasm / `local.properties` / IDE 除外設定 |
| 5 | 適切なコミット粒度 | Git | 高 | 論理変更単位での分割コミット + Conventional Commits (`feat:`, `fix:`, `test:`, `ci:`, `docs:`) |
| 6 | 適切なブランチ運用 | Git | 高 | `feature/#<issue>-<slug>` 運用、PR レビュー＆CI 確認後のマージ＆ブランチ削除 |
| 7 | 簡潔性 | コード品質 | 中 | 不要依存の除去（`navigation-compose` 等）、ステートレス Composable 分割 |
| 8 | 可読性 | コード品質 | 高 | 明確な命名・UDF 状態表現（`SearchContent`, `AppResult`, `AppError`）・統一スタイル |
| 9 | 安全性 | コード品質 | 高 | Null 安全・世代カウンタによる競合防止・`CancellationException` 再送出・WasmJs `Error` 捕捉・秘密情報非混入 |
| 10 | 保守性 | コード品質 | 中 | ADR による設計根拠記録・マルチモジュール依存境界・手動 Fake による疎結合設計 |
| 11 | Kotlin の言語機能の適切な活用 | コード品質 | 中 | `sealed interface`, `@JvmInline value class`, `expect/actual`, `StateFlow`, 拡張関数・構造化並行性 |
| 12 | DI | アーキテクチャ | 高 | Koin（モジュール分割＋3PF 初期化＋テスト差し替え検証 `AppDiTest`＋`onClose { it?.close() }`） |
| 13 | マルチモジュール | アーキテクチャ | 中 | 8 Gradle モジュール（`:androidApp`, `:composeApp`, `:core:*`×4, `:feature:*`×2） |
| 14 | Unit テスト | アーキテクチャ | 中 | Network / Mapper / Repository / SearchViewModel / DetailViewModel / DI 全層の `commonTest` |
| 15 | UI テスト | アーキテクチャ | 低 | [`ComposeUiFlowTest.kt`](composeApp/src/iosTest/kotlin/jp/co/yumemi/codecheck/composeapp/ComposeUiFlowTest.kt)（1ペイン7項目・2ペイン・テーマ切替・エラーリトライ） |
| 16 | エラー発生時の処理 | UI/UX | 高 | `AppError` 6分類＋ローカライズ案内（Rate Limit 秒数含む）＋リトライ＋詳細補完フォールバック |
| 17 | 画面回転・様々な画面サイズ対応 | UI/UX | 中 | `840.dp` Adaptive 1/2 ペイン、回転・リサイズ時の検索/スクロール維持、横画面スクロール対応 |
| 18 | Theme の適切な利用 | UI/UX | 高 | `:core:designsystem` に Material 3 `ColorScheme` / `Typography` / `Shapes` を定義し統一適用 |
| 19 | ダークモードの対応 | UI/UX | 高 | システム追従 / ライト / ダーク手動切替＋Android / iOS ステータスバー色動的同期＋Web スプラッシュ対応 |
| 20 | 多言語対応 | UI/UX | 低 | 日本語（`values-ja/strings.xml`）・英語（`values/strings.xml`）全 UI 文言対応 |
| 21 | マイクロインタラクション | UI/UX | 低 | Draw フェーズシマー、カード押下スケール、`AnimatedContent` RTL 対応スライド、テーマアイコン遷移 |
| 22 | 3つ以上のプラットフォーム | UI/UX | 低 | **Android / iOS / Web（Chrome・Kotlin/Wasm）**の 3 プラットフォーム対応 |
| 23 | ビルド（CI） | CI/CD | 高 | [`.github/workflows/ci.yml`](.github/workflows/ci.yml) で Android (dev/prod)・Web (WasmJs)・iOS Framework を自動ビルド |
| 24 | テストの CI チェック導入 | CI/CD | 中 | `ci.yml` で `testAndroidHostTest` および `iosSimulatorArm64Test`（Unit + Compose UI）を自動実行 |
| 25 | Lint の CI チェック導入 | CI/CD | 中 | `ci.yml` の `lint` ジョブで `ktlintCheck` + `detekt` を全 PR 強制チェック |
| 26 | フォーマット | コード品質 | 高 | `ktlint-gradle` (`15.0.1` / CLI `1.8.0`) + `.editorconfig` |
| 27 | Linter 導入 | コード品質 | 中 | `detekt` (`1.23.8`) + [`config/detekt/detekt.yml`](config/detekt/detekt.yml)（`maxIssues: 0`・テスト含む） |
| 28 | AI レビュー | CI/CD | 中 | GitHub Actions [`.github/workflows/ai-pr-review.yml`](.github/workflows/ai-pr-review.yml) ＋ ローカル Antigravity 独立 Reviewer スキル |
| 29 | 仮のデプロイ環境 | CI/CD | 低 | [`.github/workflows/deploy.yml`](.github/workflows/deploy.yml) で GitHub Pages 自動公開＋Android `prod`/`dev` APK Artifact 配布 |
| 30 | Build Variant | アーキテクチャ | 低 | Android `dev` / `prod` Product Flavors ＋ `BuildKonfig`（`APP_ENV`, ログ切替, `DEV` バッジ表示） |

---

## 6. アピールポイント・AI 活用の工夫

本プロジェクトでは、AI（Google Antigravity / Android Studio AI エージェント）を単なるコード補完ではなく、**計画・設計・実装・独立コードレビュー・検証・引き継ぎまで一貫する開発パートナー**として活用し、上限 32.0 時間に対して **実作業 10.75 時間** で全 30 項目を完遂しました。

1. **再利用可能なローカル Antigravity PR レビュースキル（[`.agents/skills/pr-review/SKILL.md`](.agents/skills/pr-review/SKILL.md)）と実バグ検出実績**
   - 実装担当エージェント自身のバイアスを排除するため、**全機能 PR（#22〜#32, #34）で独立コンテキストの read-only Reviewer サブエージェントを起動**し、`[Critical]` / `[Major]` ゲート付きレビューを実行・`gh pr comment` で GitHub PR に証跡を記録してからマージしました。
   - 実際に以下の実務レベルの不具合をマージ前に事前検出し解消しています：
     - **PR #22**: `wasmJs` の Ktor `Js` エンジンがオフライン／CORS 失敗時に `Exception` ではなく `kotlin.Error("Fail to fetch")` を送出するクラッシュ、および `HttpClient(engine)` の `manageEngine = false` エンジンリーク。
     - **PR #23**: Kotlin/Native の ObjC エクスポート規則により `initKoinIos` が Swift 側で `doInitKoinIos` に変換されるビルドエラー。
     - **PR #25**: `ShimmerEffect` の毎フレーム再コンポジション負荷を Draw フェーズ描画（`drawBehind`）へ改善。
     - **PR #28**: Compact 戻る遷移時の `LazyListState` スクロール位置リセット・詳細画面の空プレースホルダフラッシュ、および iOS セーフエリアのテーマ色不整合。
     - **PR #31**: Web `index.html` の `defer` 欠落・DOM Ready レースコンディション（`ComposeViewport` のアトミックな子要素クリア仕様を活用した構成へ改善）。
2. **別環境・第三者でも即座に把握・引き継ぎ可能なドキュメンテーション設計**
   - [`AGENTS.md`](AGENTS.md)（セッション開始手順・制約・Git 運用ルール）、[`docs/project-plan.md`](docs/project-plan.md)（WBS・トリアージ方針）、[`docs/adr/0001-tech-stack-selection.md`](docs/adr/0001-tech-stack-selection.md)（競合比較付き ADR）、[`docs/work-log.md`](docs/work-log.md)（実績工数・全セッション記録）をリポジトリ内で継続更新しました。
3. **最新安定版の一次情報検証**
   - ハルシネーションを防ぐため、Maven / Gradle の公式バージョン情報を直接参照し、AGP 9.5.3（`com.android.kotlin.multiplatform.library` + `android {}` 新 DSL）・Compose Multiplatform 1.13.0（明示 Maven 座標 + `v2.runComposeUiTest`）・Android SDK 37.2 へ一発適合させました。

---

<details>
<summary>元の課題要件（ゆめみ KMP エンジニアコードチェック課題）</summary>

- **対象プラットフォーム**: Android・iOS・Web・Desktop から 2 つ以上（Android または iOS を必須に含む）→ 本リポジトリでは **Android / iOS / Web（Chrome）の 3 プラットフォーム**を選択。
- **環境方針**: 原則最新安定版を使用（非最新安定版を使う場合は理由を README に記載）。
- **必須動作**: キーワード入力 → GitHub API (`search/repositories`) で検索 → 一覧表示 → タップで詳細（リポジトリ名、オーナーアイコン、プロジェクト言語、Star 数、Watcher 数、Fork 数、Issue 数）を表示。

</details>
