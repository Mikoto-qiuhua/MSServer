---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: MSServer 次世代 RPG 服务端｜产品预告
---

<Callout blockColor="light_yellow" borderColor="yellow" icon="🚧" id="RjJix2mAA6hW0R7CJHMEXD">
  <Paragraph id="hE373AAfbYzGDfSlivQPAn">
    当前版本处于开发阶段，本文件为对外宣传预告稿，并附当前已具备的功能清单。文中标注“待定 / 待补”的内容，将在生产配置、实机素材与商务方案确认后更新。
  </Paragraph>
</Callout>

<Heading level="1" id="Hk5Dh6NLj0tU9MA2sMQXwZ">
  一句话定位
</Heading>

<Paragraph id="Ht8ujWqBIa5mch79fciqoE">
  MSServer 是一套基于 Minestom 1.21.11 构建的次世代 Minecraft **Java 版** RPG 服务端。它把技能、物品、副本、任务、队伍、战斗与成长体系整合进同一套数据驱动的运行时框架，让服主用配置与脚本，而不是重复造轮子，来搭建自己的世界。
</Paragraph>

<Callout blockColor="light_yellow" borderColor="yellow" icon="📦" id="PfS5zNMtik8uFcUYUR6zfE">
  <Paragraph id="NzUtIoymTwvhmilrJqLafa">
    售卖形态：当前仅出售 **基础服务端源码**（框架代码 + 示例配置 + 开发文档），不包含成品玩法内容（职业、地图、Boss、任务链、美术资源等）。购买方需具备 **Java 开发能力与 YAML 配置能力**，能够自行搭建、配置并填充内容。
  </Paragraph>
</Callout>

<Callout blockColor="light_grey" borderColor="grey" icon="🧱" id="gJkLCbMONSCR08mkQjMHtg">
  <Paragraph id="HnDoc8cRH3f53ZRfLUn9Gk">
    版本说明：本项目为 **Java 版**服务端，需使用 Java 版客户端连接，**不兼容基岩版（Bedrock）**，也不支持手机 / 主机版客户端直连。
  </Paragraph>
</Callout>

<Image src="https://docimg9.docs.qq.com/image/ELVIgSInT825BcAGpa70UQ.jpeg?w=320&h=180" width={320} height={180} alt="游戏内主城或战斗画面截图位（临时占位）" id="NA9aA9L93b0jj2HJLdZC3R" />

<BlockQuote id="kUUGITRb6sgntdq9WphQ8v">
  图片需求：16:9 游戏内画面截图（主城全景或战斗瞬间），保留原始 HUD，右下角预留 Logo 与版本号位置。不需要渲染图、概念图或视频。当前为临时占位图。
</BlockQuote>

<Heading level="1" id="za8JhEHt2wuMdX8eMltQFB">
  为什么值得关注
</Heading>

<BulletedList id="IM48lVNGURY0PhpWRh043L">
  原生 Minestom 底座：不依赖 Bukkit / Paper，按 1.21.11 协议原生实现，启动快、扩展自由。
</BulletedList>

<BulletedList id="WUm7PjBxjBrZg9VvJseh2r">
  全数据驱动：技能、物品、界面与 HUD 均以配置描述，策划可独立调整内容。
</BulletedList>

<BulletedList id="jo0lt2qHiqGz0iYmLcUA0Y">
  **技能可编程**：参考 MythicMobs 的技能配置思路并加以改进，内置 34 类技能机制、19 类目标选择器、11 类条件与 6 种实体触发时机。
</BulletedList>

<BulletedList id="tHyoyVeR9xrui3YqMmZUCC">
  物品可组合：物品系统提供 14 类节点，可挂接属性、附魔、技能与家具等组件，支持随机与重铸。
</BulletedList>

<BulletedList id="UqB5uIaM8Nd92SHDDAYxYb">
  玩法成闭环：地牢、任务、派对、Buff、战斗、属性、个人仓库与登录注册互相打通。
</BulletedList>

<BulletedList id="AL8MLFkCQaXE1pqsmCW0Rs">
  工程可落地：MySQL / SQLite 持久化、Redis 缓存、脚本扩展、统一调度与日志。
</BulletedList>

<Heading level="1" id="D6pT2ImfHisSn0ZnNyiQ9i">
  玩法版图
</Heading>

<Table readonly id="Co6M4HI7Ad3VrViMu5CGzx">
  <TableRow id="TrZli8dChsl5fz1JBVZpZm">
    <TableCell id="2HxiAhy4vPJ2FKGNAatANE">
      <Paragraph id="NXh3YvJJomVVdttmHe9iVI">
        板块
      </Paragraph>
    </TableCell>

    <TableCell id="kE248qOn3VBVnxbbJDODYc">
      <Paragraph id="5UfG5BGuIaEdUOLbztdont">
        核心内容
      </Paragraph>
    </TableCell>

    <TableCell id="UCxGm6qsc0IxSb5v0eNtvu">
      <Paragraph id="RvmgS1N2DbMCqaLo9Cs6K7">
        玩家感知
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="BO9gjgEIDyEnyY60tMlmA1">
    <TableCell id="c9YYOFSdsy87z3JiUOr5fD">
      <Paragraph id="mp66AmGnlxsquVePUAt042">
        战斗与技能
      </Paragraph>
    </TableCell>

    <TableCell id="SMKagxnSdmbh4eerAOpAEI">
      <Paragraph id="ZUlaGxfhlFAPuHnHWprhSF">
        技能组、冷却、魔力、条件、弹道、图腾、粒子与镜头表现
      </Paragraph>
    </TableCell>

    <TableCell id="g31TmFdBraL2AuE9OljAFM">
      <Paragraph id="D0IMqVjj3BtWwoOsrSg3Wv">
        连招、走位、Boss 机制
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="tRkGHaGkp2fpjVWarijAyM">
    <TableCell id="oHEVLKvjWHGNAgcWbEvb0z">
      <Paragraph id="FN2k7WMWYBZlxG59tAGDsM">
        装备与物品
      </Paragraph>
    </TableCell>

    <TableCell id="5Pr0nyZ0kMJm1TSd3inhem">
      <Paragraph id="EH13uQA2hLTsjTVvN3KTDW">
        随机词条、品质、属性、附魔、技能与家具组件
      </Paragraph>
    </TableCell>

    <TableCell id="Gwy4PtiOHcBR604rUPAAXW">
      <Paragraph id="A6alspv5G3ZM4Dq7qzuvKt">
        刷装备、看词条、重骰
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="7A4zw9z5FZS0lKRVuqKWoi">
    <TableCell id="1TcxnWcN5HzWhSUFfb9keJ">
      <Paragraph id="9cKea3fvF3LrRc2T9Tt3hT">
        冒险与成长
      </Paragraph>
    </TableCell>

    <TableCell id="bGCH7NHSyUrBrZdI61g9rf">
      <Paragraph id="1xPj6Hr1j8R7iHj9CeZorK">
        等级、属性映射、地牢层数、任务目标、个人仓库
      </Paragraph>
    </TableCell>

    <TableCell id="z9fYKfRWzZRKTNf7Lcud5U">
      <Paragraph id="0KNj2emTrlhe3jEHkg5ilC">
        推层、养成、收集
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="TTopM7TmXM7YcaYWmpj7D0">
    <TableCell id="F8VNgFJ0ipahWCklBQgppg">
      <Paragraph id="3wp4kj90DUzzhV1xHS7WrG">
        社交与内容
      </Paragraph>
    </TableCell>

    <TableCell id="hBgN0h6kuTdX8Urw8XLY1z">
      <Paragraph id="afkIzWYV7D8Q8UlWakSGMA">
        派对、组队投票、NPC 对话、区域触发、世界管理
      </Paragraph>
    </TableCell>

    <TableCell id="1ObUDwsnUkgYmU2Vi8bWVR">
      <Paragraph id="uav91X5d9caaSLXI9qeHA5">
        开黑、剧情、探索
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="NZHWp1crucJ48eBucfLhzP">
    <TableCell id="gXI8aIkuK8iIg68a5NrzfQ">
      <Paragraph id="AwCaTIMC09CUmGOtB2pTvj">
        表现与交互
      </Paragraph>
    </TableCell>

    <TableCell id="QR7SaE07JKYGJXSp8dxsJ4">
      <Paragraph id="1DOPxSh0GyOHS8mrX2l7l6">
        模型 / UI / 动作 / 特效，自定义 HUD 与界面
      </Paragraph>
    </TableCell>

    <TableCell id="Mb1essLeXfSWGqrvdkeFi7">
      <Paragraph id="77Mq4uNz0BxGMyBOG4ok8S">
        非原版质感与镜头语言
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="2" id="0VOAwRYBBBm0azjoeuvHF7">
  五、副本、队伍与任务
</Heading>

<Table readonly id="cC3EUrR7QtcXanzPl91yAL">
  <TableRow id="2keR959uCQDONnRFKE9GST">
    <TableCell id="fS3eYOlqJ7PBrCSfkbqpZC">
      <Paragraph id="qoQ7fVQddnoeSVhIbGrboI">
        **系统**
      </Paragraph>
    </TableCell>

    <TableCell id="qCZ8dIUpmo69MPjm27ZHPF">
      <Paragraph id="0j0uL4T0PlvKOUp7BqKqEu">
        **已实现能力**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="sGRIiLO5SCBlimXAEzetDD">
    <TableCell id="dtollo5AQsGYD0fMN3GP0g">
      <Paragraph id="Kr6uGklPXgSaLoPalYTGgK">
        副本
      </Paragraph>
    </TableCell>

    <TableCell id="ue3BYuGQ5Opf274wj5FP71">
      <Paragraph id="dmr3hR8GShueVoPVZhRvIy">
        副本记录容量、分层界面展示、队伍投票（30 秒确认、10 秒冷却）、全套消息模板
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4NPs7QvkJHCDziRmtZyij8">
    <TableCell id="IHTcLwZXfLU7RzoBHlNU65">
      <Paragraph id="6bUWOnNFepAltLbVKX6yia">
        队伍
      </Paragraph>
    </TableCell>

    <TableCell id="1fsbXQgDpVLG5jBvRmUXjP">
      <Paragraph id="tLEx2VhWFOEWSOZdHmWBfM">
        队伍上限 4 人、邀请 10 秒有效、邀请冷却 60 秒、附近 64 格扫描、队伍主 HUD
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="tatcsuxnTRXYGdzhwkiCi5">
    <TableCell id="cmnzNZaZ702VmaNtUHGpfz">
      <Paragraph id="xzjVVFidHkZZxmBhMClNsl">
        任务
      </Paragraph>
    </TableCell>

    <TableCell id="AXJ4MX6xt9FjLuHoYx0pJ1">
      <Paragraph id="puMwGBx6wpMpo0pi09VjcC">
        任务数据与进度管理，可作为主线 / 支线 / 日常的承载层
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="WpuA8svyR2VQVT39VWr06D">
    <TableCell id="qm1aGwcfp7jqRI9W5myooS">
      <Paragraph id="ryWYypuA4yoWMNsTISXbYl">
        对话
      </Paragraph>
    </TableCell>

    <TableCell id="KQzKTpPXJQJCoJKHQarb5q">
      <Paragraph id="7e8mV3K0CWqhbxRevkU5Qm">
        对话主题配置、起始节点判定、分支会话推进、独立对话界面
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="6Z8ufHoLTa5AXzY6B6thmm">
    <TableCell id="GFH9mg0x4rqrSqwlToBcr2">
      <Paragraph id="suDRVTydF1CCzAG1XrjqRA">
        仓库
      </Paragraph>
    </TableCell>

    <TableCell id="XA0C0rPnuSO7TwtTsw3Wp8">
      <Paragraph id="kh6BLUHlyx6sHARu1SuRlW">
        多实例物品空间、按槽位存取、存取事件可拦截、独立数据持久化
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="AypTgE6DkLzS4m1GCRpWs7">
    <TableCell id="0HlJQ6Ebh4ycj7WqrKD20K">
      <Paragraph id="Ty0BDgNefB1zKGZLyqOJfv">
        家具
      </Paragraph>
    </TableCell>

    <TableCell id="HOJ0DKnfhLbZ81C5YHdqJu">
      <Paragraph id="qm6KPVi4HDoQCLl7DjFy50">
        家具配置、摆放与交互、动作脚本绑定
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_purple" borderColor="purple" icon="🧭" id="dYNNJdYlabGheFl6FelNVp">
  <Paragraph id="5qZwtFzf194SSSlItyDVE7">
    待配置补充：副本流程、Boss 机制、任务链文本、对话树、队伍界面皮肤均依赖正式配置，当前仅确认结构与参数上限。
  </Paragraph>
</Callout>

<Paragraph id="nORy10hJqIb3Rnspwi65SB">
  表现层作为独立子系统，负责模型、界面、动作控制器、特效、音效与网络协议，并与业务逻辑解耦；技能中的动作、模型特效、骨骼隐藏与粒子效果均通过它落地。
</Paragraph>
