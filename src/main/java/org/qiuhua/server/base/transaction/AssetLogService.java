package org.qiuhua.server.base.transaction;

import java.util.List;

public class AssetLogService {

    private Status status;

    private List<Deduction> deduction;

    private List<Shortage> shortages;

    public AssetLogService(Status status, List<Shortage> shortages, List<Deduction> deductions) {
        this.status = status;
        this.deduction = deductions;
        this.shortages = shortages;
    }
}
