-- 可重复执行。保留现有 FAQ 与管理员自行维护的案例。
SET NAMES utf8mb4;
USE sdtech;
SET @ddl = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='case_project' AND column_name='service_slug'),
  'SELECT 1',
  'ALTER TABLE case_project ADD COLUMN service_slug VARCHAR(64) NULL COMMENT ''细分业务标识'' AFTER category'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
INSERT INTO site_content (content_group,content_key,content_value,value_type,label,sort_order)
VALUES ('global','phone','17688279425','text','联系电话',40)
ON DUPLICATE KEY UPDATE content_value=VALUES(content_value);
INSERT INTO site_content (content_group,content_key,image_url,value_type,label,sort_order)
VALUES ('contact','wechat_qrcode','/assets/contact/wechat-qr.png','image','微信二维码',40)
ON DUPLICATE KEY UPDATE image_url=VALUES(image_url), value_type='image';
UPDATE shop_link SET qrcode_image='/assets/contact/wechat-qr.png', status=1 WHERE platform='wechat';
