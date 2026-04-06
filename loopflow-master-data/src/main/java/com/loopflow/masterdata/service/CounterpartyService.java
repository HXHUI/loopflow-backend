package com.loopflow.masterdata.service;

import com.loopflow.masterdata.entity.Counterparty;

/**
 * 往来单位服务
 * 管理客户、供应商等往来单位信息
 */
public interface CounterpartyService {
    
    /**
     * 创建往来单位
     */
    Counterparty createCounterparty(Counterparty counterparty);
    
    /**
     * 获取往来单位信息
     */
    Counterparty getCounterparty(String counterpartyCode);
    
    /**
     * 更新往来单位信息
     */
    Counterparty updateCounterparty(Counterparty counterparty);
    
    /**
     * 删除往来单位
     */
    boolean deleteCounterparty(String counterpartyCode);
    
    /**
     * 获取客户列表
     */
    java.util.List<Counterparty> getCustomers();
    
    /**
     * 获取供应商列表
     */
    java.util.List<Counterparty> getSuppliers();
}
