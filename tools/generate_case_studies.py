"""生成原创服务示意案例、SVG 封面及可重复执行的 SQL。无需外部依赖。"""
from pathlib import Path
from xml.sax.saxutils import escape
import math

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'frontend/assets/case-studies'
ASSETS.mkdir(parents=True, exist_ok=True)

# 分类、标识、名称、表现形式、交付说明、参考开源项目
GROUPS = [
    ('web','web-redesign','旧官网改造','web','响应式页面、迁移清单与兼容性检查','https://github.com/vuejs/vitepress'),
    ('web','web-new','新官网设计','web','页面设计稿、响应式网站与部署说明','https://github.com/nuxt/nuxt'),
    ('web','web-miniapp','微信小程序开发','mini','页面源码、接口说明与开发者工具运行指引','https://github.com/wechat-miniprogram/miniprogram-demo'),
    ('web','web-app','Web 应用开发','app','业务页面、接口说明与运行文档','https://github.com/ant-design/ant-design-pro'),
    ('web','web-erp','ERP 系统开发','app','流程页面、数据字典与部署文档','https://github.com/jeecgboot/JeecgBoot'),
    ('web','web-tools','授权数据采集与小工具','app','工具源码、使用说明与授权范围配置',''),
    ('design','design-poster','海报设计','poster','海报成图、可编辑设计稿与多尺寸导出',''),
    ('design','design-product','电商产品图设计','product','产品图、平台尺寸导出与可编辑设计稿',''),
    ('design','design-detail','电商详情页与抠图','detail','透明底图、详情页模块与分层文件',''),
    ('design','design-certificate','证书版式调整','document','客户授权原件的排版稿与打印文件',''),
    ('video','video-promo','宣传片剪辑','video','成片、字幕文件与约定的工程文件',''),
    ('video','video-talking','口播视频剪辑','video','口播成片、字幕与封面',''),
    ('video','video-event','活动记录剪辑','video','活动成片、精彩片段与交付清单',''),
    ('video','video-packaging','短视频包装','video','包装成片、封面与授权素材清单',''),
    ('office','office-ppt','PPT 定制','document','可编辑演示文稿与演示用 PDF',''),
    ('office','office-word','Word 文档排版','document','可编辑文档、样式与打印版',''),
    ('office','office-excel','Excel 工具','app','表格模板、公式说明与操作指南',''),
    ('office','office-resume','简历优化','document','基于真实经历的可编辑简历与 PDF',''),
    ('office','office-publish','公众号与头条排版','document','排版稿、配图清单与授权发布说明',''),
    ('office','office-douyin','抖音内容发布','video','标题、封面、发布素材与授权操作清单',''),
]
SCENARIOS = ['制造工厂','家居品牌','餐饮门店','文旅活动','服饰零售',
             '社区服务','教育培训','物流配送','农产品','企业展会']
PALETTES = [
    ('#122b40','#40a9b4','#f2e4c6'),('#3b2344','#db7364','#f9d59b'),
    ('#193d32','#82b593','#f0e2bb'),('#192b55','#678ce4','#f7d77e'),
    ('#402627','#c96752','#f8d9a5'),('#173a49','#4da7a4','#e7d7a9'),
    ('#34304c','#9d85c7','#f2d6a8'),('#283635','#a9b785','#f2ddaf'),
    ('#432d22','#d99053','#f4e3ba'),('#20334a','#7099b8','#f1bf78')]
POSTER_TITLES = ['智造开放日','家居新品发布','夏日菜单','岭南文旅节','秋季服饰上新',
                 '邻里公益集市','技能培训周','物流品牌展','丰收市集','企业展览开幕']
OPEN_REFERENCES = [
    ('web-miniapp','微信小程序示例','wechat-miniprogram/miniprogram-demo','组件与 API 示例','MIT'),
    ('web-miniapp','TDesign 小程序','Tencent/tdesign-miniprogram','小程序 UI 组件参考','MIT'),
    ('web-miniapp','零售小程序','Tencent/tdesign-miniprogram-starter-retail','零售业务界面参考','MIT'),
    ('web-miniapp','小程序菜谱','LeeJim/HowToCookOnMiniprogram','菜谱展示场景参考','MIT'),
    ('web-miniapp','NideShop 商城','tumobi/nideshop','商城前后端场景参考','MIT'),
    ('web-miniapp','小程序图表','xiaolin3303/wx-charts','数据图表场景参考','MIT'),
    ('web-miniapp','小程序示例集','oopsguy/wechat-miniprogram-examples','常见页面示例参考','MIT'),
    ('web-miniapp','Taro 房贷计算器','wuba/Taro-Mortgage-Calculator','计算工具场景参考','MIT'),
    ('web-miniapp','Wepy 商城','dyq086/wepy-mall','商城页面参考','MIT'),
    ('web-miniapp','Hioshop 小程序','iamdarcy/hioshop-miniprogram','电商小程序参考','MIT'),
    ('web-new','VitePress 文档站','vuejs/vitepress','文档站点参考','MIT'),
    ('web-new','Nuxt 应用框架','nuxt/nuxt','服务端渲染与站点框架参考','MIT'),
    ('web-new','Next.js 应用框架','vercel/next.js','站点路由与渲染参考','MIT'),
    ('web-new','Material for MkDocs','squidfunk/mkdocs-material','知识库站点参考','MIT'),
    ('web-app','Ant Design Pro','ant-design/ant-design-pro','后台应用界面参考','MIT'),
    ('web-app','Refine','refinedev/refine','数据管理应用框架参考','MIT'),
    ('web-app','LowCode Engine','alibaba/lowcode-engine','低代码应用参考','MIT'),
    ('web-app','Arco Design','arco-design/arco-design','企业界面组件参考','MIT'),
    ('web-app','Element Plus','element-plus/element-plus','后台表单组件参考','MIT'),
    ('web-erp','JeecgBoot','jeecgboot/JeecgBoot','企业后台与低代码参考','Apache-2.0'),
]

def txt(x,y,s,size,color,weight=500,extra=''):
    return f'<text x="{x}" y="{y}" fill="{color}" font-size="{size}" font-weight="{weight}" {extra}>{escape(s)}</text>'
def rect(x,y,w,h,c,r=0,extra=''):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{c}" {extra}/>'
def circle(x,y,r,c,extra=''):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{c}" {extra}/>'
def path(d,c,extra=''):
    return f'<path d="{d}" fill="{c}" {extra}/>'

def artwork(kind, title, scene, label, n, group_index):
    dark, mid, light = PALETTES[n]
    parts = ['<svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600">',
        '<defs><linearGradient id="bg" x2="1" y2="1"><stop stop-color="'+dark+'"/><stop offset="1" stop-color="'+mid+'"/></linearGradient>',
        '<linearGradient id="paper" x2="0" y2="1"><stop stop-color="#ffffff"/><stop offset="1" stop-color="#dce4e8"/></linearGradient></defs>',
        '<g font-family="Microsoft YaHei, PingFang SC, Noto Sans CJK SC, sans-serif">']
    parts.append(rect(0,0,800,600,'url(#bg)'))
    if kind == 'poster':
        # 原创海报视觉：以不同几何构图和主题文字演绎场景。
        if n in (0,3,6):
            parts += [circle(590,220,115,light)]
            for j in range(9):
                x=345+j*54
                parts.append(rect(x,300-j%4*31,41,225+j%4*31,mid,3,'opacity=".8"'))
                for k in range(5): parts.append(rect(x+8,320+k*32-j%4*25,24,3,light,1,'opacity=".55"'))
        elif n in (1,4,7):
            for j in range(11):
                parts.append(f'<ellipse cx="{550+j*3}" cy="290" rx="{36+j*17}" ry="{52+j*13}" transform="rotate(-28 550 290)" fill="none" stroke="{light}" stroke-width="3" opacity=".7"/>')
        elif n in (2,5,8):
            for j in range(8):
                parts.append(f'<ellipse cx="560" cy="255" rx="52" ry="134" transform="rotate({j*45} 560 255)" fill="{light}" opacity=".64"/>')
            parts.append(circle(560,255,39,mid))
        else:
            for j in range(12):
                x=330+j*42
                parts.append(path(f'M {x} 100 l 29 0 -170 390 -29 0 Z',light,'opacity=".65"'))
        if n%3 == 0:
            for j in range(9):
                y=300+j*22
                parts.append(path(f'M 0 {y+70} Q 205 {y-130} 410 {y+10} T 800 {y-30} L 800 600 L 0 600 Z',mid if j%2 else dark,'opacity=".75"'))
        elif n%3 == 1:
            for j in range(12):
                parts.append(f'<ellipse cx="{410+j*13}" cy="370" rx="{42+j*15}" ry="{30+j*10}" fill="none" stroke="{light}" stroke-width="2" opacity=".65"/>')
        else:
            for j in range(10):
                x=340+j*48
                parts.append(path(f'M {x} 115 l 48 0 -200 380 -48 0 Z',mid,'opacity=".8"'))
        parts += [rect(43,48,34,4,light),txt(43,89,'STUDIO / POSTER',15,light,600),
                  txt(43,166,POSTER_TITLES[n],43,'#ffffff',700),txt(43,210,scene+' · 主题海报',22,'#ffffff',600),
                  txt(43,535,'VISUAL STUDY   /   0'+str(n+1),13,light,600)]
    elif kind in ('web','mini','app'):
        parts += [rect(44,66,712,466,'#101820',18,'opacity=".25"'),
                  rect(38,55,712,466,'#f3f6f8',16),rect(38,55,712,38,'#dce4e9',16)]
        for j in range(3): parts.append(circle(60+j*17,74,5,[mid,'#abbcc8','#ffffff'][j]))
        if kind == 'mini':
            parts += [rect(256,100,270,406,dark,26),rect(266,110,250,386,'#f5f7fa',20),
                      rect(350,116,80,10,dark,5),rect(280,147,220,105,mid,12),
                      txt(290,190,scene,23,'#ffffff',700),txt(290,223,label,15,'#ffffff')]
            for j in range(4):
                parts += [rect(281,271+j*45,215,35,'#e1e8ee',8),circle(298,288+j*45,7,mid),rect(314,282+j*45,125-j*12,5,'#8ba2b1',2)]
        else:
            parts += [rect(58,111,672,34,'#ffffff',8),txt(72,134,'STUDIO / '+scene,15,dark,700)]
            if kind=='app':
                parts += [rect(58,157,140,342,dark,9)]
                for j in range(6): parts.append(rect(75,179+j*41,95-j%3*12,8,mid,4))
                parts += [txt(215,190,label,25,dark,700)]
                for j in range(3): parts += [rect(215+j*169,207,155,65,'#ffffff',8),rect(228+j*169,225,88,7,mid,3)]
                for j in range(5):
                    parts += [rect(215,289+j*40,505,31,'#ffffff',5),rect(230,300+j*40,120+j*13,5,'#a7b8c4',2)]
            else:
                parts += [rect(58,157,672,185,'url(#bg)',10),circle(615,238,57,light),
                          txt(78,222,scene,32,'#ffffff',700),txt(78,258,label,21,'#ffffff',500),
                          rect(78,282,95,27,light,7)]
                for j in range(3):
                    parts += [rect(58+j*228,360,216,132,'#ffffff',9),rect(70+j*228,371,192,62,[mid,light,dark][j],6),
                              rect(70+j*228,448,133,7,'#91a6b3',3)]
    elif kind in ('product','detail'):
        parts += [circle(585,226,155,light),path('M 0 455 Q 365 375 800 470 L 800 600 L 0 600 Z',dark),
                  f'<ellipse cx="495" cy="461" rx="174" ry="25" fill="#111827" opacity=".25"/>',
                  rect(370,204,225,244,'url(#paper)',22),rect(395,229,175,140,mid,12),
                  txt(413,287,'FORM',31,'#ffffff',700),txt(413,320,'COLLECTION',13,'#ffffff'),
                  rect(390,185,185,32,light,8),txt(40,77,'PRODUCT / STUDY',15,light,600),
                  txt(40,143,scene,33,'#ffffff',700),txt(40,182,label,19,'#ffffff')]
        if kind=='detail':
            for j in range(3): parts.append(rect(42+j*74,393,61,52,[light,mid,'#e5e9eb'][j],5))
    elif kind == 'video':
        parts += [rect(32,38,736,470,'#111820',12),rect(48,54,704,390,'url(#bg)',8),
                  circle(600,154,70,light),
                  path('M 48 371 L 185 205 L 302 330 L 433 179 L 752 376 L 752 444 L 48 444 Z',dark),
                  txt(70,114,scene,32,'#ffffff',700),txt(70,151,label,18,'#ffffff'),
                  circle(400,250,33,'#ffffff','opacity=".85"'),path('M 391 233 L 391 267 L 416 250 Z',dark)]
        for j in range(20): parts.append(rect(52+j*34,462,26,24,[mid,light,dark][j%3],3))
        parts += [rect(54,517,692,8,light,4),rect(54,536,430,8,mid,4)]
    else:
        parts += [rect(175,36,458,526,'#101820',12,'opacity=".25"'),rect(161,26,458,526,'url(#paper)',12),
                  rect(191,57,44,5,mid,2),txt(191,103,scene,26,dark,700),
                  txt(191,137,label,17,mid,600),rect(191,158,392,2,'#b4c3ce')]
        for j in range(4):
            parts += [rect(191,181+j*76,55,52,mid,6),rect(258,186+j*76,300-j%2*35,7,'#8398a6',3),
                      rect(258,202+j*76,250,5,'#b2c1cb',2),rect(258,214+j*76,272,5,'#b2c1cb',2)]
    parts += [txt(42,579,'SDTECH  /  '+title,12,'#ffffff',600),'</g></svg>']
    return ''.join(parts)

def sql(s):
    return "'" + s.replace('\\','\\\\').replace("'","''") + "'"

out = ['-- 原创示意案例。不会覆盖管理员已有案例。','SET NAMES utf8mb4;','USE sdtech;','START TRANSACTION;']
for gi,(category,slug,label,kind,deliver,reference) in enumerate(GROUPS):
    for n,scene in enumerate(SCENARIOS):
        title=(POSTER_TITLES[n]+' · 海报示意') if slug=='design-poster' else f'{scene} · {label}示意'
        filename=f'{slug}-{n+1:02}.svg'
        (ASSETS/filename).write_text(artwork(kind,label,scene,label,n,gi),encoding='utf-8')
        url='/assets/case-studies/'+filename
        summary=f'面向{scene}场景的{label}原创方案示意，用于说明可交付的内容与呈现方式。'
        method='原创示意设计；具体实施按需求确认。'
        if reference:
            method+=f' 开源技术参考 {reference} （项目许可与依赖请以仓库说明为准）。'
        if slug=='web-tools':
            method='仅处理自有或明确授权的数据，遵守平台规则及访问频率限制。'
        if slug=='design-certificate':
            method='仅调整客户有权处理的真实证书版式，不制作虚假资质。'
        vals=[sql(title),sql(category),sql(slug),sql(url),sql(summary),sql(method),sql(deliver),str(200+gi*10+n)]
        out.append('INSERT INTO case_project (title,category,service_slug,cover_image,summary,tech_or_method,deliver_result,is_featured,sort_order,status,deleted) '
                   'SELECT '+','.join(vals[:7])+',0,'+vals[7]+',1,0 FROM (SELECT 1 AS n) seed LEFT JOIN case_project p ON p.title='+sql(title)+' AND p.service_slug='+sql(slug)+' WHERE p.id IS NULL;')
        out.append('INSERT INTO case_image (case_id,image_url,alt_text,sort_order,is_cover) SELECT p.id,'+sql(url)+','+sql(title)+',0,1 FROM case_project p LEFT JOIN case_image i ON i.case_id=p.id WHERE p.title='+sql(title)+' AND p.service_slug='+sql(slug)+' AND i.id IS NULL;')
for n,(slug,name,repo,description,license_name) in enumerate(OPEN_REFERENCES):
    title=f'开源参考 · {name}'
    url=f'/assets/case-studies/open-reference-{n+1:02}.svg'
    kind='mini' if slug=='web-miniapp' else ('web' if slug=='web-new' else 'app')
    (ASSETS/f'open-reference-{n+1:02}.svg').write_text(artwork(kind,name,name,'开源技术参考',n%10,0),encoding='utf-8')
    summary=f'{description}。封面为原创示意图，项目由开源社区维护。'
    method=f'许可标识 {license_name}。项目与许可详情 https://github.com/{repo}'
    vals=[sql(title),sql('web'),sql(slug),sql(url),sql(summary),sql(method),sql('可参考项目文档与源码；实际交付范围需另行确认。')]
    out.append('INSERT INTO case_project (title,category,service_slug,cover_image,summary,tech_or_method,deliver_result,is_featured,sort_order,status,deleted) '
               'SELECT '+','.join(vals)+',0,'+str(500+n)+',1,0 FROM (SELECT 1 AS n) seed LEFT JOIN case_project p ON p.title='+sql(title)+' AND p.service_slug='+sql(slug)+' WHERE p.id IS NULL;')
    out.append('INSERT INTO case_image (case_id,image_url,alt_text,sort_order,is_cover) SELECT p.id,'+sql(url)+','+sql(title)+',0,1 FROM case_project p LEFT JOIN case_image i ON i.case_id=p.id WHERE p.title='+sql(title)+' AND p.service_slug='+sql(slug)+' AND i.id IS NULL;')
out.append('COMMIT;')
(ROOT/'sql/06-case-studies.sql').write_text('\n'.join(out)+'\n',encoding='utf-8')
ordering=['-- 交错展示开源参考与原创示意，仅调整未被管理员改过的默认排序。','USE sdtech;','START TRANSACTION;']
group_index={row[1]:i for i,row in enumerate(GROUPS)}
for gi,(_,slug,*_) in enumerate(GROUPS):
    for n in range(10):
        ordering.append(f"UPDATE case_project SET sort_order={200+gi*20+n*2} WHERE service_slug={sql(slug)} AND cover_image={sql('/assets/case-studies/'+slug+'-'+str(n+1).zfill(2)+'.svg')} AND sort_order={200+gi*10+n};")
counts={}
for n,(slug,*_) in enumerate(OPEN_REFERENCES):
    k=counts.get(slug,0)
    counts[slug]=k+1
    ordering.append(f"UPDATE case_project SET sort_order={201+group_index[slug]*20+k*2} WHERE service_slug={sql(slug)} AND cover_image={sql('/assets/case-studies/open-reference-'+str(n+1).zfill(2)+'.svg')} AND sort_order={500+n};")
ordering.append('COMMIT;')
(ROOT/'sql/07-case-order.sql').write_text('\n'.join(ordering)+'\n',encoding='utf-8')
print(f'Generated {len(GROUPS)*len(SCENARIOS)} original studies and {len(OPEN_REFERENCES)} open-source references.')
