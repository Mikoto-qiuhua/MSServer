const message = "这是一个"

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




function sendMessage(player, message){
    player.sendMessage(message);
}
