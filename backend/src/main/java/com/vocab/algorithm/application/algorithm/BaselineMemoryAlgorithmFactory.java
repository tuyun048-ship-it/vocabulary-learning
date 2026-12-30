package com.vocab.algorithm.application.algorithm;

import com.vocab.algorithm.application.MemoryAlgorithmFactory;
import com.vocab.algorithm.domain.MemoryAlgorithm;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class BaselineMemoryAlgorithmFactory implements MemoryAlgorithmFactory {

    @Override
    public String algorithmName() {
        return BaselineMemoryAlgorithm.NAME;
    }

    @Override
    public MemoryAlgorithm create(String version, Map<String, Object> parameters) {
        return new BaselineMemoryAlgorithm(version, parameters);
    }
}
