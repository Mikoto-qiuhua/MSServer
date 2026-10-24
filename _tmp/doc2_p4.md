---
cover: >-
  KlCYcLj1CTUoMfAU8LleBxXuRBzFIfiCxEnFDzfK2RxcW4l27N7n7a1YfhwaLSalssDsxlEptOAUf98dZ6b3jV7dAdAP6SqXWqX5xgCT2++Ur6WTR1gc8JG5Bw+mBc6Z/ROzkvMnvhmifdV29tMESujh2JdPuhhsWsFBtSuRWI58D7VLrWsGhSvT1NrOELzrOUCzyzxqf11RaGOW9kN+3b4kEB3bWtIZiZe33rOyUaloSaY6e+RsuQEHI1Nk5i2KGJA2wg=
icon: 🧩
title: MSServer 完整功能清单｜可交付能力全景
---

<Table readonly id="vbYh4q8DwkK4w0YZgUmd6a">
  <TableRow id="46G6piqKOiPBNOhwzNgrit">
    <TableCell id="5QCVzXUWPm5vvrCk6y36H1">
      <Paragraph id="24vy6pMRYqY9g844HETYb1">
        **维度**
      </Paragraph>
    </TableCell>

    <TableCell id="LvxwAZO18ij4a170pLx9dg">
      <Paragraph id="afsrev4gw307oBN8A4AJlW">
        **Minestom（本项目）**
      </Paragraph>
    </TableCell>

    <TableCell id="ByJvaLdmIjgouPI8l55zJF">
      <Paragraph id="tUM6vFnXxFGIVWsBraFIxJ">
        **Spigot / Paper / Bukkit**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Hz1kzALA7cevruyYV4EYkf">
    <TableCell id="OVRLhau5ev5RPbwSG2xjlL">
      <Paragraph id="kZJhMv8x4KY7SZ1bq7JQkg">
        底层定位
      </Paragraph>
    </TableCell>

    <TableCell id="9xR40awzHu7jRKJOyBYf3J">
      <Paragraph id="5ISpGWeN3r7vmhTJlnw4ck">
        纯 Java 服务端库，按协议实现，不承载原版玩法逻辑
      </Paragraph>
    </TableCell>

    <TableCell id="Dz8qZxJWq7rryKkYL03HFC">
      <Paragraph id="BFbN9qjns8ZI3iYLabZXWv">
        基于 NMS 的服务端实现，Bukkit API 在上层封装
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4oWLYgQsgzCYGM771k10h1">
    <TableCell id="6nbD6RZ26aB3vECnBoGDxd">
      <Paragraph id="dwboWqDuoXI2yGbKSsQk5K">
        启动与开销
      </Paragraph>
    </TableCell>

    <TableCell id="THboXj5DBmRLmr2gUab7h9">
      <Paragraph id="WpaZPBWqqEraCVzSjv0JAN">
        无插件加载器与大量兼容层，启动快、常驻内存更低
      </Paragraph>
    </TableCell>

    <TableCell id="GZ37L10dF2eAjMhGtT8pEQ">
      <Paragraph id="PQWTbiT4au4T8sKnUd8pwt">
        插件加载、事件总线与兼容层带来固定开销
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="VKpQa8AZWi15Jq8q7zzDZN">
    <TableCell id="pdefvQzZJYOjNOS80ismQp">
      <Paragraph id="YJPBXl3JAPFYJdU8oUvfJC">
        线程模型
      </Paragraph>
    </TableCell>

    <TableCell id="GZENhy8lybxLPsO0kkCClY">
      <Paragraph id="PycWfnj5WAeUYuKx0eBmYz">
        支持按实例 / 区块分片调度，本项目配置 6 个调度线程
      </Paragraph>
    </TableCell>

    <TableCell id="IZI8VrjA8yl37owuSlVCVL">
      <Paragraph id="Xiax1Ni2lo2HSPZwG7T4Ag">
        传统单主线程 tick，异步操作需自行切回
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="tn7h6Cf5PlKfxUC6x9Baup">
    <TableCell id="qoTppFM9NubKwCv3tR506o">
      <Paragraph id="W0BEDRpd4oIWnleerEyarD">
        扩展边界
      </Paragraph>
    </TableCell>

    <TableCell id="ItANmiA3zbK62k2vqYZdiJ">
      <Paragraph id="6MhgxCu5WV9YQnB11v1ZMP">
        直接扩展源码与事件节点，可新增机制、协议与实体行为
      </Paragraph>
    </TableCell>

    <TableCell id="MHRTOjIRkLqpZjhoDzwjXH">
      <Paragraph id="PucRclllYpEoszEBXwcvNO">
        通过插件 API，受已暴露接口限制
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4FQsIlCPpiYY43IbCBCAGU">
    <TableCell id="y2g5pvlM7FZydVkGxJSmke">
      <Paragraph id="9RRM1Y67Fw8OFjXcf4zzIK">
        生态与成本
      </Paragraph>
    </TableCell>

    <TableCell id="6Z617OsKyjbulJx5nXKucS">
      <Paragraph id="zeKpL56S2mcaMIWy9QM7Do">
        需自建功能，本项目已内置技能、物品、副本、任务等完整模块
      </Paragraph>
    </TableCell>

    <TableCell id="2knUFLlAfDnMFgI7qEgdef">
      <Paragraph id="8iWIZgqFZPkazPeL8kbYrD">
        海量现成插件，开箱即用
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="QsO2RBIanM2TY4NO9FFnpC">
    <TableCell id="RSYpsF4sUkR6o0qc8o10am">
      <Paragraph id="YSk1CzGCUkUOFUvqZ5ZsWm">
        稳定性来源
      </Paragraph>
    </TableCell>

    <TableCell id="nzTMWIMMCbhVTKAQ5WgjMA">
      <Paragraph id="qmzTuAUNWOW4v7APcEDt7l">
        取决于自身代码质量，需要自建验证体系
      </Paragraph>
    </TableCell>

    <TableCell id="L3mMm4XSNM3a7vtByMhwQK">
      <Paragraph id="T0dbHflLKDAC56vC0ui4xM">
        经过长期大规模线上验证
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_grey" borderColor="grey" icon="⚖️" id="CbMa8l9FUKtBIF6A2wZzWB">
  <Paragraph id="H90HHpAH95gU0eV2U1RDOc">
    客观说明：Spigot / Paper 胜在成熟生态与低上手门槛，Minestom 胜在底层可控与性能上限。本项目选择后者，是为了让技能、物品、副本与表现层不被插件 API 限制；缺失的功能由项目自身补齐。
  </Paragraph>
</Callout>

<Divider id="x4uvzGAlsoUzKxXPjoIyFH" />

<Heading level="2" id="SfWN4mmGH5fpUBNSD9uTy0">
  八、模块启动顺序
</Heading>

<Paragraph id="1aBBKuXzzPW4VtNjPSRU4d">
  服务端按固定顺序初始化，保证依赖先于使用者就绪：
</Paragraph>

<NumberedList id="4wnEtTRvyikgb0SLAu7R8o">
  PlaceholderManager

  <NumberedList id="5Jy8hWzj6HNCuHpNm9uBYa">
    ArcartX

    <NumberedList id="kC1GMZ02RT73a3qJxIqMgJ">
      SchedulerManager

      <NumberedList id="ZsjOZaKvm5ek7NRoyPtOGH">
        AttributeManager → EnchantmentManager → ItemManager

        <NumberedList id="smjUF4Vi4VJdCyqh08W626">
          CombatManager → LoginManager → ItemSpaceManager → ConversationManager

          <NumberedList id="RdkjPjRnHO3NRzWTTMS3bE">
            FurnitureManager → MonsterManager → WorldManager → QuestManager

            <NumberedList id="rsm3MqzTfDkN2BNcN9vx54">
              SkillManager → PartyManager → DungeonManager → BuffManager

              <NumberedList id="V6m6qKvfh701OA3A4M3Hkz">
                DatabaseManager → server.start
              </NumberedList>
            </NumberedList>
          </NumberedList>
        </NumberedList>
      </NumberedList>
    </NumberedList>
  </NumberedList>
</NumberedList>

<Paragraph id="WawNfxskgn9XhMWPqHu8fw">
  该顺序同时意味着：新增模块必须显式接入此流程，不会出现「代码写了但没生效」的隐性失效。
</Paragraph>

<Divider id="RlUEpKBYQ8TcNasGMsxEcM" />

<Heading level="2" id="uH3VCh93pMNsnqTNo81GPc">
  九、待配置补充清单
</Heading>

<Paragraph id="q4uLenzRoOuWIacqfJSK4e">
  下表列出「引擎已具备、内容待补」的条目。拿到正式配置后可逐项回填，并由 AI 继续完善本文档与宣传物料。
</Paragraph>

<Table readonly id="84NZmvVUa4rRDwg1dfVmt6">
  <TableRow id="Cq1vamlzR3N8hqNAoOqWgJ">
    <TableCell id="cjZs3SnU868CEdiHpddiW1">
      <Paragraph id="w2jjXutXk3U7alz72N6ntK">
        **序号**
      </Paragraph>
    </TableCell>

    <TableCell id="fxSLvTKdfDK5mY1ny3jFz2">
      <Paragraph id="90WvuNVTOFJ0BTbHJujo9T">
        **待补内容**
      </Paragraph>
    </TableCell>

    <TableCell id="C34WA1bn9hcMaXWdngNilK">
      <Paragraph id="T9yWAKNDJIbaesOOJtGsm2">
        **需要的输入**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="7ddQHZ1dt226TTNcvhehJH">
    <TableCell id="AnJJWy6qy2Fz4NyTIdyJMH">
      <Paragraph id="q1cLaXk3rKxw6aImVryZ0w">
        1
      </Paragraph>
    </TableCell>

    <TableCell id="Zu60yGSwY3oLITVgfSpn0c">
      <Paragraph id="nGAPTEsdCqNicbraU8PSdL">
        职业与技能树
      </Paragraph>
    </TableCell>

    <TableCell id="4jk74c71OEVN0LurV9XC1m">
      <Paragraph id="PAteqgXANjHcBQOhC2QW8w">
        skill 配置目录、职业技能清单、冷却与耗蓝数值
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="3Q4r8lwetgqyjkDbiJzrfL">
    <TableCell id="5mY3GWYRvz2xQFWc1H1HR1">
      <Paragraph id="bqx7OiwQ6TlnFSSKeUquNk">
        2
      </Paragraph>
    </TableCell>

    <TableCell id="ucs1Ymy4NkdDKTwWW7kI2r">
      <Paragraph id="dZu12rYhEaLbwWWnbCHAsY">
        装备池与词条库
      </Paragraph>
    </TableCell>

    <TableCell id="HqLeNnHSRsc8nx5FIESZeR">
      <Paragraph id="Bo4U9aXwARmV1YIzSJFNY2">
        itemlib 的 items、globalsections 配置与掉落表
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="tYRAYPdV26DIfhrXeLRgy9">
    <TableCell id="ZmIcghQ9VglnsIwLqlKLP3">
      <Paragraph id="2b7piBbKLCb7aUTcQqKiG2">
        3
      </Paragraph>
    </TableCell>

    <TableCell id="Zwp5V6Wo84V7IbMx1gVQXt">
      <Paragraph id="pjAGlnyNcqWc2yz5b4l9fT">
        副本与 Boss 流程
      </Paragraph>
    </TableCell>

    <TableCell id="8p8dgnz4VpOEqrFUgCGHWm">
      <Paragraph id="nls19HpCEMl6nzCw385fq2">
        dungeon 配置、地图、怪物技能绑定
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="cCynElnPcarDj72UWBgbXS">
    <TableCell id="BIZn6hxHw4kMpfNwPdg1j3">
      <Paragraph id="O6Wc0YqJ5qnWkD28XnqXX9">
        4
      </Paragraph>
    </TableCell>

    <TableCell id="jnuRVbdIIfjwuE6ubcxM4t">
      <Paragraph id="ElEgDDmcBiDKgfaOcth1lI">
        任务链与对话树
      </Paragraph>
    </TableCell>

    <TableCell id="mSZXbJJDPzT2T9Jyedrq3Z">
      <Paragraph id="ClQrYLOz1hfizZQjfUymSM">
        quest 与 conversation 配置文本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="WsCg5CB0fkyBEKPJ5GHBsW">
    <TableCell id="0k58aN6N3lxuEEqPljCeYb">
      <Paragraph id="JdFJ6Qan2yQIn5wph4BFS0">
        5
      </Paragraph>
    </TableCell>

    <TableCell id="RmK1GRHuQ5E17qI8NRFTtb">
      <Paragraph id="cHvNdW33gOPcp3M4QykPx6">
        UI 与模型资源
      </Paragraph>
    </TableCell>

    <TableCell id="bNOclQ0MYoOAyTWiVAmLTw">
      <Paragraph id="zfD8I07C8IM8nVwnlNp8wo">
        ArcartX 模型包、UI 皮肤、特效与音效文件
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="KKbOG7HeqhGarFN2n3Egos">
    <TableCell id="L8qoBR9anQRCuwf4uG2b0T">
      <Paragraph id="GsgfNYMayorofzy7ZJFh5S">
        6
      </Paragraph>
    </TableCell>

    <TableCell id="z8cRyS0fbJYd2zVp4LO0or">
      <Paragraph id="kI3qGfGt90TZKb9djMp9Vd">
        实机截图与基础配置截图
      </Paragraph>
    </TableCell>

    <TableCell id="zmeecEDt5zTMNHhd5v5SO3">
      <Paragraph id="anfCtw2CXSIBeLspUb3VyB">
        可运行环境、测试账号、录制脚本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="kJ9CUrPfXUCWv5sdt0jcvI">
    <TableCell id="Rawc840Kqx14lPMIhAtZKE">
      <Paragraph id="DvoJVvqozqGLj7uqcz8UJd">
        7
      </Paragraph>
    </TableCell>

    <TableCell id="g2bgjj2cvF8OFRvLAWMkcf">
      <Paragraph id="zOPmaq4Ovvd71Q4eEz2f8i">
        商务信息
      </Paragraph>
    </TableCell>

    <TableCell id="RqL32Ema1gLm6ARpthdC04">
      <Paragraph id="XMJYLsuHCEnoaPpnkw5hY5">
        售价、授权范围、售后周期、联系方式
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Divider id="9rKqUG7a3G7P66cakm1HKw" />

<Heading level="2" id="bDsZW0MmFuZslCRy2lSpL1">
  配套文档
</Heading>

<BulletedList id="AyiafW6rpJrg0rO68GjUXc">
  **第 1 份**：MSServer 次世代 RPG 服务端｜产品预告（对外宣传）
  **第 2 份**：MSServer 完整功能清单｜可交付能力全景（本文档）
  **第 3 份**：MSServer 购买与交付说明（商务与交付边界）
</BulletedList>

<Callout blockColor="light_green" borderColor="green" icon="💡" id="qIKGKnNU9UeT4ZriG22das">
  <Paragraph id="mDSRKKXJXRuim5YKSnzEUe">
    使用建议：对客户沟通时先用第 1 份建立认知，再用本文档逐项对齐能力边界，最后用第 3 份谈授权与交付。三份文档口径一致，均标注「开发阶段」与「待配置补充」，避免过度承诺。
  </Paragraph>
</Callout>
