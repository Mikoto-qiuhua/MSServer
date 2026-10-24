---
cover: >-
  KlCYcLj1CTUoMfAU8LleBxXuRBzFIfiCxEnFDzfK2RxcW4l27N7n7a1YfhwaLSalssDsxlEptOAUf98dZ6b3jV7dAdAP6SqXWqX5xgCT2++Ur6WTR1gc8JG5Bw+mBc6Z/ROzkvMnvhmifdV29tMESujh2JdPuhhsWsFBtSuRWI58D7VLrWsGhSvT1NrOELzrOUCzyzxqf11RaGOW9kN+3b4kEB3bWtIZiZe33rOyUaloSaY6e+RsuQEHI1Nk5i2KGJA2wg=
icon: 🧩
title: MSServer 完整功能清单｜可交付能力全景
---

<Heading level="3" id="HRJqoYfKh7idQaOliR1e8y">
  3.3 Buff 与光环
</Heading>

<Paragraph id="n8OWpX9hBtj5MT94dzpeti">
  Buff 通过 attributeBuff / attributeBuffRemove 修改属性，光环（aura）提供可查询、可移除的持续状态，并可作为技能条件 hasAura 的判定依据。
</Paragraph>

<Divider id="6W18EvrtXOJSqKMM9n0e0a" />

<Heading level="2" id="6N2CPAY7MfDBnI0vz6kIz9">
  四、附魔系统
</Heading>

<Paragraph id="XgpXIFjz8tfErS1CvcLmQW">
  附魔为自定义实现，支持注册附魔、给实体添加 / 移除 / 清空附魔、附魔冲突检查，并以 NBT 标签（ENCHANTMENT\_DATA）持久化到实体数据中，重登后仍可还原。
</Paragraph>

<Divider id="sIzkaVmfwebO0e8bowS4sN" />

<Heading level="2" id="TNwvlbcVW6t43kUybRvMWl">
  五、副本、队伍与任务
</Heading>

<Table readonly id="44kRFwxcTdArGyPQXrP2C6">
  <TableRow id="gGoEhJUEm4kbORX7bC6eAI">
    <TableCell id="6UjsskrLQtnK1HCSXlzcwK">
      <Paragraph id="FFVN8zZqHod5r9l34wa9D2">
        **系统**
      </Paragraph>
    </TableCell>

    <TableCell id="5PtLxXV5ZF9W9yOxJkQ505">
      <Paragraph id="36bCVN0VKptVVSwjckWLXg">
        **已实现能力**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="o0cFOMyKjNrJ0Xmw9SyFQ9">
    <TableCell id="9H55ueaY3uUfiEswvM6aW5">
      <Paragraph id="DoOVoVHZPOXdLjL0tjPYWa">
        副本
      </Paragraph>
    </TableCell>

    <TableCell id="4gGDjgGMcHu35L911X2DiA">
      <Paragraph id="sSGnjCCr0l6BfD5wgDRsJd">
        副本记录容量 20、UI 展示深度 6 层、队伍投票 30 秒（冷却 10 秒）、全套消息模板
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="MQGcMVrhDYxUVOKD8lQXI1">
    <TableCell id="kDMBrRGYGubQuPUsOGgmPT">
      <Paragraph id="Uu4UnMADAdSi5LGNGulwc5">
        队伍
      </Paragraph>
    </TableCell>

    <TableCell id="9wcUqtp7XYWeURuHxL3jN3">
      <Paragraph id="l5MxJhHVl5yea27iIpY4Qo">
        队伍上限 4 人、邀请 10 秒有效、邀请冷却 60 秒、附近扫描半径 64 格、队伍主 HUD
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="XxRxixYR77Vx4vYA1nScqP">
    <TableCell id="eAExA8FhQ0bmQio5iWJ4Mb">
      <Paragraph id="26lISv6xfGNlucwhbUaRXO">
        任务
      </Paragraph>
    </TableCell>

    <TableCell id="I89hGDF8tfpRxfxv4rKLYl">
      <Paragraph id="0QRLd3JZibisZXj8pfqQmk">
        任务数据与进度管理，可作为主线 / 支线 / 日常的承载层
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="VUIpQczdzFbq2plIFfBTrU">
    <TableCell id="iTNgqbfvCNwvvEbY7nRgfd">
      <Paragraph id="y5RpRDSXgapBtuxAcIYRnU">
        对话
      </Paragraph>
    </TableCell>

    <TableCell id="GCpJPGVl1jdFSrEMgeMCz8">
      <Paragraph id="Jz4d75KUmxWsCe94bTcybw">
        对话主题配置、起始节点判定、分支会话推进、独立对话主界面
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="vtVPtRb73vTo8cfgZplxKU">
    <TableCell id="X74dzmTNKPqPcWiD1NPU1g">
      <Paragraph id="id6eWOvLBSyTLHhiT7926C">
        仓库
      </Paragraph>
    </TableCell>

    <TableCell id="taYhLaw3t2lSfKeHt7Ira3">
      <Paragraph id="JOiF2bjzhuM940wyOrNBMJ">
        多实例物品空间、按槽位存取、放入 / 取出事件可拦截、独立数据模块持久化
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Nwij2GKCw2mg9uJsAceC5K">
    <TableCell id="LiqPP0zxu8HsgUbXJT1QCW">
      <Paragraph id="OTvxY5B8kuY8spDLIKSJQQ">
        家具
      </Paragraph>
    </TableCell>

    <TableCell id="LCGE47dnyUpaOtGTEkitI8">
      <Paragraph id="5gKnvVIhRYVlwgTr8Ta4f1">
        家具配置、摆放与交互、动作脚本绑定
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_purple" borderColor="purple" icon="🧭" id="QzRUGI2CpfQnTPMycPHeN0">
  <Paragraph id="oz8aJKilae3LsOLNgZxTTu">
    待配置补充：副本流程、Boss 机制、任务链文本、NPC 对话树、队伍界面皮肤均依赖正式配置，当前仅确认结构与参数上限。
  </Paragraph>
</Callout>

<Divider id="qMXzPNtR8Vl6HKaWRO62T3" />

<Heading level="2" id="P3wlMEIL4jBmsYEECAKLKm">
  六、表现层（ArcartX）
</Heading>

<Paragraph id="LWfLcGNCYVf9Mcs4I0n2XX">
  ArcartX 作为独立子系统，负责模型、UI、动作控制器、特效、音效与网络协议，与普通业务模块解耦。技能中的 animation、ModelEffect、HideBone 与各类粒子机制都通过它落地。
</Paragraph>

<Image src="https://docimg9.docs.qq.com/image/ELVIgSInT825BcAGpa70UQ.jpeg?w=320&h=180" width={320} height={180} alt="游戏内技能画面截图位（临时占位）" id="Jtuue4LFfuutbK2VoBLirz" />

<Callout blockColor="light_yellow" borderColor="yellow" icon="🖼️" id="P9z5sX7rfINhX6zk4fwokv">
  <Paragraph id="7hvNQXUtGXG2X4aL5TCd3y">
    图片位 2｜游戏内技能画面。建议内容：技能释放、命中、粒子扩散与 Boss 大招四个时刻的原始游戏截图，保留 HUD。不需要渲染图、概念图或视频。当前为临时占位图，正式发布前替换。
  </Paragraph>
</Callout>

<Divider id="GCfozqXlEd7wmt6AZ2G4q2" />

<Heading level="2" id="O9b5d0Pv55diEVfDEgX8KK">
  七、技术底座与运营能力
</Heading>

<Table readonly id="v7dlyh1CyKJoe6Y6NgUD4L">
  <TableRow id="fL97mHmeJFV88OwJ9PCJlJ">
    <TableCell id="E2b4r5P0FbjKx938mGwaT4">
      <Paragraph id="vVX57FM6Gh2QZl1PW7utTM">
        **层面**
      </Paragraph>
    </TableCell>

    <TableCell id="4INsTeGcgspQUPor31NWjd">
      <Paragraph id="Y3Jl0xrEBvGpSaomb5sjEe">
        **方案**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Hwwd2vUpMAnPHm7DfgUeRw">
    <TableCell id="QeN2DuLT06qRkq6d4PQuOx">
      <Paragraph id="OtiW1DI2Lz5gaH6BxNvuqc">
        服务端内核
      </Paragraph>
    </TableCell>

    <TableCell id="QpHb95lA0pJZfPVN7Cs4GQ">
      <Paragraph id="4azHw1WXXngl4lDGsGfmrT">
        Minestom 1.21.11，Java 服务端，Gradle Kotlin DSL 构建，ShadowJar 单包输出
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Lt3jWgcpj88MTBcZyM8w87">
    <TableCell id="EiS0AQ2HgCCH8VM76JPedB">
      <Paragraph id="ZvQrajAZXx9H1thIjg4ifM">
        数据库
      </Paragraph>
    </TableCell>

    <TableCell id="mLsu5wWQfNTO66XvrVXibB">
      <Paragraph id="sTT2RWHob1CfihL8K9lG4C">
        HikariCP 连接池，MySQL / SQLite 双支持，方言层统一 UPSERT 与建表
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="YdIAu74o9LnAAzSfExCMtp">
    <TableCell id="66VyYF8Txuqj8vod1WhnEE">
      <Paragraph id="cMYq5CSlriGcWi4lyLekVQ">
        缓存
      </Paragraph>
    </TableCell>

    <TableCell id="16Gl9NHjG7Dds7SGoPZlSc">
      <Paragraph id="zA3YeaaXq8FIlFNrMYIuWc">
        Lettuce Redis，配合 CacheManager 做回填与失效
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="p6rFex9QJM4crCOPpUM2Zk">
    <TableCell id="feWRUoxPJTfgAlMJEKB35q">
      <Paragraph id="QNbryf29tpIkG2BsrFmAFP">
        脚本
      </Paragraph>
    </TableCell>

    <TableCell id="CrhYxEV4PWUt8l1S1YHMJ2">
      <Paragraph id="eKIKHn9QYjymztJ9GX463p">
        GraalJS 共享引擎，覆盖战斗、附魔、地牢、家具动作
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="VwuDor2PBpIIYaMiubryNA">
    <TableCell id="clZITGMJXhKVmLFebGTf2U">
      <Paragraph id="TkT6hmiPo3uaAqRuAbs96V">
        配置
      </Paragraph>
    </TableCell>

    <TableCell id="IT1tsFHncjYLEEN6Hf8GsA">
      <Paragraph id="hvuo0nPNRufjOtLmWpWWgi">
        SnakeYAML + 统一 ConfigManager / ConfigMapper，解析失败定位到文件、模块、字段与原因
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="fAPm6lyYXt8Q4UAG2gA8Q0">
    <TableCell id="cPUcIHBybT9ckJPLytyT2A">
      <Paragraph id="l2DXRhZ1mxxMchgFGf37yK">
        公式
      </Paragraph>
    </TableCell>

    <TableCell id="Qd3oLOqW06di2To7L0mqfc">
      <Paragraph id="iUd2hktDq7cPmA1X1yUeR3">
        EvalEx 表达式引擎，用于属性映射与物品数值计算
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="psupmhLklnRvvn4SmNhz9g">
    <TableCell id="zjlrnJgoqv6D8Oa1cm1MMb">
      <Paragraph id="JHdZc9yK9l18YtzZtamoi2">
        日志与文本
      </Paragraph>
    </TableCell>

    <TableCell id="n7rNvCO2GiFYB7cbYiPd8z">
      <Paragraph id="xG4iNSTDeJTO6P8YmGe9id">
        Logback + 统一日志封装，Adventure 富文本，Gson 序列化
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="QbrLhXpeqF1CIdYg6c9Dp2">
    <TableCell id="PIDTpYA3sgEuh84F7mpkpG">
      <Paragraph id="qJZAMWMSZ3jT5VpwdEERLw">
        线程模型
      </Paragraph>
    </TableCell>

    <TableCell id="mUJ44YlZiHiVejxW2tajZl">
      <Paragraph id="hiC0IDm3d82m19QXERCA7k">
        tick 线程内改游戏状态，数据库 / Redis / 文件 / 脚本异步执行后切回 tick 线程
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Paragraph id="Z41oNeyqaQYJdcNU66B0E7">
  数据层统一通过 AbstractDataModule 注册，玩家持久化不写进 RPGPlayer，loadData / saveData / deleteData 走同一套缓存回填与删除路径，便于后续扩展新模块而不改动主流程。
</Paragraph>

<Heading level="3" id="wG8mDneR7ISunFSvNNcmjT">
  为什么选 Minestom，而不是 Spigot / Paper / Bukkit
</Heading>

<Paragraph id="ZW282TgxTYIxfQPDNGRsVQ">
  本项目不基于 Spigot / Paper / Bukkit，而是直接使用 Minestom 1.21.11。Minestom 不接管原版玩法逻辑，只提供协议、网络、世界、实体与调度等基础设施，玩法由项目自行实现；代价是没有现成插件生态，收益是没有 Bukkit API 的能力天花板。
</Paragraph>
