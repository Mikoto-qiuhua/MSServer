package org.qiuhua.server.utils;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class FixedSizeQueue<T> {
    private final Queue<T> queue = new LinkedList<>();
    private final int maxSize;

    public FixedSizeQueue(int maxSize) {
        if (maxSize <= 0) throw new IllegalArgumentException("maxSize 必须为正数");
        this.maxSize = maxSize;
    }

    //添加元素，自动淘汰最早元素
    public void add(T element) {
        if (queue.size() == maxSize) {
            queue.poll(); // 移除队头（最早添加的）
        }
        queue.offer(element);
    }

    //获取当前所有元素（按添加顺序）
    public List<T> getAll() {
        return new ArrayList<>(queue);
    }

    public int size() {
        return queue.size();
    }
}
