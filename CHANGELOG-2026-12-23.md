# AO 审批系统变更记录

**2026 年 12 月 23 日** · 出差申请详情改版与审批系统优化

本次更新覆盖出差、备用金、工作台、流程管理、统计和权限控制。前后端需要一起更新。已只读核对本地 MySQL，现有库无需执行迁移脚本。未修改本地业务数据，也未重新发布现有流程。

## 用户可见的变化

| 入口 | 变化 |
| --- | --- |
| 出差管理 → 我的申请、待办、已办 → 查看 | 路线、日期、交通方式和总费用集中展示，费用与附件按行排列。常规单据可一屏查看，长单据在弹窗内滚动。 |
| 出差管理、备用金管理 → 我的申请 | 支持按编号、事由和状态组合查询。出差还可搜索出发地和目的地。点击状态查看审批轨迹。 |
| 备用金管理 → 申请及详情 | 恢复使用期限和还款计划，修复列表金额误显示为零的问题。 |
| 待办审批 → 查看 → 审批 | 看完详情可直接审批。确认时展示申请人、单号、金额和事由。驳回必须填写原因，处理期间防止重复点击。 |
| 工作台及顶部铃铛 | 修正最近申请状态、备用金金额和本月出差计数。铃铛分业务显示待办数，可跳转到对应列表。打开铃铛、返回页面或完成审批后刷新。 |
| 流程管理 → 设计流程 | 支持从模板配置人事审批和总经理终审条件，预览顺序并确认发布。保留 BPMN 文件导入、导出和历史版本查询。 |
| 数据统计 | 新增审批效率分析。出差、备用金、审批效率均可按当前筛选条件导出 Excel。 |

## 业务规则与修复

### 申请和审批

- 出差草稿提交沿用原单号和记录，费用、附件关联和流程启动在同一事务内处理。编辑时复用已上传附件的地址。
- 备用金保存成功后才提交本次保存的记录。流程启动失败时，已保存的草稿保留，可继续编辑。
- 只允许修改本人未提交的草稿。后端校验出差日期、金额精度与范围、费用明细和附件。每项费用最多关联三个附件。
- 待办、已办先按流程类型过滤，再分页和计数。列表切换筛选条件或页长时回到首页，旧请求不会覆盖新结果。
- 任务处理前校验当前登录人、任务状态和流程类型。流程结束时若业务状态更新失败，审批事务回滚。
- 出差及备用金模板均从部门经理开始，财务审批后按配置决定是否进入总经理终审。任一节点驳回即结束。

### 流程版本

出差模板默认包含人事审批和总经理终审。备用金模板默认仅在金额**超过 3,000 元**时进入总经理终审。金额恰好为 3,000 元时，财务通过即结束。

设计器从模板创建新版本，不会自动载入已有自定义 BPMN 的全部规则。发布前需核对预览。新版本用于后续发起的申请，历史单和在途单按各自发起时的版本展示。已有启用版本的环境无需重新部署。

### 权限与数据范围

- 申请详情、审批历史和进度对申请人、当前或曾处理该申请的审批人及超级管理员开放。
- 流程管理使用 `workflow_list` 权限。三项统计及其导出分别使用 `statistics_business_trip`、`statistics_petty_cash`、`statistics_efficiency`。
- 部门经理的统计范围限定在所属部门，兼容 `DEPT_MANAGER` 和 `DEPT_LEADER` 两种角色编码。缺少部门信息时拒绝查询。
- 本地附件访问校验关联申请。OSS 清理接口仅允许超级管理员删除未被单据引用的文件。生产构建隐藏演示账号快捷填入入口。

### 统计口径

- **本月出差申请**按申请日期统计当前用户本月审批中及已通过的单据，排除草稿和驳回单。
- **审批效率**按节点完成日期归集，仅纳入有完成时间、耗时和通过或驳回意见的任务。每个节点单独计数，同一申请可贡献多条记录。
- **平均时长**用节点总耗时除以已处理节点数，包含非工作时间。24 小时内完成率包含耗时恰好 24 小时的节点。
- 出差报表按部门、月份、申请人分表。备用金报表按部门、月份分表。效率报表按完成日期、业务和节点列出处理次数、平均秒数、24 小时内完成次数和驳回次数。

## 代码入口

| 模块 | 主要文件 |
| --- | --- |
| 申请展示与分页 | [出差详情](frontend/src/views/business-trip/TripDetail.vue)、[通用分页](frontend/src/composables/usePagedList.js) |
| 流程设计与执行 | [设计器](frontend/src/views/workflow/ProcessDesigner.vue)、[BPMN 生成](frontend/src/views/workflow/design.js)、[流程服务](backend/src/main/java/com/approval/service/impl/WorkflowServiceImpl.java) |
| 业务处理 | [出差服务](backend/src/main/java/com/approval/service/impl/BusinessTripServiceImpl.java)、[备用金服务](backend/src/main/java/com/approval/service/impl/PettyCashServiceImpl.java) |
| 权限 | [菜单授权](backend/src/main/java/com/approval/config/MenuPermissions.java)、[申请访问控制](backend/src/main/java/com/approval/service/ApprovalAccess.java) |
| 统计与导出 | [审批效率页面](frontend/src/views/statistics/Efficiency.vue)、[统计接口](backend/src/main/java/com/approval/controller/StatisticsController.java)、[Excel 生成](backend/src/main/java/com/approval/util/StatisticsWorkbook.java) |

## 启用与验证

按 [README](README.md) 更新前后端并重启服务。已有数据库无需重新执行建表或初始化脚本。若页面入口缺失，先核对角色菜单授权，再重新登录。

在项目根目录执行以下命令可复跑自动化测试和前端构建。

```bash
(cd backend && mvn test)
(cd frontend && node --test tests/*.test.js && npm run build)
```

| 本次验证 | 结果 |
| --- | --- |
| [前端自动化测试](frontend/tests/approval.test.js)及生产构建 | 5 项通过，构建成功 |
| [后端参数校验](backend/src/test/java/com/approval/ApprovalValidationTest.java)和[工作簿读回](backend/src/test/java/com/approval/StatisticsWorkbookTest.java) | 3 项通过 |
| 独立 MySQL、Redis、Flowable 环境联调 | 出差四级审批、备用金 3,000 元与 3,000.01 元分支、驳回、权限隔离、重复处理拦截、跨页计数和旧版本追踪通过 |
| 导出检查 | 三类工作簿均可读取，已核对工作表数量、业务筛选和无权限拦截 |
| 浏览器检查 | 已检查工作台、两类申请列表、流程设计器和审批效率页面 |

上述命令不包含隔离环境联调与浏览器检查。测试实例已关闭。附件验证覆盖了关联记录，未连接真实 OSS 验证上传和删除。

## 后续可选工作

组织与角色维护页面、申请撤回和驳回后重新提交、审批转交与委托、超时催办、站内信与邮件通知、操作审计日志、自由拖拽式 BPMN 编辑器均未包含在本次交付中。
