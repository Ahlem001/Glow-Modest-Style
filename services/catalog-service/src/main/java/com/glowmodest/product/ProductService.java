package com.glowmodest.product;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;
@Service
public class ProductService {
 private final ProductRepository repo;
 public ProductService(ProductRepository repo){this.repo=repo;}
 public List<Product> all(){return repo.findAll();}
 public Product get(Long id){return repo.findById(id).orElseThrow(()->new NoSuchElementException("Product "+id+" not found"));}
 public Product create(Product p){p.setName(p.getName().trim()); return repo.save(p);}
 public Product update(Long id,Product p){
  Product old=get(id); old.setName(p.getName().trim()); old.setCategory(p.getCategory()); old.setBrand(p.getBrand());
  old.setPrice(p.getPrice()); old.setDescription(p.getDescription()); old.setImageUrl(p.getImageUrl()); old.setAvailable(p.isAvailable());
  return repo.save(old);
 }
 public void delete(Long id){if(!repo.existsById(id)) throw new NoSuchElementException("Product "+id+" not found"); repo.deleteById(id);}
 public List<Product> search(String name,String category,BigDecimal min,BigDecimal max,Boolean available){
  if(min!=null && max!=null && min.compareTo(max)>0) throw new IllegalArgumentException("minPrice must be <= maxPrice");
  return repo.findAll().stream().filter(p->name==null || p.getName().toLowerCase().contains(name.toLowerCase()))
   .filter(p->category==null || p.getCategory().equalsIgnoreCase(category))
   .filter(p->min==null || p.getPrice().compareTo(min)>=0).filter(p->max==null || p.getPrice().compareTo(max)<=0)
   .filter(p->available==null || p.isAvailable()==available).toList();
 }
}
