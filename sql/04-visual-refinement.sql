-- 仅替换本次升级的默认封面与无效二维码占位。
SET NAMES utf8mb4;
USE sdtech;
START TRANSACTION;
UPDATE biz_service SET cover_image='/assets/portfolio/redesign.webp' WHERE slug='web-redesign' AND cover_image='/assets/portfolio/web.webp';
UPDATE biz_service SET cover_image='/assets/portfolio/miniapp.webp' WHERE slug='web-miniapp' AND cover_image='/assets/portfolio/web.webp';
UPDATE biz_service SET cover_image='/assets/portfolio/erp.webp' WHERE slug='web-app' AND cover_image='/assets/portfolio/web.webp';
UPDATE biz_service SET cover_image='/assets/portfolio/poster.webp' WHERE slug='design-poster' AND cover_image='/assets/portfolio/design.webp';
UPDATE shop_link SET qrcode_image=NULL WHERE link_url='#' AND qrcode_image LIKE 'https://picsum.photos/%';
UPDATE site_content SET image_url=NULL WHERE content_group='contact' AND content_key='wechat_qrcode' AND image_url LIKE 'https://picsum.photos/%';
COMMIT;
