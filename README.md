# VINTACT

ワイン販売と接客記録をつなぐ Spring Boot / Thymeleaf / MyBatis アプリケーションです。初回リリースでは、ワイン検索・登録、マイワイン、基本おすすめ、営業日カレンダー、卓単位の接客記録の登録と参照を実装しています。

## 起動（Windows）

1. Java 21 と Docker Desktop を用意します。
2. `.env` に `VINTACT_DB_PASSWORD` と `VINTACT_DB_ROOT_PASSWORD` を設定します。実値は Git に追加しないでください。
3. MySQL を起動します。

```powershell
docker compose up -d mysql
```

`compose.yaml` は既存設定どおり `127.0.0.1:3308`、DB `vintact`、ユーザー `vintact` を使用します。アプリ起動時に `schema.sql` が `CREATE TABLE IF NOT EXISTS` で適用されます。既存テーブル・データは削除しません。

4. 実用環境の認証情報を環境変数に設定します（既知の初期パスワードは持ちません）。

```powershell
$env:VINTACT_APP_USER = '任意のユーザー名'
$env:VINTACT_APP_PASSWORD = '十分に長い秘密値'
.\mvnw.cmd spring-boot:run
```

5. `http://localhost:8080/login` にアクセスします。

デモ確認は、実用DBに接続しない `demo` プロファイルを使います。デモDBは `.demo-data/vintact-demo.mv.db` に作成され、Git管理対象外です。起動時に架空のデモワイン・マイワイン・営業日・卓を投入します。

```powershell
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo'
```

## テスト

```powershell
.\mvnw.cmd test
```

通常テストは H2 の一時DBで起動確認と `SELECT 1` を行います。実MySQLを使う場合は、プロファイルを指定せずにアプリを起動し、ブラウザで主要導線を確認してください。

## 主要画面

- `/` ホーム
- `/wines` ワイン検索・詳細・登録
- `/wines/my` マイワインとボトル価格
- `/recommendations` 基本おすすめ（取扱中・予算条件）
- `/service-records/calendar` 営業日カレンダー
- `/service-records/new` 接客記録登録
- `/service-records/day/{id}` 営業日別の卓一覧
- `/service-records/{id}` 卓単位の接客記録詳細

## 変更したい内容 → 主なファイル

| 変更したい内容 | 主なファイル |
|---|---|
| DBのテーブル・制約・索引 | `src/main/resources/schema.sql` |
| DB接続・環境切替 | `application.properties`, `application-demo.properties`, `compose.yaml` |
| ワイン検索・保存SQL | `mapper/WineMapper.java`, `service/WineService.java` |
| 接客記録・営業日SQL | `mapper/ServiceTableMapper.java`, `service/ServiceTableService.java` |
| 業務ルール | 対応する `service` クラス |
| 画面遷移・HTTP処理 | `controller` 配下 |
| 画面文言・項目 | `src/main/resources/templates` |
| 色・余白・レスポンシブ | `src/main/resources/static/css/app.css` |
| 認証 | `config/SecurityConfig.java`, `application.properties` |

## 設計資料との差分・未決事項

docs/ に存在したのは `03_basic_design.md`、`04_detailed_design.md`、`05_test_specification.md` で、企画書・要件定義書および AGENTS.md は見つかりませんでした。そのため、初回範囲は存在する設計書の明記内容を根拠にしています。

提案・注文・顧客反応・分析の詳細な登録編集画面、推薦ログ、マスタ（品種・香り・購買理由・見送り理由）は、DBの初期構造を用意したうえで、今回の主要導線に必要な最小画面に絞っています。詳細設計で未決だった営業日重複、初期ユーザー登録、実用DBのユーザー管理は運用判断が必要です。在庫、グラス販売、卓別評価グラフは設計書どおり実装対象外です。
## 初心者向けの主な画面

- `/wines`：ワインを探す
- `/wines/new`：ワインを登録する
- `/recommendations`：予算や好みからおすすめを見る
- `/customers`：お客様の名前・好み・予算を登録する
- `/service-records/calendar`：営業日と卓ごとの接客記録を見る
- `/service-records/{接客記録ID}/orders/new`：注文と値引きを記録する
- `/analysis`：登録した件数と売上を確認する

同じ営業日でも卓名が違えば登録できます。同じ営業日・同じ卓名だけは、同じ記録が二重にならないよう登録できません。
