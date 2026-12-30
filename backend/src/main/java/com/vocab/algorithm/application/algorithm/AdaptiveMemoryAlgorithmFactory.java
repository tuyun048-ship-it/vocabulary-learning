package com.vocab.algorithm.application.algorithm;

import com.vocab.algorithm.application.MemoryAlgorithmFactory;
import com.vocab.algorithm.domain.MemoryAlgorithm;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class AdaptiveMemoryAlgorithmFactory implements MemoryAlgorithmFactory {

    @Override
    public String algorithmName() {
        return AdaptiveMemoryAlgorithm.NAME;
    }

    @Override
    public MemoryAlgorithm create(String version, Map<String, Object> parameters) {
        return new AdaptiveMemoryAlgorithm(version, parameters);
    }
}
