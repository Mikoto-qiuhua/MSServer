---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: 次世代 RPG 服务端核心｜产品预告
---

<Heading level="2" id="Nk4r3aroB3epn5Furp8llx">
  五、副本、队伍与任务
</Heading>

<Table readonly id="pjpSbTnMciRhhXxWP0niok">
  <TableRow id="hIPbSP5EoGiW58m5ffghG6">
    <TableCell id="1rGfwkoQGnPyDwtgbgq0R8">
      <Paragraph id="qFV5dakaP3EfNBQJMEryrw">
        **系统**
      </Paragraph>
    </TableCell>

    <TableCell id="DqXitSTplnFn92hMPT1tBJ">
      <Paragraph id="6qWove8KCxQ1ZloYuSGiEn">
        **已实现能力**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="1ipflleliAqWmnGlYLviri">
    <TableCell id="H9DSnvQptSOiUIJ9wArt17">
      <Paragraph id="gFaAX6z9HEwViZ5mLGskJj">
        副本
      </Paragraph>
    </TableCell>

    <TableCell id="QT6xM11DHmtoZEHPC88vbT">
      <Paragraph id="0YPq2o3udROPZK6hHik2Es">
        副本记录容量、分层界面展示、队伍投票（30 秒确认、10 秒冷却）、全套消息模板
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="GN5P9Gk1KHxifeyfaVUiuC">
    <TableCell id="LXEiiZLjFhDDCXkA5EzcQh">
      <Paragraph id="1zuFTF4tUuIDRoFHRAfWKq">
        队伍
      </Paragraph>
    </TableCell>

    <TableCell id="P11A9XhWzUDivABkn4E1KB">
      <Paragraph id="ipVHBbGYBEgzuiFpGtfLjm">
        队伍上限 4 人、邀请 10 秒有效、邀请冷却 60 秒、附近 64 格扫描、队伍主 HUD
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="NbfYllTq15wb2ekuksuLOW">
    <TableCell id="ylbCn98dRrzknbrUl6hP0W">
      <Paragraph id="eIsmS1Yhs7eQoMhrYH0fgN">
        任务
      </Paragraph>
    </TableCell>

    <TableCell id="frzYabXKmD80miTvwNs8qo">
      <Paragraph id="toBUPj7iatnjqQTNV5YZyH">
        任务数据与进度管理，可作为主线 / 支线 / 日常的承载层
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="dUpTWIkCsaleGpToHdGblw">
    <TableCell id="fX5JLOMh2vMbXuYl5UYyLE">
      <Paragraph id="MDHIXbhZMjxMrNYSihCC6J">
        对话
      </Paragraph>
    </TableCell>

    <TableCell id="99e295wyVZDasCNjs6ezUL">
      <Paragraph id="JjGWDE0rhXZEnVb8XFJm51">
        对话主题配置、起始节点判定、分支会话推进、独立对话界面
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="OOszvPynfrs2LNl98WgEkA">
    <TableCell id="1mgD8YGGd8a8wPADDZlGVJ">
      <Paragraph id="uzbfXXYYEfbGHrwLaXfMRR">
        仓库
      </Paragraph>
    </TableCell>

    <TableCell id="5L9B4fv580h1F0BAg89xn9">
      <Paragraph id="y2tjDMM1LQb4HS9jgCCWeF">
        多实例物品空间、按槽位存取、存取事件可拦截、独立数据持久化
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="zJVFy3yCnwg5WRMEzYbGXo">
    <TableCell id="exQIyTP1OxQZMqPdsGNbUU">
      <Paragraph id="z0axvPqNyvCQFM1ahwCatj">
        家具
      </Paragraph>
    </TableCell>

    <TableCell id="6Ax5ym37NwTnAihlqcCJjc">
      <Paragraph id="NC5DuCAfQZb2qsDAKO5gWe">
        家具配置、摆放与交互、动作脚本绑定
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_purple" borderColor="purple" icon="🧭" id="FRD0tno1WWSftDvqthdEPD">
  <Paragraph id="xeqHqdl9gQC2FquwnuRzZu">
    待配置补充：副本流程、Boss 机制、任务链文本、对话树、队伍界面皮肤均依赖正式配置，当前仅确认结构与参数上限。
  </Paragraph>
</Callout>

<Divider id="YA2r56YJg1Js4cNAl0PGFn" />

<Heading level="2" id="gKnI3yFCpgXT7obwx5C2FM">
  六、表现层
</Heading>

<Paragraph id="W1jhtgG0Q1Ypip5dwdDnJk">
  表现层（ArcartX 子系统）作为独立子系统，负责模型、界面、动作控制器、特效、音效与网络协议，并与业务逻辑解耦；技能中的动作、模型特效、骨骼隐藏与粒子效果均通过它落地。
</Paragraph>

<Paragraph id="IABRuCEnYCk7obLTLJsdDz">
  该层与技能、物品、副本、队伍等系统共用同一套运行时，表现与玩法不需要跨插件对接；对应截图位见「实机画面速览」。
</Paragraph>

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

<Paragraph id="c99eomUAfXPEjLF1pc9Ij5">
  MSServer 没有构建在 Spigot / Paper / Bukkit 之上，而是直接以 Minestom 1.21.11 为底座。Minestom 不接管原版玩法逻辑，只提供协议、网络、世界、实体与调度等基础设施，玩法由项目自行实现。因此它没有插件接口的能力上限，也没有为兼容历史插件而保留的层层封装，更不存在 Bukkit API 与 NMS 之间的适配层。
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
      <Paragraph id="TY8gzUQhillrmN6SznICqu">
        基于 NMS 的服务端实现，Bukkit API 在上层封装
      </Paragraph>
    </TableCell>

    <TableCell id="Wdr2tYehIfumhxE7d1fzQl">
      <Paragraph id="o44biG9iiyRRUc7i2hbuUc">
        机制可按需改造，不受 Bukkit API 边界限制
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
      <Paragraph id="atMidy0CQjVP9iiLTA5209">
        支持按实例 / 区块分片调度，线程边界显式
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
      <Paragraph id="BKj9V1ZKhVGKDieANyfKoU">
        通过 Bukkit 插件 API，受已暴露接口限制
      </Paragraph>
    </TableCell>

    <TableCell id="WMMEftGkqlAcKQPR0v6izy">
      <Paragraph id="qLrs5xyke6pEQUcQ8vIKU1">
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
      <Paragraph id="kemGI6cFSMXMr8ARIlmsM9">
        项目以统一的生命周期管理、数据模块与日志约束质量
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
