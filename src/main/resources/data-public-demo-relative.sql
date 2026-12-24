-- Public demo seed data. Dates are relative to startup and MERGE is idempotent.
-- The shared demo seed is also normalized here so public-demo has no fixed-date records.
MERGE INTO business_days (id, business_date, note, updated_at) KEY(id)
 VALUES (1, DATEADD('DAY', -6, CURRENT_DATE), 'Public demo base sample day', CURRENT_TIMESTAMP);
MERGE INTO service_tables (id, business_day_id, visited_at, updated_at) KEY(id)
 VALUES (1, 1, DATEADD('DAY', -6, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP);

MERGE INTO wines (id, characteristics, sweetness_category, updated_at) KEY(id) VALUES
 (1, '熟したブラックチェリーとほのかなスパイスを思わせる果実味。なめらかな渋みと長い余韻が魅力の赤ワイン。', '辛口', CURRENT_TIMESTAMP),
 (2, '白桃と柑橘の華やかな香り。軽やかな口当たりとすっきりした酸味で、食事の始まりにも合わせやすい白ワイン。', 'やや辛口', CURRENT_TIMESTAMP),
 (3, 'きめ細かな泡と青りんごの香り。すっきりした飲み口に、食卓を明るくする爽やかな余韻が続くスパークリング。', '辛口', CURRENT_TIMESTAMP);

MERGE INTO wine_talks (id, wine_id, talk_text, sort_order, created_at, updated_at) KEY(id) VALUES
 (101, 1, 'しっかりした味わいがお好きでしたら、濃厚な果実味とベルベットのような口当たりを余韻まで楽しめますよ。', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (102, 1, 'お肉料理や熟成感のあるチーズと合わせると、ワインの深みがさらに引き立ちます。', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (103, 2, '香りがとても華やかなので、最初の一本にもおすすめです。白桃のような果実味が心地よく広がります。', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (104, 2, 'すっきりした酸味があるので、魚介料理や軽い前菜と合わせて気軽に楽しめます。', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (105, 3, '乾杯の一杯を印象的にしたいときに。細やかな泡と爽やかな余韻が場を明るくしてくれます。', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (106, 3, '普段と少し違うスタートにしたい日にも、軽やかで選びやすい一本です。', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO customers (id, management_name, management_code, knowledge_level, interest_level, registered_guest_count, usual_price_min, usual_price_max, explicit_preferences, memo, is_deleted, created_at, updated_at) KEY(id) VALUES
 (10, 'Demo Guest A', 'PUBLIC-DEMO-010', 'BEGINNER', 'HIGH', 2, 8000, 14000, '果実味のある赤と食事の組み合わせ', 'Fictional public demo customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (11, 'Demo Guest B', 'PUBLIC-DEMO-011', 'INTERMEDIATE', 'MEDIUM', 3, 6000, 12000, '香りの華やかな白ワイン', 'Fictional public demo customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (12, 'Demo Guest C', 'PUBLIC-DEMO-012', 'BEGINNER', 'HIGH', 4, 12000, 22000, '会食向けのしっかりした赤', 'Fictional public demo customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (13, 'Demo Guest D', 'PUBLIC-DEMO-013', 'BEGINNER', 'MEDIUM', 2, 8000, 16000, '爽やかな泡と軽い料理', 'Fictional public demo customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (14, 'Demo Guest E', 'PUBLIC-DEMO-014', 'ADVANCED', 'HIGH', 5, 16000, 30000, '複数本を比較して選びたい', 'Fictional public demo customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO business_days (id, business_date, note, created_at, updated_at) KEY(id) VALUES
 (10, DATEADD('DAY', -1, CURRENT_DATE), 'Public demo sample day 1', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (11, DATEADD('DAY', -2, CURRENT_DATE), 'Public demo sample day 2', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (12, DATEADD('DAY', -3, CURRENT_DATE), 'Public demo sample day 3', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (13, DATEADD('DAY', -4, CURRENT_DATE), 'Public demo sample day 4', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (14, DATEADD('DAY', -5, CURRENT_DATE), 'Public demo sample day 5', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO service_tables (id, business_day_id, customer_id, customer_name, table_label, visited_at, guest_count, visit_purpose, budget, preferred_taste, preferred_wine_text, service_flow, memo, reflection, status, created_at, updated_at) KEY(id) VALUES
 (10, 10, 10, 'Demo Guest A', 'DEMO-10', DATEADD('DAY', -1, CURRENT_TIMESTAMP), 2, 'Dinner', 14000, '果実味のある赤', '料理に合わせて選びたい', '顧客検索、提案、注文', 'Fictional demo record', '赤の余韻を気に入った', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (11, 11, 11, 'Demo Guest B', 'DEMO-11', DATEADD('DAY', -2, CURRENT_TIMESTAMP), 3, 'Casual dinner', 12000, '軽やかで香りのよい白', '最初は爽やかなもの', '条件検索、提案、注文', 'Fictional demo record', '白の香りが好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (12, 12, 12, 'Demo Guest C', 'DEMO-12', DATEADD('DAY', -3, CURRENT_TIMESTAMP), 4, 'Business dinner', 22000, '食事に負けない赤', '会話を邪魔しない余韻', '顧客情報、提案、注文', 'Fictional demo record', '料理との相性を評価', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (13, 13, 13, 'Demo Guest D', 'DEMO-13', DATEADD('DAY', -4, CURRENT_TIMESTAMP), 2, 'Celebration', 16000, '爽やかなスパークリング', '乾杯用に選びたい', '提案、注文', 'Fictional demo record', '泡の軽やかさを気に入った', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (14, 14, 14, 'Demo Guest E', 'DEMO-14', DATEADD('DAY', -5, CURRENT_TIMESTAMP), 5, 'Group dinner', 30000, '複数の味わいを比較', '赤と白を飲み比べたい', '複数提案、注文、追加注文', 'Fictional demo record', '比較しながら選べた', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO wine_proposals (id, service_table_id, wine_id, proposed_price, proposed_at, actual_talk, appeal_points, result_type, result_basis, created_at, updated_at) KEY(id) VALUES
 (10, 10, 1, 9800, DATEADD('DAY', -1, CURRENT_TIMESTAMP), '果実味とまろやかな渋みで、お食事に寄り添います。', '濃厚な果実味', 'PURCHASED', 'Taste and pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (11, 11, 2, 7600, DATEADD('DAY', -2, CURRENT_TIMESTAMP), '華やかな香りと爽やかな酸味で、最初の一本におすすめです。', '華やかな香り', 'PURCHASED', 'Taste and budget', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (12, 12, 1, 9800, DATEADD('DAY', -3, CURRENT_TIMESTAMP), 'しっかりした果実味があり、会食の料理にも合わせやすいです。', '長く続く余韻', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (13, 13, 3, 11000, DATEADD('DAY', -4, CURRENT_TIMESTAMP), '細やかな泡が乾杯の場を華やかにしてくれます。', '爽やかな余韻', 'PURCHASED', 'Celebration', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (14, 14, 1, 9800, DATEADD('DAY', -5, CURRENT_TIMESTAMP), 'まずはこちらを軸に、料理との相性をご提案します。', 'ベルベットの口当たり', 'PURCHASED', 'Preference', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (15, 14, 2, 7600, DATEADD('DAY', -5, CURRENT_TIMESTAMP), '赤とは違う軽やかな一杯も、飲み比べに向いています。', '透明感のある味わい', 'PURCHASED', 'Comparison', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (16, 14, 3, 11000, DATEADD('DAY', -5, CURRENT_TIMESTAMP), '泡のタイプもご用意できますが、今日は赤と白を選ばれました。', '新しい選択肢', 'DECLINED', 'Other wines selected', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO orders (id, service_table_id, proposal_id, wine_id, ordered_at, order_timing, bottle_price, quantity, discount_amount, final_amount, status, created_at, updated_at) KEY(id) VALUES
 (10, 10, 10, 1, DATEADD('DAY', -1, CURRENT_TIMESTAMP), 'FIRST', 9800, 1, 0, 9800, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (11, 11, 11, 2, DATEADD('DAY', -2, CURRENT_TIMESTAMP), 'FIRST', 7600, 2, 0, 15200, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (12, 12, 12, 1, DATEADD('DAY', -3, CURRENT_TIMESTAMP), 'FIRST', 9800, 2, 0, 19600, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (13, 13, 13, 3, DATEADD('DAY', -4, CURRENT_TIMESTAMP), 'FIRST', 11000, 1, 0, 11000, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (14, 14, 14, 1, DATEADD('DAY', -5, CURRENT_TIMESTAMP), 'FIRST', 9800, 1, 0, 9800, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (15, 14, 15, 2, DATEADD('DAY', -5, CURRENT_TIMESTAMP), 'ADDITIONAL', 7600, 1, 0, 7600, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Previous-month sample: ten business days, approximately 320,800 yen in sales.
MERGE INTO customers (id, management_name, management_code, knowledge_level, interest_level, registered_guest_count, usual_price_min, usual_price_max, explicit_preferences, memo, is_deleted, created_at, updated_at) KEY(id) VALUES
 (20, 'Demo Previous A', 'PUBLIC-DEMO-P20', 'BEGINNER', 'HIGH', 2, 8000, 16000, '果実味のある赤', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (21, 'Demo Previous B', 'PUBLIC-DEMO-P21', 'INTERMEDIATE', 'MEDIUM', 3, 6000, 14000, '香りのよい白', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (22, 'Demo Previous C', 'PUBLIC-DEMO-P22', 'ADVANCED', 'HIGH', 4, 12000, 24000, '食事に合う赤', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (23, 'Demo Previous D', 'PUBLIC-DEMO-P23', 'BEGINNER', 'MEDIUM', 2, 8000, 16000, '乾杯のスパークリング', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (24, 'Demo Previous E', 'PUBLIC-DEMO-P24', 'INTERMEDIATE', 'HIGH', 3, 9000, 18000, '軽やかな白', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (25, 'Demo Previous F', 'PUBLIC-DEMO-P25', 'ADVANCED', 'HIGH', 5, 16000, 30000, '複数本を比較', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (26, 'Demo Previous G', 'PUBLIC-DEMO-P26', 'BEGINNER', 'MEDIUM', 2, 7000, 14000, '食事向けの赤', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (27, 'Demo Previous H', 'PUBLIC-DEMO-P27', 'INTERMEDIATE', 'HIGH', 4, 10000, 22000, '余韻の長い赤', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (28, 'Demo Previous I', 'PUBLIC-DEMO-P28', 'BEGINNER', 'MEDIUM', 2, 8000, 16000, '爽やかな泡', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (29, 'Demo Previous J', 'PUBLIC-DEMO-P29', 'ADVANCED', 'HIGH', 5, 16000, 32000, '赤と白の飲み比べ', 'Fictional previous-month customer', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO business_days (id, business_date, note, created_at, updated_at) KEY(id) VALUES
 (20, DATEADD('DAY', 0, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 01', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (21, DATEADD('DAY', 2, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 02', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (22, DATEADD('DAY', 4, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 03', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (23, DATEADD('DAY', 6, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 04', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (24, DATEADD('DAY', 8, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 05', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (25, DATEADD('DAY', 10, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 06', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (26, DATEADD('DAY', 12, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 07', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (27, DATEADD('DAY', 14, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 08', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (28, DATEADD('DAY', 16, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 09', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (29, DATEADD('DAY', 18, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'Public demo previous month 10', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO service_tables (id, business_day_id, customer_id, customer_name, table_label, visited_at, guest_count, visit_purpose, budget, preferred_taste, preferred_wine_text, service_flow, memo, reflection, status, created_at, updated_at) KEY(id) VALUES
 (20, 20, 20, 'Demo Previous A', 'PREV-20', DATEADD('DAY', 0, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 2, 'Dinner', 16000, '果実味のある赤', '食事に合わせたい', '提案、注文', 'Fictional previous-month record', '赤の余韻を気に入った', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (21, 21, 21, 'Demo Previous B', 'PREV-21', DATEADD('DAY', 2, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 3, 'Dinner', 14000, '香りのよい白', '軽やかな味わい', '提案、注文', 'Fictional previous-month record', '香りが好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (22, 22, 22, 'Demo Previous C', 'PREV-22', DATEADD('DAY', 4, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 4, 'Business dinner', 24000, '食事に合う赤', '料理と一緒に楽しみたい', '顧客確認、提案、注文', 'Fictional previous-month record', '料理との相性を評価', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (23, 23, 23, 'Demo Previous D', 'PREV-23', DATEADD('DAY', 6, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 2, 'Celebration', 16000, '乾杯の泡', '明るい一杯を選びたい', '提案、注文', 'Fictional previous-month record', '乾杯で好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (24, 24, 24, 'Demo Previous E', 'PREV-24', DATEADD('DAY', 8, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 3, 'Dinner', 18000, '軽やかな白', '前菜に合わせたい', '提案、注文', 'Fictional previous-month record', 'すっきりした後味が好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (25, 25, 25, 'Demo Previous F', 'PREV-25', DATEADD('DAY', 10, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 5, 'Group dinner', 30000, '複数本を比較', '赤と白を試したい', '複数提案、注文', 'Fictional previous-month record', '飲み比べを楽しんだ', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (26, 26, 26, 'Demo Previous G', 'PREV-26', DATEADD('DAY', 12, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 2, 'Dinner', 14000, '食事向けの赤', '落ち着いた味わい', '提案、注文', 'Fictional previous-month record', '食事に合うと好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (27, 27, 27, 'Demo Previous H', 'PREV-27', DATEADD('DAY', 14, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 4, 'Dinner', 22000, '余韻の長い赤', 'ゆっくり楽しみたい', '提案、注文', 'Fictional previous-month record', '余韻を評価', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (28, 28, 28, 'Demo Previous I', 'PREV-28', DATEADD('DAY', 16, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 2, 'Celebration', 16000, '爽やかな泡', '軽やかな乾杯', '提案、注文', 'Fictional previous-month record', '泡の細やかさが好評', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (29, 29, 29, 'Demo Previous J', 'PREV-29', DATEADD('DAY', 18, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 5, 'Group dinner', 32000, '赤と白の比較', '複数の味を楽しみたい', '複数提案、注文', 'Fictional previous-month record', '好みを比較できた', 'CLOSED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO wine_proposals (id, service_table_id, wine_id, proposed_price, proposed_at, actual_talk, appeal_points, result_type, result_basis, created_at, updated_at) KEY(id) VALUES
 (20, 20, 1, 9800, DATEADD('DAY', 0, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '果実味とまろやかな渋みが食事に寄り添います。', '食事との相性', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (21, 21, 2, 7600, DATEADD('DAY', 2, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '華やかな香りとすっきりした酸味が魅力です。', '華やかな香り', 'PURCHASED', 'Preference', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (22, 22, 1, 9800, DATEADD('DAY', 4, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '料理に負けない果実味をゆっくり楽しめます。', '長い余韻', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (23, 23, 3, 11000, DATEADD('DAY', 6, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '乾杯を華やかにする細やかな泡です。', '爽やかな泡', 'PURCHASED', 'Celebration', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (24, 24, 2, 7600, DATEADD('DAY', 8, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '軽やかで前菜にも合わせやすい白です。', '透明感', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (25, 25, 1, 9800, DATEADD('DAY', 10, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'まずは赤から、料理との相性をご提案します。', '果実味', 'PURCHASED', 'Preference', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (26, 26, 1, 9800, DATEADD('DAY', 12, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '落ち着いた味わいで食事を引き立てます。', '食事との相性', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (27, 27, 3, 11000, DATEADD('DAY', 14, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '泡の軽やかさから始めるのもおすすめです。', '軽やかな泡', 'PURCHASED', 'Preference', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (28, 28, 2, 7600, DATEADD('DAY', 16, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '爽やかな白で、次の一杯へ自然につなげられます。', '爽やかな酸味', 'PURCHASED', 'Pairing', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (29, 29, 1, 9800, DATEADD('DAY', 18, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), '赤を軸に、白との飲み比べも楽しめます。', '比較しやすい味', 'PURCHASED', 'Comparison', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

MERGE INTO orders (id, service_table_id, proposal_id, wine_id, ordered_at, order_timing, bottle_price, quantity, discount_amount, final_amount, status, created_at, updated_at) KEY(id) VALUES
 (20, 20, 20, 1, DATEADD('DAY', 0, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 9800, 3, 0, 29400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (21, 21, 21, 2, DATEADD('DAY', 2, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 7600, 3, 0, 22800, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (22, 22, 22, 1, DATEADD('DAY', 4, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 9800, 3, 0, 29400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (23, 23, 23, 3, DATEADD('DAY', 6, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 11000, 3, 0, 33000, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (24, 24, 24, 2, DATEADD('DAY', 8, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 7600, 4, 0, 30400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (25, 25, 25, 1, DATEADD('DAY', 10, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 9800, 3, 0, 29400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (26, 26, 26, 1, DATEADD('DAY', 12, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 9800, 3, 0, 29400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (27, 27, 27, 3, DATEADD('DAY', 14, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 11000, 3, 0, 33000, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (28, 28, 28, 2, DATEADD('DAY', 16, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 7600, 5, 0, 38000, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
 (29, 29, 29, 1, DATEADD('DAY', 18, DATEADD('MONTH', -1, DATE_TRUNC('MONTH', CURRENT_DATE))), 'FIRST', 9800, 3, 0, 29400, 'CONFIRMED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
