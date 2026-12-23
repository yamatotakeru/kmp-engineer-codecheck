# プロジェクト計画書（作業内容・見積もり・スケジュール）

本資料は「ゆめみ KMP エンジニアコードチェック課題」（`README.md`）に対する開発計画・見積もり・スケジュール・評価基準カバー方針をまとめたものです。第三者による設計レビュー・評価、および別環境での AI 引き継ぎを前提に構造化しています。

---

## 1. プロジェクト要件と前提条件

| 項目 | 内容 |
|---|---|
| **対象プラットフォーム** | Android / iOS / Web（Chrome 最新安定版・`wasmJs`）※3プラットフォーム |
| **アーキテクチャ方針** | Kotlin Multiplatform + Compose Multiplatform（マルチモジュール構成） |
| **作業許容時間（上限）** | **32.0 時間**（計画実作業：28.0h ／ バッファ：4.0h） |
| **目標評価レベル** | 優先度「高」「中」「低」すべてを目標（時間超過時のみ優先度「低」を段階的にトリアージ） |
| **AI 活用方針** | コード生成、テスト、Linter/CI 構築、Issue/PR 運用、ドキュメント整備を可能な限り AI で自動化 |
| **提出形態** | GitHub Public リポジトリ（コミット履歴・PR履歴・CI結果・仮デプロイ環境を含む） |

### 機能要件（`README.md` 準拠）
1. キーワードを入力して GitHub リポジトリを検索できる（GitHub REST API `GET /search/repositories` 利用）
2. 検索結果を一覧で表示し、概要（リポジトリ名等）を確認できる
3. 検索結果のアイテムをタップすると、対象リポジトリの詳細を表示する：
   - リポジトリ名 / オーナーアイコン / プロジェクト言語 / Star 数 / Watcher 数 / Fork 数 / Issue 数

---

## 2. 想定モジュール構成（マルチモジュール設計）

```mermaid
flowchart TD
    composeApp[":composeApp\n(Android / iOS / Web Entrypoints & App Navigation)"]
    featureSearch[":feature:search\n(Search UI / ViewModel / UiState)"]
    featureDetail[":feature:detail\n(Detail UI / ViewModel / UiState)"]
    coreDesign[":core:designsystem\n(Material 3 Theme / Dark Mode / Components / Resources)"]
    coreData[":core:data\n(Repository Impl / Error Mapping / DI Module)"]
    coreNetwork[":core:network\n(Ktor Client / GitHub API DTO / BuildKonfig)"]
    coreModel[":core:model\n(Domain Models / AppError)"]

    composeApp --> featureSearch
    composeApp --> featureDetail
    composeApp --> coreDesign
    composeApp --> coreData
    featureSearch --> coreDesign
    featureSearch --> coreModel
    featureSearch --> coreData
    featureDetail --> coreDesign
    featureDetail --> coreModel
    featureDetail --> coreData
    coreData --> coreNetwork
    coreData --> coreModel
    coreNetwork --> coreModel
```

---

## 3. 全体フェーズ構成と依存関係

```mermaid
flowchart LR
    P1["Phase 1\n基盤・品質・CI/CD\n(5.5h / Issue #1-#4)"]
    P2["Phase 2\nコア機能・DI・単体テスト\n(5.5h / Issue #5-#7)"]
    P3["Phase 3\nUI/UX・検索＆詳細画面\n(9.0h / Issue #8-#11)"]
    P4["Phase 4\nテスト拡充・仮デプロイ・検証\n(5.5h / Issue #12-#14)"]
    P5["Phase 5\nドキュメント・仕上げ\n(2.5h / Issue #15)"]

    P1 --> P2 --> P3 --> P4 --> P5
```

---

## 4. WBS・作業見積もり（GitHub Issue 一覧・全15件）

**実作業合計：28.0 時間 ＋ バッファ：4.0 時間 ＝ 総計 32.0 時間**

### Phase 1: 環境整備・プロジェクト基盤・CI/CD先行導入（計 5.5h）

#### Issue #1: `[Setup] マルチモジュール基盤・.gitignore・ブランチ運用ルール構築`
- **見積**: 2.0h ｜ **優先度**: 高 / 中 / 低
- **対応評価ポイント**: 適切な gitignore の設定(高), 適切なブランチ運用(高), 適切なコミット粒度(高), マルチモジュール(中), 3つ以上のプラットフォーム(低)
- **AI自動化**: 高（Gradle Version Catalog `libs.versions.toml`・各モジュール構成・`.gitignore` 生成）
- **手動作業**: `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer`、Android / iOS / Web 最小起動確認
- **完了条件**:
  - [ ] Android / iOS / Web (`wasmJs`) の3ターゲットがビルド・起動できる
  - [ ] マルチモジュール構成（`:core:*`, `:feature:*`, `:composeApp`, `iosApp`）が整備されている
  - [ ] Android / iOS (Xcode) / Gradle / IDE 向けの適切な `.gitignore` が配置されている

#### Issue #2: `[Quality] Linter / Formatter（ktlint + detekt）導入`
- **見積**: 1.0h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: フォーマット(高), Linter導入(中)
- **AI自動化**: 高（Gradleプラグイン・detekt設定・Compose向けルール調整）
- **完了条件**:
  - [ ] `./gradlew ktlintCheck` および `./gradlew detekt` が全モジュールで実行可能かつエラー0で通過する
  - [ ] `./gradlew ktlintFormat` で自動フォーマットが可能

#### Issue #3: `[Architecture] Build Variant（Android Flavor / BuildKonfig）設定`
- **見積**: 1.0h ｜ **優先度**: 低
- **対応評価ポイント**: Build Variant(低)
- **AI自動化**: 高（Android `dev`/`prod` Flavor、BuildKonfig による KMP 共通設定生成）
- **完了条件**:
  - [ ] Android で `devDebug` / `prodDebug` / `prodRelease` 等の Variant が選択可能（`applicationIdSuffix`・アプリ名切替など）
  - [ ] KMP 共通コードから環境設定（API Base URL、ログ出力フラグ、任意の GitHub Personal Access Token 注入）を参照できる

#### Issue #4: `[CI/CD] GitHub Actions（Build / Lint / Test）・PRテンプレート・AIレビュー導入`
- **見積**: 1.5h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: ビルド(高), GitHub PR機能利用(中), テストのCIチェック(中), LintのCIチェック(中), AIレビュー(中)
- **AI自動化**: 高（Workflow YAML・PRテンプレート作成）
- **手動作業**: AI レビュー用 Secret（例: `GEMINI_API_KEY`）または GitHub App のリポジトリ連携
- **完了条件**:
  - [ ] PR 作成・更新時に Build（Android / Web / iOS Framework）、Lint（ktlint + detekt）、Unit Test が自動実行される
  - [ ] `.github/pull_request_template.md` が配置されている
  - [ ] PR に対して自動 AI レビューがコメントされる仕組みが稼働している

---

### Phase 2: コア機能実装（Network / Data / DI / Unit Test）（計 5.5h）

#### Issue #5: `[Data/Network] GitHub API クライアント＆エラーハンドリング基盤実装`
- **見積**: 2.0h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: 動作要件(高), エラー発生時の処理(高), 安全性(高), Kotlin の言語機能活用(中), 適切なコメント(高)
- **AI自動化**: 高（Ktor Client・DTO・Domain Model・Mapper・`AppError` sealed interface 生成）
- **技術注意点**: `GET /search/repositories` の `watchers_count` は GitHub API 仕様上 Star 数と同値が返るため、詳細画面表示時に `GET /repos/{owner}/{repo}` の `subscribers_count` を取得して補完する（失敗時はフォールバック）設計とする。
- **完了条件**:
  - [ ] Android (OkHttp) / iOS (Darwin) / Web (Js) 各エンジンで GitHub API 通信が動作する
  - [ ] ネットワーク不通・タイムアウト・403/429 Rate Limit・4xx/5xx・デコードエラーを型安全な `AppError` として分類できる
  - [ ] `value class` / `sealed interface` / 不変データクラス等の Kotlin 言語機能を適切に活用している

#### Issue #6: `[Architecture] DI（Koin）構成とマルチプラットフォーム初期化実装`
- **見積**: 1.5h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: DI(高), 保守性(中)
- **AI自動化**: 高（モジュール別 Koin Module・各プラットフォーム起動時初期化・`koin-compose-viewmodel` 連携）
- **完了条件**:
  - [ ] `:core:network`, `:core:data`, `:feature:*` の依存が Koin モジュールで疎結合に定義されている
  - [ ] Android / iOS / Web のすべてで DI コンテナが正常初期化される
  - [ ] テスト時にモジュール単位で Fake 差し替えが可能な構造になっている

#### Issue #7: `[Test] Data / Network 層の Unit テスト実装（Ktor MockEngine）`
- **見積**: 2.0h ｜ **優先度**: 中
- **対応評価ポイント**: Unitテスト(中), 安全性(高)
- **AI自動化**: 高（`MockEngine` レスポンスフィクスチャ・正常系/異常系テスト生成）
- **完了条件**:
  - [ ] `commonTest` で実行可能な Unit テストが整備され CI で通過する
  - [ ] 正常検索、空結果、欠損フィールド（language=null等）、403レート制限、タイムアウト/ネットワークエラー、詳細補完のケースを網羅している

---

### Phase 3: UI/UX・画面機能実装（Android / iOS / Web 共通 CMP）（計 9.0h）

#### Issue #8: `[DesignSystem] Material 3 Theme・ダークモード・多言語（日/英）リソース基盤`
- **見積**: 2.0h ｜ **優先度**: 高 / 低
- **対応評価ポイント**: Theme の適切な利用(高), ダークモードの対応(高), 多言語対応(低)
- **AI自動化**: 高（ColorScheme・Typography・Shapes・Compose Multiplatform Resources 生成）
- **完了条件**:
  - [ ] ライト / ダーク双方の Material 3 `ColorScheme`・`Typography` が定義され、ハードコード色・文字サイズを排除している
  - [ ] OS のダークモード設定に自動追従し、必要に応じてアプリ内切替も動作する
  - [ ] 画面上の全固定文言が `values/strings.xml`（英語）および `values-ja/strings.xml`（日本語）に外出しされている

#### Issue #9: `[Feature: Search] リポジトリ検索画面・UiState / ViewModel・エラー/空状態UI実装`
- **見積**: 2.5h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: 動作要件(高), エラー発生時の処理(高), 可読性(高), 簡潔性(中)
- **AI自動化**: 高（ViewModel・`StateFlow<SearchUiState>`・検索バー・結果リスト・状態別UI生成）
- **完了条件**:
  - [ ] キーワード入力・クリア・検索実行（キーボード確定 / 検索ボタン / 適切なデバウンス）ができる
  - [ ] 初期状態・ローディング中・検索結果0件・エラー発生時（原因別メッセージ＋リトライボタン）が適切に表示される
  - [ ] 検索結果一覧でリポジトリ名等の概要が表示され、タップで詳細画面へ遷移できる

#### Issue #10: `[Feature: Detail] リポジトリ詳細画面（オーナーアイコン・言語・各メトリクス表示）実装`
- **見積**: 2.0h ｜ **優先度**: 高
- **対応評価ポイント**: 動作要件(高), エラー発生時の処理(高), 可読性(高)
- **AI自動化**: 高（Coil3 によるアイコン描画・詳細レイアウト・エラー/フォールバックUI生成）
- **完了条件**:
  - [ ] 必須7項目（リポジトリ名、オーナーアイコン、プロジェクト言語、Star 数、Watcher 数、Fork 数、Issue 数）が分かりやすく表示される
  - [ ] 画像ロード中プレースホルダおよびロード失敗時のフォールバック表示がある
  - [ ] 言語が `null` の場合も安全にフォールバック表示（例: N/A / 不明）される

#### Issue #11: `[UI/UX] 画面回転・レスポンシブ対応（Adaptive List-Detail）＆マイクロインタラクション`
- **見積**: 2.5h ｜ **優先度**: 中 / 低
- **対応評価ポイント**: 画面回転・様々な画面サイズ対応(中), マイクロインタラクション(低)
- **AI自動化**: 中〜高（`WindowSizeClass` による1/2ペイン切替・シマー・アニメーション生成、実機目視確認は手動）
- **完了条件**:
  - [ ] コンパクト幅（縦持ちスマホ等）では1ペイン遷移、ミディアム/ワイド幅（横持ち・タブレット・Webブラウザ）では List-Detail 2ペイン表示に切り替わる
  - [ ] 画面回転・ウィンドウリサイズ時に検索キーワード・検索結果・選択中アイテムが保持される
  - [ ] シマーローディング、`AnimatedContent` による状態遷移、カード押下フィードバック等のマイクロインタラクションが実装されている

---

### Phase 4: テスト拡充・仮デプロイ・クロスプラットフォーム検証（計 5.5h）

#### Issue #12: `[Test] ViewModel Unit テスト＆ Compose Multiplatform UI テスト実装`
- **見積**: 2.5h ｜ **優先度**: 中 / 低
- **対応評価ポイント**: Unitテスト(中), UIテスト(低)
- **AI自動化**: 高（Turbine による `StateFlow` テスト、`runComposeUiTest` による UI テスト生成）
- **完了条件**:
  - [ ] `SearchViewModel` / `DetailViewModel` の状態遷移・リトライ・エラー回復の Unit テストが通る
  - [ ] Compose UI テストで「キーワード入力 → 検索結果表示 → タップ → 詳細表示」「エラー時のリトライ表示」が自動検証される

#### Issue #13: `[CI/CD] 仮デプロイ環境構築（Web: GitHub Pages / Android: Debug APK Artifact）`
- **見積**: 1.5h ｜ **優先度**: 低
- **対応評価ポイント**: 仮のデプロイ環境(低)
- **AI自動化**: 高（GitHub Pages デプロイ Workflow 作成、GitHub Pages 有効化のみリポジトリ設定で手動実施）
- **完了条件**:
  - [ ] `main` マージ時に Web（`wasmJsBrowserDistribution`）が自動で GitHub Pages にデプロイされ Chrome から動作確認できる
  - [ ] Android Debug APK が GitHub Actions Artifact（または Release）としてダウンロード可能

#### Issue #14: `[QA] 3プラットフォーム（Android / iOS / Web Chrome）横断動作確認＆不具合修正`
- **見積**: 1.5h ｜ **優先度**: 高 / 中
- **対応評価ポイント**: 対象 OS 動作確認(高), ダークモード(高), 画面回転(中), 多言語(低)
- **AI自動化**: 低〜中（実機/シミュレータ/Chrome 操作は手動、発見した不具合の原因調査と修正は AI で実施）
- **完了条件**:
  - [ ] Android エミュレータ/実機、iOS シミュレータ、Chrome（Web）すべてで検索→詳細→回転→ダークモード→言語切替を確認
  - [ ] WasmJs 特有の問題（CORS・フォント・画像読み込み等）が解消されている

---

### Phase 5: ドキュメンテーション・最終仕上げ（計 2.5h）

#### Issue #15: `[Docs] README 充実・ソースコメント(KDoc)総点検・AI活用アピール整理`
- **見積**: 2.5h ｜ **優先度**: 高 / 加点評価
- **対応評価ポイント**: README の充実(高), 適切なコメント(高), AIサービス活用の工夫(加点)
- **AI自動化**: 高（READMEドラフト・Mermaid構成図・KDoc点検・AI活用事例まとめ生成）
- **完了条件**:
  - [ ] `README.md` に以下が網羅されている：アプリ概要、GitHub Pages デモURL、スクリーンショット/GIF、動作環境バージョン表、アーキテクチャ＆モジュール構成、技術選定理由（ADRリンク）、ビルド＆テスト手順、アピールポイント、AI 活用の工夫
  - [ ] 公開クラス・重要ロジック・仕様上の注意点に過不足ない KDoc/コメントが記載されている

---

## 5. 評価ポイント網羅マトリクス（`README.md` 全30項目）

| 優先度 | 評価ポイント | カテゴリ | 対応 Issue | 状態 |
|---|---|---|---|---|
| **高** | README の充実 | ドキュメンテーション | #15 | 計画済 |
| **高** | 適切なコメント | ドキュメンテーション | #5, #15（全Issue） | 計画済 |
| **高** | 適切な gitignore の設定 | Git | #1 | 計画済 |
| **高** | 適切なコミット粒度 | Git | 全Issue | 計画済 |
| **高** | 適切なブランチ運用 | Git | #1（全Issue） | 計画済 |
| **高** | 可読性 | コード品質 | #9, #10（全Issue） | 計画済 |
| **高** | 安全性 | コード品質 | #5, #7（全Issue） | 計画済 |
| **高** | DI | アーキテクチャ | #6 | 計画済 |
| **高** | エラー発生時の処理 | UI/UX | #5, #9, #10 | 計画済 |
| **高** | Theme の適切な利用 | UI/UX | #8 | 計画済 |
| **高** | ダークモードの対応 | UI/UX | #8, #14 | 計画済 |
| **高** | ビルド | CI/CD | #4 | 計画済 |
| **高** | フォーマット | コード品質 | #2, #4 | 計画済 |
| **中** | GitHub のプルリクエスト機能などの利用 | Git | #4（全Issue） | 計画済 |
| **中** | 簡潔性 | コード品質 | #9（全Issue） | 計画済 |
| **中** | 保守性 | コード品質 | #6（全Issue） | 計画済 |
| **中** | Kotlin の言語機能を適切に使いこなせているか | コード品質 | #5（全Issue） | 計画済 |
| **中** | マルチモジュール | アーキテクチャ | #1 | 計画済 |
| **中** | Unitテスト | アーキテクチャ | #7, #12 | 計画済 |
| **中** | 画面回転・様々な画面サイズ対応 | UI/UX | #11, #14 | 計画済 |
| **中** | テストのCIチェック導入 | CI/CD | #4 | 計画済 |
| **中** | LintのCIチェック導入 | CI/CD | #4 | 計画済 |
| **中** | Linter導入 | コード品質 | #2 | 計画済 |
| **中** | AI レビュー | CI/CD | #4 | 計画済 |
| **低** | UIテスト | アーキテクチャ | #12 | 計画済 |
| **低** | 多言語対応 | UI/UX | #8, #14 | 計画済 |
| **低** | マイクロインタラクション | UI/UX | #11 | 計画済 |
| **低** | 3つ以上のプラットフォーム | UI/UX | #1, #14（Android/iOS/Web） | 計画済 |
| **低** | 仮のデプロイ環境 | CI/CD | #13（GitHub Pages + APK） | 計画済 |
| **低** | Build Variant | アーキテクチャ | #3 | 計画済 |

---

## 6. スケジュール案（上限 32時間）

### パターンA：4日集中モデル（8.0h × 4日 ＝ 32.0h）
| 日程 | 時間 | 対象 Issue | 到達マイルストーン |
|---|---|---|---|
| **Day 1** | 8.0h | #1〜#4 (5.5h) + #5〜#6 前半 (2.5h) | 3PF ビルド・CI/CD・Linter・AIレビュー稼働、APIクライアント骨格完成 |
| **Day 2** | 8.0h | #6 後半〜#7 (3.0h) + #8〜#9 (4.5h) + 予備 (0.5h) | Data層テスト通過、Theme/ダークモード/多言語適用済みの検索画面が動作 |
| **Day 3** | 8.0h | #10〜#11 (4.5h) + #12 (2.5h) + #13 前半 (1.0h) | 詳細画面・Adaptive 2ペイン・マイクロインタラクション・Unit/UIテスト完成 |
| **Day 4** | 8.0h | #13 後半 (0.5h) + #14〜#15 (4.0h) + **バッファ (3.5h)** | GitHub Pages 公開・3PF横断検証・README 仕上げ完了 |

### パターンB：分散作業モデル（4.0h × 8セッション ＝ 32.0h）
上記 Day 1〜4 を各 4.0h 単位（Session 1〜8）に2分割して実施します。

---

## 7. スコープ調整（トリアージ）方針

ビルド環境トラブル等でバッファ（4.0h）を超過する見込みとなった場合、優先度「高」「中」を死守し、以下の優先順で優先度「低」項目を縮小・見送りします。

1. **Issue #3（Build Variant：低）** → Android 標準の `debug`/`release` のみに簡略化（`-1.0h`）
2. **Issue #11 一部（マイクロインタラクション：低）** → 標準 Material アニメーションのみに縮小（`-1.0h`）
3. **Issue #12 一部（UIテスト：低）** → 主要1シナリオのみ、または Unit テストに集中（`-1.0h`）
4. **Issue #8 一部（多言語対応：低）** → リソース外出しのみ行い単一言語に絞る（`-0.5h`）

※「3プラットフォーム対応（Android/iOS/Web）」と「GitHub Pages 仮デプロイ」は評価インパクトに対し工数が小さいため原則維持します。

---

## 8. AI による GitHub Issue 自動作成手順

`gh` CLI を用いて以下の手順で一括作成します（別環境で未作成の場合も AI がそのまま実行可能）。

1. **カスタムラベル作成**（`gh label create --force`）
   - 優先度: `priority:high`, `priority:middle`, `priority:low`
   - 種別: `setup`, `architecture`, `ui/ux`, `ci/cd`, `test`, `docs`, `quality`, `qa`
2. **マイルストーン作成**（`gh api repos/yamatotakeru/kmp-engineer-codecheck/milestones`）
   - `Phase 1: 基盤・品質・CI/CD` 〜 `Phase 5: ドキュメント・仕上げ`
3. **Issue 一括登録**（`gh issue create`）
   - セクション4の全15件について、概要・タスク・完了条件・対応評価ポイント・見積時間を記載して作成
4. **`docs/work-log.md` 更新**
   - 発行された Issue 番号と URL を進捗トラッカーへ記録
