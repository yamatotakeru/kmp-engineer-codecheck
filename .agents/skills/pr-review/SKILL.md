---
name: pr-review
description: >-
  Portable local PR & diff code review workflow powered by Google Antigravity
  using an independent read-only Reviewer subagent. Supports reviewing local
  branches or GitHub Pull Requests, enforcing severity gates, and posting
  structured review comments to GitHub PRs via gh CLI without requiring external
  CI API keys.
---

# Antigravity Local PR Review Skill (`pr-review`)

本スキルは、外部 CI API キー（`GEMINI_API_KEY` 等）を使わずに、ローカル環境の Google Antigravity（ACP / CLI / IDE）上で**独立コンテキストの Reviewer サブエージェント**による厳格な PR コードレビューを実行し、GitHub PR へレビュー記録を投稿するための再利用可能な手順書です。

> **他プロジェクトでの再利用方法**
> - プロジェクト単位で共有する場合：本ディレクトリ `.agents/skills/pr-review/` を対象リポジトリのルートにコピーする。
> - 全プロジェクト共通で使う場合：`~/.gemini/config/skills/pr-review/` に配置する。

---

## 実行手順

### Step 1: レビュー対象の差分・コンテキスト収集
対象に応じて差分を取得する：
- **GitHub PR の場合**:
  ```bash
  gh pr view <PR番号> --json title,body,baseRefName,headRefName,files
  gh pr diff <PR番号>
  ```
- **PR 作成前のローカルブランチの場合**:
  ```bash
  git diff main...HEAD --stat
  git diff main...HEAD
  ```

### Step 2: 独立 Reviewer サブエージェントの起動（重要）
実装を行ったエージェント自身のバイアスを排除するため、**必ず `invoke_subagent` で `research`（read-only）サブエージェントを「PR Code Reviewer」ロールで起動**し、以下を渡す：
1. 対象 PR タイトル・目的・変更ファイル一覧
2. `git diff` / `gh pr diff` の取得コマンドまたは変更対象ファイルパス
3. 以下の 5 観点による厳格なチェック依頼

#### レビュー観点（全プロジェクト共通 + KMP/モバイル配慮）
1. **正確性・バグ・エッジケース**: Null 安全性、境界値、競合状態（Race Condition）、キャンセル伝搬、プラットフォーム固有挙動（Android / iOS / Web 等）
2. **エラーハンドリング・セキュリティ**: 例外の握りつぶし、機密情報のハードコード/ログ漏洩、タイムアウト・リトライ・フォールバックの妥当性
3. **アーキテクチャ・保守性**: 責務分離、モジュール境界・依存方向、DI のテスト容易性、不変性（Immutability）
4. **可読性・コード品質**: 命名の明確さ、不要な複雑性、適切な KDoc/コメント、言語イディオムの活用
5. **テスト妥当性**: 正常系・異常系・境界値の網羅、Flaky 要素の有無

### Step 3: 重要度分類とマージゲート
Reviewer はすべての指摘を以下の 5 段階で分類して報告する：
- **`[Critical]`**: クラッシュ・データ破損・セキュリティ脆弱性・仕様違反 → **マージ前に必須修正**
- **`[Major]`**: 設計上の問題・エラー処理漏れ・テスト不足・メモリ/リソースリーク懸念 → **原則マージ前に修正**
- **`[Minor]`**: 可読性改善・軽微なリファクタリング提案 → 可能なら修正、または後続 Issue 化
- **`[Nit]`**: 好み・微細な表記揺れ → 任意対応
- **`[Good]`**: 特に優れている設計・実装ポイント（1〜2点）

### Step 4: GitHub PR へのレビューコメント投稿
GitHub PR に対して実行した場合、`gh pr comment` で構造化コメントを投稿する（ローカルブランチのみの場合はユーザーへ直接報告）：

```bash
gh pr comment <PR番号> --body "$(cat <<'EOF'
## 🤖 Antigravity Local PR Review

- **Reviewer**: Independent Read-Only Reviewer Subagent (Google Antigravity)
- **判定**: Approve / Request Changes

### 指摘事項
- **[Critical / Major / Minor / Nit]** `path/to/File.kt:Lxx` — 指摘内容と改善案
（該当なしの場合は「Critical / Major の指摘なし」）

### 良い点
- ...

### 検証ステータス
- Lint / Static Analysis / Build / Tests: PASS
EOF
)"
```

### Step 5: 指摘対応（`[Critical]` / `[Major]` がある場合）
1. 親エージェントが指摘事項を修正し、ローカルの Lint・Build・Test を再実行する。
2. 修正コミットを Push し、対応内容を PR に返信コメントしてからマージする。
