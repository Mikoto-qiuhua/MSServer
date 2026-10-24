---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: MSServer 次世代 RPG 服务端｜产品预告
---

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
      <Paragraph id="zVv2ic2e4UtJYQ3chgAoB0">
        Minestom 1.21.11，Java 模块化分层，统一生命周期管理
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
      <Paragraph id="ZNXEZ2sncYplDRTRmh5OF6">
        统一配置加载与映射，支持目录扫描与示例配置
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
      <Paragraph id="JRBdnFneIFJ2rt74ju3fL2">
        MySQL / SQLite 双支持，Redis 缓存，异步数据模块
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
      <Paragraph id="ARNlaPtXQLqbs1D9hHlu9P">
        共享脚本引擎，战斗、附魔、副本、家具动作可写脚本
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
      <Paragraph id="mFDMhA1Zgs4Mv5YHImZoGh">
        表现层网络协议、模型、UI、动作控制器、特效与音效注册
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

<Callout blockColor="light_grey" borderColor="grey" icon="⚖️" id="xROUrXNBUkXeoEfrouvwaQ">
  <Paragraph id="QzaHV5hEPmMNddaMWnG6bg">
    客观说明：Spigot / Paper 的优势是成熟生态与低上手门槛，Minestom 的优势是底层可控与性能上限。本项目选择后者，是为了让技能、物品、副本与表现层不被插件 API 限制；代价是需要自己补齐功能，而这正是本服务端已经完成的部分。
  </Paragraph>
</Callout>

<Heading level="1" id="Tc1j90TDWJFIbDNZFyH2LZ">
  实机画面速览（截图位）
</Heading>

<Table readonly id="jq26qnV04JQ1gwlEV1qiuf">
  <TableRow id="bBDnHYvfmgtdfNYHkWXIYw">
    <TableCell id="dX3wvEEBX8IUHOCK83tjyy">
      <Paragraph id="MVrF2El3g4pqQldcPwkuvR">
        **编号**
      </Paragraph>
    </TableCell>

    <TableCell id="7KCHCaY08cLVcW1iz6EnlD">
      <Paragraph id="YB8BM2EAPrm0UzduFejE0I">
        **画面**
      </Paragraph>
    </TableCell>

    <TableCell id="s5eiFRzDPLMvC0ZUQPDrdY">
      <Paragraph id="DPg2ippQ3HSZ4053rufsB6">
        **说明**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="6WL5uvDkugSKSEydeLvGbx">
    <TableCell id="760oCJcADnHRRswDCDtA0M">
      <Paragraph id="CcR3RIvsSy1Uha9naB3cO2">
        A
      </Paragraph>
    </TableCell>

    <TableCell id="4MqW2PgTW05GrdMq9sbMyo">
      <Paragraph id="sMVf4Jm4ZTetJHfC9lYeC1">
        技能配置
      </Paragraph>
    </TableCell>

    <TableCell id="1mDTq7SjVetwnwX6gOzNwW">
      <Paragraph id="0WRY4z4kXxlDJ1C3REasUh">
        一行完整技能配置与参数说明，展示动作、目标与条件的组合方式
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="RaMIA7gjSTmsaYKcL2NCid">
    <TableCell id="0wLz7nVZEKKFOoAUDB2woz">
      <Paragraph id="aXktaUSV1mRTnwaM1imy86">
        B
      </Paragraph>
    </TableCell>

    <TableCell id="tqsHG5ma8pwditeYed7a01">
      <Paragraph id="M4yuvBLyeH1ANs8LlrGpfD">
        物品配置
      </Paragraph>
    </TableCell>

    <TableCell id="QlPgRfREdFhGjPkgNi5ouN">
      <Paragraph id="ODfl3CNAIhhVMtNEf9F4Py">
        单件物品的节点与词条配置片段
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="K9gQHqV3wNxjewpJcGRK5Z">
    <TableCell id="43d2cNSJPQiZIGPdVsTszX">
      <Paragraph id="i5FMODqGPOkTxOHG8tTCj4">
        C
      </Paragraph>
    </TableCell>

    <TableCell id="wPPsiB6ASJjgrNH0LvFOWI">
      <Paragraph id="53zHCSMp2BYJxQIySL3Tl6">
        游戏内 · 技能
      </Paragraph>
    </TableCell>

    <TableCell id="fdLKBzYxdCPrlzGJ2J1lJt">
      <Paragraph id="3UjZdnw9k2wWaMyqBjEwyo">
        技能释放与命中瞬间，保留原始 HUD
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Oj6GstFghYXwnEjhy5et3S">
    <TableCell id="70RQStrxXrvgFrvv1KhZbN">
      <Paragraph id="xCoS89t1iv2Va6dknpyyD4">
        D
      </Paragraph>
    </TableCell>

    <TableCell id="CNIOqhLH8MccLNk9sfcRR0">
      <Paragraph id="x7fgMiEfWkiMiRaUOnNMwx">
        游戏内 · 战斗
      </Paragraph>
    </TableCell>

    <TableCell id="X1IzP4crV6GP32XlLVveaN">
      <Paragraph id="MkrdeDszGavKZKKkF6uRTZ">
        Boss 战或副本结算画面
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="vM91YykDcZhkc9oMwca9so">
    <TableCell id="nxTAQrV9ucqJK24m5Nq6kq">
      <Paragraph id="LDvfwSXmxkew2pEOHuws4L">
        E
      </Paragraph>
    </TableCell>

    <TableCell id="IANVcityiMrzuXkWYgC5ux">
      <Paragraph id="fE6dzYrXw0v7ApL2L6aqUM">
        游戏内 · 界面
      </Paragraph>
    </TableCell>

    <TableCell id="Gm6bj15bEJSexKJdCQUDWg">
      <Paragraph id="xjHiYIcbTRf5U5MuJBuEJl">
        队伍 HUD、装备词条或仓库界面
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Image src="https://docimg9.docs.qq.com/image/ELVIgSInT825BcAGpa70UQ.jpeg?w=320&h=180" width={320} height={180} alt="基础配置与游戏内画面截图位（临时占位）" id="sZ6U4i7TaAPl7N9YU8LwF2" />

<BlockQuote id="Tf2xyx206icARFX4CCQzva">
  图片需求：仅需基础配置截图与游戏内画面截图，不需要渲染图、概念图或视频。配置截图请使用等宽字体、深色主题并保证文字可读；游戏内截图保留原始 HUD，分辨率不低于 1920×1080。当前为临时占位图。
</BlockQuote>

<Heading level="1" id="TGwBbpFugEXRCgl5vx8ecw">
  上线路线图
</Heading>

<BulletedList id="S6sQg5esZBmRTQISaMu9NN">
  阶段一 · 框架封版：完成核心系统联调与示例内容验收。
</BulletedList>

<BulletedList id="QWZGYonnWpcQeSblNmS1mx">
  阶段二 · 示例内容：补充可跑通的示例配置与基础演示场景（非完整玩法内容）。
</BulletedList>

<BulletedList id="H7WeEcu752FFEQ38xV6735">
  阶段三 · 小规模内测：稳定性、性能与玩法节奏验证。
</BulletedList>

<BulletedList id="YOWgw7MRcwHAWVUViMyqPE">
  阶段四 · 预售 / 正式发售：交付形态、授权与售后方案同步公布。
</BulletedList>

<Callout blockColor="light_blue" borderColor="blue" icon="📌" id="0iNpGeIz2zjoJKyRgebIjf">
  <Paragraph id="auRDABRtEJhS7CF1a2dX7L">
    以上路线为预告口径，具体时间与版本节点以正式公告为准。
  </Paragraph>
</Callout>

<Heading level="1" id="9P9a72C1k7RVqFiTxZlES5">
  图片与素材需求清单
</Heading>

<Table readonly id="x3ussEbj2cLEzAZXZL1r1f">
  <TableRow id="ZU3bSKwSfUu8zTlz6lGApF">
    <TableCell id="zwbNL4Vz90ueTVBEJNfb1g">
      <Paragraph id="QI7ykCLVrqOwPnBhXJfjNT">
        **位置**
      </Paragraph>
    </TableCell>

    <TableCell id="pDuuMThvbmais1mbrJWgYn">
      <Paragraph id="Jk53hPb9sQrHrrL1JvcFKx">
        **规格**
      </Paragraph>
    </TableCell>

    <TableCell id="aWxEVWLgpeGL9K0t9gzSRI">
      <Paragraph id="6PG6vnQ8GILwr1iWQDk9ht">
        **内容要求**
      </Paragraph>
    </TableCell>

    <TableCell id="8bzMVZz3p0meW8ev0ud78Q">
      <Paragraph id="zUSBcGJse5130lVJlXd6AG">
        **状态**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="sxk8ImzVWlmkdksyL0TjLs">
    <TableCell id="FctcP1h54iJveSQ2CMakq7">
      <Paragraph id="WoSfVgm5awKJSCPrLBotRa">
        封面 / 主视觉
      </Paragraph>
    </TableCell>

    <TableCell id="Vi8YRkQ1uSXIKbq46YyG32">
      <Paragraph id="jc3nInIJ5MpCVAfGjDnYIQ">
        16:9，2560×1440 以上
      </Paragraph>
    </TableCell>

    <TableCell id="RXWWlNdAndXEKCJSPaxexb">
      <Paragraph id="kwWFnurbnzHbGtGc4fYiOl">
        游戏内主城全景或战斗瞬间截图，保留原始 HUD，右下角留 Logo 位
      </Paragraph>
    </TableCell>

    <TableCell id="0BGJtyEyIuAiFrPFfQN9sw">
      <Paragraph id="bjY4JTlHokvc7m7uuhCjt8">
        临时占位
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="q1hyL4ZAUG6CNCqRfsM5cU">
    <TableCell id="tBggJp6DwGV0ZSO1T2XsLx">
      <Paragraph id="zmzo70yjh17Xem1fejhE8u">
        技能配置截图
      </Paragraph>
    </TableCell>

    <TableCell id="wnQ8jLWudWqqKSaj0sAfxt">
      <Paragraph id="z4fWfNQPVUiz0nJs9QIwOL">
        16:9，原图无需缩放
      </Paragraph>
    </TableCell>

    <TableCell id="T2NFszvVvM5Am4QGtorJmQ">
      <Paragraph id="HgsYV2Zx1wgdFURbqqzKcV">
        一行完整技能配置与参数，等宽字体、深色主题、文字清晰可读
      </Paragraph>
    </TableCell>

    <TableCell id="AKq0M9FA8UxeK1TO5qBGZr">
      <Paragraph id="rkxyJXTsvLVeCs3ewvgjxM">
        临时占位
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="SqtipnjK3SJ04wcDZkk6Cy">
    <TableCell id="NkuOGj2YNgpM7vbmSU1bNr">
      <Paragraph id="X6FED9zaYCSQ9053670NRv">
        物品配置截图
      </Paragraph>
    </TableCell>

    <TableCell id="xQ0BWvfZjGMB2tfw3ARVJs">
      <Paragraph id="8RC2pDSNRLrro5QjW6YPMk">
        16:9，原图无需缩放
      </Paragraph>
    </TableCell>

    <TableCell id="8fw1ufp4LRVT9gbP1zigff">
      <Paragraph id="mCMeuefhqLHluuIOYzjf4X">
        单件物品的节点与词条配置片段
      </Paragraph>
    </TableCell>

    <TableCell id="uUuVpYo7WspsVeOSEQ5J82">
      <Paragraph id="kXSq0P0H5j18FrLNnmgyPc">
        临时占位
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="eVK7ki3920SSIMza3GOVVj">
    <TableCell id="IZe2YrS9V44Xp6VqrmtJOv">
      <Paragraph id="7HwZOxb5KOzzsweGJrFrVc">
        游戏内画面
      </Paragraph>
    </TableCell>

    <TableCell id="TN7XjgZfsrR3RQfTlvabOm">
      <Paragraph id="GXkfNRUwY6a4x2QfWthL2K">
        16:9，1920×1080 以上
      </Paragraph>
    </TableCell>

    <TableCell id="qBi0XCszLCPTpQ5LCgtiBQ">
      <Paragraph id="XfL2tOmCBxi5y9LU5NMzGn">
        技能释放、Boss 战、副本结算、队伍 HUD、装备词条界面
      </Paragraph>
    </TableCell>

    <TableCell id="eWMp4iWbS3VuLBYnAVoI2O">
      <Paragraph id="48YmhhUndkS6ijT2PyfSLI">
        临时占位
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="1" id="SGGLg154qkO0ZiiKBRbhEq">
  待完善提示
</Heading>

<Callout blockColor="light_green" borderColor="green" icon="🧩" id="SMb0afiLPDFVvkckV1GGAf">
  <Paragraph id="o34mWupK7twHxipvMYPWPz">
    拿到正式服务端配置与实机素材后，需要补充：真实技能与物品数量、Boss / 地牢 / 任务名称、基础配置截图与游戏内画面截图、服务器配置与承载量、价格与授权条款、联系方式与预约入口。
  </Paragraph>
</Callout>
