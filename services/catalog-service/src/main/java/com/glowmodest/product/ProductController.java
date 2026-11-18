package com.glowmodest.product;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
@RestController @RequestMapping("/api/v1/products")
public class ProductController {
 private final ProductService service;
 public ProductController(ProductService service){this.service=service;}
 @GetMapping public List<Product> all(){return service.all();}
 @GetMapping("/{id}") public Product get(@PathVariable Long id){return service.get(id);}
 @PostMapping public ResponseEntity<Product> create(@Valid @RequestBody Product p){return ResponseEntity.status(HttpStatus.CREATED).body(service.create(p));}
 @PutMapping("/{id}") public Product update(@PathVariable Long id,@Valid @RequestBody Product p){return service.update(id,p);}
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id){service.delete(id);return ResponseEntity.noContent().build();}
 @GetMapping("/search") public List<Product> search(@RequestParam(required=false) String name,@RequestParam(required=false) String category,
  @RequestParam(required=false) BigDecimal minPrice,@RequestParam(required=false) BigDecimal maxPrice,@RequestParam(required=false) Boolean available){
  return service.search(name,category,minPrice,maxPrice,available);
 }
}
