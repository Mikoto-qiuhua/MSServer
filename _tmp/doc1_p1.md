---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: MSServer 次世代 RPG 服务端｜产品预告
---

<Callout blockColor="light_yellow" borderColor="yellow" icon="🚧" id="RjJix2mAA6hW0R7CJHMEXD">
  <Paragraph id="aoWfRKg0OTx1kAmZM55n2o">
    当前版本处于开发阶段，本文件为对外宣传预告稿。文中标注“待定 / 待补”的内容，将在生产配置、实机素材与商务方案确认后更新。
  </Paragraph>
</Callout>

<Heading level="1" id="Hk5Dh6NLj0tU9MA2sMQXwZ">
  一句话定位
</Heading>

<Paragraph id="ja31RcfA5fDc0psuCo3EJq">
  MSServer 是一套基于 Minestom 1.21.11 构建的次世代 Minecraft RPG 服务端。它把技能、物品、地牢、任务、队伍、战斗与成长体系整合进同一套数据驱动的运行时框架，让服主用配置与脚本，而不是重复造轮子，来搭建自己的世界。
</Paragraph>

<Callout blockColor="light_yellow" borderColor="yellow" icon="📦" id="PfS5zNMtik8uFcUYUR6zfE">
  <Paragraph id="NzUtIoymTwvhmilrJqLafa">
    售卖形态：当前仅出售 **基础服务端源码**（框架代码 + 示例配置 + 开发文档），不包含成品玩法内容（职业、地图、Boss、任务链、美术资源等）。购买方需具备 **Java 开发能力与 YAML 配置能力**，能够自行搭建、配置并填充内容。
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

<BulletedList id="NSSQjfqh6gPdFtgayJYn4d">
  全数据驱动：技能 DSL、物品节点、UI 与 HUD 均以 YAML 配置描述，策划可独立调内容。
</BulletedList>

<BulletedList id="jo0lt2qHiqGz0iYmLcUA0Y">
  **技能可编程**：参考 MythicMobs 的技能配置思路并加以改进，内置 34 类技能机制、19 类目标选择器、11 类条件与 6 种实体触发时机。
</BulletedList>

<BulletedList id="6EE7teFRDE6txQZin2468o">
  物品可组合：itemLib 提供 14 类节点与属性、附魔、技能、家具等组件，支持随机与重骰。
</BulletedList>

<BulletedList id="UqB5uIaM8Nd92SHDDAYxYb">
  玩法成闭环：地牢、任务、派对、Buff、战斗、属性、个人仓库与登录注册互相打通。
</BulletedList>

<BulletedList id="ukRB4XTXPjqhKTL8pshqXr">
  工程可落地：MySQL / SQLite 持久化、Redis 缓存、GraalJS 脚本、统一调度与日志。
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
      <Paragraph id="OwCx6AHDLcQmJxMCmNsB7k">
        itemLib 随机词条、品质、属性、附魔、技能与家具组件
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
      <Paragraph id="G1m1jzkFU7yL1zj5O7YeXR">
        ArcartX 模型 / UI / 动作 / 特效，自定义 HUD 与界面
      </Paragraph>
    </TableCell>

    <TableCell id="Mb1essLeXfSWGqrvdkeFi7">
      <Paragraph id="77Mq4uNz0BxGMyBOG4ok8S">
        非原版质感与镜头语言
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="1" id="DnjdgleQ6oQMJ7yu8IUDin">
  技术底座
</Heading>

<Table readonly id="lGe6feld6771CBlZ3MrdBX">
  <TableRow id="CQK9bjHgnlHbUvN1yd5khx">
    <TableCell id="3E6vlNlXYDy4xpnPAjxWVs">
      <Paragraph id="crLSZM2nvProtcs6zPBEoV">
        维度
      </Paragraph>
    </TableCell>

    <TableCell id="pBt2xKk2RbFyOWJ2psnhp5">
      <Paragraph id="kVJ0GyjS3i6B6TxV7D8xwN">
        实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4h4gixRXH5roiJoNVEgW3P">
    <TableCell id="g7Z9AJknEilsQ2ptMrXoBd">
      <Paragraph id="jyzosHZ3Qzum7CYRJbWfdD">
        服务端内核
      </Paragraph>
    </TableCell>

    <TableCell id="ycg23lGEQtRCLNFrPtGjxg">
      <Paragraph id="qIwwysqQrtch8qgR4ycL56">
        Minestom 1.21.11，Java 模块化分层，Manager 统一生命周期
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="45SYjhICLe6c76x4lV8gqq">
    <TableCell id="NkzDLatPViCwldRxjNxAgW">
      <Paragraph id="6wrre7CMD1vgLJVv4vNCNJ">
        配置体系
      </Paragraph>
    </TableCell>

    <TableCell id="kFHWeWlpIRhyDDfAPlNJsV">
      <Paragraph id="MPMGHA4aqeAhq4EbSt6Trp">
        IConfig / ConfigManager / ConfigMapper + SnakeYAML，目录扫描与示例配置
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="GhypZsYgtnFCNbBSQh9Xli">
    <TableCell id="ABKEOC164Fq0tbceLAcjVu">
      <Paragraph id="9GsfjVCBX5evsuxpM9SJjt">
        数据与缓存
      </Paragraph>
    </TableCell>

    <TableCell id="6E9Njl9a1r1poDW3TmleAV">
      <Paragraph id="kgKOwLzfVrgZd3HJxxY3LN">
        HikariCP + MySQL / SQLite，Lettuce Redis 缓存，异步数据模块
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="a5Hb3TNX8ZtzQ8FF5KZjOS">
    <TableCell id="0DpMhR0S4kd9PYyxAiUKLB">
      <Paragraph id="pSjfggvNJwML7MFjYzBnqG">
        脚本能力
      </Paragraph>
    </TableCell>

    <TableCell id="BkFXF9n9WwzsNyhqqqcLLf">
      <Paragraph id="MySYIbf1OLBxNYZIu2GWLe">
        GraalJS 共享引擎，战斗、附魔、地牢、家具动作可写脚本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="AcdmbIu1eybLIlM0HdHL93">
    <TableCell id="56YN3RGPvFXB9XpOJJbzjy">
      <Paragraph id="tHXxOjfy0UuOGI8ahV7VKs">
        客户端表现
      </Paragraph>
    </TableCell>

    <TableCell id="TP0L7OjGdtMAJ5aOWwh8kG">
      <Paragraph id="MCKS84U9R8eJ6qRkjX3uWw">
        ArcartX 网络协议、模型、UI、动作控制器、特效与音效注册
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="2" id="NfmkLktIbFxh0VeWDMPpO7">
  为什么选择 Minestom（MS）内核
</Heading>

<Paragraph id="JJIzzqqSUskIGo3LcAMmps">
  MSServer 没有构建在 Spigot / Paper / Bukkit 之上，而是直接以 Minestom 1.21.11 为底座。Minestom 不接管原版玩法逻辑，只提供协议、网络、世界、实体与调度等基础设施，玩法由项目自行实现。因此它没有 Bukkit API 的能力上限，也没有为兼容历史插件而保留的层层封装。
</Paragraph>

<Table readonly id="ak8mO5LoBs0zOieGy7DYHj">
  <TableRow id="xq5wRB7TvldYg4efXKjGVt">
    <TableCell id="bsWrOrpOV2W7CowUZkgmsd">
      <Paragraph id="7yOlw9SjUfRFBe3wf9Em7Q">
        **维度**
      </Paragraph>
    </TableCell>

    <TableCell id="ZUAF8Wq5pEAWVhvY21DbSZ">
      <Paragraph id="bHaMoVY4vkR6pnmhB1Ctzz">
        **Minestom（本项目）**
      </Paragraph>
    </TableCell>

    <TableCell id="wrC5oSekDZtFhq2pgkFERc">
      <Paragraph id="GJ38v9EwjLqSUybxH5fjuY">
        **Spigot / Paper / Bukkit**
      </Paragraph>
    </TableCell>

    <TableCell id="hkwfuLdpxdtT8hZ0S90ZoW">
      <Paragraph id="GCyZW19FRIdvzcWjNix8Hf">
        **对交付的意义**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="30vp13GSqY1whpD6saLBgL">
    <TableCell id="pLI1lqSCVVBn2byVgI9fep">
      <Paragraph id="4Pz8ZXaG9qdOZeruOvTLWG">
        底层定位
      </Paragraph>
    </TableCell>

    <TableCell id="FAwOGLdSJony75MYqbC8Vs">
      <Paragraph id="KTR7vjmOk3PPCMOLeZTMSZ">
        纯 Java 服务端库，按协议实现，不承载原版玩法逻辑
      </Paragraph>
    </TableCell>

    <TableCell id="vsjNcZfygyZjIIFKPKyzux">
      <Paragraph id="HcYGStPx0ebGJF5MXLWGsF">
        基于 NMS 的服务端实现，Bukkit API 在上层封装
      </Paragraph>
    </TableCell>

    <TableCell id="Wdr2tYehIfumhxE7d1fzQl">
      <Paragraph id="jxtqeXH8983YQ7iSsxYqFq">
        机制可按需改造，不受插件 API 边界限制
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="ZkSNC4DdmllNWbiydtSqfo">
    <TableCell id="2spcn781qiHammcVxxoaPg">
      <Paragraph id="GhzmHillqudUAjA7tQM1Cm">
        启动与开销
      </Paragraph>
    </TableCell>

    <TableCell id="VCf42etptBosMXt0ZZjfZG">
      <Paragraph id="X7VOgUH7Cz7lgkvm14uQWc">
        无插件加载器与大量兼容层，启动快、常驻内存更低
      </Paragraph>
    </TableCell>

    <TableCell id="NoK9jovErTedbZoBUaCBal">
      <Paragraph id="1eB9S6pJ45a3TBRlw1kn8z">
        插件加载、事件总线与兼容层带来固定开销
      </Paragraph>
    </TableCell>

    <TableCell id="mOvRXmWSlyXqTtbOXuse45">
      <Paragraph id="16vUhNpxpmMcJTPlM53Kle">
        重启更快，同配置可承载更多实例
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="jpbpmb0EB6WlCwCFLL7bLs">
    <TableCell id="TK8M52ZHGWmKdGXxnLCmsp">
      <Paragraph id="LoMZflqB4EO6DB0U6jS0Nr">
        线程模型
      </Paragraph>
    </TableCell>

    <TableCell id="So1suQxMOMJY0O5FS5a6ND">
      <Paragraph id="m9XgFavj9c8FqL1Uz2NSGy">
        支持按实例 / 区块分片调度，本项目配置 6 个调度线程，线程边界显式
      </Paragraph>
    </TableCell>

    <TableCell id="ALpqJ6LpBf6gSN75IvIKOb">
      <Paragraph id="346dIwk5xJB2rm9zJSLfpD">
        传统单主线程 tick，异步操作需自行切回
      </Paragraph>
    </TableCell>

    <TableCell id="sJSpsVdNI0Xr2f8UA1pWUv">
      <Paragraph id="cOlwSCVRzpp8hIzmYJbPVk">
        副本与世界可分片并行，长逻辑不阻塞全服
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="zMcsuM13smOB3MXyl3nSqg">
    <TableCell id="T0bxIXFvbPWLhRvrpoIWxF">
      <Paragraph id="kXIrMglQBLAqQU3mH7XfKI">
        扩展方式
      </Paragraph>
    </TableCell>

    <TableCell id="SVw74hs4Wggrg69Tqi4eBQ">
      <Paragraph id="Neco9169TQEEf8yrE3Vvgz">
        直接扩展源码与事件节点，可新增机制、协议与实体行为
      </Paragraph>
    </TableCell>

    <TableCell id="Gm4fzpSDQ9D5kWNyum5ilj">
      <Paragraph id="puaMFRP3IE2Gnxux2Kj4Bk">
        通过插件 API，受已暴露接口限制
      </Paragraph>
    </TableCell>

    <TableCell id="WMMEftGkqlAcKQPR0v6izy">
      <Paragraph id="6bsYAWkjygCMvlBrZHqFm0">
        技能机制与 ArcartX 协议可原生接入
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="qtFh4bkQKYciNXR1VPTEnm">
    <TableCell id="tDAbFOOEORsW4XehyTmUzh">
      <Paragraph id="puL7gKGow8QVsHTjhKLet1">
        生态与成本
      </Paragraph>
    </TableCell>

    <TableCell id="6hmMsaE3eBqPJ4hLjgSRmw">
      <Paragraph id="ldrv58WerKhySvcnDBuFCL">
        需自建功能，本项目已内置技能、物品、副本、任务等完整模块
      </Paragraph>
    </TableCell>

    <TableCell id="1R0x6ECj7BFNXsQszZOsJV">
      <Paragraph id="Vz1NSHhDioHQox96TEpv9m">
        海量现成插件，开箱即用
      </Paragraph>
    </TableCell>

    <TableCell id="8B9JDk24Thwa6y4cALVIGY">
      <Paragraph id="b56elfLJ6Y87GLWuZPOU2c">
        本质是把缺失的生态补齐后再交付
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="kyYbXl5F1kNp9uJdZEAEK6">
    <TableCell id="JYdXHsXLDRP4J4ScN93lg0">
      <Paragraph id="XdwrFHUgeUV0PFyqlEFQdv">
        团队门槛
      </Paragraph>
    </TableCell>

    <TableCell id="1xAsYdWEWMyoXf2Pykz2c3">
      <Paragraph id="2kIshNHIoOsFgQ8jluVBIB">
        需要 Java 与 Minestom 经验
      </Paragraph>
    </TableCell>

    <TableCell id="RqaPEfVbd8XbvMPXbyZuBL">
      <Paragraph id="80nCJbihTSmmXXaXsfhdv8">
        Bukkit 开发者多，招聘与上手更快
      </Paragraph>
    </TableCell>

    <TableCell id="vjp3OyETSWBXLjWgLe1uXG">
      <Paragraph id="WmIO0hQxJopCgNIS4zFKP3">
        交付含源码与文档，降低接手成本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Q3phnt4YpyxGUiu4wqXhQD">
    <TableCell id="IwJrhHNQGVeyrUK7AGDkJt">
      <Paragraph id="l3UeuDeXrBQfmImOM12Wni">
        稳定性来源
      </Paragraph>
    </TableCell>

    <TableCell id="IaNo2q3DOhikxMAtS5dCDj">
      <Paragraph id="YbR8Z5JKkr9mOcjBdVFMmI">
        取决于自身代码质量，需要自建验证体系
      </Paragraph>
    </TableCell>

    <TableCell id="iBzXNE3Dpjfp6x2Y8qizWf">
      <Paragraph id="GU5PjA2f8EQcQVnz0RysaI">
        经过长期大规模线上验证
      </Paragraph>
    </TableCell>

    <TableCell id="Oya6RwHpD6WpzZlbxLK4o2">
      <Paragraph id="Tgd4LbLO7GdQp0cJQL9xKK">
        项目以统一 Manager、数据模块与日志约束质量
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>
