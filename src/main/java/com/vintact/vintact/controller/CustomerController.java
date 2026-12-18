package com.vintact.vintact.controller;

import com.vintact.vintact.domain.Customer;
import com.vintact.vintact.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service = service; }

    @GetMapping
    public String list(Model model) { model.addAttribute("customers", service.findAll()); return "customers/list"; }

    @GetMapping("/new")
    public String form(Model model) { model.addAttribute("customer", new Customer()); return "customers/form"; }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        Customer customer = service.find(id);
        if (customer == null) return "redirect:/customers?notFound";
        model.addAttribute("customer", customer);
        return "customers/form";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("customer") Customer customer, BindingResult result) {
        if (result.hasErrors()) return "customers/form";
        return "redirect:/customers/" + service.save(customer);
    }
}
