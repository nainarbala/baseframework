package com.example.isw.config;

import com.example.isw.ichandler.transform.ContractMapper;
import com.example.isw.icservice.simulator.InstrumentSimulator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.apache.camel.spring.spi.SpringTransactionPolicy;

/**
 * Topics 9, 21 — Spring/Camel bean registration.
 * <p>Why: Explicit bean names support Camel bean DSL lookups; the transaction policy connects Camel to the Spring JDBC transaction manager.
 */
@Configuration
public class LabConfiguration {
    // Camel resolves the bean name contractMapper in the Spring registry.
    @Bean public ContractMapper contractMapper() { return new ContractMapper(); }
    // One shared simulator instance stores device state for this JVM.
    @Bean public InstrumentSimulator instrumentSimulator() { return new InstrumentSimulator(); }
    // Named policy referenced by transacted("labTx") in the transaction lab.
    @Bean("labTx") public SpringTransactionPolicy labTx(PlatformTransactionManager manager) {
        SpringTransactionPolicy policy = new SpringTransactionPolicy();
        policy.setTransactionManager(manager);
        // Join an existing transaction or create one when needed.
        policy.setPropagationBehaviorName("PROPAGATION_REQUIRED");
        return policy;
    }
}
