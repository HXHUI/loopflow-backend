package com.loopflow.businessdata.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 单据号生成服务
 * 支持自定义规则生成单据号
 */
@Service
public class DocumentNumberService {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    private static final String DEFAULT_RULE = "{objectCode}-{date:yyyyMMdd}-{seq:4}";
    
    /**
     * 生成单据号
     * 
     * @param objectCode 对象编码
     * @param schemaName 租户schema名称
     * @param rule 规则模板（可选，如果为null则从object_definitions获取或使用默认规则）
     * @return 生成的单据号
     */
    public String generateDocumentNo(String objectCode, String schemaName, String rule) {
        // 注意：调用此方法时，search_path应该已经在事务中设置好了
        // 不要在事务中再次设置 search_path，因为如果事务已中止，会导致错误
        
        try {
            // 如果没有提供规则，尝试从object_definitions获取
            // 注意：如果表或字段不存在，应该静默失败，不抛出异常
            if (rule == null || rule.trim().isEmpty()) {
                try {
                    rule = getRuleFromObjectDefinition(objectCode, schemaName);
                } catch (Exception e) {
                    // 查询规则失败，记录日志但不抛出异常，使用默认规则
                    System.out.println("DocumentNumberService.generateDocumentNo: 无法从object_definitions获取规则: " + e.getMessage());
                    rule = null;
                }
            }
            
            // 如果还是没有规则，使用默认规则
            if (rule == null || rule.trim().isEmpty()) {
                rule = DEFAULT_RULE;
                System.out.println("DocumentNumberService.generateDocumentNo: 使用默认规则: " + rule);
            }
            
            // 解析规则并生成单据号
            String documentNo = parseAndGenerate(objectCode, rule, schemaName);
            System.out.println("DocumentNumberService.generateDocumentNo: 单据号生成成功: " + documentNo);
            
            return documentNo;
        } catch (Exception e) {
            // 检查是否是事务已中止的错误
            String errorMsg = e.getMessage();
            if (errorMsg != null && errorMsg.contains("current transaction is aborted")) {
                System.err.println("DocumentNumberService.generateDocumentNo: 事务已中止");
                throw new RuntimeException("事务已中止，无法生成单据号。请检查前面的操作是否失败。", e);
            }
            System.err.println("DocumentNumberService.generateDocumentNo: 生成单据号失败: " + errorMsg);
            throw new RuntimeException("生成单据号失败: " + errorMsg, e);
        }
    }
    
    /**
     * 从object_definitions表获取规则
     * 注意：如果字段不存在，会静默失败返回null，避免导致事务中止
     */
    private String getRuleFromObjectDefinition(String objectCode, String schemaName) {
        // 先检查字段是否存在，避免直接查询导致事务中止
        try {
            // 使用 information_schema 检查字段是否存在
            String checkSql = """
                SELECT column_name 
                FROM information_schema.columns 
                WHERE table_schema = ? 
                AND table_name = 'object_definitions' 
                AND column_name = 'document_no_rule'
            """;
            List<Map<String, Object>> columnCheck = jdbcTemplate.queryForList(checkSql, schemaName);
            
            // 如果字段不存在，直接返回null，不查询数据
            if (columnCheck.isEmpty()) {
                System.out.println("DocumentNumberService.getRuleFromObjectDefinition: 字段 document_no_rule 不存在，跳过查询");
                return null;
            }
            
            // 字段存在，执行查询
            String sql = "SELECT document_no_rule FROM object_definitions WHERE code = ?";
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, objectCode);
            if (!results.isEmpty() && results.get(0).get("document_no_rule") != null) {
                String rule = String.valueOf(results.get(0).get("document_no_rule"));
                System.out.println("DocumentNumberService.getRuleFromObjectDefinition: 获取到规则: " + rule);
                return rule;
            }
        } catch (Exception e) {
            // 任何错误都静默失败，返回null，避免事务中止
            System.out.println("DocumentNumberService.getRuleFromObjectDefinition: 查询规则失败: " + e.getMessage());
            // 不抛出异常，让调用方使用默认规则
        }
        return null;
    }
    
    /**
     * 解析规则模板并生成单据号
     */
    private String parseAndGenerate(String objectCode, String rule, String schemaName) {
        String result = rule;
        LocalDate today = LocalDate.now();
        
        // 替换对象编码
        result = result.replace("{objectCode}", objectCode);
        result = result.replace("{prefix}", objectCode);
        
        // 替换日期变量
        Pattern datePattern = Pattern.compile("\\{date:([^}]+)\\}");
        Matcher dateMatcher = datePattern.matcher(result);
        while (dateMatcher.find()) {
            String format = dateMatcher.group(1);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
            String dateStr = today.format(formatter);
            result = result.replace(dateMatcher.group(0), dateStr);
        }
        
        // 替换简单日期变量
        result = result.replace("{year}", String.format("%04d", today.getYear()));
        result = result.replace("{month}", String.format("%02d", today.getMonthValue()));
        result = result.replace("{day}", String.format("%02d", today.getDayOfMonth()));
        
        // 处理流水号
        Pattern seqPattern = Pattern.compile("\\{seq:(\\d+)\\}");
        Matcher seqMatcher = seqPattern.matcher(result);
        if (seqMatcher.find()) {
            int seqLength = Integer.parseInt(seqMatcher.group(1));
            int nextSeq = getNextSequenceNumber(objectCode, schemaName, rule, today);
            String seqStr = String.format("%0" + seqLength + "d", nextSeq);
            result = result.replace(seqMatcher.group(0), seqStr);
        }
        
        return result;
    }
    
    /**
     * 获取下一个流水号
     */
    private int getNextSequenceNumber(String objectCode, String schemaName, String rule, LocalDate date) {
        // 注意：search_path应该已经在事务开始时设置好了
        // 不要在事务中再次设置，避免如果事务已中止时导致错误
        // 如果事务已中止，任何 SQL 都会失败，所以这里不做任何操作
        
        // 构建查询条件：查找相同前缀的单据号
        String prefix = buildPrefix(objectCode, rule, date);
        
        // 查询当前最大单据号
        String sql = """
            SELECT document_no 
            FROM business_objects 
            WHERE object_code = ? 
            AND document_no LIKE ? 
            AND document_no IS NOT NULL
            ORDER BY document_no DESC 
            LIMIT 1
        """;
        
        String pattern = prefix + "%";
        List<Map<String, Object>> results = jdbcTemplate.queryForList(sql, objectCode, pattern);
        
        if (results.isEmpty()) {
            return 1; // 第一个序号
        }
        
        String maxDocNo = (String) results.get(0).get("document_no");
        if (maxDocNo == null || !maxDocNo.startsWith(prefix)) {
            return 1;
        }
        
        // 提取序号部分
        String seqPart = maxDocNo.substring(prefix.length());
        try {
            int lastSeq = Integer.parseInt(seqPart);
            return lastSeq + 1;
        } catch (NumberFormatException e) {
            return 1;
        }
    }
    
    /**
     * 构建前缀（不含流水号部分）
     */
    private String buildPrefix(String objectCode, String rule, LocalDate date) {
        String prefix = rule;
        
        // 替换对象编码
        prefix = prefix.replace("{objectCode}", objectCode);
        prefix = prefix.replace("{prefix}", objectCode);
        
        // 替换日期变量
        Pattern datePattern = Pattern.compile("\\{date:([^}]+)\\}");
        Matcher dateMatcher = datePattern.matcher(prefix);
        while (dateMatcher.find()) {
            String format = dateMatcher.group(1);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
            String dateStr = date.format(formatter);
            prefix = prefix.replace(dateMatcher.group(0), dateStr);
        }
        
        // 替换简单日期变量
        prefix = prefix.replace("{year}", String.format("%04d", date.getYear()));
        prefix = prefix.replace("{month}", String.format("%02d", date.getMonthValue()));
        prefix = prefix.replace("{day}", String.format("%02d", date.getDayOfMonth()));
        
        // 移除流水号部分
        prefix = prefix.replaceAll("\\{seq:\\d+\\}", "");
        
        return prefix;
    }
}

