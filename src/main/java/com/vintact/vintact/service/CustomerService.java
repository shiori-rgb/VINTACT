package com.vintact.vintact.service;

import com.vintact.vintact.domain.Customer;
import com.vintact.vintact.mapper.CustomerMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CustomerService {
    private final CustomerMapper mapper;
    public CustomerService(CustomerMapper mapper) { this.mapper = mapper; }
    public List<Customer> findAll() { return mapper.findAll(); }
    public Customer find(Long id) { return mapper.find(id); }
    @Transactional(rollbackFor = Exception.class)
    public Long save(Customer customer) { if (customer.getId() == null) mapper.insert(customer); else mapper.update(customer); return customer.getId(); }
}
