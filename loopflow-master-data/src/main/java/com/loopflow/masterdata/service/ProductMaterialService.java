package com.loopflow.masterdata.service;

import com.loopflow.masterdata.entity.Product;
import com.loopflow.masterdata.entity.Material;
import com.loopflow.masterdata.entity.Counterparty;

/**
 * 产品物料服务
 * 管理产品和物料主数据
 */
public interface ProductMaterialService {
    
    /**
     * 创建产品
     */
    Product createProduct(Product product);
    
    /**
     * 创建物料
     */
    Material createMaterial(Material material);
    
    /**
     * 获取产品信息
     */
    Product getProduct(String productCode);
    
    /**
     * 获取物料信息
     */
    Material getMaterial(String materialCode);
    
    /**
     * 更新产品信息
     */
    Product updateProduct(Product product);
    
    /**
     * 更新物料信息
     */
    Material updateMaterial(Material material);
}
