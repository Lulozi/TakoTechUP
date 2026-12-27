在[原仓库 XSana/TakoTech](https://github.com/XSana/TakoTech) 原仓库的基础上再基于 [fork仓库 DualLycoris/TakoTech 的 TakoTech 0.5.0](https://github.com/DualLycoris/TakoTech)进行 GTNH 2.9.2 适用性升级。

<div align="center">
  <img alt="logo" src="docs/image/logo.png">
  <h1 align="center" style="margin-top: 0">TakoTechUP</h1>
</div>

### 介绍

TakoTechUP(塔可科技UP)，基于TakoTech(塔可科技)的自用升级，主要用于改善在与我的小伙伴游玩[GTNH](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack)
时锁遇到的一些问题，随缘更新各种奇怪的东西。

### 目标

- [x] ~~内置 中文输入修正 [InputFix](https://github.com/zlainsama/InputFix)~~ 
 **「GTNH 2.9 LWJGL3已内置实现」** *推荐更新至 [lwjgl3ify-3.1.1+](https://github.com/GTNewHorizons/lwjgl3ify/releases/tag/3.1.1) ，3.1.1修复了输入法候选窗口位置问题。*
- [X] **矿物存储元件**（灵感来源于[AE2Things](https://github.com/asdflj/AE2Things)，qz-miner太强了得有东西装下他挖的矿）
  - [点击查看使用手册](https://github.com/XSana/TakoTech/wiki/%E7%9F%BF%E7%89%A9%E5%AD%98%E5%82%A8%E5%85%83%E4%BB%B6%E4%BD%BF%E7%94%A8%E6%89%8B%E5%86%8C)
  - 目标是简化矿物处理以及减少矿典卡使用
  - 近乎无限的矿物存储容量
  - 类型转换系统（可转换为单矿物类型存储且保留原有内容，不匹配的矿物仍可取出）
  - 可配使用单类型原件配合反向卡在原件工作台标记过滤（什么你要写矿典？也不是不行，塞个矿典卡就行）
  - 图标样式可在设置中切换高版本或旧版本，启用 Modernity 资源包时自动使用高版本
- [X] **高级工具箱**（由收起当前工具的 Field Engineer’s Toolbox 合成，**继承并重构了旧实现**）
  - 自定义按键唤出工具选择轮盘，把箱里的 GT 工具换到手中
  - 三套菜单主题：塔可UP、GT、塔可，短按与长按可分别设置
  - 统一菜单样式与统一菜单按键开关，两者共用一个主题、一个按键
  - 准星对准方块时，轮盘扇区与工具箱槽位高亮能处理它的工具
- [ ] AE网页下单
- [ ] 加入吉祥物

### 版本支持

> 需要GTNHLib作为前置
>
> 只作为开发使用依赖版本参考，部分版本可能可以跨版本兼容（未测试）

- **0.6.2** (GTNH 2.9.3)
- 0.5.1 - 0.6.1 (GTNH 2.9.2)
- 0.5.0 (GTNH 2.9.0)
- 0.3.3 - 0.3.4 (GTNH 2.8.4)
- 0.3.2 (GTNH28-RC1)
- 0.3.0 - 0.3.1(GTNH28-beta)
- 0.3.0-27 (GTNH274)
- 0.2.8 - 0.2.9 (GTNH280-beta1)
- 0.2.7 (GTNH274)
- 0.2.1 - 0.2.6 (GTNH273)
- 0.1.0 - 0.2.0 (GTNH272)

### Q&A

> Q: 为什么是Tako是塔可不是章鱼
>
> A: 因为这个名字来自我定制的虚拟角色（女儿），名字Hanami Tako中文名字是塔可，设定上喜欢吃Taco，所以以发音来命名，而不是日语中的タコ。
>
> [详细信息关注我的B站空间](https://space.bilibili.com/7742198?spm_id_from=333.1007.0.0)
