package com.glowmodest.partnerstore.service;
import com.glowmodest.partnerstore.exception.*;
import com.glowmodest.partnerstore.model.StockItem;
import com.glowmodest.partnerstore.repository.StockItemRepository;
import org.springframework.stereotype.Service;
@Service
public class StockService {
  private final StockItemRepository repository;
  public StockService(StockItemRepository repository){this.repository=repository;}
  public StockItem findStock(String productId,int requestedQuantity){
    if(productId==null || productId.isBlank()) throw new InvalidStockRequestException("productId must not be empty");
    if(requestedQuantity<=0) throw new InvalidStockRequestException("requestedQuantity must be greater than zero");
    return repository.findByProductId(productId).orElseThrow(()->new ProductNotFoundException(productId));
  }
}
