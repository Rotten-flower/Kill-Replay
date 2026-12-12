## 制作说明

在该模组开发过程中广泛使用了人工智能。不同的模组组合和环境仍可能出现问题。如果你不相信AI辅助项目，下载使用前请三思。

## AI disclosure

AI was used extensively during the development of this mod. Issues may still occur with different mod combinations and environments. If you do not trust AI-assisted projects, please think carefully before downloading and using it.

# Kill Replay

显示淘汰回放。

Watch your death replay.

## 功能与操作

- 死亡后自动进入回放，不需要打开菜单。
- 按 F5（或你设置的切换视角键）切换自动运镜、击杀者第一人称、肩后、观察自己和跟随弹道。
- 按空格键立即重生；按住 Shift 查看最近受到的伤害。
- 按住鼠标左键拖动旋转镜头。
- 回放会还原附近被破坏的方块；开启回放音效时，会重放当时的声音。
- 硬核模式或开启立即重生时不接管死亡界面。

## Controls

- Replays open automatically after death.
- Press the perspective key (F5 by default) to switch between cinematic, killer's eyes, over the shoulder, watching yourself, and projectile views.
- Press Space to respawn immediately. Hold Shift to show recent damage.
- Hold left mouse and drag to rotate the camera.
- Broken blocks near the death scene are restored during playback. Recorded sounds are replayed when replay sound is enabled.
- Hardcore mode and immediate respawn rules are not overridden.

## 配置

客户端配置位于 `config/killreplay-client.toml`。服务端规则在 Forge 版位于存档的 `serverconfig/killreplay-server.toml`，在 Fabric 和 NeoForge 版默认位于 `config/killreplay-server.toml`。Forge 版也可以通过 Configured 调整客户端选项。

- `enabled`：是否开启淘汰回放。
- `historySeconds`：回看时长，1 到 10 秒。
- `startView`：起始视角，可选 Orbit、Eyes、Shoulder、Victim、Flight。
- `slowMotion`：是否在最后一击慢放。
- `replayFilter`：是否使用回放滤镜。
- `replaySound`：是否重放当时的声音。
- `showTimeline`：是否显示回放进度条。
- `alwaysShowRecap`：是否始终显示伤害记录，关闭时按住 Shift 查看。
- `showControls`：是否显示按键提示。
- `allowReplay`：服务端是否允许回放和跟随击杀者，默认开启。

## Configuration

Client settings are stored in `config/killreplay-client.toml`. Server rules use `serverconfig/killreplay-server.toml` in the world folder on Forge and default to `config/killreplay-server.toml` on Fabric and NeoForge. On Forge, you can also edit client settings with Configured.

- `enabled`: enable kill replays.
- `historySeconds`: replay length from 1 to 10 seconds.
- `startView`: Orbit, Eyes, Shoulder, Victim, or Flight.
- `slowMotion`: slow down the final hit.
- `replayFilter`: use the replay color filter.
- `replaySound`: replay recorded sounds.
- `showTimeline`: show the replay timeline.
- `alwaysShowRecap`: always show the damage recap; when off, hold Shift.
- `showControls`: show control hints.
- `allowReplay`: whether the server allows replays and killer tracking. Enabled by default.

## 兼容

客户端和服务端都应安装对应平台的版本。Fabric 版需要 Fabric API，已内置 Forge Config API Port。Configured 和 YSM 均为可选联动。与 Death Cam 同时安装时，回放优先；关闭回放后由 Death Cam 接管。

## Compatibility

Install the matching build on both the client and the server. The Fabric build requires Fabric API and includes Forge Config API Port. Configured and YSM are optional. When Death Cam is also installed, replays take priority; turning replays off lets Death Cam take over.

## 构建

Forge 和 Fabric 使用 JDK 17，NeoForge 使用 JDK 21。按平台选择构建命令，JAR 输出到 `build/libs/`。

## Build

Use JDK 17 for Forge and Fabric, or JDK 21 for NeoForge. Run the matching command in the project root. The JAR is written to `build/libs/`.

| Platform | Command |
| --- | --- |
| Forge | `./gradlew build` |
| Fabric | `./gradlew -Pplatform=fabric build` |
| NeoForge | `./gradlew -Pplatform=neoforge build` |

## 许可证

本项目使用 MIT 许可证开源，完整文本见 [LICENSE](LICENSE)。

## License

This project is open source under the MIT License. See [LICENSE](LICENSE) for the full text.

## 反馈

遇到问题可在评论区或 QQ 群反馈，并尽量提供 Minecraft 版本、模组版本、加载器和日志，方便排查。

欢迎提出改进建议，反馈将用于后续更新。

QQ 交流群：1095622706
支持作者：[爱发电](https://afdian.com/a/lbcm233)

## Feedback

If you encounter any issues, please leave a comment or join our QQ group. Include your Minecraft version, mod version, mod loader, and logs whenever possible to help us investigate.

Suggestions are also welcome! Your feedback will help guide improvements in future updates.

QQ group: 1095622706
Support the author: [Afdian](https://afdian.com/a/lbcm233)
