---
cover: https://docimg7.docs.qq.com/image/SzpBOHkhROO5j6N6RQTWXg.jpeg?w=480&h=270
icon: 🎮
title: MSServer 次世代 RPG 服务端｜产品预告
---

<Paragraph id="hwPSHaJ40dQI1Fr591g1bq">
  一个技能组由以下部分构成，均可通过配置完成：
</Paragraph>

<BulletedList id="q37KGBQImqk85MW8N5xiAP">
  冷却与全局公共冷却
</BulletedList>

<BulletedList id="k8k72ytPpLRrhQGsHbnC5H">
  技能所属体系与资源消耗口径
</BulletedList>

<BulletedList id="TYuD6oURojaxkWfBdQw2mz">
  释放者条件、目标条件与触发条件
</BulletedList>

<BulletedList id="D7SYnB51VvJ5VmECLr46y6">
  技能行列表
</BulletedList>

<BulletedList id="3vqABTQXWCN8argt4pgy96">
  失败与中断时的兜底技能
</BulletedList>

<Heading level="3" id="L3XKVGZOZsrRE6NAehphT3">
  条件与触发时机
</Heading>

<Paragraph id="pOsm4yhvCnTwy7lqMphcyR">
  条件覆盖生命状态、潜行、游戏模式、是否在地面、附近怪物、高度、距离、视角范围、物品数据等 11 类判定，可用于释放者、目标与触发三个层面。
</Paragraph>

<Paragraph id="t6heglBL4VrhyFR05icJmy">
  实体触发时机共 6 种：伤害计算开始、伤害计算结束、生成、每刻、死亡、击杀。怪物可直接绑定技能，实现「受击反击」「死亡爆炸」「持续光环」等行为。
</Paragraph>

<Callout blockColor="light_orange" borderColor="orange" icon="⚙️" id="Qd8RnBjwXHHyZQQBEIPfZ4">
  <Paragraph id="K1npM3qUPd5oxV29Pj0cLF">
    待配置补充：技能数量、职业体系、技能树与数值曲线属于成品内容，需要拿到正式技能配置后逐项填入本节。当前仅确认引擎侧的能力规模。
  </Paragraph>
</Callout>

<Heading level="2" id="xZZzUWtAUcQi92sSwvwCIm">
  一、技能系统
</Heading>

<Paragraph id="eU1gD3lNqGLZcTxiWD5vib">
  技能是本服务端最核心的差异化能力：每个技能用一行可读描述完成配置，策划无需为单个技能编写程序代码。
</Paragraph>

<Paragraph id="8T9hJntsjcx2j7ToEF2BtT">
  一行描述内可以串联多个动作，支持延迟、重复、按间隔重复与概率触发等调度规则，并可在技能开始、结束、每刻、命中实体、命中方块等节点挂接后续动作，从而组合出多段技能。
</Paragraph>

<Heading level="3" id="aQP7M9Bz7HiDqVPqBrRHES">
  参考 MythicMobs，并做了针对性改进
</Heading>

<Paragraph id="fFKuz0GXXvi4eGXw4PKIDX">
  技能配置沿用 MythicMobs 的使用习惯：以配置描述技能，按「技能组 → 动作 → 目标 → 条件 → 触发时机」组织内容。在此基础上，本项目把配置收敛为单行描述，并让技能直接与属性、增益、光环、物品与脚本体系打通，减少跨插件桥接。
</Paragraph>

<Table readonly id="yFA0ez8syw6XZ5HF2ya3X0">
  <TableRow id="k7nsHp7c1qCcGpXes1dQbf">
    <TableCell id="3Egt6lG3QJSAJPDQLGD6A8">
      <Paragraph id="sOSdSruepAJNFsZyU2W7QV">
        **能力维度**
      </Paragraph>
    </TableCell>

    <TableCell id="ohMczIolTXCucVZNl3YElq">
      <Paragraph id="6wfcFpKAv1cgMyMJEPqH5D">
        **MythicMobs 常见做法**
      </Paragraph>
    </TableCell>

    <TableCell id="9LTIPAO76d44aCollBANpv">
      <Paragraph id="Ntm1rlbvgmzVBUR9djvxs8">
        **MSServer 的处理**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="yu9qijwTOxx0HvyOCg0pEP">
    <TableCell id="5JOszjeORoDhWKLy6NaxEW">
      <Paragraph id="3rAmEYu1Fg4E2S0ewIhOGv">
        配置形态
      </Paragraph>
    </TableCell>

    <TableCell id="Rvht6TgI7LOjEYKszoqR0Q">
      <Paragraph id="MtG9Ft0hGB5AXOaPRpNNrF">
        技能条目下嵌套多层动作、目标与条件结构
      </Paragraph>
    </TableCell>

    <TableCell id="QagypcUquNy7tsD1oh1FA2">
      <Paragraph id="WzlrhKsqaolv1pwDoumkqs">
        单行描述，一行表达一条完整动作链
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="1ogYKcGc5cy9uEahLznGXB">
    <TableCell id="rOEJVD0HJ0Cmnba8wLhbmW">
      <Paragraph id="eVEB6ZAAP3xDJc4qLUZPqW">
        动作与目标
      </Paragraph>
    </TableCell>

    <TableCell id="2i8BTQvaUiDAaKxCdmypBi">
      <Paragraph id="4dTkqo5M0WfEb6wqBMHOFy">
        依赖插件内置动作与目标器，扩展通常需编写程序
      </Paragraph>
    </TableCell>

    <TableCell id="fHVc2AsVlX75QH9mU4QG6u">
      <Paragraph id="tlw1tfSaLBxAiD3RitI1EK">
        34 类动作、19 类目标选择、11 类条件内置于服务端，扩展直接进源码
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="v7YXfDaRzOINAbQM4VuOzS">
    <TableCell id="GQ6olEfyVQoWeFwZwVVK9x">
      <Paragraph id="5XzqHzqJ9jqbqQVDuSJ42f">
        触发方式
      </Paragraph>
    </TableCell>

    <TableCell id="Abzbcz7XNlKSKovAVe38ju">
      <Paragraph id="Zh27GNg4adj8332wD0QJOz">
        通过触发器绑定技能
      </Paragraph>
    </TableCell>

    <TableCell id="6pC9Svk5ZokjO1K9sun4H3">
      <Paragraph id="vDjxtzlnB1BpnftuEly6HZ">
        6 种实体触发时机，怪物可直接绑定技能
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="pkdZB0pOr9e9Bf93oMm5OO">
    <TableCell id="I9im4qOZ5H3IH81ZHqMrf2">
      <Paragraph id="HIBKqDbzVqNQkvaYfAhFBV">
        调度与回调
      </Paragraph>
    </TableCell>

    <TableCell id="MAriD75jBjfC4o7H3qvD5g">
      <Paragraph id="XfNDybMPf7iYorUwXCjJHS">
        以延迟、重复等组件组合
      </Paragraph>
    </TableCell>

    <TableCell id="fFdpPeghMfBpyVrZiRldVV">
      <Paragraph id="cB30PdF0CiBAs9ywi6qq8A">
        内建延迟、重复、按间隔重复与概率触发，配合开始 / 结束 / 每刻 / 命中回调
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Q2TPrwv58GeWoh7rEMrnHE">
    <TableCell id="Qpoqy6kPubHhryqV3bUhAF">
      <Paragraph id="vQ569tFeJNsNmbem8wvdan">
        属性联动
      </Paragraph>
    </TableCell>

    <TableCell id="hNaSLZQIGqbP9E14ZSDpkM">
      <Paragraph id="kSRKphatRI9FrKFSHzFZDM">
        通过外部属性插件或占位符对接
      </Paragraph>
    </TableCell>

    <TableCell id="UApRmQb1LqErV7Xh7BBSC6">
      <Paragraph id="0ClxgmdUSXpJOiPzl0K78S">
        属性增益与光环为原生能力，直接修改本服属性与状态
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="ofr39VeptyuTHd7nJUDLem">
    <TableCell id="tT1oy3CEip4MJ4SMDWWzBK">
      <Paragraph id="T2112e2fdBRQC0LCayCIf5">
        脚本扩展
      </Paragraph>
    </TableCell>

    <TableCell id="eOXTRyz0fAuqhgqF13I0rf">
      <Paragraph id="kkrcVRMN9Zu24XKccpsGik">
        通过外部脚本扩展或自定义机制
      </Paragraph>
    </TableCell>

    <TableCell id="hduZrVU9qG7zrkHoZmNrOC">
      <Paragraph id="soNQCfbLJEYOYzQ81evbQ5">
        内置共享脚本引擎，战斗、附魔、副本与家具动作均可编写脚本
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="3DaDeNYB27gSQKADtCDZJh">
    <TableCell id="ybOudBffmY8NKjzttvhNc0">
      <Paragraph id="e0gJjM2mcjMnLjohZbU6Fm">
        物品联动
      </Paragraph>
    </TableCell>

    <TableCell id="Iq2YFdEsooW4z2g57B6mFX">
      <Paragraph id="7RZYI2Gq9I0orrq7p7xvcq">
        需物品插件配合
      </Paragraph>
    </TableCell>

    <TableCell id="0MGvjoHvvEMXfeqBIvxXdg">
      <Paragraph id="TIlR1L0tZ1PHoHOJGqtxK9">
        物品可直接挂载技能组件，技能与词条同源
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>

<Callout blockColor="light_blue" borderColor="blue" icon="🧠" id="b7SEUrxdvZJWe3d94aiLUr">
  <Paragraph id="ZOkd8MB0L33RVFGqn9wxQN">
    定位说明：不是复刻 MythicMobs 的全部规模，而是保留其配置思路，并针对本项目的战斗、属性、物品与表现层做收敛与增强；具体能力规模见本节后续小节。
  </Paragraph>
</Callout>

<Heading level="1" id="3sQS5flNf7u9aPlF2C01Cs">
  功能清单（能力全景）
</Heading>

<Paragraph id="pciFD2WyUiCZbymxXJDrRw">
  下表按业务域列出服务端当前已具备的能力。标记为「已实现」表示核心逻辑与注册流程可运行；具体玩法内容仍属待配置部分，详见各节说明。
</Paragraph>

<Table readonly id="dmaOABT7COoYEeZ68d5nwh">
  <TableRow id="qyCYy9DfYGCR2gzWmC5LDU">
    <TableCell id="lpEyekWVTHg0I3TTVEZgVY">
      <Paragraph id="aGP9GAdI53DXREWY0TguVb">
        **业务域**
      </Paragraph>
    </TableCell>

    <TableCell id="kHy0cU6p9qYyk0UmFmP42z">
      <Paragraph id="xKN2eICHQuJf4tLpkUXYtW">
        **核心能力**
      </Paragraph>
    </TableCell>

    <TableCell id="5LyqfW8XzZYbs1Fe8hoewu">
      <Paragraph id="OZfSOvYmgp804tB61L6QYJ">
        **状态**
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="CMPmr3A0cL3H1DViGJaXxQ">
    <TableCell id="eE1x6ILP6mKIdeAe1er3PI">
      <Paragraph id="Q2Z7hmdNUo7eQuM18jAxFG">
        技能
      </Paragraph>
    </TableCell>

    <TableCell id="yufph8jaJNRhExKojIF38R">
      <Paragraph id="X3axusVqgMsaU4WiFrJFck">
        单行技能描述、释放调度、回调组合、怪物技能绑定
      </Paragraph>
    </TableCell>

    <TableCell id="JQhZ2ETRJjjeD34Sj5oOE2">
      <Paragraph id="Es4x99rcn62yegXs1aWwHP">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="E9NbOPVWixEjO97Wbdyvwq">
    <TableCell id="nEGzegZ5qlCINXQTpmxghk">
      <Paragraph id="zYHQhHD71VWXxhnzSSdJo7">
        物品
      </Paragraph>
    </TableCell>

    <TableCell id="9s81vimB35AF21Wmqw6QCg">
      <Paragraph id="tfaVVWqOdjJg5wctcCxrmk">
        节点化词条生成、随机与重铸、持久化、界面分组、管理指令
      </Paragraph>
    </TableCell>

    <TableCell id="NqP0N2Xyi7LGHY9QfV3BHB">
      <Paragraph id="2ZdPYRI2vpEMOeqtUzC5uF">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="hc6p2k4guaImLtsiBLP1v5">
    <TableCell id="UAZYkcCZk8VHpzk9bGnQA5">
      <Paragraph id="7KJrr8N4l78LLIvv7OexCu">
        战斗 / 属性 / 增益
      </Paragraph>
    </TableCell>

    <TableCell id="zcODgsSE1xCRrgT8HnRcrW">
      <Paragraph id="via5hbxRR6VBfuifoWhKeW">
        伤害结算、属性映射公式、增益与光环
      </Paragraph>
    </TableCell>

    <TableCell id="GbTIA6SoGiFn2PZqPkC5dL">
      <Paragraph id="BIGmgA16FT1pJGj3xD47Md">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="2E9ds0OqcjVAZUUFATX6Yx">
    <TableCell id="Ksz4e1ogqFdXMqyW0GBSXc">
      <Paragraph id="j63UO3uSYDvvukdSyemrYX">
        附魔
      </Paragraph>
    </TableCell>

    <TableCell id="EBwbDEbi4n382I5OTFAntC">
      <Paragraph id="eYobFJdhl97Qy05q7c3geO">
        自定义附魔注册、冲突校验、实体附魔持久化
      </Paragraph>
    </TableCell>

    <TableCell id="yyXS2TXVwTj1XJ3PWBJTdN">
      <Paragraph id="tjeStY1hFnAXMXUHglkloO">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="tFZWDKkjnjzULIWLk5cKc6">
    <TableCell id="JTbthCQONIxrbk7m1FpSEU">
      <Paragraph id="Qvo22P5KqWJpEqqCBqGExb">
        副本
      </Paragraph>
    </TableCell>

    <TableCell id="yd49jW4cgZVQc38TGq59Cd">
      <Paragraph id="2FHopVykKOl7fQGRHY2qZu">
        副本记录、队伍投票、分层界面、消息模板
      </Paragraph>
    </TableCell>

    <TableCell id="nBqfxJ3O4ZhrWlo2ImXwWx">
      <Paragraph id="5Q6hslnw0icCDB0kSG9N5S">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="4InUkXl5eHAJPZ3hLdtPFT">
    <TableCell id="qMk1zr4GlspiLRlfFEGQrY">
      <Paragraph id="iwVx2xMKaEjpn9pI93QiWp">
        队伍
      </Paragraph>
    </TableCell>

    <TableCell id="iBvo1PTAdgOvtGC2aG4fBP">
      <Paragraph id="N482HQFlB8prZg7iMIN8Yw">
        组队人数上限、邀请冷却、附近扫描、队伍 HUD
      </Paragraph>
    </TableCell>

    <TableCell id="dDXCW9jnAsWWVpjcjULlTJ">
      <Paragraph id="GkBeTKKlVmU1gXiF81qaGH">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="13tpGjoHK5L9ZHrF2eLUFM">
    <TableCell id="m6SJRvBpXtRB0xNQgTR9by">
      <Paragraph id="0ycCbBNF7h6Ji2BIL8lMhX">
        任务
      </Paragraph>
    </TableCell>

    <TableCell id="rt7CTp5Ytq8sMgCHTSZAmF">
      <Paragraph id="pwnudAIknrYQ0sb32iVITG">
        任务数据与进度管理
      </Paragraph>
    </TableCell>

    <TableCell id="y1bhVuJ7HSVcDjUCCttF7I">
      <Paragraph id="UhycBOqUWnnj0oGLcYml2o">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="N6Zgq5BLglZSiBg51Sw3Ib">
    <TableCell id="0bBykkhl1xvnXO7h2N2DBF">
      <Paragraph id="8s0jXXrRpOHA6rKyHxlOqj">
        对话
      </Paragraph>
    </TableCell>

    <TableCell id="IT9B0valOepl7h3tKYsVDQ">
      <Paragraph id="IyIp1FkKR9NoY0mBHrKk5r">
        对话主题、起始节点、分支会话、对话界面
      </Paragraph>
    </TableCell>

    <TableCell id="xhNcmfXsMZECLXJggGNpQC">
      <Paragraph id="OuBymJhfDGGz8PIZeL2Jy8">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="jp2Qqxv6oRxzUP2fBE0D61">
    <TableCell id="ZbhbfdNL6wUkhno8AzDrKK">
      <Paragraph id="ZIhBZFtsxa23Y7C8UjJ9xm">
        仓库
      </Paragraph>
    </TableCell>

    <TableCell id="YaZRhku7o7DVY3cbPMIZLL">
      <Paragraph id="pcyOAZWsOostGt8n3zAJgQ">
        多实例物品空间、槽位增删、持久化
      </Paragraph>
    </TableCell>

    <TableCell id="CHXBxV1wcdW8vO8MS0HuSa">
      <Paragraph id="5cbZhp6YNqLYQLHLOIib9z">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="LTKQPr2lKsxJ5mPR4UVoDi">
    <TableCell id="v9JP2BKXqrEaXMQb5bdvVC">
      <Paragraph id="jlOCBDKdeGxDItelfsk2pe">
        怪物 / 世界
      </Paragraph>
    </TableCell>

    <TableCell id="i64MTRyjJlcbyHrOD1QXGS">
      <Paragraph id="lmT4soUGiPf2XXQszJT905">
        怪物管理与场景世界管理
      </Paragraph>
    </TableCell>

    <TableCell id="chnV2VF0Iml5GO0QqDcJpD">
      <Paragraph id="McyB9R9vWZBMgzYJZt2oEy">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="Cd8tYTa4JWFWCRXYjZO9mh">
    <TableCell id="jVn52oCJlYqen9kx1QEHhX">
      <Paragraph id="RPuTeMYVwWn3pOrkkk7buQ">
        家具
      </Paragraph>
    </TableCell>

    <TableCell id="6sq7xTN6DmteTRCUSqsnRs">
      <Paragraph id="SWS1ot8kLFZrdgrOAOAITP">
        家具摆放、动作脚本、交互
      </Paragraph>
    </TableCell>

    <TableCell id="QCJ1DCpgr8fOUGDKKa3TD0">
      <Paragraph id="baqSKQrmbUvWjKLTFnJEpD">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="hG7xmS1F6uWG3h6Iwjdt92">
    <TableCell id="cuwDfNLytfO4tvXslW4UiL">
      <Paragraph id="7CXqaIrZqaLvxG68d0rRbw">
        表现层
      </Paragraph>
    </TableCell>

    <TableCell id="wmwHnjK58cppN46HAEIFXm">
      <Paragraph id="rNlV7t1xLeSqxiZCGjw3wb">
        模型、UI、动作控制器、特效、音效、网络协议
      </Paragraph>
    </TableCell>

    <TableCell id="RCYE1oaUt3Eeayg8N2XaZn">
      <Paragraph id="XuulecAED6CYbF4dGUhdVV">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>

  <TableRow id="CmQn6PgNcRc1IqAPQUFnlu">
    <TableCell id="9wgni0MyYTXjbbGqGYbTmg">
      <Paragraph id="6C3gyzwigBcViGUO8q73XV">
        数据底座
      </Paragraph>
    </TableCell>

    <TableCell id="ziQ9SUAIk6iQK8BV9HRN9h">
      <Paragraph id="zBZccVZRCfh3vxB3v4Rr0I">
        MySQL / SQLite、Redis 缓存、数据模块、登录与变量
      </Paragraph>
    </TableCell>

    <TableCell id="arIbIoiVaDC16XUJQ6t26A">
      <Paragraph id="IfeVMX1YGf2zKkhpe8388I">
        已实现
      </Paragraph>
    </TableCell>
  </TableRow>
</Table>
