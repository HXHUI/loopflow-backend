package com.loopflow.workflow.service;

import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ExpressionService {

    private final ExpressionParser parser = new SpelExpressionParser();

    public Result validate(String expression, Map<String, Object> variables) {
        if (expression == null || expression.trim().isEmpty()) {
            return Result.invalid("表达式为空");
        }
        try {
            // 解析阶段校验语法
            Expression exp = parser.parseExpression(expression);
            if (variables != null && !variables.isEmpty()) {
                StandardEvaluationContext ctx = new StandardEvaluationContext();
                variables.forEach(ctx::setVariable);
                // 尝试计算为布尔或其他类型，主要目的是发现运行期类型错误
                Object value = exp.getValue(ctx);
                return Result.valid("校验通过", value);
            }
            return Result.valid("校验通过", null);
        } catch (Exception ex) {
            return Result.invalid(ex.getMessage());
        }
    }

    public Object evaluate(String expression, Map<String, Object> variables) {
        StandardEvaluationContext ctx = new StandardEvaluationContext();
        if (variables != null) variables.forEach(ctx::setVariable);
        return parser.parseExpression(expression).getValue(ctx);
    }

    public static class Result {
        public final boolean valid;
        public final String message;
        public final Object value;

        private Result(boolean valid, String message, Object value) {
            this.valid = valid;
            this.message = message;
            this.value = value;
        }

        public static Result valid(String message, Object value) { return new Result(true, message, value); }
        public static Result invalid(String message) { return new Result(false, message, null); }
    }
}


