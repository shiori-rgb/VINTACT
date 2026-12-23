# VINTACT

ワイン販売と接客記録を管理するSpring Boot / Thymeleaf / MyBatisアプリケーションです。

## ローカル起動

必要なものはJava 21、Docker Desktopです。

1. `.env`にDB接続情報とログイン情報を設定します。`.env`はGitへ追加しません。
2. MySQLを起動します。

```powershell
docker compose up -d mysql
```

3. アプリを起動します。

```powershell
./mvnw.cmd spring-boot:run
```

ログイン画面は`http://localhost:8080/login`です。

## デモ起動

デモは本番DBと分離されたH2メモリDBを使い、合成データだけを読み込みます。デモは閲覧専用です。

```powershell
./mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo'
```

## Renderデプロイ

DockerfileはRenderのポート10000で起動し、`prod`プロファイルとFlywayを使用します。Renderには次の環境変数を設定してください。

```text
VINTACT_DB_URL=jdbc:mysql://<host>:3306/vintact
VINTACT_DB_USER=vintact
VINTACT_DB_PASSWORD=<secret>
VINTACT_APP_USER=owner
VINTACT_APP_PASSWORD=<strong-secret>
VINTACT_APP_ROLE=OWNER
```

ヘルスチェックURLは`/health`です。このエンドポイントはDB接続を必要としません。

## 主な画面

- `/wines`：ワイン検索・登録
- `/recommendations`：おすすめ検索
- `/customers`：顧客管理
- `/service-records/record`：接客記録の登録
- `/service-records/calendar-new`：営業日と卓の履歴
- `/sales-analysis`：売上分析

## 業務ルール

- 卓を閉じると`CLOSED`になり、営業日カレンダーから履歴として閲覧できます。
- 閉じた卓への新しい注文・提案登録はできません。誤操作時は卓を再開できます。
- 売上は注文の`final_amount`を基準に集計します。
- `final_amount`は実売単価×数量−値引き額です。
- `CONFIRMED`以外の注文は売上集計に含めません。
- 税込・税抜は登録価格の運用に合わせ、現在はアプリ側で税計算を行いません。
- 変更・登録・閉鎖・再開・削除は`audit_logs`に記録します。

## テスト

```powershell
./mvnw.cmd test
```

CIではMavenテストとDockerビルドを実行します。
