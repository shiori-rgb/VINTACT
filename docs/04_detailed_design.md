# VINTACT 詳細設計書（案）

**VIN × TACTICS**
**売上を、偶然に任せない。**

| 項目 | 内容 |
|---|---|
| システム名称 | VINTACT |
| 文書区分 | 詳細設計書（案） |
| バージョン | Draft 1.0 |
| 作成日 | 2026年12月14日 |
| 上位文書 | 企画書、要件定義書 Ver.1.3、基本設計書 Draft 1.0 |
| 状態 | 開発者承認前 |

> 本書は、初期開発を実装可能な粒度へ落とし込むための詳細設計案である。上位文書の確定事項を変更しない。本文中の「案」「推奨」は、開発者の承認前に確定してはならない。

---

## 1. 設計前提と適用範囲

### 1.1 適用範囲

初期開発では、ワインDB、マイワインリスト、5種類の検索・推薦、総合販売戦術推薦、顧客管理、卓単位の接客記録、営業日カレンダー、注文記録、マーケティング分析、実用環境・デモ環境の分離を対象とする。

### 1.2 対象外

在庫管理、グラス販売、提供形式、仕入れ価格、利益率、複数ユーザー管理、店舗共有、POS連携、外部ワインDB自動連携、天気自動取得、生成AIによる自由生成、大規模機械学習、卓別評価グラフ、課金機能は対象外とする。

### 1.3 設計上の区分

| 区分 | 意味 |
|---|---|
| 確定 | 要件定義書・基本設計書で確定している事項 |
| 設計案 | 実装のための提案。承認が必要 |
| 未決 | 上位文書で未確定。選択肢を提示 |

---

## 2. システム構成

### 2.1 採用技術

Java、Spring Boot、Thymeleaf、HTML、CSS、JavaScript、MyBatis、MySQL、Spring Security、Chart.js、Docker、Maven、Git、GitHubを使用する。

### 2.2 アプリケーション構成

```text
Browser
  -> Spring Boot Controller
  -> Service / Recommendation / Analysis
  -> MyBatis Mapper
  -> MySQL
```

パッケージ構成案：

```text
com.vintact
├── config
├── controller
├── dto
│   ├── request
│   └── response
├── entity
├── enumtype
├── mapper
├── recommendation
├── analysis
├── service
├── validation
└── exception
```

### 2.3 環境分離

| 項目 | 実用環境 | デモ環境 |
|---|---|---|
| Spring設定 | `prod` | `demo` |
| DB名案 | `vintact_prod` | `vintact_demo` |
| DBユーザー | `vintact_prod_app` | `vintact_demo_app` |
| データ | 実際の利用データ | 架空データ |
| ログイン | 必須 | 不要 |
| DBアクセス | 実用DBのみ | デモDBのみ |
| 公開 | 非公開 | 公開 |

接続先は環境変数または外部設定で注入し、ソースコードに接続情報・パスワードを記載しない。デモ環境のDBユーザーには実用DBへの権限を付与しない。

---

## 3. データベース物理設計

### 3.1 共通方針

- 文字コードは `utf8mb4`、照合順序は環境で統一する。
- 金額は丸め誤差を避けるため `DECIMAL(12,0)` を基本案とする。
-日時は日本標準時（Asia/Tokyo）で扱う。DBの保存方式はインフラ確定時に決定する。
- IDは `BIGINT UNSIGNED AUTO_INCREMENT` を基本案とする。
- 作成日時・更新日時を主要テーブルに持たせる。
- 過去価格は履歴値として提案・注文側に保存する。
- 物理削除を避ける対象は論理削除フラグまたは状態値で管理する。

### 3.2 テーブル一覧

| テーブル | 役割 |
|---|---|
| `wines` | 銘柄共通情報 |
| `wine_vintages` | ヴィンテージ別情報 |
| `wine_varieties` | ブドウ品種マスタ案 |
| `wine_vintage_varieties` | 品種と比率の関連案 |
| `wine_aromas` | 香りタグマスタ案 |
| `wine_vintage_aromas` | 香りタグ関連案 |
| `my_wines` | 通常取り扱う銘柄・販売価格 |
| `business_days` | 営業日 |
| `customers` | 顧客プロフィール |
| `service_tables` | 卓・接客 |
| `wine_proposals` | ワイン提案 |
| `proposal_tactics` | 推薦・使用戦術 |
| `orders` | ボトル1本単位の注文 |
| `customer_reactions` | 顧客反応 |
| `purchase_reasons` | 購買動機マスタ案 |
| `proposal_purchase_reasons` | 購買動機関連案 |
| `rejection_reasons` | 見送り理由マスタ案 |
| `proposal_rejection_reasons` | 見送り理由関連案 |
| `recommendation_logs` | 推薦利用履歴 |
| `app_users` | 実用環境の本人用アカウント |

### 3.3 `wines`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | ワインID |
| `name` | VARCHAR(200) | NOT NULL | 銘柄名 |
| `original_name` | VARCHAR(200) | NULL | 原語表記 |
| `producer` | VARCHAR(200) | NOT NULL | 生産者 |
| `wine_type` | VARCHAR(30) | NOT NULL | ワイン種類 |
| `country` | VARCHAR(100) | NOT NULL | 生産国 |
| `region` | VARCHAR(150) | NULL | 産地 |
| `appellation` | VARCHAR(150) | NULL | 原産地呼称 |
| `reference_price` | DECIMAL(12,0) | NULL | 参考価格 |
| `image_path` | VARCHAR(500) | NULL | 画像参照先 |
| `source_text` | VARCHAR(1000) | NULL | 情報出典 |
| `is_deleted` | BOOLEAN | NOT NULL DEFAULT FALSE | 論理削除 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

同一銘柄の重複防止は、生産者・銘柄名・原語表記等の候補検索とアプリケーションチェックで行う。完全一致の一意制約は表記揺れを確認してから決定する。

### 3.4 `wine_vintages`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | ヴィンテージID |
| `wine_id` | BIGINT UNSIGNED | FK, NOT NULL | `wines.id` |
| `vintage_year` | SMALLINT UNSIGNED | NULL | 年。NVはNULL＋状態値案 |
| `vintage_label` | VARCHAR(20) | NOT NULL | 年またはNV |
| `alcohol_percent` | DECIMAL(4,1) | NULL | 度数 |
| `sweetness` | TINYINT UNSIGNED | NULL | 甘味1〜5 |
| `acidity` | TINYINT UNSIGNED | NULL | 酸味1〜5 |
| `tannin` | TINYINT UNSIGNED | NULL | 渋味1〜5 |
| `fruitiness` | TINYINT UNSIGNED | NULL | 果実味1〜5 |
| `body` | TINYINT UNSIGNED | NULL | ボディ1〜5 |
| `finish` | TINYINT UNSIGNED | NULL | 余韻1〜5 |
| `story_text` | TEXT | NULL | 商品価値説明 |
| `manufacturing_text` | TEXT | NULL | 製法・熟成 |
| `pairing_text` | TEXT | NULL | 料理との相性 |
| `rarity_text` | TEXT | NULL | 確認済み希少性 |
| `award_text` | TEXT | NULL | 確認済み評価 |
| `source_text` | VARCHAR(1000) | NULL | 出典 |
| `is_deleted` | BOOLEAN | NOT NULL DEFAULT FALSE | 論理削除 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

特徴量の範囲は `NULL` または1〜5とし、未登録値を0や平均値で補完しない。`vintage_label` は表示上の値、`vintage_year` は年検索用とする案である。

### 3.5 `my_wines`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | マイワインID |
| `wine_id` | BIGINT UNSIGNED | FK, NOT NULL | 銘柄 |
| `wine_vintage_id` | BIGINT UNSIGNED | FK, NULL | ヴィンテージ |
| `bottle_price` | DECIMAL(12,0) | NOT NULL | 現在の税込ボトル価格 |
| `memo` | TEXT | NULL | 個人メモ |
| `is_active` | BOOLEAN | NOT NULL DEFAULT TRUE | 取り扱い中 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

在庫、提供可否、グラス価格、仕入れ価格は保持しない。初期開発では本人の1リストを前提とする。

### 3.6 `business_days`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 営業日ID |
| `business_date` | DATE | NOT NULL UNIQUE案 | 営業日 |
| `note` | VARCHAR(500) | NULL | 営業日メモ |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

営業日の指定方法が未決のため、初期案では利用者が営業日を指定して作成する。日付の重複許可は要承認。

### 3.7 `customers`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 顧客ID |
| `management_name` | VARCHAR(100) | NULL | 管理用名称 |
| `management_code` | VARCHAR(50) | NULL | 管理番号 |
| `knowledge_level` | VARCHAR(30) | NULL | 知識量 |
| `interest_level` | VARCHAR(30) | NULL | 関心度 |
| `usual_price_min` | DECIMAL(12,0) | NULL | 通常価格帯下限 |
| `usual_price_max` | DECIMAL(12,0) | NULL | 通常価格帯上限 |
| `explicit_preferences` | TEXT | NULL | 本人発言 |
| `memo` | TEXT | NULL | 接客メモ |
| `is_deleted` | BOOLEAN | NOT NULL DEFAULT FALSE | 論理削除 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

実名、電話番号、住所、勤務先、連絡先は保持しない。自由記述に個人識別情報を記載しない注意を画面に表示する。

### 3.8 `service_tables`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 卓・接客ID |
| `business_day_id` | BIGINT UNSIGNED | FK, NOT NULL | 営業日 |
| `customer_id` | BIGINT UNSIGNED | FK, NULL | 顧客 |
| `table_label` | VARCHAR(50) | NULL | 卓番号・管理名称 |
| `visited_at` | DATETIME | NOT NULL | 接客日時 |
| `guest_count` | SMALLINT UNSIGNED | NULL | 来店人数 |
| `companion_relation` | VARCHAR(50) | NULL | 同席者関係 |
| `visit_purpose` | VARCHAR(50) | NULL | 来店目的 |
| `visit_type` | VARCHAR(30) | NULL | 初来店・リピーター |
| `weather` | VARCHAR(30) | NULL | 天気 |
| `temperature` | DECIMAL(4,1) | NULL | 気温 |
| `budget` | DECIMAL(12,0) | NULL | 当日予算 |
| `preferred_taste` | VARCHAR(500) | NULL | 希望味わい |
| `preferred_wine_text` | VARCHAR(500) | NULL | 好きな銘柄 |
| `interest_level` | VARCHAR(30) | NULL | 関心度 |
| `knowledge_level` | VARCHAR(30) | NULL | 知識量 |
| `has_food` | BOOLEAN | NULL | 食事の有無 |
| `reflection` | TEXT | NULL | 振り返り |
| `status` | VARCHAR(20) | NOT NULL | ACTIVE/DELETED案 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

同一物理卓の再利用は許可する。`service_tables.id`を接客記録の識別子とし、物理卓番号とは区別する。

### 3.9 `wine_proposals`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 提案ID |
| `service_table_id` | BIGINT UNSIGNED | FK, NOT NULL | 卓 |
| `wine_id` | BIGINT UNSIGNED | FK, NOT NULL | 提案銘柄 |
| `wine_vintage_id` | BIGINT UNSIGNED | FK, NULL | 提案ヴィンテージ |
| `proposed_price` | DECIMAL(12,0) | NOT NULL | 提案時価格 |
| `proposed_at` | DATETIME | NOT NULL | 提案日時 |
| `proposal_order` | SMALLINT UNSIGNED | NULL | 提案順序 |
| `trigger_type` | VARCHAR(30) | NULL | 提案のきっかけ3分類 |
| `order_timing` | VARCHAR(20) | NULL | FIRST/ADDITIONAL案 |
| `appeal_points` | TEXT | NULL | 実際に提示した訴求ポイント |
| `actual_talk` | TEXT | NULL | 実際の接客トーク |
| `recommendation_used` | BOOLEAN | NOT NULL DEFAULT FALSE | 推薦利用 |
| `result_type` | VARCHAR(30) | NOT NULL | 提案結果 |
| `result_basis` | VARCHAR(20) | NULL | 本人発言・推測・不明 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

`result_type` は「提案銘柄注文」「提案銘柄見送り」「別銘柄注文」「ワイン注文なし」「検討中」「結果不明」を表す。提案を伴わない注文は `orders` に直接登録可能とする。

実装上のコード値は、提案銘柄注文=`PROPOSED_WINE_ORDERED`、提案見送り=`PROPOSAL_DECLINED`、別銘柄注文=`OTHER_WINE_ORDERED`、ワイン注文なし=`NO_WINE_ORDERED`、検討中=`RESULT_PENDING`、結果不明=`RESULT_UNKNOWN`とする案である。


### 3.10 `proposal_tactics`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 戦術記録ID |
| `proposal_id` | BIGINT UNSIGNED | FK, NOT NULL | 提案 |
| `tactic_code` | VARCHAR(30) | NOT NULL | ST-001等 |
| `recommended` | BOOLEAN | NOT NULL | 推薦されたか |
| `used` | BOOLEAN | NOT NULL | 実際に使用したか |
| `reason_text` | VARCHAR(1000) | NULL | 推薦理由 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |

推薦された戦術と実際に使用した戦術を別フラグで保持する。

### 3.11 `orders`

注文はワインボトル1本につき1レコードとする。同一の接客記録に複数の注文を登録できる。初期開発では1注文に複数明細を持たせる会計モデルを採用しないため、`orders`と`order_items`は分離しない。

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 注文ID |
| `service_table_id` | BIGINT UNSIGNED | FK, NOT NULL | 接客記録・内部卓 |
| `proposal_id` | BIGINT UNSIGNED | FK, NULL | 関連するワイン提案 |
| `wine_id` | BIGINT UNSIGNED | FK, NOT NULL | 注文ワイン |
| `wine_vintage_id` | BIGINT UNSIGNED | FK, NULL | 注文ヴィンテージ |
| `ordered_at` | DATETIME | NOT NULL | 注文日時 |
| `order_timing` | VARCHAR(20) | NOT NULL | FIRST/ADDITIONAL案 |
| `bottle_price` | DECIMAL(12,0) | NOT NULL | 注文時の販売価格 |
| `discount_amount` | DECIMAL(12,0) | NOT NULL DEFAULT 0 | ボトル単位の値引き額 |
| `final_amount` | DECIMAL(12,0) | NOT NULL | 値引き後の販売金額 |
| `status` | VARCHAR(20) | NOT NULL | CONFIRMED/CANCELLED案 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

業務制約は `bottle_price >= 0`、`discount_amount >= 0`、`discount_amount <= bottle_price`、`final_amount = bottle_price - discount_amount` とする。販売価格はマイワインリストから銘柄選択時に初期入力するが、注文保存時にService層で再計算・確定する。JavaScriptは入力中の表示補助にのみ使用する。

グラス販売、在庫減算、サービス料、席料、ワイン以外の代金、注文全体への一括値引き、複雑な決済処理は保持・実装しない。注文金額と明細金額を別管理する構造は採用せず、`final_amount`を注文金額かつ分析対象金額とする。

注文状態と提案結果の連動を次のように確定する。

| 操作 | 注文状態 | 関連提案の結果 |
|---|---|---|
| 提案なしで注文登録 | `CONFIRMED` | 提案成立率の対象外 |
| 提案ワインの注文登録 | `CONFIRMED` | `PROPOSED_WINE_ORDERED` |
| 別ワインの注文登録 | `CONFIRMED` | `OTHER_WINE_ORDERED` |
| 提案の見送り登録 | — | `PROPOSAL_DECLINED` |
| 注文の取消 | `CANCELLED` | 関連する確定注文が他にない場合は`RESULT_UNKNOWN` |
| 結果未入力 | — | `RESULT_PENDING` |

提案なし注文は提案単位の成立率に含めない。取消注文は売上・成立率・追加注文率から除外する。注文登録・提案結果更新は同一トランザクションで行う。

### 3.12 反応・理由テーブル

`customer_reactions`：

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 反応ID |
| `proposal_id` | BIGINT UNSIGNED | FK, NOT NULL | ワイン提案 |
| `reaction_type` | VARCHAR(30) | NOT NULL | 非常に好評〜反応不明 |
| `customer_statement` | TEXT | NULL | 顧客本人の発言 |
| `staff_note` | TEXT | NULL | 補足メモ |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

`customer_reactions` は `proposal_id` に関連付け、顧客反応をワイン提案単位で管理する。同一の接客記録に複数提案がある場合も、どの提案に対する反応かを特定できるようにする。`reaction_type` の「反応不明・未確認」は「不評」等の否定的反応と別の値として保持する。

`purchase_reasons` / `proposal_purchase_reasons` は複数選択に対応する。`rejection_reasons` / `proposal_rejection_reasons` も同様とし、各関連テーブルに `basis_type`（CUSTOMER_SAID / STAFF_GUESS / UNKNOWN案）を保持する。

### 3.13 `recommendation_logs`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | 推薦ログID |
| `service_table_id` | BIGINT UNSIGNED | FK, NULL | 対象卓 |
| `search_type` | VARCHAR(30) | NOT NULL | 検索種別 |
| `input_snapshot` | JSON | NOT NULL | 推薦入力の保存案 |
| `result_snapshot` | JSON | NOT NULL | 表示結果の保存案 |
| `used_for_proposal` | BOOLEAN | NOT NULL DEFAULT FALSE | 提案利用 |
| `created_at` | DATETIME | NOT NULL | 実行日時 |

JSON保存の採用は未決。採用しない場合は検索条件と結果を正規化した子テーブルに分離する。

### 3.14 `app_users`

| カラム | 型 | 制約 | 内容 |
|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK | ユーザーID |
| `username` | VARCHAR(100) | NOT NULL UNIQUE | ログイン名 |
| `password_hash` | VARCHAR(255) | NOT NULL | ハッシュ化済みパスワード |
| `role` | VARCHAR(30) | NOT NULL | OWNER案 |
| `enabled` | BOOLEAN | NOT NULL DEFAULT TRUE | 有効状態 |
| `created_at` | DATETIME | NOT NULL | 作成日時 |
| `updated_at` | DATETIME | NOT NULL | 更新日時 |

初期開発では本人専用1アカウントを想定するが、認証情報の初期登録方法は未決とする。

### 3.15 インデックス案

- `wines(name, producer, country)`
- `wine_vintages(wine_id, vintage_year)`
- `my_wines(is_active, wine_id)`
- `business_days(business_date)`
- `service_tables(business_day_id, visited_at)`
- `wine_proposals(service_table_id, proposed_at, result_type)`
- `orders(service_table_id, wine_id, ordered_at, status)`

### 3.16 全テーブル物理定義の補完

本節は、3.2〜3.15で定義したテーブルを含む全テーブルの統合確認用である。前節と重複する項目は同じ定義を指し、本節で追加する関連テーブル・中間テーブルの定義を含めて物理設計の基準とする。

#### 3.16.1 `wine_varieties`

役割：ブドウ品種の分類マスタ。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `code` | VARCHAR(50) | — | — | ○ | ○ | — |
| `name` | VARCHAR(100) | — | — | ○ | — | — |
| `sort_order` | SMALLINT UNSIGNED | — | — | ○ | — | 0 |
| `is_active` | BOOLEAN | — | — | ○ | — | TRUE |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

インデックス：`uk_wine_varieties_code(code)`、`idx_wine_varieties_active(is_active, sort_order)`。`wine_vintage_varieties`から参照される。利用実績がある品種は物理削除せず`is_active = FALSE`とする。名称変更は過去分析へ反映するため、表示履歴の要否を運用設計で確認する。

#### 3.16.2 `wine_vintage_varieties`

役割：ヴィンテージとブドウ品種の多対多関連およびブレンド比率。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `wine_vintage_id` | BIGINT UNSIGNED | ○ | `wine_vintages.id` | ○ | 複合PK | — |
| `variety_id` | BIGINT UNSIGNED | ○ | `wine_varieties.id` | ○ | 複合PK | — |
| `blend_ratio` | DECIMAL(5,2) | — | — | NULL可 | — | NULL |
| `created_at` | DATETIME | — | — | ○ | — | — |

インデックス：複合主キー`(wine_vintage_id, variety_id)`、`idx_wvv_variety(variety_id)`。親ヴィンテージまたは品種の削除時は、参照整合性を維持するためRESTRICTを推奨する。比率の合計検証はService層で行い、未登録比率はNULLとする。

#### 3.16.3 `wine_aromas`

役割：香りタグの分類マスタ。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `code` | VARCHAR(50) | — | — | ○ | ○ | — |
| `name` | VARCHAR(100) | — | — | ○ | — | — |
| `category` | VARCHAR(50) | — | — | ○ | — | — |
| `sort_order` | SMALLINT UNSIGNED | — | — | ○ | — | 0 |
| `is_active` | BOOLEAN | — | — | ○ | — | TRUE |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

インデックス：`uk_wine_aromas_code(code)`、`idx_wine_aromas_category(category, sort_order)`。`wine_vintage_aromas`から参照される。利用済みタグは論理的に無効化する。

#### 3.16.4 `wine_vintage_aromas`

役割：ヴィンテージと香りタグの多対多関連。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `wine_vintage_id` | BIGINT UNSIGNED | ○ | `wine_vintages.id` | ○ | 複合PK | — |
| `aroma_id` | BIGINT UNSIGNED | ○ | `wine_aromas.id` | ○ | 複合PK | — |
| `note` | VARCHAR(500) | — | — | NULL可 | — | NULL |
| `created_at` | DATETIME | — | — | ○ | — | — |

インデックス：複合主キー`(wine_vintage_id, aroma_id)`、`idx_wva_aroma(aroma_id)`。親データの削除はRESTRICTを推奨する。

#### 3.16.5 `customer_reactions`

役割：ワイン提案に対する顧客反応。卓単位・注文単位ではなく提案単位で管理する。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `proposal_id` | BIGINT UNSIGNED | — | `wine_proposals.id` | ○ | ○ | — |
| `reaction_type` | VARCHAR(30) | — | — | ○ | — | `UNKNOWN` |
| `customer_statement` | TEXT | — | — | NULL可 | — | NULL |
| `staff_note` | TEXT | — | — | NULL可 | — | NULL |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

反応分類案：`VERY_POSITIVE`（非常に好評）、`POSITIVE`（好評）、`NEUTRAL`（普通）、`NEGATIVE`（不評）、`VERY_NEGATIVE`（非常に不評）、`UNKNOWN`（反応不明・未確認）。`UNKNOWN`を否定的反応として集計しない。

インデックス：`uk_reactions_proposal(proposal_id)`、`idx_reactions_type(reaction_type)`。1提案につき顧客反応は1件とし、追記ではなく同一レコードを更新する。提案削除時は履歴保全のため提案を論理削除し、反応は保持する。物理削除を採用する場合はRESTRICTとする。

#### 3.16.6 `purchase_reasons`

役割：注文成立時の購買動機マスタ。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `code` | VARCHAR(50) | — | — | ○ | ○ | — |
| `name` | VARCHAR(100) | — | — | ○ | — | — |
| `category` | VARCHAR(50) | — | — | ○ | — | — |
| `sort_order` | SMALLINT UNSIGNED | — | — | ○ | — | 0 |
| `is_active` | BOOLEAN | — | — | ○ | — | TRUE |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

分類案：味わい・香り、好きな品種、好きな銘柄との類似、過去の飲用経験、ブランド・知名度、希少性、生産者のストーリー、価格への納得、従業員の推薦、同席者の希望、記念日・特別感、新しいワインへの興味、料理との相性、その他、理由不明。

インデックス：`uk_purchase_reasons_code(code)`、`idx_purchase_reasons_active(is_active, sort_order)`。利用済み理由は無効化し、過去記録の表示名を維持する。

#### 3.16.7 `proposal_purchase_reasons`

役割：注文成立したワイン提案と購買動機の多対多関連。購買結果に関連付ける。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `proposal_id` | BIGINT UNSIGNED | ○ | `wine_proposals.id` | ○ | 複合PK | — |
| `purchase_reason_id` | BIGINT UNSIGNED | ○ | `purchase_reasons.id` | ○ | 複合PK | — |
| `basis_type` | VARCHAR(20) | — | — | ○ | — | `UNKNOWN` |
| `note` | VARCHAR(500) | — | — | NULL可 | — | NULL |
| `created_at` | DATETIME | — | — | ○ | — | — |

`basis_type`案：`CUSTOMER_STATED`（顧客本人の発言）、`STAFF_GUESS`（従業員の推測）、`UNKNOWN`（不明）。インデックス：複合主キー、`idx_ppr_reason(purchase_reason_id)`。提案削除時は関連行をCASCADEする案とする。

#### 3.16.8 `rejection_reasons`

役割：見送られた提案の理由マスタ。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `code` | VARCHAR(50) | — | — | ○ | ○ | — |
| `name` | VARCHAR(100) | — | — | ○ | — | — |
| `sort_order` | SMALLINT UNSIGNED | — | — | ○ | — | 0 |
| `is_active` | BOOLEAN | — | — | ○ | — | TRUE |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

分類案：予算不一致、味わいが好みに不一致、希望銘柄ではない、商品への興味がない、別ワインを希望、ワインを注文する予定がない、提案への反応が薄い、提供できなかった、その他、理由不明。

インデックス：`uk_rejection_reasons_code(code)`、`idx_rejection_reasons_active(is_active, sort_order)`。利用済み理由は論理的に無効化する。

#### 3.16.9 `proposal_rejection_reasons`

役割：見送られたワイン提案と見送り理由の多対多関連。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `proposal_id` | BIGINT UNSIGNED | ○ | `wine_proposals.id` | ○ | 複合PK | — |
| `rejection_reason_id` | BIGINT UNSIGNED | ○ | `rejection_reasons.id` | ○ | 複合PK | — |
| `basis_type` | VARCHAR(20) | — | — | ○ | — | `UNKNOWN` |
| `note` | VARCHAR(500) | — | — | NULL可 | — | NULL |
| `created_at` | DATETIME | — | — | ○ | — | — |

インデックス：複合主キー、`idx_prr_reason(rejection_reason_id)`。見送り結果でない提案への登録可否はService層で検証する。提案削除時はCASCADE案とする。

#### 3.16.10 `recommendation_logs`

役割：推薦の入力条件、結果、提案への利用状況を保存する履歴。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `service_table_id` | BIGINT UNSIGNED | — | `service_tables.id` | NULL可 | — | NULL |
| `search_type` | VARCHAR(30) | — | — | ○ | — | — |
| `input_snapshot` | JSON | — | — | ○ | — | — |
| `result_snapshot` | JSON | — | — | ○ | — | — |
| `used_for_proposal` | BOOLEAN | — | — | ○ | — | FALSE |
| `created_at` | DATETIME | — | — | ○ | — | — |

インデックス：`idx_recommendation_logs_table(service_table_id, created_at)`、`idx_recommendation_logs_type(search_type, created_at)`。接客記録削除後も分析監査に必要な場合はログを保持し、`service_table_id`をNULLにする案とする。JSON内に実顧客の直接識別情報を保存しない。

#### 3.16.11 `app_users`

役割：実用環境の本人専用認証情報。

| カラム | データ型 | PK | FK | NOT NULL | UNIQUE | 初期値 |
|---|---|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | ○ | — | ○ | — | AUTO_INCREMENT |
| `username` | VARCHAR(100) | — | — | ○ | ○ | — |
| `password_hash` | VARCHAR(255) | — | — | ○ | — | — |
| `role` | VARCHAR(30) | — | — | ○ | — | `OWNER` |
| `enabled` | BOOLEAN | — | — | ○ | — | TRUE |
| `created_at` | DATETIME | — | — | ○ | — | — |
| `updated_at` | DATETIME | — | — | ○ | — | — |

インデックス：`uk_app_users_username(username)`。初期開発では1アカウント案。認証情報の初期投入は環境変数または手動管理SQLで行い、パスワード平文を保存しない。アカウント削除は物理削除ではなく無効化を推奨する。

#### 3.16.12 既存主要テーブルの関連・削除更新方針

| テーブル | 主な関連 | 削除・更新時の取り扱い |
|---|---|---|
| `wines` | `wine_vintages`、`my_wines`、`orders`、`wine_proposals` | 実績がある場合は論理削除。ID・履歴は保持 |
| `wine_vintages` | 品種、香り、マイワイン、提案、注文 | 参照中はRESTRICT。表示情報の更新は履歴影響を確認 |
| `my_wines` | `wines`、推薦候補 | 取扱終了は`is_active = FALSE`。過去履歴は保持 |
| `business_days` | `service_tables` | 卓が存在する場合はRESTRICT。営業日は変更履歴を確認 |
| `customers` | `service_tables` | 実績がある場合は論理削除。卓の顧客IDは保持またはNULL化を承認 |
| `service_tables` | 提案、注文、推薦ログ | 論理削除を推奨。分析対象から除外する |
| `wine_proposals` | 戦術、反応、購買動機、見送り理由、注文 | 論理削除を推奨。関連履歴は保持 |
| `orders` | 接客記録、提案、ワイン | 取消は`status = CANCELLED`。物理削除しない |

外部キーの基本方針は、履歴データを持つ親テーブルではRESTRICTまたは論理削除、純粋な中間テーブルでは親削除時CASCADE、任意関連の推薦ログではSET NULLを推奨する。最終的な`ON DELETE`・`ON UPDATE`句はDDL作成前に承認する。

#### 3.16.13 全テーブル整合性確認

テーブル一覧、ER図、物理定義の対応は次のとおりである。

| テーブル一覧 | 物理定義 | ER図 | 状態 |
|---|---|---|---|
| `wines` | 3.3 | あり | 定義済み |
| `wine_vintages` | 3.4 | あり | 定義済み |
| `wine_varieties` | 3.16.1 | あり | 補完済み |
| `wine_vintage_varieties` | 3.16.2 | あり | 補完済み |
| `wine_aromas` | 3.16.3 | あり | 補完済み |
| `wine_vintage_aromas` | 3.16.4 | あり | 補完済み |
| `my_wines` | 3.5 | あり | 定義済み |
| `business_days` | 3.6 | あり | 定義済み |
| `customers` | 3.7 | あり | 定義済み |
| `service_tables` | 3.8 | あり | 定義済み |
| `wine_proposals` | 3.9 | あり | 定義済み |
| `proposal_tactics` | 3.10 | あり | 定義済み |
| `orders` | 3.11 | あり | 定義済み |
| `customer_reactions` | 3.16.5 | あり | 補完済み |
| `purchase_reasons` | 3.16.6 | あり | 補完済み |
| `proposal_purchase_reasons` | 3.16.7 | あり | 補完済み |
| `rejection_reasons` | 3.16.8 | あり | 補完済み |
| `proposal_rejection_reasons` | 3.16.9 | あり | 補完済み |
| `recommendation_logs` | 3.16.10 | あり | 補完済み |
| `app_users` | 3.16.11 | あり | 補完済み |

分類項目は提案であり、開発者確認後にコード値として確定する。

#### 3.16.14 顧客反応の一意性と卓単位表示

顧客反応は「1ワイン提案につき1件」とする。`customer_reactions.proposal_id`にUNIQUE制約を設定し、反応の追記ではなく更新として扱う。

一方、画面上は接客記録・内部卓を親として、同じ卓に属する複数の提案をまとめて表示する。

```text
接客記録（service_tables）
 ├─ 提案A ─ 顧客反応A
 ├─ 提案B ─ 顧客反応B
 └─ 提案C ─ 顧客反応C
```

これにより、分析単位は提案単位のまま、利用者は1回の接客全体を卓単位で確認できる。卓単位の反応を別途作成しないため、反応の二重計上を防止できる。

#### 3.16.15 外部キー候補と採否

外部キーは、参照先が削除・変更された際に孤立データを作らないために使用する。初期開発では、以下の外部キーを実装する。

| 子テーブル | カラム | 親テーブル | 必要性 | 採否・方針 |
|---|---|---|---|---|
| `wine_vintages` | `wine_id` | `wines.id` | 銘柄のないヴィンテージを防ぐ | 実装 |
| `wine_vintage_varieties` | `wine_vintage_id` | `wine_vintages.id` | 品種関連の孤立を防ぐ | 実装 |
| `wine_vintage_varieties` | `variety_id` | `wine_varieties.id` | 未定義品種を防ぐ | 実装 |
| `wine_vintage_aromas` | `wine_vintage_id` | `wine_vintages.id` | 香り関連の孤立を防ぐ | 実装 |
| `wine_vintage_aromas` | `aroma_id` | `wine_aromas.id` | 未定義タグを防ぐ | 実装 |
| `my_wines` | `wine_id` | `wines.id` | 取り扱い対象をワインDBへ限定 | 実装 |
| `my_wines` | `wine_vintage_id` | `wine_vintages.id` | ヴィンテージを指定する場合の整合性 | NULL許可で実装 |
| `service_tables` | `business_day_id` | `business_days.id` | 営業日不明の接客記録を防ぐ | 実装 |
| `service_tables` | `customer_id` | `customers.id` | 顧客との任意関連 | NULL許可で実装 |
| `wine_proposals` | `service_table_id` | `service_tables.id` | 親接客のない提案を防ぐ | 実装 |
| `wine_proposals` | `wine_id` | `wines.id` | 対象ワインを特定 | 実装 |
| `wine_proposals` | `wine_vintage_id` | `wine_vintages.id` | ヴィンテージ任意関連 | NULL許可で実装 |
| `proposal_tactics` | `proposal_id` | `wine_proposals.id` | 提案に属さない戦術を防ぐ | 実装 |
| `orders` | `service_table_id` | `service_tables.id` | 卓別注文表示・集計に必要 | 実装 |
| `orders` | `proposal_id` | `wine_proposals.id` | 提案との成立関連を保持 | NULL許可で実装 |
| `orders` | `wine_id` | `wines.id` | 注文ワインを特定 | 実装 |
| `orders` | `wine_vintage_id` | `wine_vintages.id` | ヴィンテージ任意関連 | NULL許可で実装 |
| `customer_reactions` | `proposal_id` | `wine_proposals.id` | 1提案1反応を保証 | UNIQUE付きで実装 |
| `proposal_purchase_reasons` | `proposal_id` | `wine_proposals.id` | 購買動機を提案へ関連付け | 実装 |
| `proposal_purchase_reasons` | `purchase_reason_id` | `purchase_reasons.id` | 動機マスタとの整合性 | 実装 |
| `proposal_rejection_reasons` | `proposal_id` | `wine_proposals.id` | 見送り理由を提案へ関連付け | 実装 |
| `proposal_rejection_reasons` | `rejection_reason_id` | `rejection_reasons.id` | 理由マスタとの整合性 | 実装 |
| `recommendation_logs` | `service_table_id` | `service_tables.id` | 卓との推薦履歴関連 | NULL許可で実装 |

`app_users`は初期開発で本人専用の独立認証情報であり、業務データと直接関連付けないため、業務テーブルへの外部キーは設けない。

更新時は主キー変更を許可せず、`ON UPDATE RESTRICT`を基本とする。履歴を持つ親の削除は論理削除を基本とし、物理削除時は中間テーブルのみCASCADE、任意関連はSET NULL、履歴を持つ参照はRESTRICTとする。

初期開発で採用する外部キー動作を次のように確定する。

| 外部キー | ON DELETE | ON UPDATE |
|---|---|---|
| `wine_vintages.wine_id` | RESTRICT | RESTRICT |
| `wine_vintage_varieties.wine_vintage_id` | CASCADE | RESTRICT |
| `wine_vintage_varieties.variety_id` | RESTRICT | RESTRICT |
| `wine_vintage_aromas.wine_vintage_id` | CASCADE | RESTRICT |
| `wine_vintage_aromas.aroma_id` | RESTRICT | RESTRICT |
| `my_wines.wine_id` | RESTRICT | RESTRICT |
| `my_wines.wine_vintage_id` | SET NULL | RESTRICT |
| `service_tables.business_day_id` | RESTRICT | RESTRICT |
| `service_tables.customer_id` | SET NULL | RESTRICT |
| `wine_proposals.service_table_id` | RESTRICT | RESTRICT |
| `wine_proposals.wine_id` | RESTRICT | RESTRICT |
| `wine_proposals.wine_vintage_id` | SET NULL | RESTRICT |
| `proposal_tactics.proposal_id` | CASCADE | RESTRICT |
| `orders.service_table_id` | RESTRICT | RESTRICT |
| `orders.proposal_id` | SET NULL | RESTRICT |
| `orders.wine_id` | RESTRICT | RESTRICT |
| `orders.wine_vintage_id` | SET NULL | RESTRICT |
| `customer_reactions.proposal_id` | CASCADE | RESTRICT |
| `proposal_purchase_reasons.proposal_id` | CASCADE | RESTRICT |
| `proposal_purchase_reasons.purchase_reason_id` | RESTRICT | RESTRICT |
| `proposal_rejection_reasons.proposal_id` | CASCADE | RESTRICT |
| `proposal_rejection_reasons.rejection_reason_id` | RESTRICT | RESTRICT |
| `recommendation_logs.service_table_id` | SET NULL | RESTRICT |

---

## 4. ER図

```mermaid
erDiagram
    WINES ||--o{ WINE_VINTAGES : has
    WINE_VARIETIES ||--o{ WINE_VINTAGE_VARIETIES : classifies
    WINE_VINTAGES ||--o{ WINE_VINTAGE_VARIETIES : uses
    WINE_AROMAS ||--o{ WINE_VINTAGE_AROMAS : tags
    WINE_VINTAGES ||--o{ WINE_VINTAGE_AROMAS : has
    WINES ||--o{ MY_WINES : listed
    WINE_VINTAGES ||--o{ MY_WINES : uses
    BUSINESS_DAYS ||--o{ SERVICE_TABLES : contains
    CUSTOMERS o|--o{ SERVICE_TABLES : relates
    SERVICE_TABLES ||--o{ WINE_PROPOSALS : receives
    WINE_PROPOSALS ||--o{ PROPOSAL_TACTICS : has
    SERVICE_TABLES ||--o{ ORDERS : has
    WINES ||--o{ ORDERS : ordered
    WINE_VINTAGES o|--o{ ORDERS : ordered_vintage
    WINE_PROPOSALS o|--o{ ORDERS : leads_to
    WINE_PROPOSALS o|--o{ RECOMMENDATION_LOGS : uses
    SERVICE_TABLES o|--o{ RECOMMENDATION_LOGS : context
    WINE_PROPOSALS ||--o{ CUSTOMER_REACTIONS : receives
    WINE_PROPOSALS ||--o{ PROPOSAL_PURCHASE_REASONS : records
    PURCHASE_REASONS ||--o{ PROPOSAL_PURCHASE_REASONS : classifies
    WINE_PROPOSALS ||--o{ PROPOSAL_REJECTION_REASONS : records
    REJECTION_REASONS ||--o{ PROPOSAL_REJECTION_REASONS : classifies
    APP_USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
    }
```

品種・香り・購買動機・見送り理由をマスタ化するか、コード値としてJava Enumで管理するかは未決。変更頻度が高いものはマスタ、固定的な状態値はEnumを推奨する。

---

## 5. クラス構成と責務

### 5.1 Entity

| クラス | 責務 |
|---|---|
| `Wine` | 銘柄共通情報 |
| `WineVintage` | ヴィンテージ・特徴量 |
| `MyWine` | 通常取り扱いと現在価格 |
| `BusinessDay` | 営業日 |
| `Customer` | 顧客プロフィール |
| `ServiceTable` | 卓・接客状況 |
| `WineProposal` | 提案履歴 |
| `ProposalTactic` | 推薦・使用戦術 |
| `Order` | 注文ヘッダ |
| `OrderItem` | 注文明細 |
| `CustomerReaction` | 顧客反応 |

Entityは永続化データの表現に限定し、画面入力はRequest DTO、表示はResponse DTOを使用する。

### 5.2 Controller

| クラス | 主な責務 |
|---|---|
| `HomeController` | ホーム表示、卓新規登録への導線 |
| `AuthController` | 実用環境ログイン画面 |
| `WineController` | ワイン一覧・詳細・登録・編集 |
| `MyWineController` | マイワイン登録・価格変更・除外 |
| `SearchController` | 条件、好み、状況、顧客別検索 |
| `UnifiedRecommendationController` / `RecommendationApiController` | ワイン提案画面・推薦結果API |
| `CustomerController` | 顧客一覧・登録・編集 |
| `BusinessDayController` | 営業日・カレンダー |
| `ServiceRecordController` | 接客記録登録・一覧・詳細・編集・削除。内部の卓単位データを扱う |
| `ProposalController` | 提案の追加・編集・削除 |
| `OrderController` | 注文・明細の追加・編集・取消 |
| `AnalysisController` | KPI・詳細分析 |

Controllerは認証、入力受付、Service呼び出し、画面遷移のみを担当し、推薦計算やSQLを直接実行しない。

### 5.3 Service

| クラス | 責務 |
|---|---|
| `WineService` | ワイン登録・検索・詳細 |
| `MyWineService` | 取扱銘柄と価格管理 |
| `CustomerService` | 顧客プロフィール・嗜好 |
| `BusinessDayService` | 営業日取得・作成 |
| `ServiceTableService` | 卓の登録・詳細・編集・削除 |
| `ProposalService` | 提案・戦術・結果 |
| `OrderService` | 注文・明細・取消 |
| `RecommendationService` | 候補除外・スコア・理由 |
| `TacticService` | 戦術・訴求ポイント・トーク |
| `AnalysisService` | KPI・分析条件・集計 |

登録・注文・削除など複数テーブルを更新する処理はServiceのトランザクション境界で管理する。

### 5.4 Mapper

`WineMapper`、`MyWineMapper`、`CustomerMapper`、`BusinessDayMapper`、`ServiceTableMapper`、`ProposalMapper`、`OrderMapper`、`AnalysisMapper`等を設ける。複雑な分析SQLは`AnalysisMapper`に集約し、画面単位ではなく責務単位で管理する。

---

## 6. URL・HTTPメソッド

| メソッド | URL | 役割 |
|---|---|---|
| GET | `/` | サービス紹介またはホーム |
| GET | `/login` | ログイン画面 |
| POST | `/login` | Spring Security認証 |
| GET | `/home` | ホーム |
| GET | `/wines` | ワイン検索・一覧 |
| GET | `/wines/{id}` | ワイン詳細 |
| GET | `/wines/new` | ワイン登録画面 |
| POST | `/wines` | ワイン登録 |
| GET | `/wines/{id}/edit` | ワイン編集画面 |
| POST | `/wines/{id}` | ワイン更新案 |
| GET | `/my-wines` | マイワイン一覧 |
| POST | `/my-wines` | マイワイン登録 |
| POST | `/my-wines/{id}/price` | 価格更新 |
| POST | `/my-wines/{id}/retire` | 取扱終了 |
| GET | `/search/conditions` | 条件検索画面 |
| GET | `/search/preferences` | 好み検索画面 |
| GET | `/search/situation` | 状況検索画面 |
| GET | `/search/customers/{customerId}` | 顧客別検索画面 |
| POST | `/recommendations` | 総合推薦実行 |
| GET | `/recommendations/{id}` | 推薦結果 |
| GET | `/customers` | 顧客一覧 |
| GET | `/customers/new` | 顧客登録画面 |
| POST | `/customers` | 顧客登録 |
| GET | `/calendar` | 営業日カレンダー |
| GET | `/calendar/{businessDate}` | 営業日詳細・卓一覧 |
| GET | `/business-days/new` | 営業日登録画面案 |
| POST | `/business-days` | 営業日登録案 |
| GET | `/service-records/new?businessDayId={id}` | 接客記録登録画面 |
| POST | `/service-records` | 接客記録登録 |
| GET | `/service-records/{id}` | 接客記録詳細 |
| GET | `/service-records/{id}/edit` | 接客記録編集画面 |
| POST | `/service-records/{id}` | 接客記録更新 |
| POST | `/service-records/{id}/delete` | 接客記録削除 |
| POST | `/service-records/{id}/proposals` | 提案登録 |
| POST | `/proposals/{id}` | 提案更新 |
| POST | `/proposals/{id}/delete` | 提案削除 |
| POST | `/service-records/{id}/orders` | 注文登録 |
| POST | `/orders/{id}` | 注文更新 |
| POST | `/orders/{id}/cancel` | 注文取消 |
| POST | `/proposals/{id}/reaction` | 提案単位の顧客反応登録・更新 |
| GET | `/analysis` | KPIダッシュボード |
| GET | `/analysis/detail` | 詳細分析 |

画面遷移中心のThymeleaf構成を前提とし、必要な検索・グラフデータのみJSONエンドポイントへ分離する案とする。利用者向けには「接客記録」と表示し、内部の`service_tables`および`ServiceTable`は卓単位のデータ構造として維持する。HTTPメソッドのPUT/DELETE採用はThymeleafフォームとの互換性を確認して決定する。

---

## 7. 画面詳細設計

### 7.1 接客記録登録

入力：営業日、接客日時、卓番号・管理名称、顧客プロフィール、来店人数、同席者関係、来店目的、初来店区分、天気、気温、予算、希望味わい、関心度、知識量、食事の有無。

操作：接客カレンダーで営業日を選択した後の登録、キャンセル、顧客選択、新規顧客登録。

表示：選択中の営業日、入力エラー、個人情報を入力しない注意。ホームでは主要機能として表示せず、接客カレンダーから登録する。

登録成功後：`/service-records/{id}`へリダイレクトする。

### 7.2 接客記録詳細

表示：営業日、接客日時、内部卓情報、顧客情報、状況、提案一覧、ボトル単位の注文一覧、提案単位の反応、購買動機、見送り理由、振り返り、卓全体の注文金額。

操作：接客記録編集、接客記録削除、ワイン検索・推薦、提案追加・編集・削除、提案単位の販売戦術・注文結果・顧客反応の追加・編集、顧客詳細への移動。

提案と注文は複数登録可能とし、注文成立・見送り結果、販売戦術、顧客反応はワイン提案単位で管理する。推薦結果から提案登録フォームへ入力値を引き継ぐ。推薦された戦術と使用戦術は別欄で編集可能とする。

注文登録では、ワイン名の一部入力に応じて有効なマイワイン候補を表示する。銘柄選択時に登録済みのボトル販売価格を初期入力し、値引き額は0円で初期化する。入力中の値引き後金額はJavaScriptで表示するが、保存時はJavaのService層で販売価格と値引き額を再検証・再計算し、`final_amount`を確定する。

### 7.3 ワイン・マイワイン

ワイン入力は銘柄名、生産者、種類、国、ヴィンテージ、特徴量、出典等。マイワイン入力は対象銘柄、ボトル価格、個人メモ。価格変更後も提案・注文履歴の価格は変更しない。

### 7.4 推薦結果

上位5件案を表示し、ワイン名、勤務先価格、味わい、適合度、推薦理由、販売戦術、訴求ポイント、接客トーク、過去実績件数、データ不足注意を表示する。適合度を注文確率として表示しない。

### 7.5 分析

期間、営業日、検索条件を指定し、平均注文単価、提案成立率、販売金額、好評率、卓数、見送り件数、追加注文率等を表示する。各カード・グラフに集計件数と期間を併記する。

---

## 8. バリデーション

### 8.1 共通

- 必須項目の未入力を拒否する。
- 前後空白を除去する。
- 文字数上限を超える自由記述を拒否する。
- 数値の形式、範囲、負数を検証する。
- 日時の形式と営業日との関連を検証する。
- 不明はNULLまたは明示的な不明値として扱い、推測入力を要求しない。

### 8.2 主な項目

| 項目 | 検証 |
|---|---|
| ワイン名・生産者 | 必須、1〜200文字 |
| 特徴量 | NULLまたは1〜5 |
| 価格 | NULL不可の項目は0より大きい整数、通貨単位は円 |
| ヴィンテージ | 年は妥当な範囲、NVを許可 |
| 来店人数 | NULLまたは1以上 |
| 予算 | NULLまたは0以上 |
| 気温 | 現実的な範囲の小数 |
| 接客日時 | 必須、営業日との関連を保持 |
| 注文本数 | 1以上 |
| 割引後金額 | 0以上、明細との整合を確認 |
| 自由記述 | HTMLをエスケープ、上限文字数 |

### 8.3 業務バリデーション

- 販売目的の推薦では、マイワイン登録、予算上限、苦手条件、ワイン種類を候補除外に使用する。
- 取扱終了のマイワインを新規推薦候補に含めない。
- 注文更新時に取消注文を売上へ戻さない。
- 提案結果が未確定・不明の場合、成立率の分母へ含めない。
- 顧客本人の明示的希望と過去推定が矛盾する場合、明示的希望を優先する。
- 推薦利用フラグは、推薦実行だけではなく提案記録へ引き継いだ場合に設定する案。

---

## 9. 機能別処理フロー

### 9.1 卓新規登録

1. 接客カレンダーで営業日を選択し、接客記録登録画面へ進む。
2. 入力値を検証する。
3. `service_tables`を登録する。
4. 顧客を選択した場合は関連付ける。
5. 登録IDで卓詳細へリダイレクトする。

### 9.2 推薦

1. 入力条件を検証する。
2. `my_wines.is_active = true`の候補を取得する。
3. 予算、苦手条件、種類で除外する。
4. 明示的嗜好、特徴量、状況、過去実績を評価する。
5. スコア降順で並べる。
6. 推薦理由と根拠件数を組み立てる。
7. トークテンプレートと訴求ポイントを付与する。
8. 結果を表示し、必要に応じて推薦ログを保存する。

### 9.3 提案・注文

1. 接客記録詳細から提案入力を開始する。
2. 推薦内容を初期値として引き継ぐ。
3. 実際の提案内容、価格、戦術、結果を確認して保存する。
4. 注文成立時はボトル1本分の注文レコードを保存する。
5. 販売価格、値引き額、値引き後販売金額をService層で再計算し、同一注文レコードへ保存する。

### 9.4 カレンダー

1. 月の営業日を取得する。
2. 記録のある営業日を区別して表示する。
3. 営業日を選択して卓一覧を取得する。
4. 卓新規登録または卓詳細へ遷移する。

### 9.5 分析

1. 期間・営業日・条件を検証する。
2. 確定済み注文、確定済み提案、反応確認済み記録を分離して集計する。
3. 取消、未確定、不明を定義に従い除外する。
4. 指標ごとの対象件数を取得する。
5. Chart.js用のラベル・値・注記を生成する。

---

## 10. 推薦ロジック詳細案

### 10.1 候補除外

販売目的では、マイワインに未登録、取扱終了、明示予算超過、明示的な苦手特徴、指定種類不一致を除外する。在庫や売切れは判定しない。

### 10.2 特徴量類似度

登録済みの特徴量のみで距離を計算する。共通して登録されている項目のみを対象とし、未登録値を0や平均値に変換しない。

```text
similarity = 1 - (Σ weight_i * normalized_distance_i / Σ weight_i)
```

重みは未決。初期は味わいの明示希望を優先する重み付けを推奨する。

### 10.3 総合スコア案

```text
score =
  0.40 * preference_fit
  + 0.20 * situation_fit
  + 0.15 * budget_fit
  + 0.15 * value_explanation_fit
  + 0.10 * historical_support
```

数値は設計案であり、開発者承認前は仮値である。`historical_support`はデータ件数が少ない場合に縮小し、実績がない場合は0として基本ルールを優先する。スコアを将来の注文確率として表示しない。

### 10.4 戦術・トーク

ワイン情報の存在する事実だけをテンプレートへ差し込む。例：味わい、好きな銘柄との共通点、確認済みの産地・製法。情報がない場合は該当箇所を表示しない。受賞歴、希少性、顧客心理を推測で生成しない。

---

### 10.5 提案単位の実績反映

過去実績を推薦へ反映する際は、`wine_proposals`を基本単位とする。対象ワイン、使用した販売戦術、提示した訴求ポイント、提案結果、提案に関連付く顧客反応、顧客嗜好および接客状況を組み合わせる。卓単位の顧客反応評価は使用しない。

- 注文成立提案は成立実績として扱う。
- 見送り提案は見送り理由とともに反対事例として扱う。
- 結果未確定・結果不明は成立・見送りの実績へ含めない。
- 反応不明は不評として扱わず、反応データ不足として扱う。
- 提案単位の参考件数を推薦結果に表示する。

## 11. 集計ロジック

### 11.1 KPI

| KPI | 集計条件 |
|---|---|
| 平均注文単価 | `orders.status = CONFIRMED`の`final_amount`合計 ÷ 注文ID件数 |
| 銘柄提案成立率 | 成立提案件数 ÷ 成否確定提案件数 |
| 販売金額 | 確定注文の`final_amount`合計 |
| 好評率 | 非常に好評・好評 ÷ 反応確認済み |
| 接客単位成立率 | 提案経由の注文がある卓 ÷ 成否確定提案を含む卓 |
| 追加注文率 | 追加注文がある確定注文卓 ÷ ワイン注文成立卓 |
| 見送り率 | 見送り提案件数 ÷ 成否確定提案件数 |

0件の場合は0%ではなく「データなし」と表示する。期間の境界は開始日・終了日を含む案とする。

顧客反応はワイン提案単位で集計する。反応不明・未確認は否定的反応に含めず、好評率の分母から除外する。卓単位の顧客反応評価や総合評価点は初期開発の必須対象としない。注文成立率も提案単位で集計し、同一卓内の複数提案を卓単位へ丸めて重複除外する集計は行わない。

### 11.2 重複防止

- 注文は`orders.id`単位で数える。
- 注文1レコードをボトル1本として数える。
- 平均注文単価は、値引き後の`final_amount`を注文レコード数で割る。
- 戦術別分析では複数戦術を各戦術へ計上する。
- 全体KPIでは注文・提案をID単位で一度だけ計上する。

### 11.3 営業日・日時

営業日別は`business_days.business_date`、時間帯別は各イベントの実日時を使用する。注文日時が暦日をまたいでも、関連する卓の営業日で日別集計する。

### 11.4 KPI・分析SQLの集計条件

KPIの集計条件とは、「どのデータを対象にし、どのデータを除外し、何を1件として数えるか」を定めるルールである。条件を固定することで、画面表示、期間比較、推薦への実績反映で同じ結果を再現できる。

#### 共通条件

- 指定期間は営業日または指定開始日時・終了日時で絞り込む。
- 営業日別集計は`service_tables.business_day_id`を基準にする。
- 注文の売上は`orders.status = 'CONFIRMED'`のみ対象とする。
- 注文金額は値引き後の`orders.final_amount`を使用する。
- 取消注文は売上、本数、平均注文単価、追加注文率から除外する。
- 提案単位の成立率は、`RESULT_PENDING`と`RESULT_UNKNOWN`を分母から除外する。
- 反応不明は好評率の分母・分子から除外し、不評には含めない。
- 提案なし注文は売上には含めるが、提案成立率には含めない。
- 同一卓の複数提案は、提案単位KPIではそれぞれ1件として扱う。

#### SQLの基本形（実装前の仕様）

```sql
-- 平均注文単価
SELECT SUM(o.final_amount) / COUNT(o.id)
FROM orders o
JOIN service_tables st ON st.id = o.service_table_id
WHERE o.status = 'CONFIRMED'
  AND st.business_day_id IN (:businessDayIds);
```

```sql
-- 提案単位の成立率
SELECT
  SUM(CASE WHEN wp.result_type = 'PROPOSED_WINE_ORDERED' THEN 1 ELSE 0 END)
  / COUNT(wp.id) * 100
FROM wine_proposals wp
JOIN service_tables st ON st.id = wp.service_table_id
WHERE st.business_day_id IN (:businessDayIds)
  AND wp.result_type IN (
    'PROPOSED_WINE_ORDERED', 'PROPOSAL_DECLINED',
    'OTHER_WINE_ORDERED', 'NO_WINE_ORDERED'
  );
```

```sql
-- 好評率（1提案1反応）
SELECT
  SUM(CASE WHEN cr.reaction_type IN ('VERY_POSITIVE', 'POSITIVE') THEN 1 ELSE 0 END)
  / COUNT(cr.id) * 100
FROM customer_reactions cr
JOIN wine_proposals wp ON wp.id = cr.proposal_id
JOIN service_tables st ON st.id = wp.service_table_id
WHERE st.business_day_id IN (:businessDayIds)
  AND cr.reaction_type <> 'UNKNOWN';
```

実際のSQLでは0件時のNULL・ゼロ除算を防止し、画面には「データなし」と表示する。SQLは`AnalysisMapper`に集約し、Controllerや画面から直接実行しない。

#### 集計条件を設ける効果

- 期間を変えても同じ基準で比較できる。
- 取消注文や未確定提案による数値の水増しを防げる。
- 同一卓の複数提案を卓単位へ丸めることによる情報損失を防げる。
- 「反応不明」と「不評」を混同せず、販売戦術の評価を誤りにくくできる。
- 推薦ロジックへ渡す実績値と分析画面の数値を一致させられる。

---

## 12. エラー処理

### 12.1 例外分類

| 例外 | HTTP | 画面対応 |
|---|---:|---|
| 入力不正 | 400 | 入力欄にメッセージ |
| 未認証 | 401 | ログインへ遷移 |
| 権限不足 | 403 | アクセス拒否 |
| 対象なし | 404 | 対象なし画面 |
| 業務状態不整合 | 409 | 最新状態を確認するよう表示 |
| DB・予期せぬ障害 | 500 | 共通エラー画面、詳細はログ |

### 12.2 エラー方針

- 利用者には原因と修正方法を日本語で表示する。
- SQL、パスワード、個人情報を画面やログに出力しない。
- 更新失敗時はトランザクションをロールバックする。
- 二重送信対策として登録後のリダイレクトを使用する。
- デモ環境の大量登録・過剰リクエスト対策はインフラ方式決定後に追加する。

---

## 13. 認証・セキュリティ詳細設計

### 13.1 実用環境

- Spring Security Form Loginを推奨案とする。
- `/login`以外の業務画面を認証必須にする。
- 初期開発では本人専用アカウントのみを許可する。
- パスワードは強いハッシュ化方式で保存する。
- セッション固定攻撃対策、CSRFトークン、ログイン失敗制御を有効にする。

### 13.2 デモ環境

- ログインを要求しない。
- 実用環境向けの管理画面・設定を公開しない。
- DB接続先を設定レベルで分離する。
- 架空データのみを初期投入する。
- データ初期化または利用者単位の分離を実装する。

### 13.3 入力・出力

- Thymeleaf出力はエスケープする。
- SQLはMyBatisのバインド変数を使用する。
- 自由記述をHTMLとして解釈しない。
- 画像を採用する場合は拡張子・MIME・サイズを検証する。
- HTTPは本番環境でHTTPSを使用する。

### 13.4 秘密情報

DB接続情報、認証情報、暗号鍵、APIキーは環境変数またはホスティング側のSecret管理へ置く。`.env`や実用バックアップをGitHubへ登録しない。

---

## 14. Docker・MySQL構築方針

### 14.1 Docker構成案

```text
docker-compose.yml
├── app       Spring Boot / Maven build artifact
└── mysql     MySQL data volume
```

開発用Composeと実用・デモ用の実行設定は分離し、接続先・ユーザー・DB名を環境変数で切り替える。実用環境とデモ環境を同一Composeで起動するかは未決であり、別プロジェクトとして起動する方式を推奨する。

### 14.2 MySQL初期化

- スキーマ作成SQLと架空データ投入SQLを分離する。
- 実用データ投入SQLはリポジトリへ含めない。
- マイグレーション方式は未決。Flywayを追加する案は技術追加となるため承認が必要。
- 初期DBユーザーはアプリケーション用と管理用を分ける案。
- 外部公開時はMySQLポートを直接公開しない。

### 14.3 バックアップ

実用環境のバックアップ頻度、保存期間、復元テストは未決。最低限、定期バックアップ、別媒体保存、復元確認を運用設計で定義する。

---

## 15. 実装順序と依存関係

```text
環境基盤
  ↓
DB・ワイン管理
  ↓
営業日・顧客・卓
  ↓
提案・注文・反応
  ↓
基本検索・推薦
  ↓
戦術・トーク
  ↓
カレンダー・卓詳細
  ↓
分析・グラフ
  ↓
実績反映推薦
  ↓
認証・環境分離・デモ公開
```

| 順序 | 作業 | 依存 |
|---:|---|---|
| 1 | Maven、Spring Boot、Docker設定 | なし |
| 2 | MySQLスキーマ、Mapper基盤 | 1 |
| 3 | ワイン、ヴィンテージ、マイワイン | 2 |
| 4 | 営業日、顧客、卓 | 2 |
| 5 | 提案、戦術、注文、反応 | 3・4 |
| 6 | 条件・好み・状況・顧客検索 | 3・4 |
| 7 | 総合推薦、理由、トーク | 5・6 |
| 8 | カレンダー、卓詳細 | 4・5 |
| 9 | KPI、分析、Chart.js | 5・8 |
| 10 | 実績反映型推薦 | 5・7・9 |
| 11 | Spring Security | 主要画面完成後に段階導入 |
| 12 | デモ分離、初期化、README | 1〜11 |

---

## 16. 未決事項と選択肢

| 項目 | 選択肢 | メリット | デメリット | 推奨案 |
|---|---|---|---|---|
| 主キー | AUTO_INCREMENT / UUID | 前者は単純、後者は推測耐性 | 前者はID推測、後者は複雑 | 初期はAUTO_INCREMENT＋認可 |
| 削除 | 物理 / 論理 | 物理は単純、論理は履歴保全 | 論理は全SQLに条件 | 履歴を持つものは論理 |
| DBスキーマ管理 | 手動SQL / マイグレーション | 手動は導入不要、後者は再現性 | 手動は差分管理が弱い | 承認後にマイグレーションを選定 |
| デモデータ | 定期初期化 / 利用者別分離 | 初期化は簡単、分離は体験維持 | 初期化は他人の操作を消す | 初期は初期化方式 |
| 認証 | Form Login / Basic等 | Formは画面向き、Basicは単純 | Formは設定が必要 | Form Login |
| ヴィンテージ | 銘柄と分離 / 銘柄に内包 | 分離は拡張性、内包は単純 | 分離はテーブル増加 | 分離 |
| 推薦ログ | JSON / 正規化 | JSONは実装簡易、正規化は分析向き | JSONは検索困難、正規化は複雑 | 初期はJSON保存を検証 |
| 反応単位 | 卓 / 注文 / 提案 | 卓は入力簡易、注文は精密 | 卓は因果を細かく扱えない | 初期は卓単位＋任意補足 |

上表は設計案であり、未決事項を独自に確定したものではない。

---

## 17. 上位文書との整合性確認・指摘事項

### 17.1 整合している事項

- 推薦対象はマイワインリストの通常取り扱い銘柄とし、在庫判定を行わない。
- ボトル販売のみを扱い、グラス販売・提供形式を持たない。
- 接客記録登録後は接客記録詳細へ遷移し、提案・注文・反応を複数管理する。
- 営業日と実際の日時を分離する。
- 実用環境とデモ環境のDB、データ、認証を分離する。
- 推薦された戦術と実際に使用した戦術を分離する。
- 推薦スコアを注文確率として扱わない。
- 卓別評価グラフを初期開発へ含めない。

### 17.2 要件定義上の不足・技術的な確認が必要な事項

1. 初期開発のMUST案（カレンダー、卓詳細、ワイン直接編集）の最終承認が必要。
2. 営業日を重複登録できるか、日付を跨ぐ接客をどの画面で指定するか未確定。
3. 顧客反応の記録単位が未確定であり、KPI-004へ影響する。
4. 注文の値引き後金額と明細金額の整合ルールが未確定。
5. 注文取消時に提案結果を自動変更するか未確定。
6. MySQLの日時保存タイムゾーン、Javaの日時型、接続設定を確定する必要がある。
7. デモ環境の大量登録・レート制限方式が未確定。
8. 実用環境のバックアップ、復元、運用費用が未確定。
9. Java、Spring Boot、MySQL等の具体的バージョンが未確定。
10. `wine_vintages`、JSONログ、マスタテーブルの採用は詳細承認が必要。

### 17.3 上位文書を変更せずに扱う注意点

- `ServiceTable`は要件定義書の「卓・接客」を表し、物理的なテーブル番号とは異なる。
- 顧客の明示的希望を過去実績より優先する。
- 実際の顧客情報を開発・テストデータへ移行しない。
- 企画書・要件定義書・基本設計書の未決事項を、実装上の事実として扱わない。

### 17.4 今回確定した顧客反応方針

- 顧客反応の管理単位はワイン提案とする。
- 卓は接客状況を管理する親データとして維持する。
- 注文成立・見送り結果、販売戦術、訴求ポイント、顧客反応は提案に関連付ける。
- 反応不明・未確認は否定的反応と区別する。
- 注文成立率および好評率は提案単位で集計する。
- 卓単位の顧客反応評価は初期開発の必須対象外とする。

---

## 18. 詳細設計承認後の成果物

- SQLスキーマ・初期架空データ
- Javaクラス、DTO、Mapper XMLの実装
- Thymeleaf画面・CSS・JavaScript
- 推薦アルゴリズム設計の確定版
- KPI SQL仕様・検証用データ
- Spring Security設定
- Dockerfile、Compose、環境設定サンプル
- テスト仕様書と受入基準とのトレーサビリティ

本書の承認前は、アプリケーション実装、Docker起動、DB構築、依存ライブラリ導入を開始しない。

---

**VINTACT Detailed Design Draft 1.0**

END OF DOCUMENT
