package com.glowmodest.partnerstore.model;
import jakarta.persistence.*;
@Entity @Table(name="stock_items")
public class StockItem {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="product_id",nullable=false,unique=true,length=100) private String productId;
  @Column(nullable=false) private Integer quantity;
  @Column(nullable=false) private String storeName;
  protected StockItem() {}
  public StockItem(String productId,Integer quantity,String storeName){this.productId=productId;this.quantity=quantity;this.storeName=storeName;}
  public String getProductId(){return productId;}
  public Integer getQuantity(){return quantity;}
  public String getStoreName(){return storeName;}
}
