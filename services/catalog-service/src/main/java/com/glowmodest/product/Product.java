package com.glowmodest.product;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
@Entity @Table(name="products")
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @NotBlank @Size(max=120) private String name;
 @NotBlank @Size(max=60) private String category;
 @NotBlank @Size(max=80) private String brand;
 @NotNull @DecimalMin("0.0") private BigDecimal price;
 @Size(max=1000) private String description;
 private String imageUrl;
 private boolean available = true;
 public Product() {}
 public Product(String name,String category,String brand,BigDecimal price,String description,String imageUrl,boolean available) {
  this.name=name; this.category=category; this.brand=brand; this.price=price;
  this.description=description; this.imageUrl=imageUrl; this.available=available;
 }
 public Long getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;}
 public String getCategory(){return category;} public void setCategory(String v){category=v;}
 public String getBrand(){return brand;} public void setBrand(String v){brand=v;}
 public BigDecimal getPrice(){return price;} public void setPrice(BigDecimal v){price=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public String getImageUrl(){return imageUrl;} public void setImageUrl(String v){imageUrl=v;}
 public boolean isAvailable(){return available;} public void setAvailable(boolean v){available=v;}
}
