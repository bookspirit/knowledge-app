# KnowledgeApp

[![Android CI](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml/badge.svg)](https://github.com/bookspirit/knowledge-app/actions/workflows/android-ci.yml)

[English](README.md) | **日本語** | [中文](README.zh.md)

KnowledgeApp は **Qiita の読書体験**に特化した Android クライアントです。公開記事の発見、長文 Markdown の閲覧、タグ・ユーザーのフォロー、コメント、オフライン保存、そして Qiita の個人アクセストークンでログインした後の記事投稿・編集までを扱います。

> Qiita 非公式クライアントです。記事の内容と著作権は各著者に帰属します。

## 機能

### ホーム

- **最新 / 人気**の単一状態トグル。最新は Qiita のタイムライン、人気は `stocks:>20` のクエリで、公式ランキングではありません。
- 42dp のコンパクトな検索欄。`tag:Android`、`user:foo` などの Qiita 検索構文に対応。
- 検索欄にフォーカスすると、検索履歴・人気タグ・「検索履歴を消去」をまとめたフローティングパネルを表示。
- カードを使わない没入型の区切り線リスト。著者、タイトル、タグ、リアクション数を直接レイアウトします。
- プル・トゥ・リフレッシュ、無限スクロール、初回読み込み／エラー／空状態、ページングの loading/error/no-more を実装。
- 上スクロールで検索ヘッダーを自動的に隠し、下スクロールで復元。リストやプル更新のジェスチャーは奪いません。
- 円形のアバターボタン、または画面左端からのスワイプでグローバルなアカウントドロワーを開きます。

### 記事詳細

- `multiplatform-markdown-renderer` による **Compose ネイティブ Markdown レンダリング**。見出し、段落、強調、引用、番号付き／箇条書き、タスクリスト、区切り線に対応。
- シンタックスハイライト付きコードフェンス、言語ヘッダー、**コピー**ボタン。コードは横スクロール可能。
- GFM テーブル、Coil 3 による画像、システムブラウザで開くリンク。
- `math` / `latex` / `tex` フェンスはローカルの KaTeX、`mermaid` フェンスはローカルの Mermaid Tiny で描画。オフラインでも利用可能。
- 未対応の Mermaid 構文は元のコードにフォールバック。PlantUML とインライン `$...$` 数式は非対応。
- 本文サイズ（小／標準／大）を読書中に変更でき、設定は保存されます。
- タイトル、著者アバター／名前、公開日時、タグ、いいね、コメント、ストック、閲覧数を表示。
- ログイン後のいいね／ストックは楽観更新し、失敗時にロールバック。
- 共有、ブラウザで開く、記事の明示的なオフライン保存。
- 全画面の没入型リーダー。システムナビゲーションバーは読書中に隠れ、退出時に復元。48dp のツールバーはスクロールで自動的に隠れます。
- コメントは公式の非ページング API を使用し、Markdown で表示。ログイン後は投稿・自分のコメントの編集・削除が可能。削除には確認があります。
- 読書進捗バー、ページ先頭へ戻るボタン、本文内 `#fragment` アンカー、Qiita 記事リンクのアプリ内オープンに対応。

### タグ

- ホームの検索パネルと記事のタグからタグページへ移動。アイコン、記事数、フォロワー数、フォロー／解除、ページング付き記事一覧を表示。
- タグ記事は Qiita の「最近タグ付けされた順」で、公式の人気順ではありません。
- アカウントドロワーの **フォロー中のタグ** はページング、プル更新、アカウント分離に対応。

### 閲覧履歴

- 公開記事の詳細表示に成功した記事だけを端末ローカルに記録。記事 ID で重複排除し、新しい順に最大 100 件。
- 保存するのは記事 ID、タイトル、検証済みの公開 URL、著者の表示情報、公開日時、ローカル閲覧時刻のみ。本文、トークン、アカウント ID、非公開記事は保存しません。
- 履歴から記事を開き直すと前回の読書位置を復元。コメント件数の変化に応じて安全に位置を補正します。

### オフライン閲覧

- 記事詳細から公開記事を明示的に保存。Markdown 本文と、Markdown 内の HTTPS 画像（参照形式を含む）を保存し、コード例内の画像は対象外。
- 非公開記事と Qiita 以外の URL は保存不可。
- ドロワーの **オフライン記事** はゲスト・ログイン済みの両方で利用可能。保存日時、合計サイズ、画像数を表示し、開く・個別削除・確認付き全削除に対応。
- 上限は 20 記事、合計 50 MiB、1 記事 8 MiB（画像を含む）。1 記事あたり最大 20 画像、1 画像 2 MiB。失敗は通知し、古い記事を黙って削除しません。
- オフラインデータはアプリ専用領域に保存し、Android のクラウドバックアップと端末移行から除外。アップロードは行いません。
- オンライン取得に失敗した場合のみ保存済みコピーを表示し、オフラインバナーを明示。再試行は常にネットワークを優先します。

### 検索フィルター

- 検索結果画面の **フィルター** ダイアログで、タグ、著者、公開日の範囲、最低ストック数を指定。
- ダイアログはコンパクトな 2 列フォームです。タグ／著者、開始日／終了日は同じ行に並び、プレビューとリセットは 1 本のバーにまとめ、入力ヒントはプレースホルダーで表示します。検証エラーは各項目の補助テキストではなく、フィールド下部にまとめて表示します。
- フィルターは追加の AND 条件で、手入力の Qiita クエリは書き換えません。同種条件の競合、独立した `OR`、閉じていない引用符は受理せず、意味を黙って変えません。
- キーワードなしでもフィルターのみで検索可能。適用前に最終クエリをプレビューし、無効な入力は直前の有効な結果を置き換えません。
- 入力、適用済みフィルター、ダイアログの下書きは画面回転後も保持。未送信のテキストを自動検索しません。

### ユーザーページ

- アバター、名前、`@id`、自己紹介、所属、場所、Web サイト、記事数、フォロワー、フォロー中を表示。
- ログイン後のフォロー／解除。フォロワー／フォロー中の数から公開ユーザー一覧へ移動でき、ページング、更新、再試行、プロフィール遷移に対応。
- 他ユーザーの記事・ストックタブ。自分のプロフィールは重複画面ではなくアカウントドロワーを開きます。

### アカウントドロワー

- 独立したアカウントページの代わりに、330dp のグローバル `ModalNavigationDrawer` を使用。ホームのアバター、各画面のログイン導線、左端スワイプから開き、戻る／左スワイプ／スクリムで閉じます。
- ヘッダーはアバター、名前、`@id`、2 行までの自己紹介、フォロワー／フォロー中／記事数のインライン統計。統計はタップ可能。
- 未ログイン時は既定の人物アイコンと「アバターをタップしてログイン」のヒントのみ。アカウントに依存しない項目だけを表示。
- ログイン後は `マイストック | フォロー中のタグ` の 2 列、その下に記事を書く、下書き、閲覧履歴、オフライン記事。
- ドロワー下部に設定アイコン、アプリ名、バージョン。設定ではテーマと本文サイズを変更。
- ログインは Qiita の個人アクセストークン（`read_qiita` と `write_qiita`）を使用。トークンは Android Keystore AES-GCM で暗号化し、プロフィール JSON はコールドスタート表示用にキャッシュ。
- 401 でセッションを自動クリアし、起動時にバックグラウンドでトークンを検証。

### 執筆

- タイトル、カンマ区切りのタグ、Markdown 本文を編集。編集／プレビューを切り替え、プレビューは読書画面と同じレンダラーを使用。
- 選択範囲に応じた Markdown ツールバー（見出し、太字、斜体、取り消し線、インラインコード、コードブロック、引用、箇条書き、番号付きリスト、リンク）。
- 公開範囲は **公開** または **限定共有**（`private`）。下書きに選択を保存。公開済み記事は限定共有へ戻せません。
- 下書きはアプリ専用 SharedPreferences に最大 50 件。約 0.7 秒の入力停止後に自動保存。破棄には確認が必要。
- 公開前にタイトル（255 文字以内）、本文（100000 文字以内）、タグ 1〜5 個（各 50 文字以内）を検証。確認ダイアログの後に `POST /api/v2/items` を呼び出します。
- 公開済み記事は記事メニューから `PATCH /api/v2/items/{id}` で編集、`DELETE /api/v2/items/{id}` で削除。削除は確認付きで、オフラインコピーも削除します。
- Qiita API v2 に公式の画像アップロード API がないため、画像アップロードは実装していません。

## 技術スタック

- Kotlin 2.4.21
- Android Gradle Plugin 9.5.3 / Gradle 9.9.1
- compileSdk 37、minSdk 30、targetSdk 37、Java 11
- Jetpack Compose（BOM 2026.08.00）+ Material 3
- Navigation Compose 2.9.8
- AndroidX Lifecycle / ViewModel 2.11.0、StateFlow + `collectAsStateWithLifecycle`
- Retrofit 3.0.0 + Moshi 1.15.2（`KotlinJsonAdapterFactory`）
- Coil 3.6.3（`coil-compose` + `coil-network-okhttp`）
- Markdown:
  - `com.mikepenz:multiplatform-markdown-renderer:0.46.0`
  - `multiplatform-markdown-renderer-m3`
  - `multiplatform-markdown-renderer-code`
  - `multiplatform-markdown-renderer-coil3`
- JUnit 5 + MockWebServer + kotlinx-coroutines-test
- オフライン数式・図表用に KaTeX と Mermaid Tiny のアセットを同梱

## ビルドとテスト

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

`local.properties` に Android SDK のパス（`sdk.dir=...`）を設定してください。

端末テストは別の applicationId を使い、既にインストールされた別署名のアプリを上書きしません。

```powershell
.\gradlew.bat connectedDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
```

端末が権限の自動付与を拒否する場合は、テスト APK を手動でインストールします。

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest "-Pknowledge.applicationIdSuffix=.uitest"
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r io.github.bookspirit.knowledge.uitest.test/androidx.test.runner.AndroidJUnitRunner
```

成功時は出力に `OK (N tests)` が表示されます。開始前に端末を点灯・ロック解除してください。`DeviceComposeRule` はシステム権限やスリープ設定を変更せずに、画面点灯・キーガード解除・空のテストホスト起動を行います。

GitHub Actions は push と Pull Request で単体テストと両 APK のコンパイルを実行します。`v*` タグを push すると署名済みリリースを作成し、分類済みリリースノートを公開します。詳細は [docs/RELEASING.md](docs/RELEASING.md) を参照してください。

## プロジェクト構成

```text
app/src/main/java/io/github/bookspirit/knowledge/
  AppContainer.kt              # 手動 DI（ネットワーク、セッション、設定）
  KnowledgeApplication.kt      # Coil ImageLoader + セッション復元
  MainActivity.kt              # ホーム、ドロワー、セカンダリルート
  data/
    AppPreferences.kt          # テーマ、本文サイズ、検索履歴
    AuthStore.kt               # トークン + プロフィールキャッシュ
    SecureTokenStore.kt        # Android Keystore AES-GCM
    SessionManager.kt          # セッション StateFlow
    DraftStore.kt              # ローカル下書き
    OfflineArticleStore.kt     # ユーザー管理のオフラインコピー
    ReadingHistoryStore.kt     # 端末ローカル閲覧履歴
  navigation/QiitaArticleLink.kt
  qiita/
    QiitaApiService.kt
    QiitaApiClient.kt
    QiitaRepository.kt
    QiitaModels.kt
    PagingList.kt
  ui/
    home/ search/ detail/ user/ my/ tag/ create/
    common/
    theme/
  util/TimeFormat.kt
```

## Qiita API と制限

- フィード: `GET /api/v2/items?page=&per_page=&query=`
- 詳細: `GET /api/v2/items/{id}`
- コメント: `GET/POST /api/v2/items/{id}/comments`、`PATCH/DELETE /api/v2/comments/{id}`
- いいね／ストック: `PUT/DELETE /api/v2/items/{id}/like`、`/stock`
- ユーザー: `GET /api/v2/users/{id}`、`/items`、`/stocks`、`/followers`、`/followees`、`PUT/DELETE /following`
- 認証ユーザー: `GET /api/v2/authenticated_user`、`/authenticated_user/items`
- タグ: `GET /api/v2/tags?sort=count`、`/tags/{id}`、`/tags/{id}/items`、`/users/{id}/following_tags`、`GET/PUT/DELETE /tags/{id}/following`
- レート制限: 未認証は約 60 リクエスト/時/IP、認証済みは 1,000/時。`429` は分かりやすいエラーとして表示。

## 対象外

- 画像アップロード（公式 API なし）、PlantUML、インライン `$...$` 数式
- 通知センター、フォロー中ユーザーのアクティビティストリーム
- バックグラウンド同期、オフラインでの書き込み
- Qiita OAuth のブラウザ認可（個人アクセストークンのみ）
- Qiita Team / 組織機能
- いいね／ストックしたユーザーの一覧

## ロードマップ

[Qiita クライアントのロードマップ](docs/archive/qiita-client-roadmap.md) と [アーカイブ済み設計資料](docs/archive/README.md) を参照してください。数式・図表、オフライン画像、読書進捗、ページ先頭へ戻るは実装済みです。今後の候補は目次と本文内検索、エディタの undo/redo、Markdown 執筆支援の拡充です。画像アップロードは公式 API が提供されるまで保留します。

## コントリビューション

- セットアップ、検証コマンド、コード方針、Pull Request の進め方は [CONTRIBUTING.md](CONTRIBUTING.md) を参照してください。
- リリース自動化と署名 Secret は [docs/RELEASING.md](docs/RELEASING.md) に記載しています。
- セキュリティ問題は公開 Issue ではなく [SECURITY.md](SECURITY.md) の非公開手順で報告してください。
- 参加時は [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) を守ってください。

## 移行メモ

KnowledgeApp は Qiita クライアントに特化しています。過去の設計記録は英語で [`docs/archive/`](docs/archive/README.md) にアーカイブしています。
