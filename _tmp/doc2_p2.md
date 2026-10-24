---
cover: >-
  KlCYcLj1CTUoMfAU8LleBxXuRBzFIfiCxEnFDzfK2RxcW4l27N7n7a1YfhwaLSalssDsxlEptOAUf98dZ6b3jV7dAdAP6SqXWqX5xgCT2++Ur6WTR1gc8JG5Bw+mBc6Z/ROzkvMnvhmifdV29tMESujh2JdPuhhsWsFBtSuRWI58D7VLrWsGhSvT1NrOELzrOUCzyzxqf11RaGOW9kN+3b4kEB3bWtIZiZe33rOyUaloSaY6e+RsuQEHI1Nk5i2KGJA2wg=
icon: 🧩
title: MSServer 完整功能清单｜可交付能力全景
---

<Heading level="3" id="mgt8rHpYqZkphCqYyNX7GE">
  1.4 条件（11 类）与实体触发时机（6 种）
</Heading>

<Paragraph id="ooHXCCio8NYOdKMZPSDhkH">
  条件：hasAura、health、sneaking、isPlayer、gameMode、onGround、nearbyMonsters、altitude、distance、withinViewAngle、slotItemNbt。
</Paragraph>

<Paragraph id="PYsZkb7sMXwfHEhe1gXDoz">
  实体触发时机：onDamageCalculateStart、onDamageCalculateEnd、onSpawn、onTick、onDeath、onKill。怪物可直接以 技能单行 DSL\~触发器名 的形式绑定技能，实现「受击反击」「死亡爆炸」「持续光环」等行为。
</Paragraph>

<Callout blockColor="light_orange" borderColor="orange" icon="⚙️" id="lZQBN86YksDp1Q3EyRBfIj">
  <Paragraph id="3wEMkYL9vuLpWxI9vnrlSY">
    待配置补充：技能数量、职业体系、技能树与数值曲线属于成品内容，需要拿到正式技能配置后逐项填入本节。当前仅确认引擎侧 34 / 19 / 11 / 6 的能力规模。
  </Paragraph>
</Callout>

<Divider id="8VMfEGPhlztG6QjbF2I8q6" />

<Heading level="2" id="rhwXM7X3YudBpVEHzgRZmX">
  二、物品系统（itemLib）
</Heading>

<Paragraph id="bEiXxiXURZ12bo6aaaiaVy">
  itemLib 用「节点」拼装物品词条，同一件装备可以拥有随机数值、权重池、条件分支、梯度成长与词缀组合。
</Paragraph>

<Heading level="3" id="UWxzhoT6Oaptg8XahE7bFK">
  2.1 节点能力（14 类）
</Heading>

<Table readonly id="A1OCQD9c14I8KMH9cjV08j">
  <TableRow id="G3pBKffleNkYCV04pxjv0J">
    <TableCell id="N9OvFTNHa4vFi3BbltNX4y">
      <Paragraph id="T5bS0bVrkPiwipsBFX3ebM">
        **节点**
      </Paragraph>
    </TableCell>

    <TableCell id="UHBjMRulRQ5tfLIx82N3s0">
      <Paragraph id="jdK7AextboY9c0x9Dj8BiN">
        **作用**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="IU21lG8AnFtmCqYtY13ppx">
    <TableCell id="HW0nWpSvz2Y0zGhGJBueBN">
      <Paragraph id="GZEtpV2rExKzyb06jLpvC4">
        strings / number
      </Paragraph>
    </TableCell>

    <TableCell id="oJRq5HMPl7PGxBn6XgQZRg">
      <Paragraph id="HApxG0VCPNEtwyNeGg5Jz4">
        文本与数值基础输出
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="HFJEw3eiNPEia9F7RG3WQ8">
    <TableCell id="Eqg47uWP2hTZCBTINZ0mgW">
      <Paragraph id="4257DvC2SUbE7iFBpVDV1h">
        weight / weightjoin / weightdeclare
      </Paragraph>
    </TableCell>

    <TableCell id="0AHGzrwbNmoOGCwczzps57">
      <Paragraph id="Rmn6FHxWuUyrQzQbbCpWLL">
        权重池抽取、权重合并与权重声明
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="PusAGIWNAAWBiJrV0STQUi">
    <TableCell id="muiT7lTDaEuu43wS0TOaX9">
      <Paragraph id="cWHtGSMtpo3ilI6Suwar7l">
        calculation
      </Paragraph>
    </TableCell>

    <TableCell id="6hs4WaUp2m48eNLfQkEsAy">
      <Paragraph id="jwQOiIV4Qmj6HWxgfcNnDs">
        公式计算，支持表达式求值
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="o8q4Z98ORbte7CHG6NZbQf">
    <TableCell id="9mtprUxBgUEhyNuX54FkCw">
      <Paragraph id="tCg2syhtARbomIYNyebtWv">
        when / check
      </Paragraph>
    </TableCell>

    <TableCell id="NqoM6a9j3QJuf42HebDa1n">
      <Paragraph id="JKo7DuVdY6Rt5ayuVfJmGu">
        条件分支与结果校验
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="ZraK4TyNtqV1W6yP7oiYtV">
    <TableCell id="nHQW9KLgv9a0zsOmYovOMx">
      <Paragraph id="oi636KY9FPwBnp1re0QRCI">
        join / repeat
      </Paragraph>
    </TableCell>

    <TableCell id="pMTsnJynGkfHOutymij6Nf">
      <Paragraph id="9voxaMRjGgrMGTzlVzoIuq">
        字符串拼接与循环生成
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="eklhypIPDMNNqOzTp6V3os">
    <TableCell id="QbzmLLRG0WAMJ8yOpxisuN">
      <Paragraph id="xM0SRxkSA17b6LurXKinxK">
        gaussian
      </Paragraph>
    </TableCell>

    <TableCell id="BphzhHIEpLElE7afiBWDxc">
      <Paragraph id="TpcPIQY9htM33NXgDkzQ95">
        高斯分布随机，用于更自然的数值波动
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Ls6SrkR0QY00R3Jlg81Lfs">
    <TableCell id="r5AEXO9XpOS5tWTbbLp3RV">
      <Paragraph id="jhfSHNMhZcwMqTzBPXxi8Z">
        gradient
      </Paragraph>
    </TableCell>

    <TableCell id="FMcNyWeTgelIccFyO5CmRD">
      <Paragraph id="lyRpoA0sEtgGfV8pCldYGR">
        梯度成长曲线
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="g2TQZ8MZLrn8Hs0IFF7aog">
    <TableCell id="rMtLzmkyHprpXMxgjAqe4z">
      <Paragraph id="hU5oDoh9Gu9A3WcUVSH9aJ">
        variable / affix
      </Paragraph>
    </TableCell>

    <TableCell id="jZcKbc6003RiOxG3MxEMYr">
      <Paragraph id="y9duqBfpXTfsqGXFdIRr6r">
        变量引用与词缀生成
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="r78Q94dBhZNW4IgOBz0tFR">
    <TableCell id="4mMuPMhgeZasovgczPjLGV">
      <Paragraph id="MvJ10DlPJJfm21xGvIT90c">
        attributes / skill（保留节点）
      </Paragraph>
    </TableCell>

    <TableCell id="34VzNlOPFGyhMWHl2rfpHr">
      <Paragraph id="i2JKROMwkKTkez4hwRyCrD">
        直接挂接属性与技能组件
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="3" id="SGrFc4z4Y8nhAb4pp34l4t">
  2.2 物品字段与组件
</Heading>

<Paragraph id="fwjE3RIBxnutfmjnJeWYWN">
  物品顶层字段包含 material、name、lore、ui\_group、deprecated、update、max\_stack\_size、record\_created\_at、hide\_tooltip、attribute、nbt、furniture、skill、sections、global\_sections。其中 sections / global\_sections 用于复用词条模板，避免同类装备重复配置。
</Paragraph>

<Heading level="3" id="3vIAiwjxZpXqoSh4Rf6LYH">
  2.3 物品指令
</Heading>

<Table readonly id="PrTOhVbDOy9fB64iNyLUFx">
  <TableRow id="eP5F2Yp0Rv2AsxkeZGG1GA">
    <TableCell id="RH8qc2UvFKE2kT8RySL8rt">
      <Paragraph id="kHBl3bxR5oCMt7SpyR3L2s">
        **指令**
      </Paragraph>
    </TableCell>

    <TableCell id="weutvC1Ab6ddthDbr3gbiG">
      <Paragraph id="rxftzmq23YG0ZIrYLEGF5A">
        **说明**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Wse9qBInGYWD27xw92T0s3">
    <TableCell id="mXjLTepInRJT1ODN6BiZYg">
      <Paragraph id="IPxMqwyspjLbyCaiIVWKMg">
        /itemlib give
      </Paragraph>
    </TableCell>

    <TableCell id="dJB1Bw5CisjE21Ry6fpadh">
      <Paragraph id="ugRsdIf5Cg2Z7tzaYpUcWf">
        发放配置好的物品
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="CjNi8TlJfo0vb1XkjWTYVS">
    <TableCell id="CSzpzGU2SSZtUrmqDo7rrX">
      <Paragraph id="18XezcwQ6AUBog4opE8v6P">
        /itemlib inspect
      </Paragraph>
    </TableCell>

    <TableCell id="oAdkGPZ1WSctura020xJEn">
      <Paragraph id="SjQkjKyFMwstM8ruR2AppX">
        查看物品的节点与数据来源
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="kT7imI9Ppz6sPucoxup0Ql">
    <TableCell id="hlDM71HdRopxJ8CB63EJKJ">
      <Paragraph id="1X4Qjea5nTO34WFPXes6Uz">
        /itemlib refresh / reroll
      </Paragraph>
    </TableCell>

    <TableCell id="W5HEBnUJ8418CHM6J8k65s">
      <Paragraph id="B35Yh3ghvFWdluFxPuInYv">
        刷新与重铸词条数值
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="MM19YKEANuGq39oPttYdZ6">
    <TableCell id="Tj1espRQRRKtsUr7CF1uAB">
      <Paragraph id="AU2owLwfRsY03LWUCj3MZD">
        /itemlib serialize
      </Paragraph>
    </TableCell>

    <TableCell id="ZwCxd1RCeMxxVoris7b4EN">
      <Paragraph id="B2GL8hlYpmpCRQ9q6AJs4k">
        序列化输出，便于存档与排查
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="giPoc6ZopInRaqtA1VmAq7">
    <TableCell id="A9T0LmhfGAkwvTgrTU3h7J">
      <Paragraph id="YmWOTTZN6ljz7PrBG1zdIv">
        /itemlib ui
      </Paragraph>
    </TableCell>

    <TableCell id="XAora4A0QKDrNQdWiAuI5M">
      <Paragraph id="b5Oc4vnbKOb0lAVobwDLuq">
        打开物品图鉴 / 分组界面
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_orange" borderColor="orange" icon="⚙️" id="LFborMssTljbTM61brjgEg">
  <Paragraph id="eEFnrckurvVSAJC8GOKhOF">
    待配置补充：正式装备池、品质分档、词条库与掉落表需要以 YAML 配置形式提供，届时可生成完整的「装备图鉴」章节与实机截图。
  </Paragraph>
</Callout>

<Divider id="02JJ8wU3j0dE4hOMO80L9W" />

<Heading level="2" id="ZVkUxdrWBiE5fAiMJLTi0q">
  三、战斗、属性与 Buff
</Heading>

<Heading level="3" id="ahfKJ7tilt8kZOB8JCEEu9">
  3.1 属性系统
</Heading>

<Paragraph id="Kf6J4AhkwuSkq9GAUgL80j">
  属性以 YAML 定义，包含智力、力量、物理伤害、魔法伤害、生命值、稳定性、暴击伤害等基础项，并通过 mapping 公式把基础属性换算为最终面板值，read\_pattern 决定面板展示格式。
</Paragraph>

<Heading level="3" id="WxMEoTmcI9nfOMpW1RDhta">
  3.2 战斗脚本
</Heading>

<Paragraph id="fmHrwW3CnIGJAJURPUiMjA">
  战斗组支持 **damageDisplay** 与 **script** 两种机制，脚本以 JavaScript 编写，注入 attacker、defender、self、skill 四个上下文对象，可在伤害结算前后插入自定义逻辑，且与 Java 侧共用同一套 GraalJS 引擎。
</Paragraph>
