-- Throwaway seed for the top-bar frost try-out (v0.6.8 + topBarBlur experiment).
-- Enough rows that the memo list scrolls several screens, so a card can be parked
-- under the frosted top bar. Rebuilt database expected: folders first (notes reference).
PRAGMA foreign_keys=OFF;

DELETE FROM notes;
DELETE FROM folders;

INSERT INTO folders (id,name,sortOrder,createdAt,updatedAt,isDeleted,deletedAt,remoteEtag,lastSyncedAt,isDirty) VALUES
 ('f-work','工作',0,1759200000000,1759200000000,0,NULL,NULL,NULL,0),
 ('f-life','生活',1,1759200000000,1759200000000,0,NULL,NULL,NULL,0),
 ('f-study','学习',2,1759200000000,1759200000000,0,NULL,NULL,NULL,0),
 ('f-idea','灵感',3,1759200000000,1759200000000,0,NULL,NULL,NULL,0);

INSERT INTO notes (id,title,content,createdAt,updatedAt,isPinned,isArchived,isDeleted,deletedAt,reminderAt,color,folderId,remoteEtag,lastSyncedAt,isDirty) VALUES
 ('n-01','周会纪要','本周三下午两点，会议室 B。议题：版本节奏、灰度范围、线上告警口径。会后把结论同步到群里，另外把上次遗留的两条待办认领掉。',1759200000000,1759200000000,1,0,0,NULL,NULL,1,'f-work',NULL,NULL,0),
 ('n-02','买菜清单','西红柿、鸡蛋、牛奶、面包、苹果、酸奶、冷冻水饺、纸巾。顺路取快递。',1759210000000,1759210000000,0,0,0,NULL,NULL,2,'f-life',NULL,NULL,0),
 ('n-03','读书笔记 · 深度工作','把「注意力残留」这个概念记下来：任务切换之后，前一任务的影像还会占着工作记忆一段时间。所以批量处理同类型的事情比随时响应要省力。',1759220000000,1759220000000,0,0,0,NULL,NULL,3,'f-study',NULL,NULL,0),
 ('n-04','旅行计划草稿','第一天到市区，放下行李先去老街；第二天爬山，看日出要四点半起；第三天博物馆和书店，晚上回。预算先按人均两千算，机票另计。',1759230000000,1759230000000,0,0,0,NULL,NULL,4,'f-life',NULL,NULL,0),
 ('n-05','产品想法','把备忘的排序和列表样式合成一个面板，减少顶栏图标。另外考虑把「回收站」收进设置。',1759240000000,1759240000000,0,0,0,NULL,NULL,0,'f-idea',NULL,NULL,0),
 ('n-06','健身记录','周一推胸，周三拉背，周五腿。深蹲重量上周加到 80 公斤，动作还稳，这周维持。',1759250000000,1759250000000,0,0,0,NULL,NULL,5,NULL,NULL,NULL,0),
 ('n-07','代码评审要点','一、录制层必须不透明，否则实时像素会盖过模糊样本。二、模糊加在面板上，不要加在 layer 的 renderEffect 上。三、渐变遮罩要配合 Offscreen 合成策略。',1759260000000,1759260000000,0,0,0,NULL,NULL,0,'f-work',NULL,NULL,0),
 ('n-08','房租与水电网','房租每月 1 号交，水电两个月一结。记得留出燃气费，上次忘了又跑了一趟。',1759270000000,1759270000000,0,0,0,NULL,NULL,2,'f-life',NULL,NULL,0),
 ('n-09','英语单词','diligent 勤勉的；reluctant 不情愿的；ambiguous 模棱两可的；meticulous 一丝不苟的；resilient 有韧性的。',1759280000000,1759280000000,0,0,0,NULL,NULL,3,'f-study',NULL,NULL,0),
 ('n-10','会议后待办','把「录音文件」整理成文字；把「接口文档」补上错误码；把「测试环境」的账号发给新同事。',1759290000000,1759290000000,0,0,0,NULL,NULL,1,'f-work',NULL,NULL,0),
 ('n-11','咖啡豆','浅烘偏酸，适合手冲；中深烘适合意式。下次试试埃塞的日晒豆，据说莓果味明显。',1759300000000,1759300000000,0,0,0,NULL,NULL,4,'f-life',NULL,NULL,0),
 ('n-12','月度复盘','这个月完成的事：把模糊真正修好、把顶栏做成玻璃、把底栏渐变调顺。没做完的事：真机性能没测、动画没开工。',1759310000000,1759310000000,0,0,0,NULL,NULL,0,'f-work',NULL,NULL,0),
 ('n-13','菜谱 · 番茄牛腩','牛腩切块焯水，番茄划十字烫皮。热锅下洋葱炒香，加番茄炒出汁，放牛腩和热水，小火一个半小时。最后收汁加盐。',1759320000000,1759320000000,0,0,0,NULL,NULL,2,'f-life',NULL,NULL,0),
 ('n-14','灵感碎片','如果把「备忘录顶栏」当成 FAB 同款材质，是不是可以把顶栏也做成圆角悬浮的一块？那样它就不再是一条通栏，而是一个真的物件。',1759330000000,1759330000000,0,0,0,NULL,NULL,5,'f-idea',NULL,NULL,0),
 ('n-15','待读清单','《人月神话》《设计数据密集型应用》《重构（第二版）》《卡片笔记写作法》。',1759340000000,1759340000000,0,0,0,NULL,NULL,3,'f-study',NULL,NULL,0),
 ('n-16','家庭电话','周日晚上给家里打个电话，问问体检结果，顺便说一下十一回不回去。',1759350000000,1759350000000,0,0,0,NULL,NULL,1,'f-life',NULL,NULL,0),
 ('n-17','性能笔记','离屏录制一帧一次，模糊每个玻璃面一次。模拟器帧时间没有参考价值，要测得上真机。低内存标签不该静默关掉模糊。',1759360000000,1759360000000,0,0,0,NULL,NULL,0,'f-work',NULL,NULL,0),
 ('n-18','购物 · 数码','机械键盘的键帽、Type-C 的短线、显示器支架。支架先量一下桌子厚度再买。',1759370000000,1759370000000,0,0,0,NULL,NULL,4,'f-life',NULL,NULL,0),
 ('n-19','讲座笔记','讲者提到：「复杂度不是靠聪明解决的，是靠减少概念解决的。」这句值得抄下来贴在显示器上。',1759380000000,1759380000000,0,0,0,NULL,NULL,3,'f-study',NULL,NULL,0),
 ('n-20','下周安排','周一评审，周二发布，周三灰度，周四看数据，周五复盘。留半天机动。',1759390000000,1759390000000,0,0,0,NULL,NULL,1,'f-work',NULL,NULL,0),
 ('n-21','随手记','楼下面包店换了招牌，新出的可颂比原来那家好吃。',1759400000000,1759400000000,0,0,0,NULL,NULL,0,NULL,NULL,NULL,0),
 ('n-22','界面草稿','顶栏：透明底色 + 平涂遮罩 + 薄模糊。文件夹 chip 跟在标题下面，一起在这块玻璃上。列表从玻璃下面滑过去。',1759410000000,1759410000000,0,0,0,NULL,NULL,5,'f-idea',NULL,NULL,0),
 ('n-23','开销记录','这个月：房租、水电、话费、地铁、买菜、外卖、书三本。外卖明显超了，下个月压一压。',1759420000000,1759420000000,0,0,0,NULL,NULL,2,'f-life',NULL,NULL,0),
 ('n-24','面试问题','准备几个反问：团队怎么定优先级？需求从哪来？上线后谁看指标？有没有值班？',1759430000000,1759430000000,0,0,0,NULL,NULL,0,'f-work',NULL,NULL,0),
 ('n-25','读书笔记 · 卡片笔记','笔记不是抄书，是把自己当时那句话写下。卡片要能独立读懂，所以必须写完整句子，而不是关键词。',1759440000000,1759440000000,0,0,0,NULL,NULL,3,'f-study',NULL,NULL,0),
 ('n-26','修理清单','阳台的灯不亮了，先换灯泡；洗手池下水慢，买瓶疏通剂；窗帘轨道卡，上点油。',1759450000000,1759450000000,0,0,0,NULL,NULL,4,'f-life',NULL,NULL,0),
 ('n-27','备忘 · 短句','模糊度和透明度这两个数，最好一次只动一个。',1759460000000,1759460000000,0,0,0,NULL,NULL,5,'f-idea',NULL,NULL,0),
 ('n-28','年度目标','把项目做到能自己用一年不删；把书读完十二本；把体重降回大学时的数字。',1759470000000,1759470000000,0,0,0,NULL,NULL,1,'f-life',NULL,NULL,0),
 ('n-29','备份检查','密钥要单独备份；数据库导出成 JSON 存两份，一份放同步盘；导出之后要试一次导入，不能只看文件在。',1759480000000,1759480000000,0,0,0,NULL,NULL,0,'f-work',NULL,NULL,0),
 ('n-30','零碎想法','如果顶栏是悬浮的一块玻璃，那么列表滑动时它应该纹丝不动，只有背后的内容在动。这才是「玻璃压在上面」的感觉。',1759490000000,1759490000000,0,0,0,NULL,NULL,5,'f-idea',NULL,NULL,0);

-- The todo tab has a frosted top bar too now, and an empty day has nothing to scroll
-- under it. `date` has to be *today in the device's own timezone*: 'localtime' shifts the
-- clock, 'start of day' truncates it there, and 'utc' shifts the result back — the
-- documented way to land on local midnight rather than on UTC midnight.
DELETE FROM todos;

WITH RECURSIVE seq(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM seq WHERE x < 14)
INSERT INTO todos (id,title,note,date,isDone,doneAt,reminderAt,reminderEnabled,priority,sortOrder,repeatRule,createdAt,updatedAt,isDeleted,deletedAt,remoteEtag,lastSyncedAt,isDirty)
SELECT
  'td-' || printf('%02d', x),
  '待办 ' || printf('%02d', x),
  CASE WHEN x % 3 = 0 THEN '把这一条慢慢滑到顶栏下面，看它是不是被糊掉了。' ELSE '' END,
  strftime('%s','now','localtime','start of day','utc') * 1000,
  CASE WHEN x > 10 THEN 1 ELSE 0 END,
  CASE WHEN x > 10 THEN strftime('%s','now') * 1000 ELSE NULL END,
  NULL, 0,
  CASE WHEN x % 5 = 0 THEN 2 WHEN x % 3 = 0 THEN 1 ELSE 0 END,
  x, 0,
  strftime('%s','now') * 1000, strftime('%s','now') * 1000,
  0, NULL, NULL, NULL, 0
FROM seq;
