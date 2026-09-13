package org.qiuhua.server.base.listener;



public abstract class AbstractListener {

    public AbstractListener(){
        EventListenerRegistry.register(this);
    }







}
