package com.help.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "help.match")
public class MatchProperties {

    private Weights weights = new Weights();
    private int maxCandidates = 10;

    @Data
    public static class Weights {
        private int category = 40;
        private int tag = 20;
        private int serviceMode = 15;
        private int time = 15;
        private int region = 10;
    }
}
