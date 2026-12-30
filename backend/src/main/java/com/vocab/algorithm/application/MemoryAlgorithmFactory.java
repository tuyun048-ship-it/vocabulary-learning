package com.vocab.algorithm.application;

import com.vocab.algorithm.domain.MemoryAlgorithm;

import java.util.Map;

public interface MemoryAlgorithmFactory {

    String algorithmName();

    MemoryAlgorithm create(String version, Map<String, Object> parameters);
}
