package com.glowmodest.product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest class ProductServiceTests {
 @Autowired ProductService service;
 @Test void seededProductsAreAvailable(){assertThat(service.all()).isNotEmpty();}
 @Test void filtersByCategory(){assertThat(service.search(null,"Hijab",null,null,true)).allMatch(p->p.getCategory().equalsIgnoreCase("Hijab"));}
 @Test void filtersByPrice(){assertThat(service.search(null,null,new BigDecimal("0"),new BigDecimal("30"),null)).allMatch(p->p.getPrice().compareTo(new BigDecimal("30"))<=0);}
}
