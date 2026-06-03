# 闲置物品分享平台 API 文档

基础地址：`http://localhost:8080`

统一响应结构：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

| code | 含义 |
|------|------|
| 200 | 成功 |
| 400 | 业务/参数错误 |
| 401 | 未登录 |
| 403 | 无权限或账号冻结 |
| 404 | 资源不存在 |
| 500 | 服务器错误 |

认证方式：基于 **Session + Cookie**。前端请求需设置 `withCredentials: true`。

---

## 1. 系统

### 1.1 健康检查

- **GET** `/api/health`
- 登录：否

**响应 data**

| 字段 | 类型 | 说明 |
|------|------|------|
| status | string | UP |
| app | string | 应用名称 |

---

## 2. 认证（阶段 2）

### 2.1 用户注册

- **POST** `/api/auth/register`
- 登录：否
- Content-Type：`application/json`

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| loginName | string | 是 | 3-64 字符，唯一 |
| password | string | 是 | 6-32 字符 |
| displayName | string | 是 | 昵称 |
| phone | string | 否 | 手机 |
| email | string | 否 | 邮箱 |

**成功**：`code=200`，`data` 为用户信息，并写入 Session。

**失败示例**：`code=400`，`message=登录名已存在`

---

### 2.2 用户登录

- **POST** `/api/auth/login`
- 登录：否

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| loginName | string | 是 |
| password | string | 是 |

**成功**：`code=200`，`data` 为用户信息，并写入 Session。

**测试账号**（`init_data.sql`）

| loginName | password | roleCode |
|-----------|----------|----------|
| admin | 123456 | ADMIN |
| zhangsan | 123456 | MEMBER |
| lisi | 123456 | MEMBER |

---

### 2.3 退出登录

- **POST** `/api/auth/logout`
- 登录：是

**成功**：`code=200`，Session 失效。

---

### 2.4 当前登录用户

- **GET** `/api/auth/me`
- 登录：是

**成功 data（UserVO）**

| 字段 | 类型 | 说明 |
|------|------|------|
| id | long | 用户 ID |
| loginName | string | 登录名 |
| displayName | string | 昵称 |
| phone | string | 手机 |
| email | string | 邮箱 |
| roleCode | string | MEMBER / ADMIN |
| accountState | string | ACTIVE / FROZEN / CLOSED |
| avatarUri | string | 个人头像路径，未设置为空 |
| displayAvatarUri | string | 展示用头像：个人优先，否则平台默认，否则为空（前端占位） |

**未登录**：`code=401`

---

## 3. 分类（树形，最多三级）

### 3.1 启用分类列表（前台）

- **GET** `/api/taxonomies`
- 登录：是
- 说明：仅返回 `enabled=true` 的分类树；根节点 `parentId` 为空；同级按 `sortWeight` 升序；**最多三级**

**成功 data**：`TaxonomyVO[]`（**仅根节点数组**，子节点在 `children` 中递归）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | long | 分类 ID |
| parentId | long \| null | 父分类 ID，根为 null |
| name | string | 名称 |
| fullPath | string | 完整路径，如「图书教材 / 教材教辅」 |
| level | int | 层级：1=一级，2=二级，3=三级 |
| sortWeight | int | 排序权重，越小越靠前 |
| enabled | boolean | 固定为 true |
| children | TaxonomyVO[] | 子分类（可选） |

浏览/筛选物品时：若按某分类 ID 查询，**包含该分类及其所有子孙分类**下的物品。

---

### 3.2 全部分类列表（管理）

- **GET** `/api/admin/taxonomies`
- 登录：是
- 角色：**ADMIN**

**成功 data**：`TaxonomyVO[]` 树形结构（含停用分类，`enabled` 可能为 false）

---

### 3.3 分类详情（管理）

- **GET** `/api/admin/taxonomies/{id}`
- 登录：是
- 角色：**ADMIN**

**失败**：`code=404` 分类不存在

---

### 3.4 新增分类（管理）

- **POST** `/api/admin/taxonomies`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 1-64 字，**同级下**名称唯一 |
| parentId | long | 否 | 父分类 ID；省略或 null 表示一级分类 |
| sortWeight | int | 否 | 默认 0 |

**成功**：新建分类默认启用（`enabled=true`）

**失败**：`code=400` 同级名称重复、父分类不存在、超过三级、父分类已停用等

---

### 3.5 修改分类（管理）

- **PUT** `/api/admin/taxonomies/{id}`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 同级唯一 |
| parentId | long | 否 | 调整父级时不可形成环、不可超过三级 |
| sortWeight | int | 是 | |
| enabled | boolean | 是 | |

---

### 3.6 切换启用状态（管理）

- **PATCH** `/api/admin/taxonomies/{id}/status`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| enabled | boolean | 是 |

停用后：`GET /api/taxonomies` 不再返回该分类；已有物品仍保留原分类 ID。

---

## 4. 用户管理（管理端）

### 4.1 用户列表

- **GET** `/api/admin/users`
- 登录：是
- 角色：**ADMIN**

**查询参数**

| 参数 | 类型 | 默认 | 说明 |
|------|------|------|------|
| includeDeleted | boolean | false | true 时包含已逻辑删除用户 |

**成功 data**：`AdminUserVO[]`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | long | 用户 ID |
| loginName | string | 登录名 |
| displayName | string | 昵称 |
| avatarUri | string | 个人头像路径 |
| displayAvatarUri | string | 展示头像（个人优先，否则默认） |
| phone | string | 手机 |
| email | string | 邮箱 |
| roleCode | string | MEMBER / ADMIN |
| accountState | string | ACTIVE / FROZEN / CLOSED |
| deleted | boolean | 是否已逻辑删除 |
| createdAt | string | 创建时间 |

---

### 4.2 用户详情

- **GET** `/api/admin/users/{id}`
- 登录：是
- 角色：**ADMIN**

---

### 4.3 新增用户

- **POST** `/api/admin/users`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| loginName | string | 是 | 3-64，唯一 |
| password | string | 是 | 6-32 |
| displayName | string | 是 | 昵称 |
| phone | string | 否 | |
| email | string | 否 | |
| roleCode | string | 是 | MEMBER / ADMIN |
| accountState | string | 否 | 默认 ACTIVE |

---

### 4.4 编辑用户

- **PUT** `/api/admin/users/{id}`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| displayName | string | 是 |
| phone | string | 否 |
| email | string | 否 |
| roleCode | string | 是 |
| accountState | string | 是 |

**限制**：不能修改当前登录账号的角色与状态；系统至少保留一名未删除的管理员。

---

### 4.5 更新账号状态

- **PATCH** `/api/admin/users/{id}/status`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| accountState | string | 是 | ACTIVE / FROZEN / CLOSED |

冻结后无法登录（`code=403`）。不能冻结当前登录账号。

---

### 4.6 重置密码

- **PATCH** `/api/admin/users/{id}/password`
- 登录：是
- 角色：**ADMIN**

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| newPassword | string | 是，6-32 |

不能重置当前登录账号密码（请自行修改）。

---

### 4.7 删除用户（逻辑删除）

- **DELETE** `/api/admin/users/{id}`
- 登录：是
- 角色：**ADMIN**

**说明**：设置 `is_deleted=1`，不物理删行；有关联业务数据仍保留。不能删除自己；不能删除唯一管理员。

---

### 4.8 上传用户头像（管理员）

- **POST** `/api/admin/users/{id}/avatar`
- 登录：是
- 角色：**ADMIN**
- Content-Type：`multipart/form-data`
- 字段：`file`（jpg/png/gif/webp，≤2MB）

**成功 data**：`AdminUserVO`（含 `avatarUri`、`displayAvatarUri`）。若为目标为当前登录用户，同步更新 Session。

---

### 4.9 清除用户个人头像（管理员）

- **DELETE** `/api/admin/users/{id}/avatar`
- 登录：是
- 角色：**ADMIN**

清除后：若已配置平台默认头像，则将 `avatar_uri` 设为默认图路径并删除 `uploads/avatars/` 下的个人文件；`displayAvatarUri` 与默认图一致。未配置默认时字段为空，前端显示占位图标。

---

### 4.10 平台默认头像（管理员，配置入口在用户管理页）

- **GET** `/api/admin/settings/default-avatar`
- **POST** `/api/admin/settings/default-avatar`（`multipart/form-data`，字段 `file`）
- **DELETE** `/api/admin/settings/default-avatar`（恢复占位，删除已上传默认图）

**成功 data**

| 字段 | 类型 | 说明 |
|------|------|------|
| uri | string | 如 `/uploads/system/default-avatar.jpg`，未配置为 null |

---

## 5. 头像与个人资料

### 5.1 查询平台默认头像（公开）

- **GET** `/api/settings/default-avatar`
- 登录：否

**成功 data**：`{ "uri": "/uploads/system/default-avatar.jpg" }` 或 `uri` 为 null。

---

### 5.2 个人中心统计

- **GET** `/api/profile/summary`
- 登录：是

**成功 data**

| 字段 | 类型 | 说明 |
|------|------|------|
| listingCount | long | 我的发布数量（未删除） |
| applicationCount | long | 我的申请数量 |

---

### 5.3 修改个人资料

- **PUT** `/api/profile`
- 登录：是

**请求体**

| 字段 | 类型 | 必填 |
|------|------|------|
| displayName | string | 是 |
| phone | string | 否 |
| email | string | 否 |

**成功**：`UserVO`，并更新 Session。

---

### 5.4 上传当前用户头像

- **POST** `/api/profile/avatar`
- 登录：是
- Content-Type：`multipart/form-data`
- 字段：`file`

**成功**：`UserVO`，并更新 Session。

---

### 5.5 删除当前用户个人头像

- **DELETE** `/api/profile/avatar`
- 登录：是

**成功**：`UserVO`（`displayAvatarUri` 回退默认头像）。

---

### 5.6 静态资源

头像文件通过 **GET** `/uploads/**` 访问（如 `/uploads/avatars/1.jpg`）。开发时前端 Vite 需代理 `/uploads` 到 `http://localhost:8080`。

---

## 6. 发布（阶段 3）

### 6.1 创建发布并提交审核

- **POST** `/api/listings`
- 登录：是
- Content-Type：`multipart/form-data`
- 字段：`data`（JSON，`ListingCreateRequest`）、`files`（多图，至少 1 张，最多 9 张）

**data 字段**

| 字段 | 类型 | 必填 |
|------|------|------|
| taxonomyId | long | 是 |
| title | string | 是，≤128 |
| description | string | 是，≤5000 |
| contactSnapshot | string | 是，≤64 |
| coverSortNo | int | 否，默认 0 |

**成功 data**：`ListingDetailVO`

---

### 6.2 我的发布列表

- **GET** `/api/listings/mine`
- 登录：是

**查询参数**：`moderationStatus`（可选）、`tradeStatus`（可选：OPEN / IN_PROGRESS / COMPLETED / WITHDRAWN）、`page`（默认 1）、`size`（默认 10）

**成功 data**：`PageResult<ListingSummaryVO>`

---

### 6.3 发布详情

- **GET** `/api/listings/{id}`
- 登录：是（物主或 ADMIN）

非物主且非管理员返回 404。

---

### 6.4 编辑发布

- **PUT** `/api/listings/{id}`
- 登录：是（物主）

可编辑条件：`moderation_status=PENDING` 且当前工单待审，或 `REJECTED`。  
（已通过物品需先调用 §6.5 进入修改审核后，方可编辑。）

---

### 6.5 再次提交 / 已通过物品申请修改审核

- **POST** `/api/listings/{id}/resubmit`
- 登录：是（物主）

| 当前审核状态 | 业务状态 | 说明 |
|--------------|----------|------|
| `REJECTED` | `OPEN` | 驳回后修改完毕，再次提交；生成 `CONTENT_REVISION` 工单 |
| `APPROVED` | `OPEN` 或 `IN_PROGRESS` | 已通过物品申请内容修改；生成 `CONTENT_REVISION` 工单，`moderation_status` 变为 `PENDING`，**前台隐藏**直至再审通过 |

生成新审核工单（`case_seq+1`）。已通过物品进入修改审核后，可直接 `PUT` 与增删图片，无需再次调用本接口；待管理员审核当前内容即可。

---

### 6.6 追加 / 删除图片

- **POST** `/api/listings/{id}/attachments` — 字段 `file`
- **DELETE** `/api/listings/{id}/attachments/{attachmentId}`

至少保留 1 张图片。

---

### 6.7 主动下架（物主）

- **POST** `/api/listings/{id}/withdraw`
- 登录：是（物主）

**请求体**（可选）：`{ "reason": "下架说明" }`

**规则**：仅 `moderation_status=APPROVED` 且 `trade_status` 为 `OPEN` 或 `IN_PROGRESS`；`COMPLETED` 不可下架。下架后 `trade_status=WITHDRAWN`，待处理申请自动 `REJECTED`，前台不再展示。

---

## 7. 审核管理（阶段 3，管理员）

### 7.1 审核工单列表

- **GET** `/api/admin/reviews`
- 角色：**ADMIN**

**查询参数**：`caseStatus`（`PENDING` 待审核，默认；`APPROVED` 已通过）、`page`、`size`

**成功 data**：`PageResult<ReviewPendingVO>`（含 `caseStatus`、`reviewedAt` 等）

- 待审核：按提交时间升序
- 已通过：按审核时间降序

---

### 7.2 审核详情

- **GET** `/api/admin/reviews/{caseId}`
- 角色：**ADMIN**

---

### 7.3 通过

- **POST** `/api/admin/reviews/{caseId}/approve`
- 角色：**ADMIN**

发布 `moderation_status=APPROVED`，首次通过写入 `first_visible_at`。

---

### 7.4 驳回

- **POST** `/api/admin/reviews/{caseId}/reject`
- 角色：**ADMIN**

**请求体**：`{ "rejectReason": "..." }`（必填，≤500）

---

### 7.5 数据统计（仪表盘）

- **GET** `/api/admin/stats/overview` — 总览指标
- **GET** `/api/admin/stats/taxonomy-heat?limit=10` — 分类热度
- **GET** `/api/admin/stats/trends?days=7` — 近 N 日趋势（新增发布 / 活跃用户 / 申请）

注册用户统计**不含** `role_code=ADMIN`。近 7 日活跃来自 `share_event_track`（登录、浏览、申请、发布等埋点）。

---

### 7.6 发布监管与强制下架

- **GET** `/api/admin/listings` — 分页列表，query：`moderationStatus`、`tradeStatus`、`page`、`size`
- **POST** `/api/admin/listings/{id}/force-off-shelf` — body：`{ "reason": "..." }`（必填）

可对已通过审核且业务状态为 `OPEN` / `IN_PROGRESS` 的发布强制下架；`COMPLETED` 与物主下架规则一致，不可下架。写入 `off_shelf_by=ADMIN` 与操作日志。

---

## 8. 浏览与检索（阶段 4，公开）

仅返回 **审核通过**（`APPROVED`）、**可申请**（`trade_status=OPEN`）、未删除且分类已启用的物品。

### 8.1 公开列表 / 搜索

- **GET** `/api/browse/listings`
- 登录：否

**查询参数**

| 参数 | 类型 | 说明 |
|------|------|------|
| keyword | string | 可选，标题或分类名称/路径模糊匹配（如搜「手机」可命中分类为「数码 / 手机」的物品） |
| taxonomyId | long | 可选，分类筛选 |
| page | int | 默认 1 |
| size | int | 默认 12，最大 50 |

**成功 data**：`PageResult<PublicListingCardVO>`

| 字段 | 说明 |
|------|------|
| id | 发布 ID |
| title | 标题 |
| coverUri | 封面图 URI |
| taxonomyName | 分类名 |
| firstVisibleAt | 首次通过时间 |
| ownerDisplayName | 物主昵称 |

---

### 8.2 公开详情

- **GET** `/api/browse/listings/{id}`
- 登录：否

访问成功时 `view_count` 自增 1。

**成功 data**：`PublicListingDetailVO`（含 `description`、`attachments`、`ownerId`、`viewCount` 等）

不可见（未通过、已下架、已删除、分类禁用等）返回 **404**。

---

## 9. 申请流转（阶段 5）

均需登录。物品须 **审核通过** 且 **OPEN** 方可新申请；接受后物品 **COMPLETED**，其余待处理申请自动 **REJECTED**。

### 9.1 发起申请

- **POST** `/api/participations`
- body: `{ "listingId": 1, "applyMessage": "可选备注" }`
- 成功 data：`ParticipationVO`；首条待处理申请将物品 `trade_status` 置为 `IN_PROGRESS`

### 9.2 我的申请列表

- **GET** `/api/participations/mine`
- query: `status?`（PENDING/ACCEPTED/REJECTED/CANCELLED）、`page`、`size`

### 9.3 某物品的申请列表（发布者）

- **GET** `/api/participations/listings/{listingId}`

### 9.4 我对某物品的申请状态（详情页）

- **GET** `/api/participations/listings/{listingId}/mine`
- data：`MyParticipationOnListingVO`（含 `canApply`、`isOwner`、`participationStatus`）

### 9.5 查看联系方式

- **GET** `/api/participations/listings/{listingId}/contact`
- 仅 **物主** 或 **已被接受的申请人** 可查看 `contactSnapshot`

### 9.6 待处理申请数（发布者）

- **GET** `/api/participations/listings/{listingId}/pending-count`
- data: `{ "count": 1 }`

### 9.7 取消 / 接受 / 拒绝

- **POST** `/api/participations/{id}/cancel` — 申请者，仅 PENDING
- **POST** `/api/participations/{id}/accept` — 发布者，接受后物品 COMPLETED
- **POST** `/api/participations/{id}/reject` — 发布者；若无其它 PENDING，物品恢复 OPEN

### 9.8 公开详情扩展

- **GET** `/api/browse/listings/{id}` 支持 Session：除 **OPEN** 公开物品外，**物主** 或 **曾申请过该物品的用户** 可查看 `IN_PROGRESS`/`COMPLETED` 详情（不增加浏览次数）

---

## 10. 私信聊天（阶段 7）

均需登录 Session。设计见 `docs/数据库设计说明.md` §8。

**实时通道（HTTP + WebSocket，单机）**：`ws://{host}/ws/chat`（开发经 Vite 代理）；握手校验 Session Cookie。消息持久化仍走 MySQL，REST 负责列表/历史/兜底发送。

### 10.1 创建或获取会话

- **POST** `/api/chat/conversations`
- body: `{ "listingId": 1 }`
- 仅**非物主**可创建；`APPROVED` 且 `OPEN`/`IN_PROGRESS` 可新建；已有会话直接返回
- 响应 `ConversationVO`：含物品标题/封面、对方昵称头像、未读数、`convStatus`

### 10.2 我的会话列表

- **GET** `/api/chat/conversations?page=1&size=20`
- 可选：`listingId`、`peerAccountId`（与当前用户组成双方会话）
- 按 `last_message_at` 降序分页

### 10.3 历史消息

- **GET** `/api/chat/conversations/{id}/messages?before=&limit=20`
- `before`：ISO 日期时间，取更早一页；首次不传为最新一页
- 响应：`messages`、`hasMore`、`conversation`

### 10.4 发送消息

- **POST** `/api/chat/conversations/{id}/messages`
- body: `{ "contentBody": "..." }`（≤2000 字）
- `conv_status=READ_ONLY` 或物品已成交/下架时拒绝

### 10.5 标记已读

- **PUT** `/api/chat/conversations/{id}/read`
- 清零当前用户在该会话的未读计数

### 10.6 未读汇总

- **GET** `/api/chat/unread-summary`
- data: `{ "totalUnread": 1 }`

**联动**：接受申请（物品 `COMPLETED`）或下架（`WITHDRAWN`）后，该物品下所有会话自动 `READ_ONLY`。

### 10.7 WebSocket（实时）

连接：`ws://localhost:3000/ws/chat`（代理至后端 8080）。登录后建立连接。

| 客户端 type | 说明 |
|-------------|------|
| `SEND` | `{ conversationId, contentBody }` 发送（失败可改 `POST .../messages`） |
| `READ` | `{ conversationId }` 标记已读 |
| `PING` | 心跳 |

| 服务端 type | 说明 |
|-------------|------|
| `MESSAGE` | `{ conversationId, message: ChatMessageVO }` 新消息 |
| `READ` | `{ conversationId, readerId, clearedCount }` 对方已读 |
| `UNREAD` | `{ totalUnread }` 未读总数 |
| `CONV_STATUS` | `{ conversationId, convStatus }` 会话只读 |
| `PONG` / `ERROR` | 心跳响应 / 错误 |

---

## 11. 调用示例（curl）

注册：

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d "{\"loginName\":\"test01\",\"password\":\"123456\",\"displayName\":\"测试用户\"}" \
  -c cookies.txt
```

登录：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"loginName\":\"zhangsan\",\"password\":\"123456\"}" \
  -c cookies.txt
```

当前用户：

```bash
curl http://localhost:8080/api/auth/me -b cookies.txt
```

退出：

```bash
curl -X POST http://localhost:8080/api/auth/logout -b cookies.txt
```

管理员登录后，分类管理：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d "{\"loginName\":\"admin\",\"password\":\"123456\"}" \
  -c cookies.txt

curl http://localhost:8080/api/admin/taxonomies -b cookies.txt

curl -X POST http://localhost:8080/api/admin/taxonomies \
  -H "Content-Type: application/json" \
  -d "{\"name\":\"数码配件\",\"sortWeight\":25}" \
  -b cookies.txt

curl http://localhost:8080/api/taxonomies -b cookies.txt
```

---

*文档随开发进度更新，当前版本覆盖认证、分类、用户管理、头像、发布与审核、浏览与检索、申请流转、私信聊天。*
