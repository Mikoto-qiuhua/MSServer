---
cover: >-
  KlCYcLj1CTUoMfAU8LleBxXuRBzFIfiCxEnFDzfK2RxcW4l27N7n7a1YfhwaLSalssDsxlEptOAUf98dZ6b3jV7dAdAP6SqXWqX5xgCT2++Ur6WTR1gc8JG5Bw+mBc6Z/ROzkvMnvhmifdV29tMESujh2JdPuhhsWsFBtSuRWI58D7VLrWsGhSvT1NrOELzrOUCzyzxqf11RaGOW9kN+3b4kEB3bWtIZiZe33rOyUaloSaY6e+RsuQEHI1Nk5i2KGJA2wg=
icon: 🧩
title: MSServer 完整功能清单｜可交付能力全景
---

<Callout blockColor="light_blue" borderColor="blue" icon="📌" id="H3MsKvUfYPUJSL6dWfYQeD">
  <Paragraph id="XfZEWebcklxBrldxfXyr9k">
    本文档是「MSServer 三件套」中的第 2 份，用于逐项列出服务端当前已具备的能力边界。口径说明：当前项目处于开发阶段，本清单以代码实现为依据整理。售卖形态仅为基础服务端源码（框架 + 示例配置 + 开发文档），不包含成品玩法内容（职业、数值、地图、任务链、UI 模板等）；这些内容需购买方自行制作与配置。清单中标有「待配置补充」的条目，表示引擎能力已具备、但成品内容需买方补齐。
  </Paragraph>
</Callout>

<Heading level="2" id="CpNEBA97naTe9S7r5Csrgz">
  能力总览
</Heading>

<Paragraph id="9QNsVvtCmb4PTuDkAxA4Kb">
  下表按业务域说明模块定位与当前状态。<Mark color="green">已实现</Mark> 表示核心代码与注册流程可运行；<Mark color="orange">待配置</Mark> 表示引擎就绪但缺少成品内容。
</Paragraph>

<Table readonly id="0FaGBcgFdmlrFHs3bqaroB">
  <TableRow id="glVO8TrfYVvQcnRCg27iGH">
    <TableCell id="XVPUvHry1RNqEWN0jyLSeZ">
      <Paragraph id="ixRyujsHqVOX6CP6kloL4b">
        **业务域**
      </Paragraph>
    </TableCell>

    <TableCell id="j4TMGV8cmTsqVc7h7ziqwW">
      <Paragraph id="wKoCdTI6DOyGPLLdMoB1y2">
        **模块**
      </Paragraph>
    </TableCell>

    <TableCell id="cFodiFNM7tckf4zMJlD4HA">
      <Paragraph id="tSe8ebOyYIfVUJ1Os7yUq2">
        **核心能力**
      </Paragraph>
    </TableCell>

    <TableCell id="hWYkRw3FftGrgzN7YIGFas">
      <Paragraph id="iHhYJHUkZ0BkpVZ2Ft3z2t">
        **状态**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="eGUKyS518MrwRWr0TBUCju">
    <TableCell id="rlaisxixLumljgvcCbnP8I">
      <Paragraph id="O0U7MkmaQUAylNniPcoFEa">
        技能
      </Paragraph>
    </TableCell>

    <TableCell id="K2webgyMcTHQ7vJvv4UjZz">
      <Paragraph id="FzawSUt3WXkaK5zmZSM1cT">
        skill
      </Paragraph>
    </TableCell>

    <TableCell id="vwbO43SftrwfIaNAlBgMqV">
      <Paragraph id="Wr6O934dwixNjbIwjb3yNJ">
        单行 DSL 技能组、释放调度、回调、怪物技能绑定
      </Paragraph>
    </TableCell>

    <TableCell id="LrFERRPbkl5RnWQAlOOjp2">
      <Paragraph id="9nDxHwcfTxhUX1Q5RwZkVO">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="R7gF1J3iEjt5tJetoWjW3r">
    <TableCell id="m9Cz5TgtnGFIU47sNZLLFZ">
      <Paragraph id="tiwea7QyppXKu7L7Zg2M6Y">
        物品
      </Paragraph>
    </TableCell>

    <TableCell id="bOjegvcfGBshsXODYQoGIX">
      <Paragraph id="rC7bFGWRzwBddUfEercKtW">
        itemlib
      </Paragraph>
    </TableCell>

    <TableCell id="hM26X8EIu2s9mVs39pGuHt">
      <Paragraph id="LSe3S4xXFcgWKHy1uBOdpS">
        节点化词条生成、随机、重铸、NBT、UI 分组、指令集
      </Paragraph>
    </TableCell>

    <TableCell id="LyCpeEA4p3W4ExDBmoUNrM">
      <Paragraph id="f3YYVjgwUMwLrO80pQQI31">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="mXZPyteSuyOB9aIXFT8jzV">
    <TableCell id="98GpsiECOaloJzGjUtqgTW">
      <Paragraph id="1Z0c07jnsH0NlvZwiWm1Kq">
        战斗 / 属性
      </Paragraph>
    </TableCell>

    <TableCell id="H3TBfIzagbAMqNOOZgqQUV">
      <Paragraph id="KUZpBTEnK9x3qmG2HFvBEv">
        combat / attribute / buff
      </Paragraph>
    </TableCell>

    <TableCell id="Ioof7clLJnYnk6QjUjnTHQ">
      <Paragraph id="IdKY9weFb6gw9zYG7kGxb5">
        伤害结算、属性映射公式、Buff 与光环
      </Paragraph>
    </TableCell>

    <TableCell id="oRE8dBrvBuy0IMdRerSREF">
      <Paragraph id="H0EUUv7iAGCBUcesVQ9o8M">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="wdb4LXMAkawceDUFlwNYOY">
    <TableCell id="Oar0K1HnX13AoH3FI13Je6">
      <Paragraph id="KCBq1GkuHWiHVuLYKxRJBh">
        附魔
      </Paragraph>
    </TableCell>

    <TableCell id="UuGXVclz9MU0lxesIDIslW">
      <Paragraph id="KgV8XFUv9lqBNg5XrEf9vQ">
        enchantment
      </Paragraph>
    </TableCell>

    <TableCell id="ggjgjVcDSCisjRehnTqNCO">
      <Paragraph id="ujNJOS3n9CN1K2Ka8fjF8Q">
        自定义附魔注册、冲突校验、实体附魔 NBT 持久化
      </Paragraph>
    </TableCell>

    <TableCell id="CGBzFiVprsWKK9PzrjEdAO">
      <Paragraph id="4EjUxybtvxlQcPUR0GoljV">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="TSgy8bRJMnTSeQh7QM0y8N">
    <TableCell id="WF6ae6LGOYs0bhjPcv3wJV">
      <Paragraph id="dRCCXRXQnKrPjiHWjq7Raj">
        副本
      </Paragraph>
    </TableCell>

    <TableCell id="kS5f3SsQMACCA6pmU7NWXz">
      <Paragraph id="fGeXMuBEGJZirghhBy0GuM">
        dungeon
      </Paragraph>
    </TableCell>

    <TableCell id="0iRtLgPCaHosR8DnUbAOrD">
      <Paragraph id="YzrIe0oTxGSjRgXoU7jXrp">
        副本记录、队伍投票、分层 UI、消息模板
      </Paragraph>
    </TableCell>

    <TableCell id="eVAeSX8D7t5PImgtpDLuPZ">
      <Paragraph id="92OAKrgN8qC5m2v8yFnGwg">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="R0QS1VHUps33B59r2jry79">
    <TableCell id="fY85scChxK6KarsXD5fsV9">
      <Paragraph id="hWfma6LRVRTBmNDxYOg8fH">
        队伍
      </Paragraph>
    </TableCell>

    <TableCell id="l8Mb1dZAmKABNmKYe5y2R4">
      <Paragraph id="dxiLc4sRRQdH3bogjnHIG9">
        party
      </Paragraph>
    </TableCell>

    <TableCell id="yIsH2dWhu8rZTea7Z9utKe">
      <Paragraph id="U0BLVBqPFUfrGr9QrHJT08">
        组队人数上限、邀请冷却、附近扫描、队伍 HUD
      </Paragraph>
    </TableCell>

    <TableCell id="7OZtnSqeGtwJBlfXlDXrCj">
      <Paragraph id="EMU6f8bZGiWceURvaIH6ur">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="NRTFzv7jAdfKXW8JNc8XDf">
    <TableCell id="0WWcn6hQgkQCa3GY6anQhY">
      <Paragraph id="lIOzkAQpQ43MR14pQao46Z">
        任务
      </Paragraph>
    </TableCell>

    <TableCell id="VQ1p4amPFaSd27Cuaz5l3N">
      <Paragraph id="itVFGzDRuhMXiBrSU7mgwh">
        quest
      </Paragraph>
    </TableCell>

    <TableCell id="L1Q0rPlvAXm8rGkeEJjJ4u">
      <Paragraph id="ZqCCA6PfiGTQHsDtvOkt5C">
        任务数据与进度管理
      </Paragraph>
    </TableCell>

    <TableCell id="CCRCFpUF6X00OGnug4kMbr">
      <Paragraph id="rtrQ6SAZGPg38hxWb4MkWz">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="H5JjVe3Kle7T3jAlmbrvN1">
    <TableCell id="5DceU7NvkLMc9YaQx2Q8wn">
      <Paragraph id="AKae6T81hPSrK010pagNk6">
        对话
      </Paragraph>
    </TableCell>

    <TableCell id="jvYCfQhMKvewCKzENy2aZM">
      <Paragraph id="BGlP7XK2Wl97mc0mftsdIm">
        conversation
      </Paragraph>
    </TableCell>

    <TableCell id="pdgBwvYXzPHvH7V3nYRkAo">
      <Paragraph id="cF2b5gogMNwW6Q26FHIGQX">
        对话主题、起始节点、分支会话、对话主界面
      </Paragraph>
    </TableCell>

    <TableCell id="sNd73lPnbl2GkEFlRYUkA3">
      <Paragraph id="OtINlA8rEseMkl16j5IF1h">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="PuEZLFk7HiErav9PaPNAgP">
    <TableCell id="H6ypo71nf9VtqcWzhveWHw">
      <Paragraph id="MPPQ220k5YXNZP48piMfX2">
        仓库
      </Paragraph>
    </TableCell>

    <TableCell id="qzB1UpxiAmhJQssgzoexoC">
      <Paragraph id="QffbA1lMhnnHZorgF2V0QB">
        itemspace
      </Paragraph>
    </TableCell>

    <TableCell id="redakXFbSgMpQTXYKmLQTh">
      <Paragraph id="tCsxpR5b6O67Hehp4sepyB">
        多实例物品空间、槽位增删、持久化
      </Paragraph>
    </TableCell>

    <TableCell id="G7cdzGAFVich2XX1FsHuLB">
      <Paragraph id="BTDiQhUlP5MlstU9u1kuVm">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="YIx96GgkiIycMoqPc7CFSq">
    <TableCell id="LWsYPJli2N3ZB1N08QAqSu">
      <Paragraph id="5azeA0BN5RyLgt8l19cOZv">
        怪物 / 世界
      </Paragraph>
    </TableCell>

    <TableCell id="CI3oj3q47g3BhpzDqxUsDN">
      <Paragraph id="eQIHGMflthJjNWkzN2Ar4k">
        monster / world
      </Paragraph>
    </TableCell>

    <TableCell id="nqzLf1kcrPrPUiHY1tPg1M">
      <Paragraph id="HJspUPc1QRy6Y8AjruGcN1">
        怪物管理与场景世界管理
      </Paragraph>
    </TableCell>

    <TableCell id="WEGPZQ1ZX3dQkioxOcEi8Q">
      <Paragraph id="8ztdioIyUt73GllYMhDaJD">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="LHfl5Fl7jfj7hUzD0TuceF">
    <TableCell id="gNAnx47n5bVPZ1RVM55wMV">
      <Paragraph id="HK8moiVlFm7SfMdpP3p7Hx">
        家具
      </Paragraph>
    </TableCell>

    <TableCell id="rCWyBxdKPLcZKJGZyV7rNU">
      <Paragraph id="PLTBaH4X2J2f3k7XiQdUZZ">
        furniture
      </Paragraph>
    </TableCell>

    <TableCell id="UPPNXerrLWeaPB0338VxVO">
      <Paragraph id="670H0rTpQShrmDIVDURuvy">
        家具摆放、动作脚本、交互
      </Paragraph>
    </TableCell>

    <TableCell id="1QEL3nbCMHC4iq7DRAhpG8">
      <Paragraph id="4ynqW2MbCWCLylsqf99S4T">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="sCestnbPIPWba7do8wSceB">
    <TableCell id="k6ErhW7cnVKoHa61eIwvB0">
      <Paragraph id="cCrwRCQe7dCMbmOjM75OaF">
        表现层
      </Paragraph>
    </TableCell>

    <TableCell id="XCHEhM10kROS2Sxac6LOcn">
      <Paragraph id="8WzP7rXkhSMyTl369S0TzS">
        arcartx
      </Paragraph>
    </TableCell>

    <TableCell id="fHzcYtP9XCd6y6LJxVefbp">
      <Paragraph id="o660Yfz3b1Zw9XDJauUQCQ">
        模型、UI、动作控制器、特效、音效、网络协议
      </Paragraph>
    </TableCell>

    <TableCell id="JLSRuktNsLbkfmHPjuD2YC">
      <Paragraph id="4T2sUrbCPDbBqV8I7rXlrA">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Q99HqeDMCK0fanWzpyZFf6">
    <TableCell id="xalhshGKEbJnGh4EFn0F9H">
      <Paragraph id="wUs52xxmJVqbueuImRFDoF">
        数据底座
      </Paragraph>
    </TableCell>

    <TableCell id="IalLRaGva3s0efYd4G9NBQ">
      <Paragraph id="PSCRKLnWSiz4vg3fSMgHlR">
        database / login / player / placeholder
      </Paragraph>
    </TableCell>

    <TableCell id="13RpR37qKEOF1bmR1rb7Ib">
      <Paragraph id="ZKzCsW5Hp0k0IdTVw18Fbj">
        MySQL / SQLite、Redis 缓存、数据模块、登录与变量
      </Paragraph>
    </TableCell>

    <TableCell id="zviicWQzf7oGObcULkcxjT">
      <Paragraph id="YI85YadnCjEPog88M7uiHy">
        <Mark color="green">已实现</Mark>
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Divider id="3jSizkH7lcjupHaJdT5lzZ" />

<Heading level="2" id="n2owEOXXeYIMN909qMqabZ">
  一、技能系统
</Heading>

<Paragraph id="S1vLv2JEsKM9CBL3mXelbf">
  技能是本服务端最核心的差异化能力：所有技能都用 **单行 DSL** 描述，策划可直接在配置里写技能，不需要为每个技能单独写 Java 类。
</Paragraph>

<Paragraph id="xRP2sNfnUhiv6oJzl9lzdP">
  单行语法形如：机制名\{参数} @选择器 ?条件，多个机制用空格串行执行，支持 **delay / repeat / repeat\_i / chance** 四种调度规则，并可通过 **onStart / onEnd / onTick / onHitEntity / onHitBlock** 回调组合出多段技能。
</Paragraph>

<Heading level="3" id="uqln6PWTeiHxMZqZ0l4DmB">
  参考 MythicMobs，并做了针对性改进
</Heading>

<Paragraph id="aHXEjL2PAIBk8BhLcgDGXP">
  技能配置沿用 MythicMobs 的使用习惯：以 YAML 描述技能，按「技能组 → 机制 → 目标选择器 → 条件 → 触发器」组织内容。在此之上，本项目把配置收敛为单行 DSL，并让技能直接与属性、Buff、光环、物品与脚本体系打通，减少跨插件桥接。
</Paragraph>

<Table readonly id="UDEXbmn5TdYmgSbLoRzVVP">
  <TableRow id="3AReli7yDNaMu55FaJUgEU">
    <TableCell id="st7MRqgJbtvt9XBwq6fTPI">
      <Paragraph id="zTzVqcnOOkyXw0HOJ2e8dH">
        **能力维度**
      </Paragraph>
    </TableCell>

    <TableCell id="L5qJA0W6cAl3zHecED6dpU">
      <Paragraph id="Rso3bXbpvPyQtMaN579UNu">
        **MythicMobs 常见做法**
      </Paragraph>
    </TableCell>

    <TableCell id="IOyF5gm0GgEgQTRv6Yh9D3">
      <Paragraph id="VVpF57pzFuGeH27YV7Elvl">
        **MSServer 的处理**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="I75zzGdAmiilo6yz9ZwFLq">
    <TableCell id="5oIU5Qo8SUnLyalETkggoB">
      <Paragraph id="kx557cEjHL5chfC7PEEwro">
        配置形态
      </Paragraph>
    </TableCell>

    <TableCell id="wegazXzAlzq6ozU6GqcPCF">
      <Paragraph id="h1RhNC3JU69AzPID5zqBAh">
        技能条目下嵌套 Mechanics / Targeters / Conditions 多层结构
      </Paragraph>
    </TableCell>

    <TableCell id="9cXL4qawHNeeSXu1J2k7OF">
      <Paragraph id="BxYfSLTEuZlVHzCR5Bbx0p">
        单行 DSL：机制\{参数} @选择器 ?条件，一行表达一个完整动作链
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4X2l5gRq8xGErCbx2XWjLt">
    <TableCell id="oul9pgQc6YvTeR6Ph38M4T">
      <Paragraph id="hqc4V7r78yVWJ27IwdHIp9">
        机制与目标
      </Paragraph>
    </TableCell>

    <TableCell id="WPHtkoJGVc9aJx5y0sekkY">
      <Paragraph id="KPZBp98KWMLrIMcVwT4Ini">
        依赖插件内置机制与目标器，扩展通常需写 Java
      </Paragraph>
    </TableCell>

    <TableCell id="2tQpQFWzJe4Go8QaKqYR2i">
      <Paragraph id="s2TzWtWJJF3bICGGoRGXyJ">
        34 类机制、19 类选择器、11 类条件内置于服务端，扩展直接进源码
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="yf9e9sM7tCntklio5yYTaR">
    <TableCell id="QnXSd9N0y5qWP3ZRAajbE3">
      <Paragraph id="1BoYTOczGgBnhAc2UMQyJ1">
        触发方式
      </Paragraph>
    </TableCell>

    <TableCell id="w0HpEZSTPAQIylfWByK6Zl">
      <Paragraph id="vOZB62TAcNxH8fJ1I5TA1X">
        通过 Trigger 绑定技能
      </Paragraph>
    </TableCell>

    <TableCell id="d8Rev1TuDiRrnGJqd55MWU">
      <Paragraph id="MxDP0w27re4unMpcz3m3yC">
        6 种实体触发时机，怪物可直接用「技能 DSL\~触发器名」绑定
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="LjAegbhtLB8qCdF7JOkAc0">
    <TableCell id="j5nEb5KhecUKRGbfxyo055">
      <Paragraph id="BZRNxwaf7QEK9CQYr6QHsG">
        调度与回调
      </Paragraph>
    </TableCell>

    <TableCell id="jyNrlHEr2hHf6plUynaTIF">
      <Paragraph id="fxQLmycQTtTwZKT7lbJcxU">
        以 delay / repeat 等技能组件组合
      </Paragraph>
    </TableCell>

    <TableCell id="nCbABVGMuIlgX8AP9ZCCaH">
      <Paragraph id="oI79nPtIVitW8mftfVW47h">
        内建 delay / repeat / repeat\_i / chance，配合 onStart / onEnd / onTick / onHitEntity / onHitBlock 回调
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="WbvMHlZzSkiaHlF0oQMh10">
    <TableCell id="jJoB1Tn1mxNcpRHBJce8sH">
      <Paragraph id="t9KDLnwvb8HiHoT3rRH5Ps">
        属性联动
      </Paragraph>
    </TableCell>

    <TableCell id="VUQ4AwjwPUKlEFVFN7Bfcf">
      <Paragraph id="WLadBT7AL9wD1RgPNatj3A">
        通过外部属性插件或占位符对接
      </Paragraph>
    </TableCell>

    <TableCell id="NrDLvZhu5UyyLdH9UjVvfV">
      <Paragraph id="zxhB9SxxpbIbutabWVcxkL">
        attributeBuff / aura / auraremove 为原生机制，直接修改本服属性与光环
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="t5Kf4uig6XylrxkrvRoLhF">
    <TableCell id="mhEae7CcfXje9n8rzEdQir">
      <Paragraph id="asZhBK1oRwp3G3GRWYrsZF">
        脚本扩展
      </Paragraph>
    </TableCell>

    <TableCell id="pmdGsomuM3zwt4IOVsSKrK">
      <Paragraph id="BihW03HGll5w1Qu7k62lcb">
        通过外部脚本扩展或自定义机制
      </Paragraph>
    </TableCell>

    <TableCell id="OawAfl7RWJPeZVF9SWMckU">
      <Paragraph id="G3q7H5epnQmaA4nj7mWUJM">
        GraalJS 共享引擎，战斗、附魔、地牢、家具动作可写脚本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="7KunSGVbH3OT8QlDvT0SMP">
    <TableCell id="rx4Ff3pcxDL4f52OTtX0YP">
      <Paragraph id="jDLVTn7qQnBTunfnDMMCZK">
        物品联动
      </Paragraph>
    </TableCell>

    <TableCell id="r3VWP4R0NNfsRcacFXx5L7">
      <Paragraph id="aM9GzwrKlF2HyHC15w2DJ6">
        需物品插件配合
      </Paragraph>
    </TableCell>

    <TableCell id="zU32xDGk1TcSxqNhL1Pkog">
      <Paragraph id="jo0SK0lGYLUATHDSyqvUiC">
        itemLib 物品可直接挂载 skill 组件，技能与词条同源
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_blue" borderColor="blue" icon="🧠" id="rCUMDOh2tSWs5ElGEVEnyJ">
  <Paragraph id="r1D9x9D3COf36Ic8GZeVFr">
    定位说明：不是复刻 MythicMobs 的全部机制规模，而是保留其配置思路，并针对本项目的战斗、属性、物品与表现层做收敛与增强；具体能力数量以 1.2 至 1.4 节为准。
  </Paragraph>
</Callout>

<Image src="https://docimg9.docs.qq.com/image/ELVIgSInT825BcAGpa70UQ.jpeg?w=320&h=180" width={320} height={180} alt="技能配置截图位（临时占位）" id="0N9i5ooAyPsVv8lVreph9Z" />

<Callout blockColor="light_yellow" borderColor="yellow" icon="🖼️" id="1msJQmuvQ9UlLBAKUJAd45">
  <Paragraph id="Z2JCgYT9JI7Syi3Uar60AO">
    图片位 1｜技能配置截图。建议内容：一行完整的技能 DSL 与参数说明，必要时附技能组 YAML 片段；等宽字体、深色主题、文字清晰可读。不需要示意图或渲染图。当前为临时占位图，正式发布前替换。
  </Paragraph>
</Callout>

<Heading level="3" id="Hg5uTSBFJuzR4ZkpsLqqmT">
  1.1 技能组字段
</Heading>

<BulletedList id="oB9ubHOAaa3SXUshqwoHPo">
  **Cooldown**：技能组冷却
  **GlobalCooldown**：全局公共冷却
  **Magic**：技能所属魔法体系 / 资源消耗口径
  **Conditions**：释放者条件
  **TargetConditions**：目标条件
  **TriggerConditions**：触发条件
  **Skills**：技能行列表
  **Fail / Cancel**：失败与中断时的兜底技能
</BulletedList>

<Heading level="3" id="9EFkkMsx7OBwGIrT2T2qs1">
  1.2 机制一览（34 类）
</Heading>

<Table readonly id="lxF8HbERFihjsXP7Pcoba9">
  <TableRow id="I0cgycdY2GfzxdfyIem2vj">
    <TableCell id="f8EAcCvovVkfMoBWjFRMDx">
      <Paragraph id="GYLvMAaxdVtXPAQKNr6A0b">
        **分类**
      </Paragraph>
    </TableCell>

    <TableCell id="rNKG3yxjEQi8tFEhcPNh3o">
      <Paragraph id="jMxsZGoIJpuImv18kOXax9">
        **机制**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="neHk340XewnPio8AZVToys">
    <TableCell id="7C3FdhjdULBr7yCoBGg7yR">
      <Paragraph id="UDTTVm7MxhznnLzav504BM">
        时间与流程
      </Paragraph>
    </TableCell>

    <TableCell id="GRQUZmcZJRjKAEfOqUE8QC">
      <Paragraph id="i5t1gIJu9KGK2XlIo7PoCG">
        delay、gcd、cancelevent、stun、state、look
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="aSR2ZCYNIFWUPcRL5HGF7D">
    <TableCell id="LsWU3ObAz6GgkLfELbpysS">
      <Paragraph id="0h7XQzwbHXRPEXAuHNJXXJ">
        伤害与位移
      </Paragraph>
    </TableCell>

    <TableCell id="jyBnUTeKHNp5vkwMDOe4Oj">
      <Paragraph id="ZvOfRAw8hc5RjtJWlEdCzn">
        damage、damagesnapshot、knockback、lunge、teleport、projectile、totem
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="YpqPqLQzswTFkrZeSQn8qw">
    <TableCell id="4shQVC4S1fmPdmX7uI0u8V">
      <Paragraph id="diWhpYbXnMPUBWBX5u2wWJ">
        视觉表现
      </Paragraph>
    </TableCell>

    <TableCell id="pjEVUVetALQouQ7Bn9PvRB">
      <Paragraph id="nJ4NhVYNr1E8BQFGPY6eLA">
        animation、ModelEffect、HideBone、particles、particleline、particlering、particleorbital、particlesphere、BedrockParticle、hammerEffect
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="KxSjxClrjTPPy9Szz9NelN">
    <TableCell id="US5pu14Hk5NtSLdGU75Q7p">
      <Paragraph id="A6SrAQorPXkHdqktAncFAd">
        信息反馈
      </Paragraph>
    </TableCell>

    <TableCell id="mB88ojqFqvjfQSlbyUrhzQ">
      <Paragraph id="Ew0dAx5nyzyFe05tG8NhFm">
        message、topmessage、actionbarmessage、sound
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="lb4Zjt9YIqFgF6DsYeuq75">
    <TableCell id="7h16PrZnFxxOroHMSnULr4">
      <Paragraph id="LB19UWx86zhV4xUvTHlczU">
        逻辑编排
      </Paragraph>
    </TableCell>

    <TableCell id="ArGpxhfbRcBGEiuMAic6WZ">
      <Paragraph id="o6tdh2sKzrG3AlpScXfKhj">
        setVar、skill、randomskill
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="A8ipEjv4wnJxVWzTcdH3fz">
    <TableCell id="tXzEmbbAQQQTw8iiZAGbU7">
      <Paragraph id="VcBdnbdEpRb9bqWkUEYheS">
        增益控制
      </Paragraph>
    </TableCell>

    <TableCell id="PKOKHYNv5Qlbc65Y6TqzdZ">
      <Paragraph id="obsZpfz6OINb0m1Zmi1KbT">
        attributeBuff、attributeBuffRemove、aura、auraremove
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="3" id="dGLTESE4JiBHbwdmWWcqr7">
  1.3 目标选择器（19 类）
</Heading>

<Table readonly id="I8nTkMJZJY9n9VK9JYwUBG">
  <TableRow id="KHqwmDDvuVOrkranCpOcd4">
    <TableCell id="WbFxfNegjGNle0ntihGRtF">
      <Paragraph id="8oJERNhlJbmt0FnXD1RH44">
        **类别**
      </Paragraph>
    </TableCell>

    <TableCell id="LUL9P9I0LwfV6zAFh17UB7">
      <Paragraph id="evVq27KwxE4wryV5chYXM3">
        **选择器**
      </Paragraph>
    </TableCell>

    <TableCell id="QuvO4Eck3q6ncwDCkFjcJL">
      <Paragraph id="PKPsYC8KgN1VnJd5YLkT6o">
        **用途**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="qVeWxY4uCaS6eRBjPfLaay">
    <TableCell id="gtDlF0Hmd1hvCpndORmVwk">
      <Paragraph id="mX0ukaaJ7MxDpVleTc0kb3">
        实体
      </Paragraph>
    </TableCell>

    <TableCell id="lsANGY7WJ74Q6ug2qRKfQ7">
      <Paragraph id="7uvUWm8tHlSNgE6lFPOJzf">
        caster、selfTarget、target、trigger
      </Paragraph>
    </TableCell>

    <TableCell id="SGGryuhvUKhKxLTA2INU1e">
      <Paragraph id="eGBJ7m8wtzZ5dNAjfJ7xfa">
        施法者、自身、当前目标、触发器来源
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="BbPQqqj9TwqMTR5Xx0kPGw">
    <TableCell id="WvYetMlySJ0uCxTvRUeBUs">
      <Paragraph id="NyGscZnFCWVdTWqSyw51rb">
        区域
      </Paragraph>
    </TableCell>

    <TableCell id="3p8ilSCkjS9r1QtrzfgnqO">
      <Paragraph id="cExVeSCpKKYnc0bSzVJK4f">
        world、server、eir、eirr、eic、eil、eno、erno
      </Paragraph>
    </TableCell>

    <TableCell id="tk8bkR570TGIbL2wq25CCJ">
      <Paragraph id="UoGSdDwEcIdueux59Oet30">
        全服 / 全场景 / 球形 / 圆柱 / 锥形 / 线性 / 最近 / 随机最近
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="P2bF7t65MgNcjRz4udBTMd">
    <TableCell id="LVnORyZI7cPPUjAXETSfPX">
      <Paragraph id="nKd2JJekn27FntOsnpzYUK">
        坐标
      </Paragraph>
    </TableCell>

    <TableCell id="QInVK0IeKzmxy0lW3Tk3pz">
      <Paragraph id="gztD8R6k39SpIEgC3Uhftw">
        casterPos、eyePos、targetPos、triggerPos、origin
      </Paragraph>
    </TableCell>

    <TableCell id="AuphqdI0KtwE6MelMbrxUM">
      <Paragraph id="Za31P4SlAeY8ILUJt8I4zF">
        施法点、视线点、目标点、触发点、技能原点
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="x75BjrfyLujRR7LMoi9gkj">
    <TableCell id="Ol0cNTzGVblR5zXFQKuJ9O">
      <Paragraph id="5bh7Teth9zJDfzPuxeH4aI">
        方向
      </Paragraph>
    </TableCell>

    <TableCell id="XijBYpQVwt4roUhp0pA8qO">
      <Paragraph id="hj4pkVDZjtyUHAWaV66spH">
        forward、move
      </Paragraph>
    </TableCell>

    <TableCell id="8H7ngQpL0T6UUvCohIl0s0">
      <Paragraph id="UJ4n4X0XY5XxXapGNbjObk">
        朝向点、位移点
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>
