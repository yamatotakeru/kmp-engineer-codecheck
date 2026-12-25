# ADR-0001: 技術スタックおよびライブラリ選定

- **ステータス**: Accepted（承認済み）
- **作成日**: 2026-12-23
- **対象**: ゆめみ KMP エンジニアコードチェック課題（Android / iOS / Web 3プラットフォーム）

---

## コンテキスト（前提と制約）

1. **対象プラットフォーム**: Android / iOS / Web（Chrome 最新安定版）の3プラットフォーム
2. **開発上限時間**: 32時間以内（AI 自動化を最大限活用）
3. **評価要件**: `README.md` の優先度「高」「中」「低」の全30項目を網羅目標とする
4. **バージョン方針**: 原則として各 SDK・言語・OSS ライブラリの最新安定版を採用する

---

## 選定一覧と競合比較（採用理由・除外理由）

### 1. UI フレームワーク
- **採用**: **Kotlin Multiplatform + Compose Multiplatform (CMP)**
- **競合候補**: KMP（ロジックのみ共有）＋ Native UI（Jetpack Compose + SwiftUI + React/Kotlin-JS 等）
  - **候補に挙がった理由**: 各 OS のネイティブ UX・最新プラットフォーム API への最適化がしやすく、大規模実務案件で実績が多い。
  - **除外した理由**: 3プラットフォーム分の画面、Theme、ダークモード、多言語、レスポンシブ、マイクロインタラクション、UIテストを個別実装すると32時間の上限に対して工数が逼迫する。`README.md` でも KMP+CMP と KMP+Native で評価差なしと明記されており、CMP 採用により全評価項目を1コードベースで高品質に達成できる。

---

### 2. Web ターゲット
- **採用**: **Kotlin/Wasm (`wasmJs`)**
- **競合候補**: Kotlin/JS (`js(IR)`)
  - **候補に挙がった理由**: 旧ブラウザ互換性が高く、NPM エコシステム連携が成熟している。
  - **除外した理由**: 課題の対象ブラウザは「Web（Chrome 最新安定版）」であり WasmGC に完全対応している。Compose Multiplatform の Web 公式推奨ターゲットも `wasmJs` であり、実行性能・バンドル効率の面で優位。

---

### 3. DI（依存性注入）
- **採用**: **Koin**（`koin-core`, `koin-compose`, `koin-compose-viewmodel`）
- **競合候補①**: **kotlin-inject**（+ Anvil） / **Metro**
  - **候補に挙がった理由**: コンパイル時検証による高い型安全性と実行時オーバーヘッドの少なさが魅力で、テックリード水準の設計として評価されやすい。
  - **除外した理由**: `kotlin-inject` は KSP 連携とマルチモジュール＋3ターゲット（特に `wasmJs` / iOS）設定でのビルドトラブルリスクがあり、タイムボックス内での調査・修正コストが高い。`Metro` は有力な次世代候補だが、3ターゲット最新安定版での安定導入実績を優先し見送り。
- **競合候補②**: **手動 DI（AppContainer / Factory）**
  - **候補に挙がった理由**: 外部依存ゼロで極めてシンプル。
  - **除外した理由**: 評価項目に「DI（優先度：高）」があるため、実務標準の DI フレームワーク＋テスト時のモジュール差し替え構造を明示した方が設計意図を伝えやすい。
- **Koin 採用の決め手**: Android / iOS / WasmJs すべてで最新安定版が安定動作し、KSP 非依存でセットアップが高速かつテスト差し替えが容易。

---

### 4. HTTP 通信・シリアライズ
- **採用**: **Ktor Client**（OkHttp / Darwin / Js エンジン）＋ **`kotlinx.serialization`**
- **競合候補①**: **Retrofit**
  - **候補に挙がった理由**: Android 開発におけるデファクトスタンダード。
  - **除外した理由**: JVM / Android 専用であり KMP（iOS / Web）非対応。
- **競合候補②**: **Ktorfit**
  - **候補に挙がった理由**: Retrofit ライクな宣言的インターフェース記述が可能。
  - **除外した理由**: KSP 依存が増える一方、本アプリで利用するエンドポイントは 1〜2 本（`search/repositories` および詳細取得）のみであるため、素の Ktor Client の方が簡潔で見通しが良い。

---

### 5. 画像読み込み
- **採用**: **Coil 3**（Compose Multiplatform + `coil-network-ktor3`）
- **競合候補**: **Kamel** / **Compose ImageLoader**
  - **候補に挙がった理由**: Coil 3 の KMP 対応以前から CMP で利用されてきた実績がある。
  - **除外した理由**: Coil 3 が公式に Android / iOS / WasmJs と Ktor 3 ネットワークフェッチャーをサポートしており、現在は事実上の標準。キャッシュ制御・テスト容易性・メンテナンス継続性で優位。

---

### 6. Navigation・状態管理
- **採用**: **AndroidX Multiplatform ViewModel (`lifecycle-viewmodel-compose`) ＋ `BoxWithConstraints` / `AnimatedContent` / `PlatformBackHandler` による Adaptive List-Detail**（当初候補の `navigation-compose` は Issue #11 実装時に見直し・軽量化）
  - **Issue #11 での設計更新理由**: 本アプリは「検索一覧 ⇄ リポジトリ詳細」の 2 画面構成であり、画面幅 `840.dp` を境界に 1 ペインと 2 ペインをシームレスに行き来する要件がある。`navigation-compose` の単一ペイン `NavHost` を介すよりも、ルートスコープの共有 ViewModel（`SearchViewModel` / `DetailViewModel`）＋ホイストした `LazyListState`＋`BoxWithConstraints`＋`AnimatedContent`＋`expect/actual PlatformBackHandler`（Android システムバック・Web `Escape` キー）で構成する方が、画面回転・ブラウザリサイズ時のスクロール位置および状態保持が確実であり、かつ未使用依存除去により APK / iOS Framework / `wasmJs` バンドルサイズも削減できる。
- **競合候補①**: **Voyager** / **Decompose**
  - **候補に挙がった理由**: CMP 黎明期からの定番。特に Decompose はマルチプラットフォームのライフサイクル・状態保持が堅牢。
  - **除外した理由**: JetBrains 公式の ViewModel / Navigation Compose が安定化し、Android 開発者にとって学習コスト最小の標準構成になったため。Decompose は2画面規模の本アプリにはボイラープレート過多。
- **競合候補②**: **Circuit（Slack）**
  - **候補に挙がった理由**: Presenter / UI の分離が明快で Compose 親和性が高い。
  - **除外した理由**: 独自の概念（Presenter/Ui/Screen）が必要になり、標準の ViewModel + StateFlow 構成に比べ第三者レビュアーへの説明コストが上がるため。
- **競合候補③**: **Jetpack Navigation 3**
  - **候補に挙がった理由**: Adaptive / Scene（List-Detail 2ペイン等）との親和性が高い最新世代ライブラリ。
  - **除外した理由**: Android / iOS / WasmJs 3プラットフォームすべてでの最新安定版対応リスクを避けるため不採用とした（当初は `navigation-compose` を第一候補として選定し、その後 Issue #11 にてより軽量な `BoxWithConstraints` + `AnimatedContent` 構成へ見直した）。

---

### 7. テスト・モック戦略
- **採用**: **`kotlin.test` + `kotlinx-coroutines-test` + Ktor `MockEngine` + 手動 Fake + `Turbine` + Compose Multiplatform UI Test (`runComposeUiTest`)**
- **競合候補①**: **MockK**
  - **候補に挙がった理由**: Kotlin / Android 単体テストの定番。
  - **除外した理由**: JVM 専用であり KMP `commonTest` 非対応。
- **競合候補②**: **Mokkery** / **Mockative**
  - **候補に挙がった理由**: KMP 対応のモック生成ツール（コンパイラプラグイン / KSP）。
  - **除外した理由**: インターフェース数が少ない本プロジェクトでは、手動 Fake と Ktor `MockEngine` の方がコンパイラプラグインのバージョン衝突リスクがなく、テストの可読性・保守性が高い（公式テストガイドラインでも Fake 優先を推奨）。

---

### 8. Linter / Formatter / 静的解析
- **採用**: **ktlint (`ktlint-gradle`) ＋ detekt**
- **競合候補①**: **Spotless**（+ ktlint ラッパー）
  - **候補に挙がった理由**: Kotlin 以外のファイル（Gradle / YAML / JSON 等）も統一フォーマットできる。
  - **除外した理由**: `ktlint-gradle` 単体で Kotlin コード品質要件を十分に満たし、CI 設定とログが簡潔。
- **競合候補②**: **Konsist**（アーキテクチャテスト）
  - **候補に挙がった理由**: 依存方向や命名規約をテストで強制可能。
  - **除外した理由**: マルチモジュールの Gradle 依存境界と `detekt` で十分担保できるため、工数対効果から除外。

---

### 9. Build Variant / 環境別設定
- **採用**: **Android Build Types / Product Flavors (`dev`/`prod`) ＋ `BuildKonfig`**
- **競合候補**: 各プラットフォームの `expect`/`actual` で設定ファイルを手動読み込み
  - **候補に挙がった理由**: Gradle プラグイン依存を増やさずに実装可能。
  - **除外した理由**: Android / iOS / WasmJs それぞれに設定読み込み処理を維持するコストが高く、CI 環境変数（API URL や任意の GitHub Token 等）の注入も煩雑になる。`BuildKonfig` を併用することで共通コードから型安全かつ統一的に参照できる。

---

## 設計上の補足（GitHub API 仕様への対応）

- **Watcher 数の取得仕様**: GitHub REST API の `GET /search/repositories` レスポンスに含まれる `watchers_count` は、GitHub API の歴史的仕様により `stargazers_count` と同一の値が返却される。
- **対応方針**: 一覧画面では検索結果を使用し、詳細画面遷移時に `GET /repos/{owner}/{repo}` から `subscribers_count`（実際の Watcher 数）を取得・表示する。オフラインやレート制限等で詳細補完に失敗した場合も、一覧取得済みデータで画面を表示しフォールバックできる安全な設計とする。
