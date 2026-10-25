const message = "这是一个"
const AttributeManager = Java.type("org.qiuhua.server.module.attribute.AttributeManager");
const EvalExContext = Java.type("org.qiuhua.server.utils.script.evalex.EvalExContext");
const ArrayList = Java.type("java.util.ArrayList");

//@TriggerType(onSkillCastPre,5)
function onSkillCastPreA(event, enchantmentId, level, parameters){
    let player = event.getEntity();
    sendMessage(player, message + enchantmentId + ",当前等级: " + level + "| 技能释放前发送1");
}

//@TriggerType(onSkillCastPre,10)
function onSkillCastPreB(event, enchantmentId, level, parameters){
    let player = event.getEntity();
    sendMessage(player, message + enchantmentId + ",当前等级: " + level + "| 技能释放前发送2");
}

//@TriggerType(onSkillCastPost,3)
function onSkillCastPost(event, enchantmentId, level, parameters){
    let player = event.getEntity();
    sendMessage(player, message + enchantmentId + ",当前等级: " + level + "| 技能释放后发送");
}

//@TriggerType(onEnchantmentLevelChange)
function onEnchantmentLevelChange(event, enchantmentId, parameters){
    const entity = event.getEntity();
    const level = event.getNewLevel();
    const source = "enchantment:" + enchantmentId;
    entity.removeAttribute(source);
    if (level > 0) {
        const evalContext = new EvalExContext()
            .addEntity(entity)
            .addVariable("enchantment_level", level);
        const attributes = new ArrayList();
        attributes.add("移动速度:{0.01 * enchantment_level}");
        entity.addAttribute(AttributeManager.getStringAttributeGroup(attributes, evalContext), source);
    }
    AttributeManager.updateAttribute(entity);
}




function sendMessage(player, message){
    player.sendMessage(message);
}
