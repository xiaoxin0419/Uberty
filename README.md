# Uberty

**面向农业场景的菌株数据检索与合成微生物群落推荐平台。**

为了让每一份耕耘更接近丰收。Uberty 从土壤环境和菌株特征出发，帮助研究者筛选适宜的微生物，并探索具有功能差异和代谢合作潜力的合成群落（Synthetic Community，SynCom）。

系统将菌株资料、环境适应范围、植物促生功能指标和已有代谢模型评分连接起来，为共培养、盆栽和田间试验提供可解释的候选方案。推荐结果属于计算辅助筛选，不等同于已经验证的菌株相容性、定殖能力或增产效果。

本文按当前代码实现编写：先介绍系统用途与推荐流程，**所有数学公式集中在最后的“公式与符号汇总”**。

## 1. 系统功能

| 模块 | 用途 |
| --- | --- |
| 菌株检索 | 按学名、菌株编号、分类信息和分离来源查询，查看环境、功能与基因组资料 |
| 高级查询 | 通过组内 AND、组间 OR 组合条件，支持包含、精确匹配和排除等操作 |
| Excel 导出 | 导出符合当前筛选条件的全部记录，不受分页限制 |
| SynCom 推荐 | 根据目标环境筛选单菌，搜索五株群落，再结合代谢评分进行综合排序 |
| 结果可视化 | 展示单菌排名、群落目标值、功能雷达图、关系网络及 MIP/MRO 热图 |
| 数据统计 | 展示菌株数量、分类分布以及作物和土壤参考数据 |
| REST API | 提供检索、导出、统计、推荐等接口说明 |
| 项目与团队 | 介绍研究目标、项目愿景和团队信息 |

普通检索页的 **Strain ID 对应 `number`，采用精确匹配**，输入 `1` 不会匹配 `10` 或 `21`。高级查询由用户所选操作符决定匹配方式，需要精确匹配时使用 `equals`。

## 2. 数据基础

推荐主要依赖四类数据：

- **菌株环境资料**：pH、盐度的生长范围与最适范围，以及 `ismodel` 标记。
- **五项植物促生功能指标（PGPR）**：IAA 产生、解磷、固氮、胞外聚合物（EPS）产生、ACC 脱氨酶活性。
- **环境参考记录**：地区、土壤 pH 范围、作物耐盐参考信息。
- **已有菌对代谢评分**：存储于 `strain_pair_metabolic_scores` 的 MIP 与 MRO。

不同 PGPR 指标单位不同，因此算法先归一化，再比较功能差异，不直接相加不同单位的原始测量值。

### 编号的含义

| 字段 | 用途 |
| --- | --- |
| `number` | 面向用户的菌株编号；用于匹配菌对代谢数据、代谢网络节点与热图 |
| `id` | 数据库内部主键；用于记录身份、内存结果映射、列表选择、同分排序及群落内部标识 |
| `strain_number` | DSM、ATCC 等其他数据库或保藏机构编号文本 |

代谢评分表中的 `strain_a_id`、`strain_b_id` 实际对应菌株 `number`，不能仅凭列名关联到菌株主键。匹配时，业务编号需要能安全转换为非负整数，并且不存在同一编号对应不同记录的歧义。

主键数值不参与环境或代谢评分公式，但修改主键可能改变内部标识和完全同分时的展示顺序。

## 3. 推荐流程

```mermaid
flowchart TD
    A[输入 pH、盐度及可选地区和作物] --> B[模型菌株与环境范围筛选]
    B --> C[高斯隶属度、熵权法与 TOPSIS]
    C --> D[保留最多 20 株单菌]
    D --> E[五项 PGPR 检查及归一化]
    E --> F[穷举或 NSGA-II 搜索五株群落]
    F --> G[全部最终存活群落]
    H[按 number 读取已有 MIP/MRO] --> I[同一批有效群落的代谢复评]
    G --> I
    I --> J[群落优化与代谢名次积分融合]
    J --> K[最多 20 个推荐群落及网络、热图]
```

第一阶段的 Top20 指 **20 株菌**，最终 Top20 指 **20 个五株群落**。第三阶段处理全部最终存活群落，而不只处理第一帕累托层。

## 4. 输入与环境准备

| 输入 | 当前规则 |
| --- | --- |
| pH | 范围为 0–14，优先使用用户输入 |
| 盐度 | 必须显式提供非负值，后端单位为 `% (w/v)` |
| 省份、城市、土壤类型 | 可选；缺少 pH 时用于查询土壤参考记录 |
| 作物 | 可选参考；前端可用耐盐阈值预填可编辑的盐度情景值 |
| 随机种子 | 可选，默认 `20260927` |

未填写 pH 时，后端从匹配土壤记录中寻找第一条具有 pH 上下限的记录，取中点并保留一位小数。仍无法得到 pH 时返回输入错误。只传入作物名称不会让后端自动推导盐度。

前端将可解析的作物电导率阈值按经验系数换算为盐度情景值；范围阈值取中点。**作物耐盐阈值不是地块的实测盐度**，该预填值应按实验或现场条件核对。换算关系见公式 A。

## 5. 第一阶段：单菌环境适应性

### 5.1 资格筛选

仅从 `ismodel = 1` 的菌株中筛选，并同时要求：

1. pH 和盐度的最适范围、生长范围均完整。
2. 生长区间具有正宽度，最适区间有序且位于生长区间内。
3. 目标 pH 和盐度均位于对应生长闭区间内，允许端点。

没有合格菌株时返回空候选状态。

### 5.2 高斯隶属度

分别为每株菌计算 pH 与盐度隶属度。高斯中心是最适区间中点，标准差是生长区间全宽的六分之一；越接近最适中心，隶属度越高。

当前实现不是“整个最适区间都得满分”的平台型函数，也没有按左右边界分别设置标准差。定义见公式 B。

### 5.3 熵权法与 TOPSIS

在**整个环境合格池**上，将两列隶属度做向量归一化，再通过熵权法（EWM）计算环境指标权重。权重表达当前候选池中的区分度，不是预先指定的农业重要性。

TOPSIS 根据与正、负理想解的距离计算环境贴近度。贴近度越大，单菌排名越靠前。指标都没有区分度时使用等权；正负理想解重合时贴近度取 `0.5`。

最终按环境贴近度降序排列，同分按数值 `id` 升序，保留最多 20 株。PGPR 展示分档不参与这一步排序。公式见 C、D。

## 6. 第二阶段：五株群落多目标优化

### 6.1 候选完整性与归一化

只检查第一阶段 Top20 内的菌株，五项 PGPR 必须完整、非负且为有限值。缺失或非法值不补零，也不从第 21 名之后补位。有效候选不足五株时返回 `INSUFFICIENT_DATA`。

对剩余候选的五项指标分别做 Min–max 归一化。常量列置零并标记为无区分度指标；这不同于为缺失值补零。公式见 E。

### 6.2 三个同时最大化的目标

| 目标 | 定义 | 目的 |
| --- | --- | --- |
| F1 | 五株成员中的最低环境贴近度 | 控制群落环境适应性的短板 |
| F2 | 十个菌对的平均 Bray–Curtis 距离 | 衡量 PGPR 功能特征差异 |
| F3 | 十个菌对的平均广义 Jaccard 距离 | 从另一种距离定义衡量功能差异 |

F2、F3 不等于实际合作强度，也不直接最大化促生物质产量总和。两种距离基于同一组功能向量，具有相关性，不应视为独立的实验证据。公式见 F、G。

### 6.3 穷举与 NSGA-II

NSGA-II（非支配排序遗传算法）保留多个目标之间的折中方案，不先把三个目标加成单一分数。

| 参数 | 当前实现 |
| --- | --- |
| 群落大小 | 固定五株不同菌 |
| 小池处理 | 合法五株组合数不超过 80 时全部穷举 |
| 遗传种群规模 | 80 |
| 迭代次数 | 500 代 |
| 交叉 | 两点二进制片段交叉，概率 0.85 |
| 变异 | 每个子代以 0.05 概率换出一株、换入一株 |
| 修复 | 交叉后随机增删选中位，恢复恰好五株 |
| 父代选择 | 二元锦标赛，先比较非支配层，再比较拥挤距离 |
| 生存选择 | 父子代去重合并，按非支配层和拥挤距离保留精英 |

这里的“变异”只改变菌株组合，不改变菌株基因组。算法按组合编码缓存目标值，减少重复评估。

小池穷举可得到有效候选池内的精确前沿；遗传搜索返回最终种群的近似帕累托前沿，不保证全局最优。相同输入、数据、候选顺序和随机种子有助于复现。

第二阶段保留第一帕累托层用于展示，并将全部最终存活群落（最多 80 个）传入第三阶段。非支配关系与拥挤距离见公式 H。

## 7. 第三阶段：代谢复评与综合排序

### 7.1 代谢数据的作用

系统按菌株 `number` 读取已有 MIP/MRO。当前排名中，MIP 作为合作潜力指标，越大越优；MRO 作为资源重叠指标，越小越优。

在线服务不执行 Prokka、CarveMe 或 SMETANA，不重新重建或求解代谢模型。本文给出的是已有代谢评分在本系统中的汇总与排序规则，不将外部模型的内部计算描述成在线推荐步骤。

### 7.2 有效群落与缺失值

进入复评的群落需要恰好五株，编号可安全转换为整数且无歧义。若同一数值 `number` 对应不同数据库记录，相关群落会被排除。

已有 MIP 必须是非负有限值；已有 MRO 必须是 0–1 内的有限值。非空但非法的值导致相关群落被排除。

缺少菌对记录或某项评分为空时，**该项按零参与计算，并保留缺失标记**。因为 MRO 越低越优，缺失 MRO 补零可能提高排名；缺失后的零不应解释为测得的无资源重叠。该规则与第二阶段 PGPR 缺失直接排除不同。

数据库查询失败返回 `DATA_SOURCE_UNAVAILABLE`，不会被伪装成全零代谢结果。

### 7.3 同一样本上的两套排名

过滤后，所有排名都使用同一批有效群落：

1. **群落优化排名**：重新非支配分层，按层升序，同层依次按 F1、F2、F3 降序。这里只重排名，不重跑遗传搜索。
2. **代谢排名**：分别汇总十个菌对的 MIP/MRO，按 MIP 总和降序、MRO 总和升序得到名次；转成名次积分相加，再按积分得出代谢名次。
3. **综合排名**：将群落优化名次和代谢名次转为积分，等权相加，按综合积分降序排列。

中间名次并列时使用平均名次，例如并列占第 1、2 位时都取 `1.5`。最终积分相同则依次比较代谢名次、群落优化排序条件、由主键组成的群落字符串标识，最终展示序号为连续整数。

先对全部有效群落排名，再截取最多 20 个；不足 20 个时返回实际数量。默认展示综合第一名。公式见 I、J。

### 7.4 网络与热图

代谢网络和热图以 `number` 匹配菌株。节点按属着色，热图对称展示十个无向菌对。真实零与缺失值分开标记，缺失格显示 `0*` 等提示，缺失菌对可使用白色占位线。

节点强度、密度和平均强度用 MIP 计算。占位线不额外增加有效边数。这些网络指标用于解释结果，不额外加入综合评分。没有代谢结果时展示的功能距离图不能视作最终代谢推荐。公式见 K。

## 8. 使用与工程说明

### 使用步骤

1. 检索菌株，查看其环境与功能资料，按需导出当前筛选结果。
2. 输入目标 pH、盐度，选择可选地区、土壤或作物参考。
3. 发起推荐，查看有效候选数量、环境权重和缺失数据排除情况。
4. 比较推荐群落的环境短板、功能差异、代谢评分及缺失标记。
5. 选择候选组合开展共培养、盆栽或田间验证。

无推荐结果可能源于环境筛选无候选、Top20 内完整 PGPR 菌株不足五株、编号或评分非法，或者代谢数据源不可用。应查看返回状态，而不是将无结果简单理解为没有适宜微生物。

### 技术组成与目录

前端采用 Vue 3、Vite、Element Plus、Vue Router 和 Axios，使用 ECharts、Leaflet 展示数据；后端采用 Java 17、Spring Boot、MyBatis、PageHelper，数据存储使用 MySQL，Excel 处理使用 Apache POI。

```text
UbertyUi/                    前端项目
  src/views/strains/          检索、详情与导出
  src/views/syncom/           推荐界面、网络与热图
  src/views/statistics/       数据统计
  src/views/restapi/          API 文档
strain/                      Spring Boot 后端
  src/main/java/             控制器、业务逻辑、算法及数据结构
  src/main/resources/        配置与 MyBatis SQL
  src/test/                  后端测试
docs/                        算法设计与维护文档
```

运行前，在 `strain/src/main/resources/application.yml` 配置自己的数据库连接，并准备菌株、环境参考与菌对评分数据。生产凭据不应写入共享文档。

```bash
# 在 strain 目录启动后端
mvn spring-boot:run

# 在 UbertyUi 目录启动前端
npm install
npm run dev
```

后端默认端口为 `8080`，前端端口以 Vite 输出为准。后端代码或 SQL 资源修改后需重启服务。实际接口路径和参数见系统 REST API 页面。

### 算法源码与验证

| 内容 | 实现 |
| --- | --- |
| 总体编排、环境筛选与 Top20 | [SynComServiceImpl.java](strain/src/main/java/com/itkongxiaoyi/service/impl/SynComServiceImpl.java) |
| 高斯、熵权与 TOPSIS | [EnvironmentTopsis.java](strain/src/main/java/com/itkongxiaoyi/service/impl/EnvironmentTopsis.java) |
| PGPR 距离与 NSGA-II | [SynComNsga2.java](strain/src/main/java/com/itkongxiaoyi/service/impl/SynComNsga2.java) |
| 代谢复评、综合排名与网络指标 | [MetabolicRankingService.java](strain/src/main/java/com/itkongxiaoyi/service/impl/MetabolicRankingService.java) |
| 菌对业务编号关联 | [StrainPairMetabolicMapper.xml](strain/src/main/resources/com/itkongxiaoyi/mapper/StrainPairMetabolicMapper.xml) |
| 代谢图表 | [metabolicCharts.mjs](UbertyUi/src/views/syncom/metabolicCharts.mjs) |
| 盐度情景预填 | [salinityConversion.mjs](UbertyUi/src/views/syncom/salinityConversion.mjs) |

在仓库根目录运行已有验证：

```bash
mvn -f strain/pom.xml "-Dtest=EnvironmentTopsisTest,SynComNsga2Test,MetabolicRankingServiceTest,SynComServiceImplTest" test
node --test UbertyUi/src/views/syncom/metabolicCharts.test.mjs UbertyUi/src/views/syncom/salinityConversion.test.mjs
```

## 9. 公式与符号汇总

以下为当前实现的数学规则，使用 GitHub Markdown 的 LaTeX 数学块表示。

### 符号

| 符号 | 含义 |
| --- | --- |
| $i,j$ | 菌株索引 |
| $q$ | 环境指标，pH 或盐度，共两项 |
| $m$ | 第一阶段环境合格菌株数量 |
| $n$ | Top20 内通过 PGPR 检查的候选菌株数量 |
| $k$ | PGPR 指标索引，共五项 |
| $S$ | 一个五株群落 |
| $N$ | 第三阶段共同参与排名的有效群落数量，不是单菌数量 |
| $x_q$ | 目标环境值 |
| $o_{iq}^{\min},o_{iq}^{\max}$ | 最适区间端点 |
| $g_{iq}^{\min},g_{iq}^{\max}$ | 生长区间端点 |
| $C_i$ | 单菌环境贴近度 |
| $v_{ik},u_{ik}$ | PGPR 原始值和归一化值 |
| $r$ | 从 1 开始的名次，并列平均名次允许为小数 |

### A. 输入辅助

地区 pH 使用匹配记录的区间中点，四舍五入保留一位小数：

$$
x_{\mathrm{pH}}=\operatorname{round}_{1}\left(\frac{\mathrm{pH}_{\min}+\mathrm{pH}_{\max}}{2}\right)
$$

前端作物盐度情景换算：

$$
EC_{\mathrm{ref}}=\frac{EC_{\min}+EC_{\max}}{2},\qquad
s_{\mathrm{scenario}}\,[\%\,(w/v)]\approx 0.064\,EC_{\mathrm{ref}}\,[\mathrm{dS/m}]
$$

单值阈值视为上下限相同；换算结果保留四位小数。这是当前前端的经验预填规则，不是实测地块盐度。

### B. 环境资格与高斯隶属度

两个环境指标都必须满足：

$$
g_{iq}^{\min}<g_{iq}^{\max},\qquad
g_{iq}^{\min}\leq o_{iq}^{\min}\leq o_{iq}^{\max}\leq g_{iq}^{\max},\qquad
g_{iq}^{\min}\leq x_q\leq g_{iq}^{\max}
$$

中心、标准差和隶属度为：

$$
c_{iq}=\frac{o_{iq}^{\min}+o_{iq}^{\max}}{2},\qquad
\sigma_{iq}=\frac{g_{iq}^{\max}-g_{iq}^{\min}}{6}
$$

$$
a_{iq}=\exp\left[-\frac{(x_q-c_{iq})^2}{2\sigma_{iq}^{2}}\right]
$$

### C. 向量归一化与熵权

按列进行 L2 归一化，再计算指标占比：

$$
z_{iq}=\frac{a_{iq}}{\sqrt{\sum_{i=1}^{m}a_{iq}^{2}}},\qquad
p_{iq}=\frac{z_{iq}}{\sum_{i=1}^{m}z_{iq}}
$$

当分母为零时，归一化列置零且差异系数置零。对有效列且 $m>1$：

$$
e_q=-\frac{1}{\ln m}\sum_{i=1}^{m}p_{iq}\ln p_{iq},\qquad
d_q=\max(0,1-e_q),\qquad
w_q=\frac{d_q}{\sum_{q=1}^{2}d_q}
$$

约定 $0\ln 0=0$。代码将小于 $10^{-12}$ 的差异系数视为零。只有一株或全部差异系数为零时，两项权重均为 $1/2$；空池不执行此计算。

### D. TOPSIS

两项隶属度均为效益型指标：

$$
y_{iq}=w_qz_{iq},\qquad
y_q^{+}=\max_i y_{iq},\qquad
y_q^{-}=\min_i y_{iq}
$$

$$
D_i^{+}=\sqrt{\sum_{q=1}^{2}(y_{iq}-y_q^{+})^{2}},\qquad
D_i^{-}=\sqrt{\sum_{q=1}^{2}(y_{iq}-y_q^{-})^{2}}
$$

$$
C_i=\begin{cases}
\dfrac{D_i^{-}}{D_i^{+}+D_i^{-}}, & D_i^{+}+D_i^{-}>0,\\
0.5, & D_i^{+}+D_i^{-}=0.
\end{cases}
$$

按 $C_i$ 降序取最多 20 株。环境展示分使用 $100C_i$，不是独立的新目标。

### E. PGPR 归一化

在有效候选池内逐项计算：

$$
u_{ik}=\begin{cases}
\dfrac{v_{ik}-\min_{1\leq j\leq n}v_{jk}}{\max_{1\leq j\leq n}v_{jk}-\min_{1\leq j\leq n}v_{jk}}, & \max_jv_{jk}>\min_jv_{jk},\\
0, & \max_jv_{jk}=\min_jv_{jk}.
\end{cases}
$$

常量列置零，缺失 PGPR 已在此步骤之前排除。

### F. 功能距离

Bray–Curtis 距离：

$$
BC_{ij}=\frac{\sum_{k=1}^{5}|u_{ik}-u_{jk}|}{\sum_{k=1}^{5}(u_{ik}+u_{jk})}
$$

广义 Jaccard 距离：

$$
J_{ij}=1-\frac{\sum_{k=1}^{5}\min(u_{ik},u_{jk})}{\sum_{k=1}^{5}\max(u_{ik},u_{jk})}
$$

各自分母为零时，距离定义为零。输入是非负连续功能向量，不是存在/不存在的二元集合。

### G. 五株约束与优化目标

用二进制变量表示是否入选：

$$
b_i\in\{0,1\},\qquad\sum_{i=1}^{n}b_i=5,\qquad S=\{i:b_i=1\}
$$

候选组合数及每个群落的菌对数：

$$
\#\mathcal{S}=\binom{n}{5},\qquad\binom{5}{2}=10
$$

同时最大化：

$$
\max\big(F_1(S),F_2(S),F_3(S)\big)
$$

$$
F_1(S)=\min_{i\in S}C_i,\qquad
F_2(S)=\frac{1}{10}\sum_{\substack{i<j\\i,j\in S}}BC_{ij},\qquad
F_3(S)=\frac{1}{10}\sum_{\substack{i<j\\i,j\in S}}J_{ij}
$$

### H. 非支配关系与拥挤距离

群落 $S_a$ 支配 $S_b$ 当且仅当：

$$
\big[\forall t\in\{1,2,3\},\ F_t(S_a)\geq F_t(S_b)\big]
\quad\land\quad
\big[\exists t,\ F_t(S_a)>F_t(S_b)\big]
$$

逐层移出不被支配的群落得到帕累托层。同一层内，按每个目标分别排序，内部点拥挤距离为：

$$
CD(S)=\sum_{t\in\mathcal{A}}
\frac{F_t(S_{\mathrm{next},t})-F_t(S_{\mathrm{prev},t})}
{F_t^{\max}-F_t^{\min}}
$$

$\mathcal{A}$ 为该层极差非零的目标集合。前后邻居按对应目标排序确定；非恒定目标的两端边界赋无穷大，恒定目标整轴跳过。该值用于保持多样性，不是最终评分。

### I. 代谢汇总与名次积分

记已通过合法性检查的菌对计算值为 $\widetilde{MIP}_{ij}$ 和 $\widetilde{MRO}_{ij}$：有效已有值不变，缺失项按零计算。

$$
MIP(S)=\sum_{\substack{i<j\\i,j\in S}}\widetilde{MIP}_{ij},\qquad
MRO(S)=\sum_{\substack{i<j\\i,j\in S}}\widetilde{MRO}_{ij}
$$

在共同的 $N$ 个群落上，名次积分和并列平均名次定义为：

$$
B(r)=N+1-r,\qquad r_{\mathrm{tie}}=\frac{r_{\mathrm{start}}+r_{\mathrm{end}}}{2}
$$

MIP 总和降序得到 $r_{\mathrm{MIP}}$，MRO 总和升序得到 $r_{\mathrm{MRO}}$：

$$
P_{\mathrm{met}}(S)=B(r_{\mathrm{MIP}}(S))+B(r_{\mathrm{MRO}}(S))
=2(N+1)-r_{\mathrm{MIP}}(S)-r_{\mathrm{MRO}}(S)
$$

将代谢积分降序排名，得到代谢名次 $r_{\mathrm{met}}$。原始代谢总和、积分和名次是不同量。

### J. 综合评分

群落优化名次 $r_{\mathrm{GA}}$ 按“帕累托层升序、F1 降序、F2 降序、F3 降序”确定，完全并列取平均名次：

$$
P_{\mathrm{final}}(S)=B(r_{\mathrm{GA}}(S))+B(r_{\mathrm{met}}(S))
=2(N+1)-r_{\mathrm{GA}}(S)-r_{\mathrm{met}}(S)
$$

两个阶段等权贡献名次积分，不直接相加原始环境分与代谢值。按综合积分降序、应用第 7 节的同分规则后，输出最多 $\min(20,N)$ 个群落。

### K. 网络指标

以 MIP 作为无向边权，节点强度为：

$$
s_i=\sum_{\substack{j\in S\\j\neq i}}\widetilde{MIP}_{ij}
$$

仅将 MIP 严格大于零的菌对计为有效边，$\mathbf{1}[\cdot]$ 为指示函数：

$$
E_{+}=\sum_{\substack{i<j\\i,j\in S}}\mathbf{1}[\widetilde{MIP}_{ij}>0],\qquad
\rho=\frac{E_{+}}{10}
$$

五株群落的平均节点强度：

$$
\overline{s}=\frac{1}{5}\sum_{i\in S}s_i
=\frac{2}{5}\sum_{\substack{i<j\\i,j\in S}}\widetilde{MIP}_{ij}
$$

这些指标解释网络结构，不额外加入综合排序；绘图占位线不会改变有效边数。
