# XCameraNoAd

今日水印相机 (`com.xhey.xcamera`) 的去广告与界面净化 Xposed 模块，基于 `libxposed API 102` 编写，兼容 Vector / LSPosed（支持热重载）。

## 功能范围

- **核心广告开关拦截（CoreAdHooks）**
  - 在广告前置检查层关闭开屏、开屏底栏、插屏、ToView、信息流、悬浮图标及缓存预加载广告位，冷启动时一并跳过第三方广告 SDK 初始化与广告配置拉取
  - 保留用户主动触发的激励视频广告（`ADX_CONTAINER_TYPE_REWARD`）能力
  - 关闭自投广告（内广）开关并屏蔽本地内广缓存命中
  - 禁用热启动后台超时判定，避免切回前台触发热开屏广告
- **广告入口与界面兜底（AdEntryHooks）**
  - 拦截热启动开屏 Activity 拉起并在误拉起时立即关闭
  - 拦截相册滑图、拼图保存、编辑保存、分享后及 ToView 透明插屏展示
  - 置信息流广告就绪状态为 `false`，折叠广告容器
  - 保留分享成功弹窗的功能按钮，折叠底部广告位
  - 隐藏本地相册激励免广告引导横幅与相机预览免广告奖励提示组件
- **首页运营位与营销弹窗净化（MarketingHooks）**
  - 拦截拍照首页运营位计划分发及素材加载（小角广告、弹幕、顶部运营横幅、首页运营弹窗）
  - 拦截首页与团队工作台 VIP 营销弹窗

> 说明：本模块仅做广告拦截与界面净化，不修改任何会员/付费权限校验，无联网行为，不收集任何数据。

## 兼容性与升级容错

- **已实测宿主版本**：`com.xhey.xcamera` `v3.0.510.2`（`versionCode=30051002`）
- **框架要求**：支持 `libxposed API 102` 的现代 Xposed 框架（如 Vector v2.2+）
- **升级容错**：多数 Hook 通过方法参数与返回值签名动态定位，而非硬编码单字母混淆名；每条规则独立以 `ExceptionMode.PROTECTIVE` 安装，宿主升级导致个别规则失效时仅跳过该条并写入日志，不影响其余规则与宿主运行。

## 安装与使用

1. 从 [Releases](../../releases) 下载最新 `XCameraNoAd-v*-release.apk` 并安装。
2. 在 Xposed 管理器中启用模块，勾选作用域 `今日水印相机 (com.xhey.xcamera)`。
3. 强行停止并重新启动今日水印相机。
4. 运行状态与命中记录保存在宿主缓存目录：`/data/data/com.xhey.xcamera/cache/xcameranoad.log`。

## 从源码构建

需要 JDK 17 与 Android SDK（`compileSdk 35`、`build-tools 35.0.0`）。

```bash
# 1. 可选：配置发布签名（未配置时自动使用默认调试签名）
cp keystore.properties.example keystore.properties
# 编辑 keystore.properties 填入本地 keystore 路径与密码

# 2. 编译 Release APK
./gradlew :app:assembleRelease
```

输出文件位于 `app/build/outputs/apk/release/`。也支持通过环境变量 `KEYSTORE_FILE`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` 传入签名配置。

## 免责声明

本项目仅供学习与个人设备界面净化研究使用，请遵守相关法律法规与软件服务条款。
