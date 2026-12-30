package com.vocab.algorithm.application.algorithm;

import java.math.BigDecimal;
import java.util.Map;

final class AlgorithmParameters {

    private AlgorithmParameters() {
    }

    static BigDecimal decimal(Map<String, Object> parameters, String key) {
        Object value = parameters == null ? null : parameters.get(key);
        if (value == null) {
            throw new IllegalArgumentException("缺少算法参数: " + key);
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("算法参数不是数字: " + key);
        }
    }

    static BigDecimal positiveDecimal(Map<String, Object> parameters, String key) {
        BigDecimal value = decimal(parameters, key);
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("算法参数必须大于 0: " + key);
        }
        return value;
    }

    static BigDecimal betweenZeroAndOne(Map<String, Object> parameters, String key) {
        BigDecimal value = decimal(parameters, key);
        if (value.signum() < 0 || value.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("算法参数必须在 0 和 1 之间: " + key);
        }
        return value;
    }

    static int positiveInt(Map<String, Object> parameters, String key) {
        BigDecimal value = decimal(parameters, key);
        try {
            int result = value.intValueExact();
            if (result <= 0) {
                throw new IllegalArgumentException("算法参数必须大于 0: " + key);
            }
            return result;
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("算法参数必须是整数: " + key);
        }
    }
}
