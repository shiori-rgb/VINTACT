MERGE INTO wines (id,name,original_name,producer,wine_type,country,region,appellation,reference_price,image_path,source_text,is_deleted,created_at,updated_at)
KEY(id) VALUES (1,'シャトー・デモ・ルージュ','Demo Rouge','VINTACT Demo Estate','RED','フランス','ボルドー',NULL,6800,NULL,NULL,FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO wines (id,name,original_name,producer,wine_type,country,region,appellation,reference_price,image_path,source_text,is_deleted,created_at,updated_at)
KEY(id) VALUES (2,'デモ・ブラン・セレクション','Demo Blanc','VINTACT Demo Estate','WHITE','日本','山梨',NULL,5200,NULL,NULL,FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO wines (id,name,original_name,producer,wine_type,country,region,appellation,reference_price,image_path,source_text,is_deleted,created_at,updated_at)
KEY(id) VALUES (3,'スパークル・デモ','Sparkle Demo','Demo Winery','SPARKLING','イタリア','ヴェネト',NULL,7400,NULL,NULL,FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO my_wines (id,wine_id,wine_vintage_id,bottle_price,memo,is_active,created_at,updated_at)
KEY(id) VALUES (1,1,NULL,9800,'デモ用の取扱データ',TRUE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO my_wines (id,wine_id,wine_vintage_id,bottle_price,memo,is_active,created_at,updated_at)
KEY(id) VALUES (2,2,NULL,7600,'デモ用の取扱データ',TRUE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO my_wines (id,wine_id,wine_vintage_id,bottle_price,memo,is_active,created_at,updated_at)
KEY(id) VALUES (3,3,NULL,11000,'デモ用の取扱データ',TRUE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO business_days (id,business_date,note,created_at,updated_at)
KEY(id) VALUES (1,DATE '2026-12-14','デモ営業日',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO service_tables
    (id,business_day_id,customer_id,table_label,visited_at,guest_count,companion_relation,visit_purpose,budget,
     preferred_taste,preferred_wine_text,reflection,status,created_at,updated_at)
KEY(id) VALUES
    (1,1,NULL,'A-01',TIMESTAMP '2026-12-14 20:30:00',2,'友人','記念日',12000,
     '果実味のある赤',NULL,'架空のデモ記録','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
