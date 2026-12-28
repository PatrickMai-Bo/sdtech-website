-- 已确认的联系地址与常见问题。重复执行不会新增重复键。
SET NAMES utf8mb4;
USE sdtech;
START TRANSACTION;
INSERT INTO site_content (content_group,content_key,content_value,value_type,label,sort_order) VALUES
('global','address','顺德区杏坛镇麦村南龙东路一巷8号顺德分布式科技艺术有限公司','text','联系地址',70),
('faq','1.question','报价是怎么核算的？','text','问题 1',0),
('faq','1.answer','根据项目类型、工作量、功能复杂度、交付内容及工期综合报价。沟通需求后提供明确的报价方案，新增需求提前确认费用。','text','回答 1',1),
('faq','2.question','需要支付定金吗？','text','问题 2',10),
('faq','2.answer','定制项目建议预付 30%–50% 定金后启动。小额设计及简单办公项目可根据实际情况协商付款方式。','text','回答 2',11),
('faq','3.question','包含几次免费修改？','text','问题 3',20),
('faq','3.answer','默认包含 2–3 轮需求范围内的修改。超出约定次数或改变原方案的需求，双方确认后另行计费。','text','回答 3',21),
('faq','4.question','会交付源文件吗？','text','问题 4',30),
('faq','4.answer','会。项目验收并结清尾款后，按约定交付设计源稿、程序源码或可编辑文档。第三方授权素材按其许可使用。','text','回答 4',31),
('faq','5.question','AI 生成素材的版权怎么算？','text','问题 5',40),
('faq','5.answer','可按需求使用 AI 辅助创作。商业使用前确认素材来源、授权范围及使用限制。客户提供的图片、字体、品牌标识等素材需具备相应使用权。','text','回答 5',41)
ON DUPLICATE KEY UPDATE content_value=VALUES(content_value);
COMMIT;
