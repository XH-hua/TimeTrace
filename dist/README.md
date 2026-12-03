# dist — 已发布的安装包

> 这个目录只放**发布产物**，APK 本身不入库：根目录 `.gitignore` 的 `*.apk` 覆盖所有子目录，
> 所以 git 里只有这份说明。版本号、体积、发布流程的唯一出处仍然是 [AGENTS.md](../AGENTS.md) §2 / §9。

## 命名

`TimeTrace-<版本>-<绰号>.apk`，与 AGENTS §2 里的版本号一致；绰号写这一版的主题，
例如 `TimeTrace-0.9.1-quick-lock.apk`（版本 0.9.1，主题"一次访问一次解锁"）。

## 放什么、不放什么

- 只放 `:app:assembleRelease` 出来的、签过名的 release 包。
- 不放 debug 包：那在 `app\build\outputs\apk\debug\app-debug.apk`，随时可重建。
- 不放同步/种子用的测试数据（那些在 `tools/`）。

## 清理

旧包可以删：每个包都对应仓库里一个提交，用那个提交重新构建即可（产物哈希不会完全一致，
因为签名带时间戳）。保留最近两三个用于回滚就够了，别让这个目录无止境地长。
