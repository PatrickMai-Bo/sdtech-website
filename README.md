# 顺德分布式科技艺术有限公司官网

面向企业与商家的服务展示、案例浏览、参考报价及咨询网站。前端使用 HTML、Tailwind CSS 和原生 JavaScript，后端使用 Java 17、Spring Boot 3、MyBatis-Plus 与 MySQL 8。管理员可维护站点内容、业务、案例、报价、店铺链接和留言。

## 目录

~~~text
backend/                   Spring Boot API
frontend/                  前台、后台及静态资源
  assets/portfolio/        原创演示封面
  admin/                   管理后台
docker/                    后端与前端镜像构建文件
nginx/                     HTTP、HTTPS 和反代配置
sql/01-schema.sql          数据库结构
sql/02-data.sql            初始数据
sql/03-content-upgrade.sql  内容升级脚本
sql/04-visual-refinement.sql 封面与二维码清理
docker-compose.yml         HTTP 部署
docker-compose.tls.yml     HTTPS 覆盖配置
~~~

## Docker 启动

安装 Docker Engine 和 Compose 插件。复制环境变量文件并填写独立的强密码。

~~~bash
cp .env.example .env
chmod 600 .env
docker compose up -d --build
docker compose ps
curl http://127.0.0.1/api/public/health
~~~

首次启动时，空 MySQL 数据卷会按文件名顺序导入 SQL。数据和上传文件分别保存在命名卷中。数据库不映射到宿主机，后端仅在容器网络内开放。访问 http://服务器IP/ 和 /admin/login.html。初始账号取自 ADMIN_USERNAME，密码取自 ADMIN_PASSWORD，只在管理员表为空时写入 BCrypt 哈希。修改环境变量不会重置已有账号，可登录后台修改密码。

已有数据卷升级前先备份，再执行增量脚本。以下命令假设数据库名为 sdtech。不要对生产环境执行 docker compose down -v。

~~~bash
umask 077
docker exec sdtech-mysql sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --default-character-set=utf8mb4 sdtech' > sdtech-backup.sql
docker exec -i sdtech-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 sdtech' < sql/03-content-upgrade.sql
docker exec -i sdtech-mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 sdtech' < sql/04-visual-refinement.sql
docker compose up -d --build
~~~

增量脚本替换匹配原始种子的内容并补充示范记录。已有自定义内容请在执行前核对。恢复备份前应先在独立数据库验证。

## 独立 HTTPS

本项目为 patrickmai.cn 单独申请 Let's Encrypt 证书。域名须解析到本机，公网须开放 80、443。首先运行 HTTP 配置，然后签发。

~~~bash
mkdir -p acme letsencrypt
docker run --rm -v "$PWD/acme:/var/www/acme" -v "$PWD/letsencrypt:/etc/letsencrypt" certbot/certbot:latest certonly --webroot -w /var/www/acme -d patrickmai.cn -d www.patrickmai.cn --agree-tos --register-unsafely-without-email
docker compose -f docker-compose.yml -f docker-compose.tls.yml up -d nginx
curl -I https://patrickmai.cn/
~~~

生产环境建议将无邮箱注册参数替换为 --email 你的邮箱。配置仅覆盖该域名，IP 的 HTTP 入口保留。不要提交证书私钥。若要使用其他域名，先修改 HTTPS 配置中的域名和证书路径。中国大陆服务器还需确认域名备案与云平台接入要求。

每日检查续期，续期后重载本项目 Nginx。可将以下命令加入当前用户的定时任务，替换项目绝对路径。

~~~bash
cd /home/ubuntu/sdtech && docker run --rm -v "$PWD/acme:/var/www/acme" -v "$PWD/letsencrypt:/etc/letsencrypt" certbot/certbot:latest renew --quiet && docker compose -f docker-compose.yml -f docker-compose.tls.yml exec -T nginx nginx -s reload
~~~

检查续期可使用 Certbot 的 renew --dry-run。证书和 ACME 目录仅供本项目使用。

### 已部署服务器的续期方式

当前服务器使用独立的 acme.sh 客户端，安装在 /home/ubuntu/sdtech-acme-client。证书部署在项目内的 letsencrypt/live/patrickmai.cn。客户端通过 HTTP webroot 验证 patrickmai.cn 和 www.patrickmai.cn，续期时自动复制证书并重载本项目的 Nginx。

~~~bash
sh /home/ubuntu/sdtech-acme-client/acme.sh --cron --home /home/ubuntu/sdtech-acme-client
crontab -l
~~~

当前用户的定时任务每天 03:17 检查续期。迁移服务器时需单独安全备份客户端目录与证书，重新配置续期任务。切勿将私钥提交到仓库。

## 本地开发

准备 JDK 17、Maven、MySQL 8。创建 utf8mb4 数据库，按文件名顺序导入 sql 目录中的脚本。数据库名使用 sdtech，SQL 客户端使用 UTF-8。

~~~bash
mysql -u root -p --default-character-set=utf8mb4 < sql/01-schema.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/02-data.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/03-content-upgrade.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/04-visual-refinement.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/05-case-classification-and-contact.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/06-case-studies.sql
mysql -u root -p --default-character-set=utf8mb4 < sql/07-case-order.sql
~~~

设置 SPRING_DATASOURCE_URL、SPRING_DATASOURCE_USERNAME、SPRING_DATASOURCE_PASSWORD、ADMIN_USERNAME、ADMIN_PASSWORD，并将 UPLOAD_DIR 设为本机可写目录。启动后端

~~~bash
mvn -f backend/pom.xml spring-boot:run
~~~

前端需要同源代理 /api 与 /uploads。可直接使用 Docker 部署完整网站进行本地预览，或配置 Nginx 静态目录与本地后端反代。不要直接双击 HTML 文件。

## 内容维护

登录后台后，在首页内容中修改全站文字、主视觉图片、导航、FAQ 和联系方式。业务管理可修改封面、简介、细分服务和交付物。案例管理可上传封面与多张图片，填写制作方式、交付成果并分类。报价管理按项目调整参考价格。店铺管理统一维护微信二维码及闲鱼、淘宝、拼多多链接。留言管理可查看并标记已读。

案例管理中的细分服务决定业务页显示的案例。海报、产品图、抠图等分别归类。系统提供 200 个原创示意案例和 20 个开源技术参考条目，开源项目的代码与许可见条目中的仓库链接。示意封面由本项目制作，正式接单前可替换为获得授权的真实作品。上传图片最大 5 MB。微信二维码在首页内容的联系方式中统一维护，微信入口自动读取。电话、店铺链接和备案号也可在后台维护。不要使用无授权素材、虚假资质或未经授权的数据采集服务。

已有数据库升级时，先备份数据库与上传卷，再依次执行 05、06、07 脚本，随后部署新版本应用和前端。脚本不会覆盖已有 FAQ 或同名细分案例。原创示意图与 SQL 可通过 `python tools/generate_case_studies.py` 重新生成。

## 报价与参考

站内金额为面向佛山顺德中小企业的建议起报价，最终按范围、工作量、授权和修改轮次协商。调研参考包括 [顺德设计服务报价](https://333design.cn/nd.jsp?fromColId=7&id=525)、[佛山小程序报价](https://www.sanways.com/foshan/baojia.html) 和 [佛山企业建站服务](https://www.ukll.net/website.html)。示范内容与图片为本项目制作，未使用同行客户案例。

## 运维

### 访问统计与 SEO 检测

已有数据库升级时先备份并执行 `sql/09-traffic-seo.sql`，再部署新应用与前端。后台概览展示累计访客、浏览量、今日访客、近 5 分钟在线浏览器、热门页面及最近 IP。统计从启用后开始，按本地随机浏览器标识去重，无法识别真实人数。后台明细仅管理员可查看。

IP 在最后访问 30 天后清理，日去重明细保留 35 天，汇总及随机标识摘要继续保留。访客可在前台页脚的访问统计说明中关闭本浏览器统计。代理部署时须由可信 Nginx 覆盖 X-Real-IP，应用端口不要直接暴露公网。

SEO 每周一北京时间 03:00 检查公开页面、robots.txt 和 sitemap.xml，首次启动或错过周检时会补检。后台可手动检测并查看最近报告。百度与 Google 搜索平台的实际索引和关键词流量需要分别登录平台查看。默认检测 https://patrickmai.cn，可通过 Spring 配置 `sdtech.seo.base-url` 设置本站地址。

使用 docker compose logs -f app 查看应用日志。定期备份数据库、上传卷与证书目录。使用 HTTPS 登录后台，保管好 .env，定期轮换密码。升级时保留现有卷，检查健康接口、页面、后台登录及表单提交。不要将真实密钥提交到 Git。
