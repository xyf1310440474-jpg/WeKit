# wkwt

基于上游开源项目 dev 分支 `af7a994f` 的本地定制版微信增强模块，Zygisk 加载。

## 特性

- 包名 `com.wkwt.app`，模块 id `wkwt_zygisk`，显示名 wkwt
- 功能白名单：聊天（8 项）/ 朋友圈 / 界面美化（全部）/ 个人资料，另加 API 基础设施
- 编译期裁剪：被裁功能不进 `FeaturesProvider`，R8 按可达性自动删除，依赖闭包补齐
- 本地内嵌 payload（`local` 变体）：完全离线，不访问授权服务器
- 自备签名证书：so 内校验证书 SHA256 与包名，证书与 keystore 一致

## 构建

云编译：`.github/workflows/wkwt-build.yml`（`workflow_dispatch`），产物 artifact `wkwt`，即 `bootstrap-local-release.apk`，改后缀 `.zip` 直接刷入。

本地构建依赖：JDK 21、Rust `nightly-2026-09-13` + `aarch64-linux-android`、NDK `30.0.16248370`、uv `0.12.8`。

```sh
./x bootstrap build --local --release
```

产物：`bootstrap/build/outputs/apk/local/bootstrap-local-release.apk`

## 刷入

KernelSU / Magisk 模块刷入：

```sh
ksud module install wkwt.zip
```

Zygisk 原生库更新后需重启设备加载。

## 许可

基于上游开源项目的 dev 分支修改，沿用 GPL-3.0 许可；原始项目见 GitHub `Ujhhgtg` 账号下的同名仓库。
