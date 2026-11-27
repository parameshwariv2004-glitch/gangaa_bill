
package com.gangaaaquatech.gangaabilling;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PathVariable;
@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {

    @Autowired
    private ProductRepository productRepository;

    // POST API - Add Product
    @PostMapping
    public Product addProduct(@RequestBody Product product) {
        return productRepository.save(product);
    }

    // GET API - View All Products
    @GetMapping
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // GET API - Search Product By ID
    @GetMapping("/{id}")
    public Product getProductById(@PathVariable Integer id) {

        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product Not Found"));
    }
    
    @PutMapping("/{id}")
    public Product updateProduct(@PathVariable Integer id,
                                 @RequestBody Product newProduct) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product Not Found"));

        product.setProductName(newProduct.getProductName());
        product.setProductPrice(newProduct.getProductPrice());
        product.setDescription(newProduct.getDescription());
        product.setStockQuantity(newProduct.getStockQuantity());

        return productRepository.save(product);
    }
    
    @DeleteMapping("/{id}")
    public String deleteProduct(@PathVariable Integer id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product Not Found"));

        productRepository.delete(product);

        return "Product Deleted Successfully";
    }

}
