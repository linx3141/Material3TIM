# 待机消息与后台唤醒

TIM 被划掉/杀死后，消息提醒有三条路径：主进程内核监听、`:MSF` 离线通知、MiPush。
本文记录 Material3Tim 当前对这三条路径的接管方式，以及阶梯式 `JobScheduler` 唤醒策略。

## 1. 进程与职责

```
com.tencent.tim（主进程 / CoreService）
  ├─ PushWarmupHook        无 UI 冷启动时提前注册内核消息监听
  ├─ ReplyReceiver         通知快捷回复接收器（仅主进程）
  ├─ NativeNotifyHook      原生聊天通知压制 / 保留气泡 / 等待模块处理
  └─ TimBridge             内核消息 → 模块通知（m3tim_messages）

com.tencent.tim:MSF
  ├─ StandbyNotifyHook     记录 PbPushOffMsg，接管原生离线通知 id=478
  ├─ NativeNotifyHook      通知发布时替换原生样式
  └─ MsfWakeHook           划掉任务后的阶梯式 MSFAliveJobService 唤醒

com.xiaomi.xmsf（MiPush Framework）
  └─ MiPushHook            MiPush 到达/点击；设备上实际很少收到 TIM 推送
```

`PushWarmupHook` 只在主进程执行：

- 在 `Application.onCreate` 后启动 `m3tim-push-warmup` 线程；
- 调 `TimBridge.warmUpPushListener()`：`install()` + `ensureServices()` + 注册内核消息监听；
- 就绪日志：`push: background listener ready (no ui)`；
- 只有内核/运行时未就绪才重试，最多 60s。

## 2. 通知路径

### 2.1 主进程有内核监听

1. 内核 `onRecvMsg` / `onMsgInfoListUpdate` → `TimBridge.handleKernelMsgPush`；
2. 新消息进入 `enqueueMessageNotification`，由单线程 `m3tim-notify` 处理；
3. `maybePostMessageNotification` 判断当前会话/免打扰，发 `m3tim_messages` 通知；
4. 同一套 MessagingStyle、头像、图片、气泡、快捷回复；
5. `cancelNativeChatNotifications` 清掉原生聊天 channel。
   原生 NT 通知通常 `tag=null`，必须调用 `cancel(id)`；`cancel(null,id)` 不会生效。

MessagingStyle 的 message text 不再用零宽字符占位：单表情也会写入可读的
emoji/`[表情名]`，表情图片仍通过 `setMessageData` 附加。这样手表、气泡摘要等
只读文本的表面不会显示空白；MessagingStyle 本身支持 `CharSequence`/span，
问题只是此前为了“纯图片气泡”用了 `\u200B`。

表情名解析优先用 `FaceElement.faceText`；为空/`表情` 时直接调
`QQSysFaceUtil.convertToLocal + getFaceDescription` 反查，避免 `loadSystemFaces()`
的 order/ani 过滤漏项。超级表情再用 `timSuperEmojiInfo(serverId).desc` 兜底。

`QqFaceEmoji.composite` 优先于单 emoji，只影响通知/摘要显示，发送仍按
serverId 还原真实表情。已按 TIM 表情图片（超级表情/汪汪/企鹅/喜花妮/噗噗星人等）
覆盖所有超级表情专属名称；例如菜汪 `🥬🐶`、摇花手 `💃👋`、打call `🙌✨`、
仔细分析 `😎🔍`、比心 `🫰❤️`、酸Q `🐧🍋`、好兄弟 `🐶🤝🐶`、彩虹 `🌈🐙`、
灵蛇献瑞 `🐍🧧`、知识增加 `🧠📚`、又是早八 `😴☕` 等。普通小黄脸仍优先用
原有单 emoji，避免组合文本改变日常表情含义。

### 2.2 主进程无 UI，但被推送/Job 冷启动

`PushWarmupHook` 仍会让 `TimBridge` 在内核回调上工作，只是没有 Compose/UI。
会话名、头像、免打扰按正常路径读取；这会产生与 UI 相同的模块通知。

### 2.3 `:MSF` 原生离线通知（主进程未运行）

TIM 在 `com.tencent.mobileqq.msf.core.push.e#a(boolean)` 里自己构建
`CHANNEL_ID_SHOW_BADGE`、id=478 的通知。

`StandbyNotifyHook`：

- 用反射从 `this.C` 取最新 `PbPushOffMsg`，解析 `from_uin` / `group_info` / `msg_str`；
- 只处理普通单聊和群聊；临时会话/讨论组交回原生；
- 在 `NotificationManager.notify` 时由 `NativeNotifyHook.match` 校验 channel/id/tag；
- 命中后把原生通知参数替换成模块样式：
  - 原生 tag/id/channel 不变；
  - 单色小图标、原生大图；
  - MessagingStyle 正文换成 BigTextStyle（待机态不加 RemoteInput）；
  - 点击带 `m3tim_chat_id` 或 `m3tim_push_chat_type/uin`；
- 原生方法继续执行声音/振动，避免重复提醒。

日志：

```
standby: hook com.tencent.mobileqq.msf.core.push.e#a process=com.tencent.tim:MSF
standby: msf notify id=478 tag=[MSF.C.PushManager] matched=true chat=...
standby: replace notify chat=... type=2 uin=... title=...
```

### 2.4 双通知修复

原生通知可能比模块通知早几十/几百毫秒发布，系统里会短暂出现两条。

`NativeNotifyHook` 在主进程模块监听已就绪时（`TimBridge.shouldHoldNativeChatNotify()`）：

1. 先压住原生聊天通知，最多 4s；
2. 等 `TimBridge.lastModuleHandleAt`/`lastModuleNotifyAt` 更新：
   - 模块已处理（发通知、当前会话跳过、免打扰跳过）→ 丢弃原生；
   - 模块完全没处理 → 4s 后补发原生兜底；
3. 兼容 `notify(tag,id,n)` / `notifyAsPackage(pkg,tag,id,n)` 的参数形态。

日志：

```
notify: hold native chat id=515 tag=null
notify: held native handled by module id=515
notify: held native fallback posted id=515
```

## 3. 阶梯式 JobScheduler 唤醒

### 3.1 目标

TIM 自带的 `MSFAliveJobService` 是 15 分钟周期 Job。划掉任务后最长要等 15 分钟；
前几小时用更短间隔唤醒，之后回到 TIM 原生基线。

### 3.2 间隔

| 离开时长 | 下一次唤醒 |
|---|---|
| 0 ~ 1h | 5min |
| 1 ~ 5h | 10min |
| 5h 之后 | 停止本链，交给 TIM 原生 15min 周期 Job |

原因：Android 的 periodic Job 最小间隔是 15 分钟，5/10 分钟只能用“一次性 Job 串链”。

### 3.3 触发点

1. `MsfService.onTaskRemoved`（部分 ROM/绑定状态下不一定回调）；
2. 主界面 `Activity.onStop` / `onDestroy`，且 `isFinishing=true`、非配置变更；
3. 额外 hook `mqq.app.AppActivity` 与 `SplashActivity` 自己声明的生命周期，
   防止宿主重写后不调用 `super`；
4. 同一次划卡触发多个钩子时用 `lastChainStartAt`/`getPendingJob` 去重。

用户回到 TIM（`SplashActivity.onResume`）时：

```
msfWake: cancel chain (app foreground)
```

### 3.4 实现细节

- 复用 TIM 的 `com.tencent.mobileqq.msf.service.MSFAliveJobService`；
- 自有 Job id：`0x4D335741`；
- `JobInfo.Builder`
  - `setRequiredNetworkType(NETWORK_TYPE_ANY)`
  - `setMinimumLatency(5/10min)`
  - `setPersisted(true)`（失败时退回非持久化）
- `MSFAliveJobService.onStartJob` 执行完后，按 `msf_wake_chain_started_at` 计算下一次延迟；
- 5h 后取消自己的 Job，只留 TIM 的周期 Job。

日志：

```
msfWake: chain start
msfWake: schedule delayed=5min elapsed=0min result=1 sdk=37
msfWake: chain stop after 5h, fallback to TIM periodic
```

### 3.5 限制

- JobScheduler 的延迟是“最早执行”，Doze、App Standby、配额、省电策略都可能延后；
- 5/10 分钟在深度 Doze 下不保证精确；
- 要更精确只能使用 `AlarmManager.setExactAndAllowWhileIdle`（需要精确闹钟权限）或前台服务，
  本模块不采用常驻前台服务；
- 5h 后不再额外排 15min 链，避免和 TIM 原生 Job 重复唤醒。

## 4. 资源占用

- 后台主进程没有 Compose/UI；`dumpsys meminfo` 里 `Activities: 0`、`Views: 0`；
- 主要内存来自 TIM 自己的 kernel/native/dex；
- 模块侧的缓存已限制：
  - 原生大图通知缓存最多 20 张；
  - `lastNotifyRecord` 最多 20 条；
  - 通知/免打扰缓存有 TTL 和上限；
- `:MSF` 只保存一次待机 push 的临时字段，通知发布后释放。

测试机参考值（会随 TIM 自身版本/使用状态变化）：

| 状态 | 主进程 PSS/RSS | `:MSF` PSS/RSS |
|---|---|---|
| 有 UI | ~583MB / ~800MB | ~250MB / ~420MB |
| 无 UI 待机 | ~407MB / ~370MB | ~251MB / ~260MB |

## 5. 验证命令

```bash
# 当前任务 id
adb shell cmd activity stack list | grep com.tencent.tim

# 模拟从最近任务移除（会触发 onStop/onDestroy）
adb shell cmd activity stack remove <TASK_ID>

# 查看阶梯 Job
adb shell dumpsys jobscheduler | grep -A6 1295210305

# 强制执行当前链的 Job
adb shell cmd jobscheduler run -f com.tencent.tim 1295210305

# 关键日志
adb logcat -v time | grep -aE 'Material3Tim|msfWake:|standby:|notify: hold native'
```

## 6. 已知限制

- 测试设备上的 `com.xiaomi.xmsf` 没有实际收到 TIM 的 MiPush（`last_receive_time` 为 0），
  因此即时性主要靠 TIM 自身 MSF + 阶梯唤醒；
- `:MSF` 待机通知的点击只负责跳转，不提供 RemoteInput 快捷回复；
- AV 离线通知（id=479）暂未接管；
- 临时会话/讨论组原生通知不替换，避免打开错误会话；
- 群聊免打扰未知时仍按“宁漏勿扰”跳过。
