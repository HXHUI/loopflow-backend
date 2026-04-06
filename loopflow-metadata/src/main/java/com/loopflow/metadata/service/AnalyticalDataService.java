package com.loopflow.metadata.service;

import java.util.List;
import java.util.Map;

/**
 * 分析数据服务
 * 提供报表查询、数据分析、OLAP引擎、数据挖掘功能
 */
public interface AnalyticalDataService {
    
    /**
     * 报表查询
     */
    List<Map<String, Object>> executeReportQuery(String reportId, Map<String, Object> parameters);
    
    /**
     * 数据分析
     */
    Map<String, Object> performDataAnalysis(String analysisId, Map<String, Object> data);
    
    /**
     * OLAP查询
     */
    List<Map<String, Object>> executeOLAPQuery(String cubeId, Map<String, Object> dimensions);
    
    /**
     * 数据挖掘
     */
    Map<String, Object> performDataMining(String algorithm, Map<String, Object> parameters);
    
    /**
     * 创建报表
     */
    String createReport(String reportName, String sql, Map<String, Object> config);
    
    /**
     * 创建分析模型
     */
    String createAnalysisModel(String modelName, String algorithm, Map<String, Object> config);
}
