---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: MSServer 次世代 RPG 服务端｜产品预告
---

<Paragraph id="nORy10hJqIb3Rnspwi65SB">
  表现层作为独立子系统，负责模型、界面、动作控制器、特效、音效与网络协议，并与业务逻辑解耦；技能中的动作、模型特效、骨骼隐藏与粒子效果均通过它落地。
</Paragraph>

<Paragraph id="9YnnS5R1QJN81w1GL6qjWe">
  该层与技能、物品、副本、队伍等系统共用同一套运行时，表现与玩法不需要跨插件对接；对应截图位见「实机画面速览」。
</Paragraph>

<Heading level="2" id="kn1zgTb2YgHCHYhDDrTeEB">
  三、战斗、属性与增益
</Heading>

<Heading level="3" id="Zg60Y5xDsQ0ENCbOJlmQ90">
  属性系统
</Heading>

<Paragraph id="Cc2gajotxCiu6IPNSXD3G1">
  属性以配置定义，包含智力、力量、物理伤害、魔法伤害、生命值、稳定性、暴击伤害等基础项，并通过公式把基础属性换算为最终面板值，展示格式可配置。
</Paragraph>

<Heading level="3" id="k4emjQ7MoBIpNbywDnubH6">
  战斗结算
</Heading>

<Paragraph id="xS6kYF7Wa3S6oavYi5UgIf">
  战斗结算支持自定义伤害表现与脚本两种扩展方式。脚本可访问攻击方、防御方、自身与技能上下文，在伤害结算前后插入逻辑，并与服务端共用同一套脚本引擎。
</Paragraph>

<Heading level="3" id="Dn3FIJxi1Y6ACHntzGwTFL">
  增益与光环
</Heading>

<Paragraph id="cspzIg2qCGsUPbkpHOMY71">
  增益通过属性修正生效，光环提供可查询、可移除的持续状态，并可作为技能条件的判定依据。
</Paragraph>

<Heading level="2" id="BJCu2z6M5bYUcWM5DCvvxP">
  四、附魔系统
</Heading>

<Paragraph id="ol1D8wxn1fJfKSuqOxjAeC">
  附魔为自定义实现，支持注册附魔、添加 / 移除 / 清空、冲突检查，并持久化到实体数据中，重登后仍可还原。
</Paragraph>

<Heading level="2" id="rOw6ofHj9bf1j0AbYbrVmO">
  二、物品系统
</Heading>

<Paragraph id="g1OuXzfiAL4ExeT0TEyx2G">
  物品系统用「节点」拼装词条，同一件装备可以拥有随机数值、权重池、条件分支、梯度成长与词缀组合。
</Paragraph>

<Heading level="3" id="GyABCKBdOyYehGNs6XYhhs">
  节点能力（14 类）
</Heading>

<Table readonly id="1wFKR7lzlGhwBYEJTWbSRl">
  <TableRow id="BdAU3y8AdaP1ont4fsp7eA">
    <TableCell id="KI5OtzVCivLsMXvh6LdrcF">
      <Paragraph id="r63RCPjXzKswDiwL9JquUv">
        **节点类型**
      </Paragraph>
    </TableCell>

    <TableCell id="Jv2XbvnE851qiQkHuaDHJh">
      <Paragraph id="aC31RAxQaPzkYClkGLpuvR">
        **作用**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="qacxVkRTtaKpBhrtyADKMT">
    <TableCell id="5rF86QIrLRD4QYPrCQmZj6">
      <Paragraph id="7A8X5w5qrowPfHQZAXUHyI">
        文本与数值
      </Paragraph>
    </TableCell>

    <TableCell id="KHX61TiUo78aiRBR4EfAWK">
      <Paragraph id="10GOpwcZ7bAX4WB0BWIQZU">
        基础文本与数值输出
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="1NJsNB5uPyeTxo8LthQjra">
    <TableCell id="uZ7XdXU7HvcNh2a9qLA9Dc">
      <Paragraph id="SzKw139T9fPN9mfnfJdjn7">
        权重抽取 / 合并 / 声明
      </Paragraph>
    </TableCell>

    <TableCell id="Gc39QcbEtkMbrpleYptJBO">
      <Paragraph id="z9WBijoHBeKSJd2JLF8wCF">
        从权重池按概率抽取，并可合并与复用权重来源
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="b0knnKupdHmlenFVEGQUt1">
    <TableCell id="Gs6PhFYJ6Nta0m3435jJom">
      <Paragraph id="s1oR19IbgWqfum9i1VnFSg">
        公式计算
      </Paragraph>
    </TableCell>

    <TableCell id="FaGxFojAI0huwE72MTnwiP">
      <Paragraph id="xl31me8HcSdv2adBXtxiaU">
        使用表达式计算词条数值
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="xcUg8nCoWyMbAoaUApd2k6">
    <TableCell id="jrVDJWzmwflXxdSyFTEjzq">
      <Paragraph id="5OHdwnOJBbxmH37BeC3Qjp">
        条件分支
      </Paragraph>
    </TableCell>

    <TableCell id="PXwSAyCwlTsYy3qB3tBLkA">
      <Paragraph id="PZ1975iHbydMrMlZaN6xeQ">
        按条件选择不同结果
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="cKuwHYdDs8RDduRwkO8y16">
    <TableCell id="EqLqEYqEip67YMTBwKMdw0">
      <Paragraph id="UtiQleVEayO1X84DNlCL70">
        结果校验
      </Paragraph>
    </TableCell>

    <TableCell id="RuP59tI5qcC5TCmU39SNg3">
      <Paragraph id="Ob98tmA5E5SlI11BtqjA9L">
        对生成结果做合法性校验
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="GXFSb4ZHsJvF4RXnZd0xmf">
    <TableCell id="dM8IEYOLWYp6ZaEnz5XAYf">
      <Paragraph id="7fE3nW8fCggCAXNzj78VtZ">
        拼接与循环
      </Paragraph>
    </TableCell>

    <TableCell id="b4W4pR7FZhaOj385wFEvM2">
      <Paragraph id="kjKQqB3NQO3akLwkzIBORa">
        组合多段文本、按规则批量生成条目
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4xSLhZQUXHnbLJuPlhEMrz">
    <TableCell id="mKT2Vl1lizk3C4oi4nalLk">
      <Paragraph id="IgaHD5jOgKeizcOqIFeUPy">
        高斯随机
      </Paragraph>
    </TableCell>

    <TableCell id="CcFeuwBsoXTkGEXmUHvxih">
      <Paragraph id="TccNd3Z9MmQObpRJXRUQIe">
        更自然的数值波动
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="6BnTu4sn1f0rsSzm8uWFf1">
    <TableCell id="aSqbfTJOJJ7ruHHtTtrUwX">
      <Paragraph id="jwLDJxeV3pJcXoVon2TrF2">
        梯度成长
      </Paragraph>
    </TableCell>

    <TableCell id="8SLbkK3iAHcdfszqMUxrT9">
      <Paragraph id="lQuNX4aHzf9wrnG0h05oAn">
        按等级或阶段逐级成长
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="1fBDj8AzbxIrtAhVlAlsqa">
    <TableCell id="56hsnPqVfBW1Tk0pnV3ovE">
      <Paragraph id="194iZcvT7MkCpTBIDBTgSe">
        变量引用
      </Paragraph>
    </TableCell>

    <TableCell id="J7bUA4PfSZDaWtXux9wypz">
      <Paragraph id="EvbK7kTlu32cV4hWOs6bvp">
        引用外部定义的变量
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="wF9ltQvvWzvRocSDGqpmwX">
    <TableCell id="DxAzTaVo8rQifpcZJgeGfk">
      <Paragraph id="IYwxx0zOKpl8m1Pc14wa3e">
        词缀生成
      </Paragraph>
    </TableCell>

    <TableCell id="e1fscLc2RmgBMLwtwO7XrE">
      <Paragraph id="XCHBvMs3DVNjGmT7GGiaEe">
        随机生成词缀条目
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="OXd7vx66XA00xblPIXsP6S">
    <TableCell id="zPhjWUws6eS47M159fwJ28">
      <Paragraph id="uPfN332daammHxZUcJkeKK">
        属性与技能挂接
      </Paragraph>
    </TableCell>

    <TableCell id="BpZSSBhEjnZlskG62YSt9O">
      <Paragraph id="izMt3gaEe3FQnHunoAc7dT">
        将属性、技能组件直接挂到物品上
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Heading level="3" id="ulK9Iy5zff9xyJtp7aQASK">
  物品组成
</Heading>

<Paragraph id="1wcYxbIFXXFRsguBSTjZa7">
  物品定义包含名称、描述、界面分组、堆叠上限、属性、附加数据、家具与技能挂接等部分；词条模板支持复用，避免同类装备重复配置。
</Paragraph>

<Heading level="3" id="hGCR8wImqs5ECwC1R7Au9Z">
  物品管理指令
</Heading>

<Table readonly id="NyR0w9zLEs3QapTe54c0Yw">
  <TableRow id="61j5ceGi6z0uTXQ2XXmMn0">
    <TableCell id="0vr9UdRrz1l55o5yiOw3Ve">
      <Paragraph id="kzSxcUizTJKN3EhBThQDSb">
        **功能**
      </Paragraph>
    </TableCell>

    <TableCell id="KeNrgBwlfBs1SAylxMYBCx">
      <Paragraph id="mRZbXXU9hkBPpeNB6HYm2g">
        **说明**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Nw6HHiySQgiMEKcTJdASvF">
    <TableCell id="mQBahszo2ArzEjZVbZJVVB">
      <Paragraph id="KjUroSsIJpXGYAd17YuDQd">
        发放物品
      </Paragraph>
    </TableCell>

    <TableCell id="WCOrsDyHv0zsUU0heQWPMV">
      <Paragraph id="qXHUlxxU9aEDv5Ev1ON61e">
        按配置生成并发放物品
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="VuaUanwExzo88MvrKdgPD8">
    <TableCell id="ikMzKE5mYNyD8QFUmI9DOY">
      <Paragraph id="cwPeuN4uel6wHyjaMM9dy4">
        查看构成
      </Paragraph>
    </TableCell>

    <TableCell id="OZXyY2rv9PHhIWqho5ip6n">
      <Paragraph id="khGzL7qqsrXvNK2Pfl7joJ">
        查看物品的词条来源与数据
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Ev9CGV3LxQSTcozKylgjT6">
    <TableCell id="xQ1WnQViBVgSasPrvDeXI6">
      <Paragraph id="ToAlnWviZNOiyVFnmrFYWP">
        刷新与重铸
      </Paragraph>
    </TableCell>

    <TableCell id="A5P4jDgp8rjA7iqv5adHPp">
      <Paragraph id="PKd3vNYGigpCHADsxcpsIB">
        重算词条数值
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="P525Ar0jAQmUUyoCSOjnpA">
    <TableCell id="3Ft4wVokX4yM40elffT3Yl">
      <Paragraph id="aAgAKk8yrg0XpIiKqOKdTX">
        导出存档
      </Paragraph>
    </TableCell>

    <TableCell id="tYs5GxCZoUp2QugMgJOpku">
      <Paragraph id="c1vOiCy5hAnRzfVf2eO0qy">
        序列化输出，便于存档与排查
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="OlKXy8YW5rNCe0u3ty7NeP">
    <TableCell id="dkomDbmladgttN6hF0mTzI">
      <Paragraph id="8gqOlM7Y364QB0mCbKB19w">
        物品图鉴
      </Paragraph>
    </TableCell>

    <TableCell id="i9fgaMg48NI8t6OYzXahXl">
      <Paragraph id="IsQzIvTx9ksibeSf4Za0UV">
        打开按分组浏览的图鉴界面
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_orange" borderColor="orange" icon="⚙️" id="NsoUUwH273QgmzxJYneKoI">
  <Paragraph id="xpgb5e9nx99yqQWQQ4zTou">
    待配置补充：正式装备池、品质分档、词条库与掉落表需要以配置形式提供，届时可补充完整的「装备图鉴」章节与实机截图。
  </Paragraph>
</Callout>
