package com.vocab.algorithm.application;

import com.vocab.algorithm.domain.AlgorithmVersion;
import com.vocab.algorithm.domain.MemoryAlgorithm;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MemoryAlgorithmRegistry {

    private final Map<String, MemoryAlgorithmFactory> factories;

    public MemoryAlgorithmRegistry(List<MemoryAlgorithmFactory> factoryList) {
        Map<String, MemoryAlgorithmFactory> registered = new HashMap<>();
        for (MemoryAlgorithmFactory factory : factoryList) {
            if (registered.put(factory.algorithmName(), factory) != null) {
                throw new IllegalStateException("重复的算法实现: " + factory.algorithmName());
            }
        }
        this.factories = Map.copyOf(registered);
    }

    public MemoryAlgorithm create(AlgorithmVersion version) {
        MemoryAlgorithmFactory factory = factories.get(version.getAlgorithmName());
        if (factory == null) {
            throw new IllegalArgumentException("未注册算法实现: " + version.getAlgorithmName());
        }
        Map<String, Object> parameters =
                version.getParameters() == null ? Map.of() : version.getParameters();
        return factory.create(version.getVersion(), parameters);
    }

    public boolean supports(String algorithmName) {
        return factories.containsKey(algorithmName);
    }
}
