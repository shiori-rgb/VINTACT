MERGE INTO customers
    (id,management_name,management_code,knowledge_level,interest_level,usual_price_min,usual_price_max,explicit_preferences,memo,is_deleted,created_at,updated_at)
KEY(id) VALUES
    (1,'Demo Customer A','DEMO-C-001','BEGINNER','HIGH',4000,8000,'Dry red wine and food pairing','Fictional portfolio demo customer',FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO customers
    (id,management_name,management_code,knowledge_level,interest_level,usual_price_min,usual_price_max,explicit_preferences,memo,is_deleted,created_at,updated_at)
KEY(id) VALUES
    (2,'Demo Customer B','DEMO-C-002','INTERMEDIATE','MEDIUM',3000,6000,'Fresh white wine','Fictional portfolio demo customer',FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO customers
    (id,management_name,management_code,knowledge_level,interest_level,usual_price_min,usual_price_max,explicit_preferences,memo,is_deleted,created_at,updated_at)
KEY(id) VALUES
    (3,'Demo Customer C','DEMO-C-003','BEGINNER','HIGH',6000,12000,'Sparkling wine for celebrations','Fictional portfolio demo customer',FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO service_tables
    (id,business_day_id,customer_id,customer_name,table_label,visited_at,guest_count,visit_purpose,budget,preferred_taste,reflection,service_flow,memo,status,created_at,updated_at)
KEY(id) VALUES
    (2,1,1,'Demo Customer A','DEMO-02',TIMESTAMP '2026-12-14 18:00:00',2,'Dinner',8000,'Dry red','Enjoyed the pairing','Search, recommendation, and purchase','Fictional demo record', 'CLOSED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO service_tables
    (id,business_day_id,customer_id,customer_name,table_label,visited_at,guest_count,visit_purpose,budget,preferred_taste,reflection,service_flow,memo,status,created_at,updated_at)
KEY(id) VALUES
    (3,1,2,'Demo Customer B','DEMO-03',TIMESTAMP '2026-12-14 19:30:00',3,'Casual dinner',6000,'Fresh white','Requested a lighter option','Condition search and proposal','Fictional demo record', 'CLOSED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO service_tables
    (id,business_day_id,customer_id,customer_name,table_label,visited_at,guest_count,visit_purpose,budget,preferred_taste,reflection,service_flow,memo,status,created_at,updated_at)
KEY(id) VALUES
    (4,1,3,'Demo Customer C','DEMO-04',TIMESTAMP '2026-12-14 20:30:00',4,'Celebration',12000,'Sparkling','Selected a celebratory bottle','Customer profile, search, and purchase','Fictional demo record', 'CLOSED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO wine_proposals
    (id,service_table_id,wine_id,proposed_price,proposed_at,actual_talk,appeal_points,result_type,result_basis,created_at,updated_at)
KEY(id) VALUES
    (1,2,1,6800,TIMESTAMP '2026-12-14 18:10:00','A balanced red for dinner','Food pairing','PURCHASED','Customer preference',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO wine_proposals
    (id,service_table_id,wine_id,proposed_price,proposed_at,actual_talk,appeal_points,result_type,result_basis,created_at,updated_at)
KEY(id) VALUES
    (2,3,2,5200,TIMESTAMP '2026-12-14 19:40:00','A fresh white with a clean finish','Light and fresh','PURCHASED','Budget and taste',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO wine_proposals
    (id,service_table_id,wine_id,proposed_price,proposed_at,actual_talk,appeal_points,result_type,result_basis,created_at,updated_at)
KEY(id) VALUES
    (3,4,3,7400,TIMESTAMP '2026-12-14 20:40:00','A sparkling wine for a toast','Celebration','PURCHASED','Situation',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);

MERGE INTO orders
    (id,service_table_id,proposal_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status,created_at,updated_at)
KEY(id) VALUES
    (1,2,1,1,TIMESTAMP '2026-12-14 18:20:00','FIRST',6800,1,0,6800,'CONFIRMED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO orders
    (id,service_table_id,proposal_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status,created_at,updated_at)
KEY(id) VALUES
    (2,3,2,2,TIMESTAMP '2026-12-14 19:50:00','FIRST',5200,2,0,10400,'CONFIRMED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
MERGE INTO orders
    (id,service_table_id,proposal_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status,created_at,updated_at)
KEY(id) VALUES
    (3,4,3,3,TIMESTAMP '2026-12-14 20:50:00','FIRST',7400,1,0,7400,'CONFIRMED',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP);
