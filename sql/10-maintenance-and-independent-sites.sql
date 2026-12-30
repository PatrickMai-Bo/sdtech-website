SET NAMES utf8mb4;
USE sdtech;
START TRANSACTION;
UPDATE site_content SET content_value='两年安心维护' WHERE content_group='advantage' AND content_key='3.title';
UPDATE site_content SET content_value='项目验收交付后提供两年免费维护，涵盖原约定范围内的缺陷修复与常规使用支持。新增功能及第三方服务费用另行协商。' WHERE content_group='advantage' AND content_key='3.desc';
UPDATE site_content SET content_value='checkCircle' WHERE content_group='advantage' AND content_key='3.icon';
INSERT INTO site_content (content_group,content_key,content_value,value_type,label,sort_order)
VALUES ('global','icp','粤ICP备2026115536号-1','text','备案号',80)
ON DUPLICATE KEY UPDATE content_value=VALUES(content_value);
DELETE FROM site_content WHERE content_group='faq' AND content_key IN ('5.question','5.answer');
INSERT INTO case_project (title,category,service_slug,cover_image,summary,tech_or_method,deliver_result,is_featured,sort_order,status,deleted)
SELECT '品牌独立站视觉设计示意','web','web-new','/assets/portfolio/independent-store.svg',
 '面向家居品牌的独立站首页视觉示意，展示产品陈列、品牌故事与询盘入口的设计思路。',
 '原创示意设计，采用响应式布局与产品视觉层级规划。','首页视觉稿、移动端适配稿与页面规范。',1,40,1,0
FROM (SELECT 1 AS n) seed LEFT JOIN case_project p ON p.title='品牌独立站视觉设计示意' WHERE p.id IS NULL;
INSERT INTO case_project (title,category,service_slug,cover_image,summary,tech_or_method,deliver_result,is_featured,sort_order,status,deleted)
SELECT '工业外贸独立站设计示意','web','web-new','/assets/portfolio/independent-industrial.svg',
 '面向工业设备外贸的独立站设计示意，突出产品分类、技术参数与询盘路径。',
 '原创示意设计，规划英文信息架构与移动端展示。','页面设计稿、产品目录与询盘页面规范。',1,50,1,0
FROM (SELECT 1 AS n) seed LEFT JOIN case_project p ON p.title='工业外贸独立站设计示意' WHERE p.id IS NULL;
INSERT INTO case_image (case_id,image_url,alt_text,sort_order,is_cover)
SELECT p.id,p.cover_image,p.title,0,1 FROM case_project p LEFT JOIN case_image i ON i.case_id=p.id
WHERE p.title IN ('品牌独立站视觉设计示意','工业外贸独立站设计示意') AND i.id IS NULL;
COMMIT;
