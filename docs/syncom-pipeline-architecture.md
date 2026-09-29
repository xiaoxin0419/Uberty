# 三阶段群落推荐：代码导航与计算流程

## 代码组织

采用一个编排服务加三个阶段算法类，未把全部算法塞入一个文件。阶段1的数据查询、过滤、DTO组装在编排服务中，数学算法独立在 EnvironmentTopsis 中。此次整理补充注释与命名，不改变计算规则、接口字段或页面布局。

以下后端路径均相对于 `strain/src/main/java/com/itkongxiaoyi/`。

| 职责 | 文件/方法 | 输入与输出 |
| --- | --- | --- |
| HTTP入口 | controller/SynComController.java：recommend | 请求转交服务 |
| 总编排 | service/impl/SynComServiceImpl.java：recommend | 环境输入→三个阶段→SynComResult |
| 阶段1数学算法 | service/impl/EnvironmentTopsis.java：validRange、membership、evaluate | 生长参数→隶属度→权重、Ci |
| 阶段2群落优化 | service/impl/SynComNsga2.java：optimize | 单菌Top20→五株群落、最终存活种群 |
| 阶段3代谢复评 | service/impl/MetabolicRankingService.java：attach、rank、community | 存活群落及菌对评分→综合Top20、网络/热图数据 |
| 代谢数据读取 | mapper/StrainPairMetabolicMapper.java | 按number批量查菌对 |
| 总返回结构 | entity/SynComResult.java | 单菌、优化状态、群落、第三阶段结果 |
| 第三阶段结构 | entity/MetabolicRankingResult.java | Community排名、Node节点、Pair菌对、矩阵 |

SQL 在 `strain/src/main/resources/com/itkongxiaoyi/mapper/StrainPairMetabolicMapper.xml`。前端入口为 `UbertyUi/src/views/syncom/index.vue`，负责列表、默认第一名、点击切换和 Notes & Details；`metabolicCharts.mjs` 只负责网络/热图选项，不计算排名。

```mermaid
flowchart TD
    A[Controller] --> B[SynComServiceImpl 总编排]
    B --> C[ismodel及环境范围筛选]
    C --> D[EnvironmentTopsis 高斯/EWM/TOPSIS]
    D --> E[Ci排序 取单菌Top20]
    E --> F[SynComNsga2 PGPR检查及群落优化]
    F --> G[全部最终存活群落 最多80个]
    G --> H[MetabolicRankingService]
    I[菌对评分表 按number读取] --> H
    H --> J[相同样本 双排名积分相加]
    J --> K[综合Top20及网络热图数据]
    K --> L[前端默认第一名 点击切换]
```

## 第一阶段：哪些单菌入围

1. 用户pH优先，否则取地区土壤范围中点；后端盐度仍接收 `% w/v`。前端选择作物后，以FAO AquaCrop经验系数 `% w/v ≈ dS/m × 0.064` 预填可编辑情景值，范围阈值取中点并标注；非数值阈值不换算。作物阈值不是实测土壤盐度，换算受盐组成及提取方式影响。依据：https://www.fao.org/fileadmin/user_upload/faowater/docs/AquaCropV40Note.pdf 。
2. 只选 `ismodel=1`，要求目标pH/盐度位于生长闭区间，且最适/生长范围完整有序。
3. 最适值取 `(min+max)/2`；σ取生长区间宽度/6，计算高斯隶属度。最适点不在生长区间正中时，仍统一按全宽定义σ。
4. 在整个合格池上对两列做向量归一化、熵权赋权和TOPSIS，获得Ci。熵权差异全零时等权，正负理想解重合时Ci=0.5。
5. Ci降序，同分按主键稳定排序，取最多20株。PGPR不参与单菌Top20排序。

## 第二阶段：五株怎样搭配

1. 只在Top20内筛除五项PGPR缺失、负值或非有限值的菌株；不补零、不向后补位。
2. `SynComNsga2` 构造器在有效候选池内逐项Min-max归一化，恒定列跳过；`distances` 预计算Bray-Curtis及广义Jaccard距离，双零向量距离约定为0。
3. `evaluate` 按组合编码缓存三个最大化目标：F1为成员最小Ci，F2/F3分别为十个菌对距离均值。
4. 不足五株返回不足状态；C(n,5)≤80时全部穷举；更大时80个体运行500代。
5. 每代通过 `tournament` 选择父代、`cross` 两点交叉（0.85）、`repair` 修复到五株、`swap` 交换选中/未选中位（每子代0.05）、`survive` 按非支配层及拥挤距离保留精英。变异仅改变成员组合。
6. `rank` 做非支配分层，`crowding` 跳过极差为零的目标轴；去重重试有上限，必要时从合法编码中补充。
7. `solution` 组装成员、三个目标、十对距离和雷达图均值。第一前沿供阶段2展示，全部最终存活群落交给阶段3。默认种子20260927，可在请求覆盖。不再记录/返回收敛曲线历史。

## 第三阶段：模型参与最终决策

1. `attach` 接收最终存活群落；`rank` 收集number并批量读取 `strain_pair_metabolic_scores`。表的strain_a_id/strain_b_id存的是number，不是主键id。
2. 群落身份必须明确且恰好五株。非法非空评分仍排除；缺行或空值按指标分别计0，保留缺失标记。查询失败单独报数据源错误。
3. 在同一批N个可排名群落内重新计算帕累托层，按层升序、同层F1→F2→F3降序得到GA名次；此处不重新运行遗传搜索。
4. 每个群落十对MIP和MRO分别相加。MIP总和降序、MRO总和升序得名次，以B(r)=N+1-r转换积分；两项积分相加再排序，得到代谢模型名次。
5. 综合分=B(GA名次)+B(代谢模型名次)，降序得最终名次。并列采用平均名次（例如1.5）。所有群落先排名，最后取20个，不足则返回实际数量。
6. `community` 按属/number统一节点顺序，构建对称矩阵、节点强度、密度与平均强度。密度=count(MIP>0)/10；平均强度=2ΣMIP/5。
7. 页面默认综合第一名，可切换其他群落；缺失菌对显示白线，热图缺失格显示浅色0*。真实0与缺失保持区别，详细解释收在 Notes & Details。

这里使用的是已有代谢模型评分，不执行Prokka/CarveMe/SMETANA。缺失MRO计0可能提高排名，属于当前明确采用的规则。阶段2的PGPR缺失规则与此不同。旧 `pgprScores` 是兼容展示分档，不参与当前三个阶段的优化或综合得分。

## 维护与验证入口

- 环境数学：EnvironmentTopsisTest；整体串联：SynComServiceImplTest。
- 遗传算子、穷举前沿与可复现性：SynComNsga2Test。
- 相同样本、名次方向、缺失、编号及网络：MetabolicRankingServiceTest。
- 热图渲染、白线、缺失格及切换：metabolicCharts.test.mjs。

调整阶段规则时优先修改对应阶段类。保持两个排名的N一致，区分主键id与number，区分名次与积分，避免把展示分档误接入算法。
