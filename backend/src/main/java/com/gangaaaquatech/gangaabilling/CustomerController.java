
package com.gangaaaquatech.gangaabilling;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = "*")
public class CustomerController {

    @Autowired
    private CustomerRepository customerRepository;

    // POST API - Add Customer
    @PostMapping
    public Customer addCustomer(@RequestBody Customer customer) {
        return customerRepository.save(customer);
    }

    @GetMapping("/{id}")
    public Customer getCustomerById(@PathVariable Integer id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer Not Found"));
    }
    @PutMapping("/{id}")
    public Customer updateCustomer(@PathVariable Integer id,
                                   @RequestBody Customer newCustomer) {

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Customer Not Found"));

        customer.setCustomerName(newCustomer.getCustomerName());
        customer.setPhone(newCustomer.getPhone());
        customer.setAddress(newCustomer.getAddress());

        return customerRepository.save(customer);
    }
    

@DeleteMapping("/{id}")
public String deleteCustomer(@PathVariable Integer id) {

    Customer customer = customerRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Customer Not Found"));

    customerRepository.delete(customer);

    return "Customer Deleted Successfully";
}

    }

