package com.loopflow.metadata.service;

import java.util.List;
import java.util.Map;

/**
 * 主数据服务
 * 管理各种主数据类型
 */
public interface MasterDataService {
    
    /**
     * 产品主数据
     */
    List<Map<String, Object>> getProductMasterData(Map<String, Object> conditions);
    
    /**
     * 物料主数据
     */
    List<Map<String, Object>> getMaterialMasterData(Map<String, Object> conditions);
    
    /**
     * 往来主数据
     */
    List<Map<String, Object>> getCounterpartyMasterData(Map<String, Object> conditions);
    
    /**
     * 项目主数据
     */
    List<Map<String, Object>> getProjectMasterData(Map<String, Object> conditions);
    
    /**
     * 科目主数据
     */
    List<Map<String, Object>> getAccountMasterData(Map<String, Object> conditions);
    
    /**
     * BOM主数据
     */
    List<Map<String, Object>> getBOMMasterData(Map<String, Object> conditions);
    
    /**
     * 工作中心主数据
     */
    List<Map<String, Object>> getWorkCenterMasterData(Map<String, Object> conditions);
    
    /**
     * 仓库主数据
     */
    List<Map<String, Object>> getWarehouseMasterData(Map<String, Object> conditions);
    
    /**
     * 库位主数据
     */
    List<Map<String, Object>> getLocationMasterData(Map<String, Object> conditions);
    
    /**
     * 固定资产主数据
     */
    List<Map<String, Object>> getFixedAssetMasterData(Map<String, Object> conditions);
    
    /**
     * 资产账户主数据
     */
    List<Map<String, Object>> getAssetAccountMasterData(Map<String, Object> conditions);
}