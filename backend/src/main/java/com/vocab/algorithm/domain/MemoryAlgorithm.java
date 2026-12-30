package com.vocab.algorithm.domain;

/**
 * 可替换的记忆算法实现。实现只接收不可变证据快照，不能修改原始答题记录。
 */
public interface MemoryAlgorithm {

    String getAlgorithmName();

    String getVersion();

    MemoryResult calculate(MemoryInput input);
}
