package com.glowmodest.partnerstore.config;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
@Configuration
public class DataInitializer {
  @Bean CommandLineRunner loadDemoStock(StockItemRepository repo){return args->{
    if(repo.findByProductId("DRESS-001").isEmpty()) repo.save(new StockItem("DRESS-001",12,"Modest Partner Store"));
    if(repo.findByProductId("HIJAB-001").isEmpty()) repo.save(new StockItem("HIJAB-001",3,"Modest Partner Store"));
    if(repo.findByProductId("1").isEmpty()) repo.save(new StockItem("1",10,"Modest Partner Store"));
  };}
}
