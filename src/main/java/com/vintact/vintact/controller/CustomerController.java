package com.vintact.vintact.controller;

import com.vintact.vintact.domain.Customer;
import com.vintact.vintact.service.CustomerService;
import com.vintact.vintact.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/customers")
public class CustomerController {
    private final CustomerService service;
    private final AuditLogService audit;
    public CustomerController(CustomerService service, AuditLogService audit) { this.service = service; this.audit = audit; }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) { int size = 24; var all = service.findAll(); int safePage = Math.max(0, page); int from = Math.min(safePage * size, all.size()); int to = Math.min(from + size, all.size()); model.addAttribute("customers", all.subList(from, to)); model.addAttribute("page", safePage); model.addAttribute("hasPrevious", safePage > 0); model.addAttribute("hasNext", to < all.size()); return "customers/list"; }

    @GetMapping("/new")
    public String form(Model model) { model.addAttribute("customer", new Customer()); return "customers/form"; }

    @GetMapping("/{id}")
    public String edit(@PathVariable Long id, Model model) {
        Customer customer = service.find(id);
        if (customer == null) return "redirect:/customers?notFound";
        model.addAttribute("customer", customer);
        return "customers/form";
    }

    @GetMapping("/{id}/view")
    public String view(@PathVariable Long id, Model model) {
        Customer customer = service.find(id);
        if (customer == null) return "redirect:/customers?notFound";
        model.addAttribute("customer", customer);
        return "customers/detail";
    }

    @PostMapping({"", "/new"})
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public String save(@Valid @ModelAttribute("customer") Customer customer, BindingResult result) {
        if (result.hasErrors()) return "customers/form";
        boolean created = customer.getId() == null;
        Long id = service.save(customer);
        audit.record(created ? "CREATE" : "UPDATE", "CUSTOMER", id, "customer_saved");
        if (created) {
            return "redirect:/customers/new?registered=1";
        }
        return "redirect:/customers/" + id + "/view?updated=1";
    }
}
