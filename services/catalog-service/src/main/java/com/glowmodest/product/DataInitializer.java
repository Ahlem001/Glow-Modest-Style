package com.glowmodest.product;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;
@Configuration
public class DataInitializer {
 @Bean CommandLineRunner seedProducts(ProductRepository repo){return args->{
  if(repo.count()==0){
   repo.save(new Product("Hijab en mousseline","Hijab","Modest Chic",new BigDecimal("29.90"),"Hijab léger pour un look quotidien",null,true));
   repo.save(new Product("Fond de teint naturel","Makeup","Glow Beauty",new BigDecimal("59.00"),"Fini naturel et couvrance légère",null,true));
   repo.save(new Product("Crème hydratante","Skincare","Pure Skin",new BigDecimal("42.50"),"Hydratation quotidienne",null,true));
   repo.save(new Product("Abaya classique","Vêtements","Modest Chic",new BigDecimal("119.00"),"Abaya fluide et élégante",null,true));
  }
 };}
}
