# Misskey Sharer

<p align="center">
    <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/ame0011/MisskeySharer">
        <img alt="Obtainiumでインストール" src="./docs/images/badge_obtainium.jxl" height="80">
    </a>
</p>

<p align="center">
    <img alt="アプリ設定画面のスクリーンショット、ライトテーマ" src="docs/images/Misskey_Sharer-Light.jxl" height="300">
    <img alt="投稿内容確認画面のスクリーンショット、ライトテーマ" src="docs/images/Misskey_Sharer-Share-Light.jxl" height="300">
    <img alt="アプリ設定画面のスクリーンショット、ダークテーマ" src="docs/images/Misskey_Sharer-Black.jxl" height="300">
    <img alt="投稿内容確認画面のスクリーンショット、ダークテーマ" src="docs/images/Misskey_Sharer-Share-Black.jxl" height="300">
</p>

Androidの「共有」機能で受け取った文字列を、確認画面をはさんでMisskeyに投稿するミニアプリケーションです。  
Kotlin + Jetpack Composeで実装しています。

## 機能

- 他アプリの共有シート → 「Misskeyに投稿」→ 確認画面 → ノート投稿
- MiAuthによるアカウント連携（初回のみブラウザで認証、以降は自動）
- 投稿前に内容を編集可能
- 文字数表示（Misskeyと同じくUnicodeコードポイントで計数）
- 公開範囲（公開 / ホーム / フォロワー）と「ローカルのみ」を投稿ごとに選択可能
- 設定画面でデフォルトの公開範囲を保存
- ブラウザ共有時は「タイトル + URL」を自動整形して受け取り（本文が URL のときのみ。ただの文字列の共有では件名を無視）

## 動作要件

| 項目 | 要件 |
|---|---|
| 端末 | Android 8.0（API 26）以上 |
| 開発環境 | Android Studio Rabbit 2 (2026.2.2) 以降、Temurin JDK 25 |
| Misskey | v12.27.0以上（MiAuth対応インスタンス） |

## 🌏️対応言語

- [x] 日本語
- [x] 英語
- [x] 中国語（簡体字）

翻訳追加・修正など歓迎です！一部分だけでも大丈夫です  
`app/src/main/res/` 以下にリソースがあります。

## ビルド手順

### Android Studio

1. Android Studioで `File > Open` からこのフォルダ（`MisskeySharer`）を開きます。
2. Gradle Syncが完了するまで待ちます（初回はGradleと依存関係をダウンロードします）。
3. 実機またはエミュレータを選んで `Run` でインストールします。

### コマンドライン

[mise](https://mise.jdx.dev) に対応しています。  
`mise install` でJDKをインストールし、`mise run <タスク名>` でタスクを実行できます。

`mise tasks` で実行可能なタスクを一覧できます。

#### デバッグビルド

```bash
mise build
```

`app/build/outputs/apk/debug/app-debug.apk` に生成されます。

#### リリースビルド

```bash
mise release
```

`app/build/outputs/apk/release/` 配下にAPKが生成されます。

- 署名なし → `app-release-unsigned.apk`
- 署名あり(`keystore.properties` 設定済み) → `app-release.apk`

## 使い方

1. **初回ログイン**: アプリを起動 → インスタンスのURLを入力（例: `https://misskey.io`）→「ブラウザで認証する」→ ブラウザでMisskeyにログインして「許可する」。
   承認後は自動でアプリに戻ります。戻らない場合は設定画面の「認証状況を確認」を押してください。
2. **共有から投稿**: 任意のアプリでテキストを選択 → 「共有」→「Misskeyに投稿」を選択。
3. **確認画面**: 内容を確認・編集し、公開範囲を選んで「投稿する」。「キャンセル」で破棄して元のアプリに戻ります。

## 開発メモ

### ファイル構成

| ファイル | 役割 |
|---|---|
| `ShareActivity.kt` | `ACTION_SEND`（`text/plain`）を受信。`SharedText` で本文を解決して共有確認画面へ渡す |
| `MainActivity.kt` | 設定画面のエントリポイント。`MainScreen` / `AboutScreen` の遷移をNavigation Composeで管理（左右スライドの画面遷移とpredictive backジェスチャ対応） |
| `MiAuthCallbackActivity.kt` | `misskeysharer://miauth` のリダイレクトを受け取る透過Activity。`AuthRepository` 経由でトークンを取得・保存して設定画面を開き終了する |
| `MisskeySharerApplication.kt` | `AppContainer` を保持するApplication |
| `AppContainer.kt` | アプリ共通のAPI・リポジトリ依存を組み立てる手動DIコンテナ |
| `MisskeyClient.kt` | `MisskeyApi` の実装。MiAuth URL生成、`/api/miauth/<session>/check`、`/api/notes/create` の呼び出し（OkHttp）とAPIエラー解析 |
| `InstanceUrl.kt` | MisskeyインスタンスURLの正規化・検証 |
| `SharedText.kt` | 共有インテントの `EXTRA_TEXT` / `EXTRA_SUBJECT` から投稿本文を解決。本文が URLのときだけタイトルを先頭に結合 |
| `Visibility.kt` | ノート公開範囲（公開 / ホーム / フォロワー）のenum |
| `Account.kt` | 連携済みアカウントの情報（インスタンスURL・トークン・ユーザー名）を保持するデータクラス |
| `Errors.kt` | 通信例外を、ローカライズ済み文言またはサーバー由来のメッセージに変換して表示用に返す |
| `data/MisskeyApi.kt` | Misskey連携APIのインターフェース |
| `data/AppDataStore.kt` | Preferences DataStoreの定義。旧SharedPreferencesからの移行も担当 |
| `data/AccountRepository.kt` | 連携アカウント・認証保留状態の永続化（DataStore） |
| `data/SettingsRepository.kt` | デフォルト公開範囲・ローカルのみ・ピュアブラック等の設定の永続化（DataStore） |
| `data/AuthRepository.kt` | MiAuth確認の調整（同一セッションの二重確認防止）とアカウント保存 |
| `ui/ShareScreen.kt` | 共有確認画面のUI。テキスト編集、Unicodeコードポイント数表示、公開範囲／ローカルのみの選択、投稿とエラー表示 |
| `ui/ShareViewModel.kt` | 共有確認画面のUI状態とアクション（テキスト・公開範囲の変更、投稿） |
| `ui/MainScreen.kt` | 設定画面のUI。アカウント連携、認証状況確認、デフォルト公開範囲、ピュアブラック切り替え |
| `ui/MainViewModel.kt` | 設定画面のUI状態とアクション（認証開始、確認、連携解除、設定の保存） |
| `ui/CommonUi.kt` | 公開範囲の選択行、ローカルのみトグル行、アカウントハンドル表示などの共通UI |
| `ui/AboutScreen.kt` | アプリ情報・バージョン・ライセンス・OSSライセンス一覧（AboutLibraries） |
| `ui/Motion.kt` | M3 Expressive風モーションの定数とヘルパー。画面遷移用イージング・時間、entranceアニメーション（下からスライド＋フェードイン、スタガー表示） |
| `ui/Theme.kt` | `AppTheme`。Android 12+ はダイナミックカラー、以下はMisskey風グリーン。M3 Expressiveのモーションスキーム適用、ピュアブラックとWindow背景の同期 |
| `ui/Color.kt` | ライト／ダーク・各コントラストレベルの配色定義（`ui/Theme.kt` から参照） |
| `ui/Type.kt` | `Typography` 定義（現在はMaterial 3のデフォルト） |
| `AndroidManifest.xml` | ランチャー／共有ターゲット／MiAuthコールバックの3Activityとintent-filter、`INTERNET` 権限を宣言 |
| `app/src/main/res/` | 文字列（日英中）・テーマ・アイコンなどのリソース。`values` / `values-ja` / `values-zh` で言語切り替え |
| `app/src/test/` | 単体テスト（MiAuth URL生成、共有本文解決、MiAuthレスポンス／APIエラー解析、MockWebServerによるHTTP連携テスト、URL検証と共有インテントの文字列のファジングテスト。Android APIを要するものはRobolectricで実行） |

### 認証とトークン

- **認証フロー**: UUIDセッションを生成 → `https://<instance>/miauth/<uuid>?name=...&permission=write:notes&callback=...` をブラウザで開く → 承認後にコールバックへリダイレクト → `POST /api/miauth/<session>/check` でトークン取得・保存。
- **トークンの保存先**: アプリ専用ストレージ（他アプリから参照不可）。

### カスタマイズ

- **httpのセルフホストインスタンスに対応させる場合**: `AndroidManifest.xml` の `<application>` に `android:usesCleartextTraffic="true"` を追加（通信が平文になる点に注意）。

### 制限と拡張アイデア

- 対応する共有はテキスト（`text/plain`）のみ。画像添付や `ACTION_SEND_MULTIPLE` は未対応。
- 共有シート上部に候補を出すDirectShare（Sharing Shortcuts）は未実装。
- 文字数上限はMisskeyの標準実装で3000文字（Unicodeコードポイント）に固定されています。超過した場合はAPIのエラーをToastで表示します。
- 拡張例: 複数アカウント切替、CW（注釈）入力、投稿履歴、投稿に失敗した下書きのキュー保存。

### リリース方法

新しいバージョンをリリースする方法

1. CIと同じチェックを通す: `mise run check`
2. `keystore.properties` が設定済みであることを確認
3. `app/build.gradle.kts` の `versionName` と `versionCode` を更新
   - `versionName`: semver の `MAJOR.MINOR.PATCH`。`feat` は MINOR、`fix` は PATCH、`BREAKING CHANGE` は MAJOR を上げる
   - `versionCode`: 1つ繰り上げる
4. `metadata/android/ja-JP/changelogs/<versionCode>.txt` と `metadata/android/en-US/changelogs/<versionCode>.txt` と `metadata/android/zh-CN/changelogs/<versionCode>.txt` に変更履歴を書く
5. 署名入りリリースビルドを実機で動作テスト: `mise run release-install`
6. `chore(release): v<バージョン名>` としてコミットし、注釈付きタグを打つ: `git tag -a v<バージョン名> -m "v<バージョン名>"`
7. ブランチとタグをPushする: `git push origin main && git push origin v<バージョン名>`
8. CIが緑になったことを確認
9. GitHubでタグ `v<バージョン名>` からリリースを作成する
   - 署名入りAPK `app/build/outputs/apk/release/app-release.apk` を添付する
   - 「Set as the latest release」にチェック
   - 変更内容を日本語・英語・中国語で書く

#### 💡ヒント

`git log "$(git describe --tags --abbrev=0)..HEAD" --oneline --no-merges`
を実行することで前回のタグからHEADまでのコミットの一覧を出せます。
CHANGELOGを書く際の参考にどうぞ。

#### 注意点

未署名APKは実機にインストールできません。
Obtainiumが誤ってダウンロードしないように、リリースのアセットに未署名APKやデバッグAPKを添付してはいけません。

## トラブルシューティング

- **ブラウザから戻ってこない**: インストールされていない古いブラウザや、リダイレクトをブロックする環境が原因のことがあります。設定画面の「認証状況を確認」で手動チェックできます。
- **「まだ認証が完了していません」**: ブラウザ側で「許可する」を押す前に確認ボタンを押した場合に表示されます。
- **投稿エラー（HTTP 400等）**: 文字数上限の可能性があります。確認画面の文字数表示をチェックしてください。
- **トークンを失効させたい**: Misskeyの設定 → アプリ連携 から削除できます。アプリ側は「連携を解除」でクリアされます。
